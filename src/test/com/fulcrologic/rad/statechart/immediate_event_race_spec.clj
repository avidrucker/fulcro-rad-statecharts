(ns com.fulcrologic.rad.statechart.immediate-event-race-spec
  "With `:event-loop? :immediate`, `scf/send!` normally returns after its event is processed. When another thread is
   already processing events, it returns before that. CLJ only: ClojureScript has one thread."
  (:require
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.elements :refer [script state transition]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(defn blocking-chart
  "A chart whose :event/work delivers `started` and then waits for `release`."
  [started release]
  (statechart {:initial :state/idle}
    (state {:id :state/idle}
      (transition {:event :event/work}
        (script {:expr (fn [& _] (deliver started true) (deref release 5000 nil) nil)})))))

(def light-chart
  (statechart {:initial :state/off}
    (state {:id :state/off}
      (transition {:event :event/switch :target :state/on}))
    (state {:id :state/on})))

(defn new-app [charts]
  (let [app (rad-app/fulcro-rad-app {:remotes {:remote {:transmit! (fn [_ _] nil)}}})]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    (doseq [[k chart] charts]
      (scf/register-statechart! app k chart)
      (scf/start! app {:machine k :session-id k}))
    app))

(defn on? [app] (contains? (scf/current-configuration app ::light) :state/on))

(specification "scf/send! with :event-loop? :immediate"
  (component "CONTROL: no other thread is processing events"
    (let [app (new-app {::light light-chart})]
      (scf/send! app ::light :event/switch)
      (assertions
        "the event is processed when send! returns"
        (on? app) => true)))
  (component "PROVE: another thread is processing events"
    (let [started (promise)
          release (promise)
          app     (new-app {::light light-chart ::blocking (blocking-chart started release)})
          other   (future (scf/send! app ::blocking :event/work))]
      (deref started 5000 nil)
      (scf/send! app ::light :event/switch)
      (let [on-return? (on? app)]
        (deliver release true)
        (deref other 5000 nil)
        (assertions
          "the event is not processed yet when send! returns"
          on-return? => false
          "it is processed after the other thread is done, so it is late and not lost"
          (on? app) => true)))))
