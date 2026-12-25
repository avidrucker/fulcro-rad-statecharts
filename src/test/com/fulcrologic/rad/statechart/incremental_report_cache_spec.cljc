(ns com.fulcrologic.rad.statechart.incremental-report-cache-spec
  "An incrementally loaded report keeps its cache when the user comes back to it soon.

   Real charts, expressions and Fulcro state. The server and the clock are faked."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.report :as original]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.state-machines.incrementally-loaded-report :as original-ilr]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.incrementally-loaded-report :as ilr]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.statechart.report-options :as sro]
   [com.fulcrologic.rad.type-support.date-time :as dt]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(defattr item-id :item/id :string {ao/identity? true})

(def options
  {ro/columns            [item-id]
   ro/row-pk             item-id
   ro/source-attribute   :all/items
   ro/run-on-mount?      true
   ro/load-cache-seconds 60})

(def StandardReport (report/report ::StandardReport options))
(def IncrementalReport
  (report/report ::IncrementalReport (assoc options sro/statechart ilr/incrementally-loaded-report-statechart)))
(def OriginalReport
  (original/report ::OriginalReport (assoc options ro/machine original-ilr/incrementally-loaded-machine)))

(def items [{:item/id "a"} {:item/id "b"} {:item/id "c"}])

(defn loads
  "How many times a report loads when it is started, answered with `reply`, and started again `seconds` later."
  [start! reply seconds]
  (let [now      (atom 1000)
        requests (atom [])
        app      (stx/with-synchronous-transactions
                   (rad-app/fulcro-rad-app
                     {:remotes {:remote {:transmit! (fn [_ send-node] (swap! requests conj send-node))}}}))]
    (with-redefs [dt/now (fn [] #?(:clj (java.util.Date. (long (* 1000 @now))) :cljs (js/Date. (* 1000 @now))))]
      (rad-app/install-statecharts! app {:event-loop? :immediate})
      (start! app)
      ((::txn/result-handler (first @requests)) {:status-code 200 :body {:all/items reply}})
      (swap! now + seconds)
      (start! app)
      (count @requests))))

(specification "Coming back to a report 10 seconds later, with a cache that lasts 60 seconds"
  (component "CONTROL"
    (assertions
      "the standard report keeps its cache"
      (loads #(report/start-report! % StandardReport) items 10) => 1
      "the original incrementally loaded report of fulcro-rad keeps its cache"
      (loads #(original/start-report! % OriginalReport) {:report/results items} 10) => 1
      "the incrementally loaded report loads again when its cache is too old"
      (loads #(ilr/start-incrementally-loaded-report! % IncrementalReport) {:report/results items} 61) => 2))
  (component "PROVE"
    (assertions
      "the incrementally loaded report keeps its cache"
      (loads #(ilr/start-incrementally-loaded-report! % IncrementalReport) {:report/results items} 10) => 1)))
