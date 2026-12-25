(ns com.fulcrologic.rad.statechart.container-resume-spec
  "Resuming a container keeps the control values the user chose.

   Real charts and expressions; only the server is faked. It holds each request until the test answers it."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.control :as-alias control]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.container :as container]
   [com.fulcrologic.rad.statechart.container-options :as co]
   [com.fulcrologic.rad.statechart.report :as report]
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

(def ChildReport
  (report/report ::ChildReport
    {ro/columns          [item-id]
     ro/row-pk           item-id
     ro/source-attribute :all/items}))

(def TestContainer
  (comp/sc ::TestContainer
    {:query             (fn [_] [:ui/parameters {::ChildReport (comp/get-query ChildReport)}])
     :ident             (fn [_ _] [::container/id ::TestContainer])
     :initial-state     (fn [_] {:ui/parameters {}})
     ::control/controls {:status {:type :string :default-value "default"}}
     co/children        {::ChildReport ChildReport}}
    (fn [_] nil)))

(defn status-after-resume
  "The :status control after the container starts, the user sets it to `chosen` (unless that is nil), and the
   container is entered again with `route-params`."
  [chosen route-params]
  (let [{:keys [app]} (new-app)]
    (container/start-container! app TestContainer {})
    (when (some? chosen)
      (swap! (::app/state-atom app) assoc-in [::control/id :status ::control/value] chosen))
    (container/start-container! app TestContainer {:route-params route-params})
    (get-in (app/current-state app) [::control/id :status ::control/value])))

(specification "A control of a container that is entered again"
  (assertions
    "keeps its default when the user did not change it"
    (status-after-resume nil {}) => "default"
    "takes its value from the route when the route has one"
    (status-after-resume "chosen" {:status "route"}) => "route"
    "keeps the value the user chose"
    (status-after-resume "chosen" {}) => "chosen"
    "keeps false when the user chose it"
    (status-after-resume false {}) => false))
