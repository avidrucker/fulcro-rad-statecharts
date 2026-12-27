;; Runs unchanged test namespaces with real queues instead of instant processing.
;; MODE=instant : as the tests are written.
;; MODE=queued  : Fulcro's normal transaction queue, and a chart event queue that is polled.
;;   Everything settles after each outermost user step, as when a person waits a moment.
(require '[taoensso.timbre :as log]) (log/set-min-level! :fatal)
(require '[com.fulcrologic.fulcro.algorithms.scheduling :as sched]
         '[com.fulcrologic.fulcro.application :as app]
         '[com.fulcrologic.fulcro.components :as comp]
         '[com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
         '[com.fulcrologic.statecharts.integration.fulcro :as scf]
         '[com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
         '[com.fulcrologic.rad.application :as rad-app0]
         '[com.fulcrologic.rad.statechart.application :as rad-app]
         '[com.fulcrologic.rad.statechart.report :as report]
         '[com.fulcrologic.rad.statechart.server-paginated-report :as spr]
         '[com.fulcrologic.rad.statechart.incrementally-loaded-report :as ilr]
         '[com.fulcrologic.rad.statechart.container :as container]
         '[com.fulcrologic.rad.statechart.control :as control]
         '[com.fulcrologic.rad.statechart.form :as form])
(def fail? (atom false))
(def queued? (= "queued" (System/getenv "MODE")))
(def stats (atom {:deferred 0 :polls 0 :late-tx 0}))
(when queued?
  (def jobs (atom [])) (def clock (atom 0)) (def n (atom 0)) (def apps (atom []))
  (def depth (atom 0))
  (alter-var-root #'sched/defer
    (fn [_] (fn [f tm]
              (let [active (volatile! true)]
                (swap! stats update :deferred inc)
                (swap! jobs conj {:at (+ @clock (or tm 0)) :n (swap! n inc) :f f :active active})
                (fn [] (vreset! active false))))))
  (defn step! []
    (when-let [j (first (sort-by (juxt :at :n) @jobs))]
      (swap! jobs (fn [v] (filterv #(not= (:n %) (:n j)) v)))
      (swap! clock max (:at j))
      (when @(:active j) ((:f j)))
      true))
  (defn settle! []
    (loop [i 0 quiet 0]
      (when (> i 5000) (throw (ex-info "does not settle" {})))
      (let [ran? (step!)]
        (if ran?
          (recur (inc i) 0)
          (let [before (mapv #(deref (::app/state-atom %)) @apps)]
            (swap! stats update :polls inc)
            (doseq [a @apps] (when (get @(::app/runtime-atom a) :com.fulcrologic.statecharts/env) (scf/process-events! a)))
            (let [q (if (or (seq @jobs) (not= before (mapv #(deref (::app/state-atom %)) @apps))) 0 (inc quiet))]
              (when (< q 6) (recur (inc i) q))))))))
  (defn outer [f]
    (fn [& args]
      (if (pos? @depth)
        (apply f args)
        (do (swap! depth inc)
            (try (let [r (apply f args)] (settle!) r)
                 (finally (swap! depth dec)))))))
  (alter-var-root #'stx/with-synchronous-transactions (fn [_] (fn [a & _] a)))
  (let [wrap-remotes (fn [make]
                       (fn [& [opts & more]]
                         (let [cnt (atom 0) w (fn [t] (fn [this node]
                                           (do (swap! cnt inc) (swap! stats #(assoc % :max-open (max (:max-open % 0) @cnt))) (t this (update node :com.fulcrologic.fulcro.algorithms.tx-processing/result-handler (fn [rh] (let [o (outer rh)] (fn [m] (swap! cnt dec) (o (if @user/fail? {:status-code 500 :body {}} m))))))))))
                               a (apply make (cond-> opts (:remotes opts)
                                               (update :remotes update-vals #(update % :transmit! w))) more)]
                           (swap! apps conj a) a)))]
    (doseq [v [#'rad-app0/fulcro-rad-app (resolve 'com.fulcrologic.rad.statechart.application/fulcro-rad-app)] :when v]
      (alter-var-root v wrap-remotes)))
  (alter-var-root #'rad-app/install-statecharts!
    (fn [f] (outer (fn [a & [opts]] (f a (assoc opts :event-loop? false))))))
  (doseq [s '[com.fulcrologic.statecharts.integration.fulcro/send! com.fulcrologic.statecharts.integration.fulcro/start!
              com.fulcrologic.statecharts.integration.fulcro.routing/route-to!
              com.fulcrologic.rad.statechart.application/start-routing!
              com.fulcrologic.rad.statechart.report/start-report! com.fulcrologic.rad.statechart.report/run-report!
              com.fulcrologic.rad.statechart.server-paginated-report/start-server-paginated-report!
              com.fulcrologic.rad.statechart.incrementally-loaded-report/start-incrementally-loaded-report!
              com.fulcrologic.rad.statechart.container/start-container!
              com.fulcrologic.rad.statechart.control/run! com.fulcrologic.rad.statechart.control/set-parameter!
              com.fulcrologic.rad.statechart.form/start-form! com.fulcrologic.rad.statechart.form/save!
              com.fulcrologic.rad.statechart.form/undo-all! com.fulcrologic.rad.statechart.form/edit! com.fulcrologic.rad.statechart.form/create!
              com.fulcrologic.fulcro.components/transact! com.fulcrologic.fulcro.raw.components/transact!
              com.fulcrologic.fulcro.application/set-root!]]
    (when-let [v (resolve s)] (alter-var-root v outer))))

(require 'com.fulcrologic.rad.statechart.server-paginated-resume-spec) (alias 'sx 'com.fulcrologic.rad.statechart.server-paginated-resume-spec)
(let [e (sx/visited)] (println "  open bills seen, now on page 2:" (sx/rows e))
  (reset! fail? true) (sx/visit! e {:status :paid}) (println "  back for paid, server fails: rows" (sx/rows e))
  (println "  page 2 while the server fails:" (sx/page e 2))
  (reset! fail? false) (println "  server is back, page 1:" (sx/page e 1) "page 2:" (sx/page e 2))) (shutdown-agents) (System/exit 0)