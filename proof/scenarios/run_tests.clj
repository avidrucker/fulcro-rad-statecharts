(require 'clojure.test '[clojure.java.io :as io])
(let [[out & nss] *command-line-args*
      cur (atom []) res (atom {})]
  (doseq [n nss] (require (symbol n)))
  (defmethod clojure.test/report :begin-test-var [m] (reset! cur (str (:name (meta (:var m))))) (swap! res assoc @cur {:pass 0 :fail 0 :error 0}))
  (doseq [k [:pass :fail :error]] (defmethod clojure.test/report k [m] (swap! res update-in [@cur k] (fnil inc 0))))
  (doseq [n nss] (clojure.test/run-tests (symbol n)))
  (spit out (pr-str @res)) (println "WROTE" (count @res) (apply merge-with + (vals @res))))
(shutdown-agents) (System/exit 0)
