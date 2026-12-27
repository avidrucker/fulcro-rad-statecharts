(require '[taoensso.timbre :as log]) (log/set-min-level! :fatal)
(def nss '[com.example.headless-routing-tests com.example.headless-form-tests com.example.headless-report-tests])
(apply require nss) (require '[com.example.headless-client :as c] '[clojure.test :as t] '[com.fulcrologic.fulcro.application :as app])
(def orig c/test-client) (def held (atom 0))
(alter-var-root #'c/test-client (fn [f] (fn [& a] (let [app (apply f a) me (Thread/currentThread)]
  (add-watch (::app/state-atom app) ::h (fn [_ _ o n] (when (and (not= me (Thread/currentThread)) (not= (:com.fulcrologic.statecharts/session-id o) (:com.fulcrologic.statecharts/session-id n))) (swap! held inc) (Thread/sleep 60))))
  app))))
(def new-idle c/idle?)
(doseq [[label idle] [["old" (constantly true)] ["new" new-idle] ["old" (constantly true)] ["new" new-idle]]]
  (alter-var-root #'c/idle? (constantly idle)) (reset! held 0)
  (let [fails (atom []) n (atom 0)]
    (with-redefs [t/report (fn [m] (when (= :pass (:type m)) (swap! n inc)) (when (#{:fail :error} (:type m)) (swap! fails conj (str (:name (meta (first t/*testing-vars*))) ":" (:line m)))))]
      (apply t/run-tests nss))
    (println "RESULT slowed," label "| passed" @n "| failed" (count @fails) "| pauses" @held "|" (pr-str (distinct @fails)))))
(shutdown-agents) (System/exit 0)
