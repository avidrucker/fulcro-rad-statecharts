;; Can an event stay unprocessed for good with `:event-loop? :immediate`?
(require '[taoensso.timbre :as log]) (log/set-min-level! :fatal)
(require '[com.fulcrologic.fulcro.application :as app] '[com.fulcrologic.statecharts.integration.fulcro :as scf] '[com.fulcrologic.statecharts.chart :refer [statechart]] '[com.fulcrologic.statecharts.elements :refer [state transition]])
(defn run [overlap?]
  (let [a (app/fulcro-app {}) _ (scf/install-fulcro-statecharts! a {:event-loop? :immediate})
        chart (statechart {:initial :a} (state {:id :a} (transition {:event :go :target :b})) (state {:id :b} (transition {:event :go :target :c})) (state {:id :c}))
        _ (scf/register-statechart! a ::c chart) _ (scf/start! a {:machine ::c :session-id ::s :data {}}) _ (scf/start! a {:machine ::c :session-id ::other :data {}})
        v #'scf/drain-events! real @v drained (promise) go-on (promise) main (Thread/currentThread)]
    ;; the other thread has emptied the queue, and hasn't yet said that it is done
    (with-redefs-fn {v (fn [& xs] (apply real xs) (when (and overlap? (not= main (Thread/currentThread))) (deliver drained true) @go-on))}
      (fn [] (let [t (Thread. #(scf/send! a ::other :go))] (.start t) (if overlap? @drained (.join t))
        (let [ret (scf/send! a ::s :go) on-return (scf/current-configuration a ::s)]
          (deliver go-on true) (.join t) (Thread/sleep 3000)
          (let [later (scf/current-configuration a ::s)] (scf/send! a ::other :nothing)
            (println (if overlap? "PROVE  " "CONTROL") "send! returned" ret "| on return" on-return "| 3 s later" later "| after an unrelated send!" (scf/current-configuration a ::s)))))))))
(run false) (run true) (shutdown-agents) (System/exit 0)
