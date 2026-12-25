(ns com.example.headless-routing-race-tests
  "Reproduces, on demand, the intermittent failure of \"Routing — sequential navigation between pages\"
   (headless_routing_tests.clj:209). That test routes to a form, renders once and checks the route.

   The library code is not changed. The only addition is a chart that keeps another thread busy processing events, as
   an HTTP thread is when a report's rows arrive at the same moment."
  (:require
   [clojure.test :refer [use-fixtures]]
   [com.example.headless-client :refer [await! test-client]]
   [com.example.test-server :refer [with-test-system]]
   [com.example.ui.account-forms :refer [AccountForm]]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.rad.ids :refer [new-uuid]]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.elements :refer [script state transition]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(use-fixtures :once (with-test-system))

(defn on-account-form? [app]
  (contains? (scf/current-configuration app scr/session-id) :com.example.ui.account-forms/AccountForm))

(defn route-and-check!
  "The last step of the intermittent test: route, render once, check."
  [app]
  (scr/route-to! app AccountForm {:id (new-uuid 100)})
  (h/render-frame! app)
  (on-account-form? app))

(defn busy-chart
  "A chart whose :event/work delivers `started` and then waits for `release`."
  [started release]
  (statechart {:initial :state/idle}
    (state {:id :state/idle}
      (transition {:event :event/work}
        (script {:expr (fn [& _] (deliver started true) (deref release 10000 nil) nil)})))))

(specification "Routing to a form, rendering once and checking the route"
  (component "CONTROL: no other thread is processing events"
    (let [app (test-client)]
      (h/render-frame! app)
      (assertions
        "the check passes"
        (route-and-check! app) => true)))
  (component "PROVE: another thread is processing events"
    (let [app     (test-client)
          started (promise)
          release (promise)]
      (h/render-frame! app)
      (scf/register-statechart! app ::busy (busy-chart started release))
      (scf/start! app {:machine ::busy :session-id ::busy})
      (let [other   (future (scf/send! app ::busy :event/work))
            _       (deref started 10000 nil)
            passed? (route-and-check! app)]
        (deliver release true)
        (deref other 10000 nil)
        (assertions
          "the check fails"
          passed? => false
          "waiting for the route instead of checking once works"
          (on-account-form? (await! app {:description "the account form's route"} on-account-form?)) => true)))))
