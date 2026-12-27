(require '[taoensso.timbre :as log]) (log/set-min-level! :fatal)
(require 'com.example.headless-routing-tests '[com.example.headless-client :as c] '[clojure.test :as t])
(let [n (parse-long (first *command-line-args*)) the-ns (the-ns 'com.example.headless-routing-tests) tests (filter #(re-find #"dirty-form|sequential" (str %)) (filter (comp :test meta) (vals (ns-interns the-ns))))
      new-idle c/idle? res (atom (sorted-map)) t0 (System/currentTimeMillis)]
  ((t/join-fixtures (:clojure.test/once-fixtures (meta the-ns))) (fn []
    (dotimes [i n] (doseq [v tests [l idle] (cond-> [[:old (constantly true)] [:new new-idle]] (odd? i) reverse)]
      (let [bad (atom false) k [l (if (re-find #"sequential" (str v)) :sequential :dirty)]]
        (with-redefs [c/idle? idle t/report (fn [m] (when (#{:fail :error} (:type m)) (reset! bad true)))]
          (binding [t/*testing-vars* (list v)] ((:test (meta v)))))
        (swap! res update k (fn [[r f]] [(inc (or r 0)) (+ (or f 0) (if @bad 1 0))])))))))
  (println "RESULT [runs failed]" @res "in" (quot (- (System/currentTimeMillis) t0) 1000) "s") (shutdown-agents) (System/exit 0))
