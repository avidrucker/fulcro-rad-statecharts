(ns com.fulcrologic.rad.statechart.paginated-resume-comparison-spec
  "Runs the steps of issue 4 on the original server-paginated report of fulcro-rad (UI state machines): the user sees
   both pages of open invoices, and comes back to the paid ones.

   This spec is only for the reproduction of issue 4. It is not part of the fix."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.report :as original]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.state-machines.server-paginated-report :as original-spr]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [fulcro-spec.core :refer [=> assertions specification]]))

(defattr invoice-id :invoice/id :string {ao/identity? true})

(def InvoiceReport
  (original/report ::InvoiceReport
    {ro/columns          [invoice-id]
     ro/row-pk           invoice-id
     ro/source-attribute :all/invoices
     ro/page-size        2
     ro/run-on-mount?    true
     ro/controls         {:status {:type :string :label "Status"}}
     ro/machine          original-spr/machine}))

(def invoices
  {:open ["open-1" "open-2" "open-3" "open-4"]
   :paid ["paid-1" "paid-2" "paid-3" "paid-4" "paid-5"]})

(def report-ident (comp/get-ident InvoiceReport {}))

(defn new-env []
  (let [pending (atom [])
        app     (stx/with-synchronous-transactions
                  (rad-app/fulcro-rad-app
                    {:remotes {:remote {:transmit! (fn [_ send-node] (swap! pending conj send-node))}}}))]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    {:app     app
     :answer! (fn []
                (let [nodes @pending]
                  (reset! pending [])
                  (doseq [{::txn/keys [ast result-handler]} nodes]
                    (let [{:keys [status] :as params} (-> ast :children first :params)
                          {:keys [offset limit include-total?]} (:indexed-access/options params)
                          matching (get invoices status)]
                      (result-handler
                        {:status-code 200
                         :body        {:all/invoices
                                       (cond-> {:results (mapv (fn [id] {:invoice/id id})
                                                           (take limit (drop offset matching)))}
                                         include-total? (assoc :total (count matching)))}})))))}))

(defn visit! [{:keys [app answer!]} status]
  (original/start-report! app InvoiceReport {:route-params {:status status}})
  (answer!))

(defn page [{:keys [app answer!]} n]
  (uism/trigger! app report-ident :event/goto-page {:page n})
  (answer!)
  (mapv second (get-in (app/current-state app) (conj report-ident :ui/current-rows))))

(defn page-count [{:keys [app]}]
  (get-in (app/current-state app) (conj report-ident :ui/page-count)))

(specification "CONTROL: GIVEN the original report of fulcro-rad, WHEN the user opens it on the open invoices"
  (let [env (new-env)]
    (visit! env :open)
    (assertions
      "THEN both pages show open invoices"
      (mapv #(page env %) [1 2]) => [["open-1" "open-2"] ["open-3" "open-4"]]
      "THEN there are 2 pages"
      (page-count env) => 2)))

(specification "FINDING: GIVEN the user has seen both pages, WHEN they come back to the paid invoices"
  (let [env (new-env)]
    (visit! env :open)
    (page env 2)
    (visit! env :paid)
    (assertions
      "THEN the original has the same bug: page 1 shows paid invoices, and page 2 still shows open ones"
      (mapv #(page env %) [1 2]) => [["paid-1" "paid-2"] ["open-3" "open-4"]]
      "THEN it still says 2 pages, although there are 5 paid invoices"
      (page-count env) => 2)))
