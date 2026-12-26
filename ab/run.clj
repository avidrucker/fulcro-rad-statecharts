;; Runs the demo's dirty form tests many times, and counts which checks failed.
(require '[taoensso.timbre :as log] '[clojure.test :as t])
(log/set-min-level! :error)
(require 'com.example.headless-routing-tests)
(let [the-ns  (the-ns 'com.example.headless-routing-tests)
      tests   (filter (comp :test meta) (vals (ns-interns the-ns)))
      navs    (filter #(re-find #"dirty-form" (str %)) tests)
      n       1000
      fails   (atom {}) bad (atom 0)
      fixture (t/join-fixtures (:clojure.test/once-fixtures (meta the-ns)))]
  (assert (= 2 (count navs)) (pr-str tests))
  (fixture
    (fn []
      (doseq [_ (range n) nav navs]
        (let [failed? (atom false)]
          (with-redefs [t/report (fn [m] (when (#{:fail :error} (:type m))
                                           (reset! failed? true)
                                           (swap! fails update [(:type m) (:line m)] (fnil inc 0))))]
            (binding [t/*testing-vars* (list nav)] ((:test (meta nav)))))
          (when @failed? (swap! bad inc))))))
  (println "RESULT runs" (* n (count navs)) "failed" @bad "by check" @fails)
  (shutdown-agents) (System/exit 0))
