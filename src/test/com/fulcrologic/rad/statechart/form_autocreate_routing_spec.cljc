(ns com.fulcrologic.rad.statechart.form-autocreate-routing-spec
  "RULE, from `docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md`, requirement 2: \"A freshly loaded form with
   `autocreate-on-load?` is **not** dirty and doesn't block routing.\"

   Dirty is what Fulcro's own `fs/dirty?` says. The route guard and the standard buttons are checked too.

   How to read the specs:

   * CONTROL - works with or without the bug, which shows that the test itself is sound.
   * PROVE - fails with the bug.
   * GUARD - works with the bug, and fails for a fix that lets the user lose changes.

   The example is a person with a home address that is created on load. Each spec opens the form through the router,
   and then goes to another screen. Only the server is faked."
  (:require
   [clojure.string :as str]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tempid :as tempid]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions specification]]))

;; ===== Model =====

(defattr address-id :address/id :uuid {ao/identity? true})
(defattr street :address/street :string {ao/identities #{:address/id}})
(defattr country :address/country :string {ao/identities #{:address/id}})
(defattr label :address/label :string {ao/identities #{:address/id}})
(defattr person-id :person/id :string {ao/identity? true})
(defattr person-name :person/name :string {ao/identities #{:person/id}})
(defattr home :person/home :ref {ao/identities #{:person/id} ao/target :address/id ao/cardinality :one})

(form/defsc-form AddressForm [this props]
  {fo/id             address-id
   fo/attributes     [street country label]
   fo/default-values {:address/country "Spain"}})

(form/defsc-form PersonForm [this props]
  {fo/id         person-id
   fo/attributes [person-name home]
   fo/subforms   {:person/home {fo/ui AddressForm :com.fulcrologic.rad.form/autocreate-on-load? true}}
   ;; Runs on load too. The label is a calculated field of the address.
   sfo/triggers  {:derive-fields (fn [{{:address/keys [street country]} :person/home :as person}]
                                   (assoc-in person [:person/home :address/label]
                                     (str/join ", " (remove str/blank? [street country]))))}})

;; ===== Harness =====

(defsc Routes [this props]
  {:query [:ui/placeholder] :preserve-dynamic-query? true :initial-state {} :ident (fn [] [:component/id ::Routes])})

(defsc Root [this props]
  {:query [{:ui/routes (comp/get-query Routes)}] :initial-state {:ui/routes {}}})

(defsc Home [this props]
  {:query [:ui/placeholder] :initial-state {} :ident (fn [] [:component/id ::Home])})

(def routing-chart
  (statechart {:initial :state/route-root}
    (scr/routing-regions
      (scr/routes {:id :state/root :routing/root ::Routes}
        (scr/rstate {:route/target ::Home})
        (form/form-route-state {:route/target ::PersonForm})))))

(def ann [:person/id "ann"])

(defn open!
  "The user goes to Ann's form. The server has her name, and `address` if given."
  ([] (open! nil))
  ([address]
   (let [requests (atom [])
         app      (stx/with-synchronous-transactions
                    (rad-app/fulcro-rad-app
                      {:remotes {:remote {:transmit! (fn [_ send-node] (swap! requests conj send-node))}}}))]
     (rad-app/install-statecharts! app {:event-loop? :immediate})
     (app/set-root! app Root {:initialize-state? true})
     (rad-app/start-routing! app routing-chart)
     (scr/route-to! app ::PersonForm {:id "ann"})
     ((::txn/result-handler (first @requests))
      {:status-code 200 :body {ann (cond-> {:person/id "ann" :person/name "Ann"} address (assoc :person/home address))}})
     (reset! requests [])
     {:app app :requests requests})))

(defn props [{:keys [app]}] (fns/ui->props (app/current-state app) PersonForm ann))

(defn send! [{:keys [app] :as env} event data]
  (scf/send! app (get-in (app/current-state app) [::form/form-session-ids ann]) event data)
  env)

(defn type! [env field value]
  (let [person? (= "person" (namespace field))]
    (send! env :event/attribute-changed
      {::attr/qualified-key field
       :form-ident          (if person? ann [:address/id (get-in (props env) [:person/home :address/id])])
       :form-key            (if person? ::PersonForm ::AddressForm)
       :value               value})))

(defn dirty?
  "What Fulcro says about the form."
  [env]
  (fs/dirty? (props env)))

(defn write-street!
  "Writes a street straight into the app state, as a field that uses `m/set-string!` does. The form's chart isn't told."
  [{:keys [app] :as env} value]
  (swap! (::app/state-atom app) assoc-in [:address/id (get-in (props env) [:person/home :address/id]) :address/street] value)
  env)

(defn click-save!
  "The user clicks save. `:sent` is what the server gets."
  [{:keys [requests] :as env}]
  (send! env :event/save {})
  (assoc env :sent (-> @requests first ::txn/ast :children first :params :com.fulcrologic.rad.form/delta)))

(defn sent-address
  "The address that the server gets, and whether it gets the link from Ann to it."
  [{:keys [sent]}]
  (let [link (get-in sent [ann :person/home :after])]
    {:new?    (tempid/tempid? (second link))
     :address (update-vals (get sent link) :after)}))

(defn accept!
  "The server saves, and answers with an id for the new address."
  [{:keys [requests sent] :as env}]
  (let [{::txn/keys [ast result-handler]} (first @requests)
        link  (get-in sent [ann :person/home :after])
        real  #uuid "ffffffff-ffff-ffff-ffff-000000000009"]
    (reset! requests [])
    (result-handler {:status-code 200
                     :body        {(-> ast :children first :dispatch-key)
                                   {:tempids     {(second link) real}
                                    :person/id   "ann"
                                    :person/name (:person/name (props env))
                                    :person/home (assoc (update-vals (get sent link) :after) :address/id real)}}})
    env))

(defn refuse!
  "The server refuses the save."
  [{:keys [requests] :as env}]
  (let [{::txn/keys [ast result-handler]} (first @requests)]
    (reset! requests [])
    (result-handler {:status-code 200
                     :body        {(-> ast :children first :dispatch-key)
                                   {:com.fulcrologic.rad.form/errors [{:message "No"}]}}})
    env))

(defn save! [env] (-> env click-save! accept!))

(defn can-leave?
  "Whether the user gets to the home screen."
  [{:keys [app]}]
  (scr/route-to! app ::Home {})
  (not (scr/route-denied? app)))

(defn buttons
  "What the user sees on the standard buttons of the form."
  [{:keys [app] :as env}]
  (let [options (comp/component-options PersonForm)
        this    #?(:clj  {:fulcro$isComponent true
                          :fulcro$options     options
                          :props              {:fulcro$value (props env) :fulcro$app app}}
                   :cljs #js {"fulcro$isComponent" true
                              "fulcro$options"     options
                              "props"              #js {"fulcro$value" (props env) "fulcro$app" app}})
        {:com.fulcrologic.rad.form/keys [done undo save]} form/standard-controls]
    {:leave-button   ((:label done) this)
     :undo-disabled? (boolean ((:disabled? undo) this))
     :save-disabled? (boolean ((:disabled? save) this))}))

;; ===== Specs =====

(specification "CONTROL: GIVEN the server sends an address, WHEN the user opens the form and leaves"
  (assertions
    "THEN the user can leave, because nothing was created or changed"
    (can-leave? (open! {:address/id #uuid "ffffffff-ffff-ffff-ffff-000000000001" :address/street "Main St" :address/label "Main St"})) => true))

(specification "PROVE: GIVEN an address was created on load, WHEN the user changes nothing and leaves"
  (let [env (open!)]
    (assertions
      "THEN the address is there, with its default and its derived label"
      (select-keys (:person/home (props env)) [:address/street :address/country :address/label])
      => {:address/country "Spain" :address/label "Spain"}
      "THEN the user can leave"
      (can-leave? env) => true)))

(specification "PROVE: GIVEN an address was created on load, WHEN the user types a street and presses undo"
  (assertions
    "THEN the user can leave, because the change is gone"
    (can-leave? (-> (open!) (type! :address/street "Elm St") (send! :event/reset {}))) => true))

(specification "PROVE: GIVEN an address was created on load, WHEN the user changes the country and changes it back"
  (assertions
    "THEN the user can leave, because the address is as it was"
    (can-leave? (-> (open!) (type! :address/country "Peru") (type! :address/country "Spain"))) => true))

(specification "GUARD: GIVEN an address was created on load, WHEN the user changes something and leaves without saving"
  (assertions
    "THEN a new street in the created address keeps the user on the form"
    (can-leave? (type! (open!) :address/street "Elm St")) => false
    "THEN a changed default in the created address does too"
    (can-leave? (type! (open!) :address/country "Peru")) => false
    "THEN a change in the person does too, although the created address is untouched"
    (can-leave? (type! (open!) :person/name "Anna")) => false))

(specification "GUARD: GIVEN an address was created on load, WHEN the user saves"
  (let [env (save! (type! (open!) :address/street "Elm St"))]
    (assertions
      "THEN the server gets the new address with its street and its default, and the link to it"
      (sent-address env)
      => {:new? true :address {:address/street "Elm St" :address/country "Spain" :address/label "Elm St, Spain"}}
      "THEN the server gets no old values for them, because nothing was stored before"
      (into #{} (comp (mapcat vals) (map :before)) (vals (:sent env))) => #{nil}
      "THEN the form shows the address with the server's id"
      (get-in (props env) [:person/home :address/id]) => #uuid "ffffffff-ffff-ffff-ffff-000000000009"
      "THEN the form is not dirty"
      (dirty? env) => false)))

(specification "GUARD: GIVEN the created address was saved with another country, WHEN the user types the default country"
  (let [env (-> (open!) (type! :address/country "Peru") (save!))]
    (type! env :address/country "Spain")
    (assertions
      "THEN the user can't leave, because Spain is now a change"
      (can-leave? env) => false)))

;; ===== The standard buttons =====

(def nothing-changed {:leave-button "Done" :undo-disabled? true :save-disabled? true})
(def something-changed {:leave-button "Cancel" :undo-disabled? false :save-disabled? false})

(specification "CONTROL: GIVEN the server sends an address, WHEN the user opens the form"
  (assertions
    "THEN the buttons say that nothing has changed"
    (buttons (open! {:address/id #uuid "ffffffff-ffff-ffff-ffff-000000000001" :address/street "Main St" :address/label "Main St"}))
    => nothing-changed))

(specification "PROVE: GIVEN an address was created on load, WHEN the user opens the form"
  (assertions
    "THEN the buttons say that nothing has changed"
    (buttons (open!)) => nothing-changed))

(specification "GUARD: GIVEN an address was created on load, WHEN the user changes something"
  (assertions
    "THEN the buttons offer to save or undo a new street"
    (buttons (type! (open!) :address/street "Elm St")) => something-changed
    "THEN they do so for a change in the person too"
    (buttons (type! (open!) :person/name "Anna")) => something-changed))

;; ===== Fulcro's own check =====

(specification "CONTROL: GIVEN the server sends an address, WHEN the user opens the form"
  (assertions
    "THEN the form is not dirty"
    (dirty? (open! {:address/id #uuid "ffffffff-ffff-ffff-ffff-000000000001" :address/street "Main St" :address/label "Main St"}))
    => false))

(specification "PROVE: GIVEN an address was created on load, WHEN the user has changed nothing in the end"
  (assertions
    "THEN the form is not dirty after it opened"
    (dirty? (open!)) => false
    "THEN it is not dirty after typing a street and pressing undo"
    (dirty? (-> (open!) (type! :address/street "Elm St") (send! :event/reset {}))) => false
    "THEN it is not dirty after changing the country and changing it back"
    (dirty? (-> (open!) (type! :address/country "Peru") (type! :address/country "Spain"))) => false))

(specification "GUARD: GIVEN an address was created on load, WHEN the user has changed something"
  (assertions
    "THEN the form is dirty for a new street"
    (dirty? (type! (open!) :address/street "Elm St")) => true
    "THEN it is dirty for another country"
    (dirty? (type! (open!) :address/country "Peru")) => true
    "THEN it is dirty for a change in the person"
    (dirty? (type! (open!) :person/name "Anna")) => true
    "THEN it is dirty for a street that a field wrote without telling the form's chart"
    (dirty? (write-street! (open!) "Elm St")) => true))

(specification "GUARD: GIVEN a field wrote a street without telling the form's chart, WHEN the user saves"
  (assertions
    "THEN the server gets the new address with that street, and the link to it"
    (update (sent-address (click-save! (write-street! (open!) "Elm St"))) :address dissoc :address/label)
    => {:new? true :address {:address/street "Elm St" :address/country "Spain"}}))

;; The original RAD does this too.
(specification "GUARD: GIVEN an address was created on load, WHEN the user changes only the person and saves"
  (assertions
    "THEN the server gets the address with its default, and the link to it"
    (sent-address (click-save! (type! (open!) :person/name "Anna")))
    => {:new? true :address {:address/street nil :address/country "Spain" :address/label "Spain"}}))

(specification "GIVEN the user typed a street in the created address, WHEN the server refuses the save"
  (let [refused #(-> (open!) (type! :address/street "Elm St") click-save! refuse!)]
    (assertions
      "GUARD: THEN the form still shows the street"
      (get-in (props (refused)) [:person/home :address/street]) => "Elm St"
      "GUARD: THEN the form is still dirty"
      (dirty? (refused)) => true
      "GUARD: THEN a second save sends the new address and the link again"
      (sent-address (click-save! (refused)))
      => {:new? true :address {:address/street "Elm St" :address/country "Spain" :address/label "Elm St, Spain"}}
      "PROVE: THEN the form is not dirty after undo"
      (dirty? (send! (refused) :event/reset {})) => false)))
