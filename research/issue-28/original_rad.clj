;; Issue 28 on the original RAD (fulcro-rad 1.6.24, UI state machines). The server is faked: it stores what a save sends.
(ns original28
  (:require [com.fulcrologic.fulcro.algorithms.form-state :as fs] [com.fulcrologic.fulcro.algorithms.normalized-state :as fns] [clojure.string :as str]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn] [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app] [com.fulcrologic.fulcro.components :as comp] [com.fulcrologic.fulcro.mutations :as m] [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.application :as rad-app] [com.fulcrologic.rad.attributes :as attr :refer [defattr]] [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form :as form] [com.fulcrologic.rad.form-options :as fo] [taoensso.timbre :as log]))
(log/set-min-level! :fatal)
(def ana [:account/id "ana"])
(defattr id :account/id :string {ao/identity? true})
(defattr email :account/email :string {ao/identities #{:account/id}})
(defattr password :account/password :string {ao/identities #{:account/id}})
(def ^:dynamic *t* nil)
(def again (atom nil))
(form/defsc-form AccountForm [this props] {fo/id id fo/attributes [email password] fo/route-prefix "account"
  fo/triggers {:saved (fn [env ident] (when-let [f @again] (f)) (if *t* (uism/apply-action env *t* ident) env))}})
(m/defmutation clear-it [{:account/keys [id]}] (action [{:keys [state]}] (swap! state assoc-in [:account/id id :account/password] "")))
(defn open [t opts] (let [reqs (atom []) db (atom {:account/id "ana" :account/email "ana@mail.com" :account/password "old-pass"})
   a (stx/with-synchronous-transactions (rad-app/fulcro-rad-app {:remotes {:remote {:transmit! (fn [_ n] (swap! reqs conj n))}}}))
   e {:t t :reqs reqs :db db :app a :act (fn [f] (binding [*t* t] (f)
     (while (seq @reqs) (let [{::txn/keys [ast result-handler]} (first @reqs) {:keys [type key dispatch-key params]} (first (:children ast))]
       (swap! reqs subvec 1) (when (= :call type) (swap! db merge (update-vals (get-in params [::form/delta ana]) :after)))
       (result-handler {:status-code 200 :body {(if (= :call type) dispatch-key key) (dissoc @db :account/password)}})))))}]
   ((:act e) #(form/start-form! a "ana" AccountForm opts)) e))
(defn ev [{:keys [act app] :as e} k d] (act #(uism/trigger! app ana k d)) e)
(defn typed [e] (ev e :event/attribute-changed {::attr/qualified-key :account/password :form-ident ana :form-key (comp/class->registry-key AccountForm) :value "new-pass"}))
(defn save [e] (ev e :event/save {})) (defn props [e] (fns/ui->props (app/current-state (:app e)) AccountForm ana))
(defn row [& xs] (println (str "  " (str/join " | " xs))))
(defn clear [s a] (assoc-in s (conj a :account/password) "")) (defn set-email [s a] (assoc-in s (conj a :account/email) "set-by-trigger"))
(println "control: typed, not saved: unsaved?" (fs/dirty? (props (typed (open nil {})))) "| saved, no trigger:" (fs/dirty? (props (save (typed (open nil {}))))))
(row "1 clear a box: unsaved?" (fs/dirty? (props (save (typed (open clear {}))))))
(row "3 clear a box, save twice: server has" (pr-str (:account/password @(:db (save (save (typed (open clear {}))))))))
(let [e (save (typed (open set-email {})))] (row "4 unsaved?" (fs/dirty? (props e)) "form shows" (:account/email (props e)) "server has" (:account/email @(:db e))) (row "5 then Save again: server has" (:account/email @(:db (save e)))))
(let [run (fn [again?] (let [e (open set-email {}) n (atom 0)]
    (reset! again (fn [] (when (and again? (= 1 (swap! n inc))) (uism/trigger! (:app e) ana :event/save {})))) (save (typed e)) (reset! again nil) [(:account/email @(:db e)) @n]))]
  (row "7 trigger sets a value: server has" (run false)) (row "7 trigger sets a value and starts a second save: server has, times the trigger ran" (run true)))
(let [e (save (typed (open nil {:on-saved [(clear-it {})]})))] (row "8 on-saved clears: box" (pr-str (:account/password (props e))) "server" (pr-str (:account/password @(:db e))) "unsaved?" (fs/dirty? (props e))))
(shutdown-agents) (System/exit 0)
