(require '[taoensso.timbre :as log]) (log/set-min-level! :fatal)
(require '[com.example.headless-client :refer [await! test-client]] '[com.example.test-server :refer [with-test-system]]
 '[com.example.headless-form-tests :as t] '[com.example.ui.account-forms :refer [AccountForm]] '[com.example.ui.inventory-report :refer [InventoryReport]]
 '[com.fulcrologic.fulcro.application :as app] '[com.fulcrologic.fulcro.headless :as h] '[com.fulcrologic.fulcro.algorithms.tempid :as tempid]
 '[com.fulcrologic.fulcro.algorithms.tx-processing :as txn] '[com.fulcrologic.rad.ids :refer [new-uuid]]
 '[com.fulcrologic.rad.statechart.form :as form] '[com.fulcrologic.statecharts.integration.fulcro :as scf]
 '[com.fulcrologic.statecharts.integration.fulcro.routing :as scr] '[clojure.pprint :refer [pprint]] '[edn-query-language.core :as eql])
(def log* (atom []))
(def corrupt? (atom false))
(defn shape [x d] (cond (map? x) (if (and (> (count x) 14) (> d 1)) (list 'map-of (count x) 'keys) (into {} (map (fn [[k v]] [(if (tempid/tempid? k) 'TEMPID k) (shape v (inc d))])) x))
   (and (vector? x) (> (count x) 2) (not (keyword? (first x)))) (conj (mapv #(shape % (inc d)) (take 1 x)) (list '... (count x)))
   (vector? x) (mapv #(shape % (inc d)) x) (string? x) (subs x 0 (min 40 (count x))) (tempid/tempid? x) 'TEMPID :else x))
(defn client [] (let [a (test-client)]
  (swap! (::app/runtime-atom a) update-in [::app/remotes :remote :transmit!]
    (fn [t] (fn [this node]
      (let [q (eql/ast->query (::txn/ast node))
            node (if (and @corrupt? (map? (first q)) (seq? (ffirst (first q)))) (assoc node ::txn/ast (eql/query->ast [{(list 'com.fulcrologic.rad.form/save-form (assoc (second (ffirst (first q))) :com.fulcrologic.rad.form/delta {[:account/id (new-uuid 100)] {:account/email {:before "tony@example.com" :after "sally@example.com"}}})) (second (first (first q)))}])) node)]
        (t this (update node ::txn/result-handler (fn [rh] (fn [r] (swap! log* conj {:sent (shape (if (seq? (first q)) (first (first q)) (if (map? (first q)) (ffirst (first q)) (first q))) 0) :status (:status-code r) :keys (vec (keys r)) :body (shape (:body r) 0)}) (rh r)))))))))
  (h/render-frame! a) a))
(defn show [title] (println "\n#####" title) (doseq [e @log*] (pprint e)) (reset! log* []))
((with-test-system) (fn []
  (let [a (client) i [:account/id (new-uuid 102)]]
    (t/route-to-form! a AccountForm i) (show "LOAD a form")
    (scf/send! a (t/form-session-id a i) :event/attribute-changed {:com.fulcrologic.rad.attributes/qualified-key :account/name :form-ident i :form-key (:com.fulcrologic.fulcro.components/registry-key nil) :value "Sal"})
    (Thread/sleep 300) (h/render-frame! a)
    (scf/send! a (t/form-session-id a i) :event/save) (t/await-saved! a i :account/name "Sal") (show "SAVE an edit"))
  (let [a (client)]
    (form/create! a AccountForm) (Thread/sleep 1500) (h/render-frame! a)
    (let [i (first (keys (get (app/current-state a) ::form/form-session-ids))) sid (t/form-session-id a i)]
      (println "valid?" (try (form/valid? AccountForm (com.fulcrologic.fulcro.algorithms.normalized-state/ui->props (app/current-state a) AccountForm i)) (catch Throwable e (.getMessage e))) "new ident" (tempid/tempid? (second i)))
      (doseq [[k v] {:account/name "New" :account/email "new@example.com"}] (scf/send! a sid :event/attribute-changed {:com.fulcrologic.rad.attributes/qualified-key k :form-ident i :value v}))
      (Thread/sleep 300) (scf/send! a sid :event/save) (Thread/sleep 2500) (h/render-frame! a) (show "CREATE") (println "config" (scf/current-configuration a sid))))
  (let [a (client) i [:account/id (new-uuid 100)]]
    (t/route-to-form! a AccountForm i) (reset! log* []) (reset! corrupt? true)
    (scf/send! a (t/form-session-id a i) :event/attribute-changed {:com.fulcrologic.rad.attributes/qualified-key :account/name :form-ident i :value "Ton"})
    (Thread/sleep 300) (scf/send! a (t/form-session-id a i) :event/save) (Thread/sleep 2500) (h/render-frame! a) (reset! corrupt? false) (show "SAVE that the server can't do")
    (println "SCREEN-NAME after the refusal:" (:account/name (t/entity-data a i)) "| typed: Ton | dirty?" (com.fulcrologic.fulcro.algorithms.form-state/dirty? (com.fulcrologic.fulcro.algorithms.normalized-state/ui->props (app/current-state a) AccountForm i)) "| pristine:" (t/pristine-value a i :account/name))
    (println "config" (scf/current-configuration a (t/form-session-id a i)) "errors" (get-in (app/current-state a) (conj i ::form/errors) (get-in (app/current-state a) (conj i :com.fulcrologic.rad.form/errors)))))
  (let [a (client)] (scr/route-to! a InventoryReport) (Thread/sleep 2500) (h/render-frame! a) (show "LOAD a report"))))
(shutdown-agents) (System/exit 0)
