(ns com.fulcrologic.rad.statechart.form-saved-trigger-spec
  "A form is pristine after a successful save, including changes made by its `:saved` trigger.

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
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.session :as session]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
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
(defattr item-name :item/name :string {ao/identities #{:item/id}})

(form/defsc-form PlainForm [this props]
  {fo/id         item-id
   fo/attributes [item-name]})

(form/defsc-form TriggerForm [this props]
  {fo/id         item-id
   fo/attributes [item-name]
   sfo/triggers  {:saved (fn [_env _data ident]
                           [(fops/apply-action assoc-in (conj ident :item/name) "from trigger")])}})

(defn after-save
  "The name and dirtiness of item \"i1\" after `Form` saves it."
  [Form]
  (let [{:keys [app] :as env} (new-app)
        ident [:item/id "i1"]]
    (form/start-form! app "i1" Form)
    (answer! env {:item/id "i1" :item/name "a"})
    (scf/send! app (session/ident->session-id ident) :event/save {})
    (answer! env {:item/id "i1" :item/name "a"})
    (let [props (fns/ui->props (app/current-state app) Form ident)]
      {:name (:item/name props) :dirty? (fs/dirty? props)})))

(specification "A form after a successful save"
  (assertions
    "is pristine"
    (after-save PlainForm) => {:name "a" :dirty? false}
    "is pristine when its :saved trigger changed a field"
    (after-save TriggerForm) => {:name "from trigger" :dirty? false}))
