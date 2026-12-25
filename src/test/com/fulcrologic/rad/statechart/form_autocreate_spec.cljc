(ns com.fulcrologic.rad.statechart.form-autocreate-spec
  "`autocreate-on-load?` creates a to-one child that the server did not send.

   Real charts and expressions; only the server is faked. It holds each request until the test answers it."
  (:require
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(defn new-app
  "Returns a RAD app with synchronous transactions, and an atom of the unanswered requests, oldest first."
  []
  (let [requests (atom [])
        app      (stx/with-synchronous-transactions
                   (rad-app/fulcro-rad-app
                     {:remotes {:remote {:transmit! (fn [_ send-node] (swap! requests conj send-node))}}}))]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    {:app app :requests requests}))

(defn answer!
  "Answers the oldest unanswered request with `value`."
  [{:keys [requests]} value]
  (let [{::txn/keys [ast result-handler]} (first @requests)
        {:keys [type key dispatch-key]} (first (:children ast))]
    (swap! requests subvec 1)
    (result-handler {:status-code 200
                     :body        {(if (= :call type) dispatch-key key) value}})))

(defattr item-id :item/id :string {ao/identity? true})
(defattr child-id :child/id :uuid {ao/identity? true})
(defattr child-name :child/name :string {ao/identities #{:child/id}})
(defattr item-child :item/child :ref
  {ao/identities #{:item/id} ao/target :child/id ao/cardinality :one})

(form/defsc-form ChildForm [this props]
  {fo/id         child-id
   fo/attributes [child-name]})

(form/defsc-form PlainForm [this props]
  {fo/id         item-id
   fo/attributes [item-child]
   fo/subforms   {:item/child {fo/ui ChildForm}}})

(form/defsc-form AutocreateForm [this props]
  {fo/id         item-id
   fo/attributes [item-child]
   fo/subforms   {:item/child {fo/ui                                         ChildForm
                               :com.fulcrologic.rad.form/autocreate-on-load? true}}})

(defn child-after-load
  "The child of item \"i1\" after `Form` loads `item`."
  [Form item]
  (let [{:keys [app] :as env} (new-app)]
    (form/start-form! app "i1" Form)
    (answer! env item)
    (:item/child (fns/ui->props (app/current-state app) Form [:item/id "i1"]))))

(specification "autocreate-on-load?"
  (component "when the server sends no child"
    (let [child (child-after-load AutocreateForm {:item/id "i1"})]
      (assertions
        "a child is created"
        (some? (:child/id child)) => true
        "the child has form config"
        (some? (::fs/config child)) => true
        "a subform without the option gets no child"
        (child-after-load PlainForm {:item/id "i1"}) => nil)))
  (component "when the server sends a child"
    (let [id #uuid "ffffffff-ffff-ffff-ffff-000000000001"]
      (assertions
        "that child is kept"
        (:child/id (child-after-load AutocreateForm {:item/id "i1" :item/child {:child/id id}})) => id))))
