(require '[taoensso.timbre :as log]) (log/set-min-level! :fatal)
(load-file "/tmp/i11h.cljc")
(in-ns 'com.fulcrologic.rad.statechart.incremental-report-cache-spec)
(require '[com.fulcrologic.statecharts.integration.fulcro :as scf])
(defn run [sync? loop reply seconds]
  (let [now (atom 1000) reqs (atom []) mk #(rad-app/fulcro-rad-app {:remotes {:remote {:transmit! (fn [_ n] (swap! reqs conj n))}}})
        app (if sync? (stx/with-synchronous-transactions (mk)) (mk)) settle (fn [] (dotimes [_ 6] (when-not (= loop :immediate) (scf/process-events! app)) (Thread/sleep (if sync? 5 60))))]
    (with-redefs [dt/now (fn [] (java.util.Date. (long (* 1000 @now))))]
      (rad-app/install-statecharts! app {:event-loop? loop}) (settle)
      (ilr/start-incrementally-loaded-report! app IncrementalReport) (settle)
      ((::txn/result-handler (first @reqs)) {:status-code 200 :body {:all/items reply}}) (settle)
      (swap! now + seconds) (ilr/start-incrementally-loaded-report! app IncrementalReport) (settle) (count @reqs))))
(doseq [sync? [true false] loop [:immediate false]] (println (if sync? "transactions at once " "transactions queued  ") (if loop "| events inside the reply (:immediate)" "| events after the reply (as in a browser)") "| loads after 10 s:" (run sync? loop {:report/results items} 10) "| after 61 s:" (run sync? loop {:report/results items} 61)))
(shutdown-agents) (System/exit 0)
