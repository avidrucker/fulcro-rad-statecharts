(ns com.fulcrologic.rad.statechart.server-paginated-resume-spec
  "Resuming a server-paginated report drops the pages cached before it was left.

   Real charts and expressions; only the server is faked. It holds each request until the test answers it."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.statechart.report-options :as sro]
   [com.fulcrologic.rad.statechart.server-paginated-report :as spr]
   [com.fulcrologic.rad.statechart.session :as session]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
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

(def PagedReport
  (report/report ::PagedReport
    {ro/columns          [item-id]
     ro/row-pk           item-id
     ro/source-attribute :all/items
     ro/page-size        1
     ro/run-on-mount?    true
     sro/statechart      spr/server-paginated-report-statechart}))

(defn page-2-after
  "Loads pages 1 and 2, sends `event` and answers its load. Returns the row id shown on page 2 after that."
  [event]
  (let [{:keys [app requests] :as env} (new-app)
        ident  (comp/get-ident PagedReport {})
        send!  (fn [event data] (scf/send! app (session/ident->session-id ident) event data))
        reply! (fn [id] (answer! env {:total 2 :results [{:item/id id}]}))]
    (spr/start-server-paginated-report! app PagedReport)
    (reply! "old-1")
    (send! :event/goto-page {:page 2})
    (reply! "old-2")
    (send! event {})
    (reply! "new-1")
    (send! :event/goto-page {:page 2})
    (when (seq @requests) (reply! "new-2"))
    (-> (get-in (app/current-state app) (conj ident :ui/current-rows)) first second)))

(specification "Server-paginated report: page 2 is loaded again"
  (assertions
    "after a filter"
    (page-2-after :event/filter) => "new-2"
    "after a resume"
    (page-2-after :event/resume) => "new-2"))
