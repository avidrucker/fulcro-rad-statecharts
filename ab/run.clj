;; Runs the demo's sequential navigation test many times, and counts which checks failed.
(require '[taoensso.timbre :as log] '[clojure.test :as t])
(log/set-min-level! :error)
(require 'com.example.headless-routing-tests)
(let [the-ns  (the-ns 'com.example.headless-routing-tests)
      tests   (filter (comp :test meta) (vals (ns-interns the-ns)))
      nav     (first (filter #(re-find #"sequential-navigation" (str %)) tests))
      n       300
      fails   (atom {}) bad (atom 0)
      fixture (t/join-fixtures (:clojure.test/once-fixtures (meta the-ns)))]
  (assert nav)
  (fixture
    (fn []
      (dotimes [_ n]
        (let [failed? (atom false)]
          (with-redefs [t/report (fn [m] (when (#{:fail :error} (:type m))
                                           (reset! failed? true)
                                           (swap! fails update [(:type m) (:line m)] (fnil inc 0))))]
            (binding [t/*testing-vars* (list nav)] ((:test (meta nav)))))
          (when @failed? (swap! bad inc))))))
  (println "RESULT runs" n "failed" @bad "by check" @fails)
  (shutdown-agents) (System/exit 0))
