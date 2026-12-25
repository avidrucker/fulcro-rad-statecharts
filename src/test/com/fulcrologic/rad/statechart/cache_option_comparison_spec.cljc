(ns com.fulcrologic.rad.statechart.cache-option-comparison-spec
  "How two other reports treat `ro/load-cache-expired?`: the original state machine report of fulcro-rad, and this
   library's incrementally loaded report. Evidence for issue 2 only, not part of the fix."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.report :as original]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.incrementally-loaded-report :as ilr]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.statechart.report-options :as sro]
   [com.fulcrologic.rad.type-support.date-time :as dt]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(defattr item-id :item/id :string {ao/identity? true})
(def answer (atom nil))

(def options
  {ro/columns             [item-id]
   ro/row-pk              item-id
   ro/source-attribute    :all/items
   ro/run-on-mount?       true
   ro/load-cache-seconds  60
   ro/load-cache-expired? (fn [_env _looks-stale?] @answer)})

(def OriginalReport (original/report ::OriginalReport options))
(def IncrementalReport
  (report/report ::IncrementalReport (assoc options sro/statechart ilr/incrementally-loaded-report-statechart)))

(defn loads
  "How many times a report loads when it is started, answered with `reply`, and started again `seconds` later."
  [start! reply a seconds]
  (let [now      (atom 1000)
        requests (atom [])
        app      (stx/with-synchronous-transactions
                   (rad-app/fulcro-rad-app
                     {:remotes {:remote {:transmit! (fn [_ send-node] (swap! requests conj send-node))}}}))]
    (reset! answer a)
    (with-redefs [dt/now (fn [] #?(:clj (java.util.Date. (long (* 1000 @now))) :cljs (js/Date. (* 1000 @now))))]
      (rad-app/install-statecharts! app {:event-loop? :immediate})
      (start! app)
      ((::txn/result-handler (first @requests)) {:status-code 200 :body {:all/items reply}})
      (swap! now + seconds)
      (start! app)
      (count @requests))))

(def original-loads
  (partial loads #(original/start-report! % OriginalReport) [{:item/id "old"}]))

(def incremental-loads
  (partial loads #(ilr/start-incrementally-loaded-report! % IncrementalReport) {:report/results [{:item/id "old"}]}))

(specification "The original report of fulcro-rad"
  (component "CONTROL"
    (assertions
      "nil, fresh cache: kept" (original-loads nil 10) => 1
      "nil, cache too old: loads again" (original-loads nil 61) => 2
      "true, fresh cache: loads again" (original-loads true 10) => 2))
  (component "it has the same bug"
    (assertions
      "false, cache too old: loads again although the option said no" (original-loads false 61) => 2)))

;; "nil, fresh cache" is left out: this report always reloads then, which is a bug of its own.
(specification "The incrementally loaded report of this library"
  (component "CONTROL"
    (assertions
      "nil, cache too old: loads again" (incremental-loads nil 61) => 2
      "true, fresh cache: loads again" (incremental-loads true 10) => 2))
  (component "it does not have the bug"
    (assertions
      "false, cache too old: kept" (incremental-loads false 61) => 1)))
