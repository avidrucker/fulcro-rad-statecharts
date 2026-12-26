(ns com.fulcrologic.rad.statechart.autocreate-comparison-spec
  "Runs the same steps on the original form of fulcro-rad (UI state machines) and on this library's form (statecharts):
   a person is loaded, the server sends no home address, and the subform has `autocreate-on-load? true`.

   This spec is only for the reproduction of issue 3. It is not part of the fix.

   * CONTROL - what the original does. It passes with or without the bug.
   * PROVE - this library does the same. It fails with the bug."
  (:require
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tempid :as tempid]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form :as original]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.session :as session]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [fulcro-spec.core :refer [=> assertions specification]]))

(defattr address-id :address/id :uuid {ao/identity? true})
(defattr country :address/country :string {ao/identities #{:address/id}})
(defattr person-id :person/id :string {ao/identity? true})
(defattr home :person/home :ref {ao/identities #{:person/id} ao/target :address/id ao/cardinality :one})

(form/defsc-form AddressForm [this props]
  {fo/id             address-id
   fo/attributes     [country]
   fo/default-values {:address/country "Spain"}})

(form/defsc-form PersonForm [this props]
  {fo/id         person-id
   fo/attributes [home]
   fo/subforms   {:person/home {fo/ui AddressForm ::original/autocreate-on-load? true}}})

(original/defsc-form OriginalAddressForm [this props]
  {fo/id             address-id
   fo/attributes     [country]
   fo/default-values {:address/country "Spain"}})

(original/defsc-form OriginalPersonForm [this props]
  {fo/id         person-id
   fo/attributes [home]
   fo/subforms   {:person/home {fo/ui OriginalAddressForm ::original/autocreate-on-load? true}}})

(def ann [:person/id "ann"])

(defn load-then-save
  "Opens `Form` on Ann, whom the server sends without a home address. The user changes nothing and saves.
   Returns what the form was like after the load, and what the save sent."
  [Form start-form! save!]
  (let [request (atom nil)
        app     (stx/with-synchronous-transactions
                  (rad-app/fulcro-rad-app
                    {:remotes {:remote {:transmit! (fn [_ send-node] (reset! request send-node))}}}))]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    (start-form! app "ann" Form)
    ((::txn/result-handler @request) {:status-code 200 :body {ann {:person/id "ann"}}})
    (let [person  (fns/ui->props (app/current-state app) Form ann)
          address (:person/home person)
          loaded  {:new-address?     (tempid/tempid? (:address/id address))
                   :country          (:address/country address)
                   :has-form-config? (some? (::fs/config address))
                   :unsaved-changes? (fs/dirty? person)}]
      (save! app)
      (let [delta (-> @request ::txn/ast :children first :params ::original/delta)]
        (assoc loaded :save-sends (update-vals (get delta (get-in delta [ann :person/home :after])) :after))))))

(def expected
  {:new-address?     true
   :country          "Spain"
   :has-form-config? true
   :unsaved-changes? true
   :save-sends       {:address/country "Spain"}})

(specification "CONTROL: GIVEN the original form of fulcro-rad, WHEN the server sends no home address"
  (assertions
    "THEN a new address is created, the form has unsaved changes at once, and a save sends the address"
    (load-then-save OriginalPersonForm original/start-form! #(uism/trigger! % ann :event/save {})) => expected))

(specification "PROVE: GIVEN this library's form, WHEN the server sends no home address"
  (assertions
    "THEN it does the same as the original"
    (load-then-save PersonForm form/start-form! #(scf/send! % (session/ident->session-id ann) :event/save {})) => expected))
