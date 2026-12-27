;; Issue 28: the same situations on two versions of this library. Uses the harness of form_saved_trigger_spec (PR 37), without its specs.
(ns research28
  (:require [clojure.string :as str] [taoensso.timbre :as log] [com.fulcrologic.fulcro.algorithms.form-state :as fs] [com.fulcrologic.fulcro.mutations :as m]
   [com.fulcrologic.fulcro.application :as app] [com.fulcrologic.rad.statechart.form :as form] [com.fulcrologic.statecharts.integration.fulcro :as scf]))
(log/set-min-level! :fatal)
(def in-body (atom nil))
(let [s (slurp (System/getenv "SPEC"))] (binding [*ns* *ns*] (load-string (-> (subs s 0 (str/index-of s ";; ===== Specs: without"))
    ;; lets a situation also run code directly in the trigger's body, as an app would to start a second save
    (str/replace "(fn [_env _data ident] (when *trigger*" "(fn [_env _data ident] (when-let [f (some-> (resolve 'research28/in-body) deref deref)] (f)) (when *trigger*")))))
(alias 'h 'com.fulcrologic.rad.statechart.form-saved-trigger-spec)
(defn email [{:keys [db account]}] (get-in @db [@account :account/email]))
(defn row [& xs] (println (str "  " (str/join " | " xs))))
(defn set-email [s a] (assoc-in s (conj a :account/email) "set-by-trigger"))
(defn clear+clean [s a] (-> s (h/clear-password a) (fs/entity->pristine* a)))
(row "1 clear a box: unsaved?" (h/unsaved-changes? (h/saved h/clear-password "ana")))
(row "3 clear a box, save twice: server has" (pr-str (h/server-password (h/save! (h/saved h/clear-password "ana")))))
(let [e (h/saved set-email "ana")]
  (row "4 trigger sets a value the server doesn't have: unsaved?" (h/unsaved-changes? e) "form shows" (:account/email (h/props e)) "server has" (email e))
  (row "5 then Save again: server has" (email (h/save! e))))
(row "6 trigger clears the box and marks the form clean itself: unsaved?" (h/unsaved-changes? (h/saved clear+clean "ana")))
(let [run (fn [again?] (let [e (h/open! set-email "ana") n (atom 0) f (fn [] (when (and again? (= 1 (swap! n inc))) (scf/send! (:app e) (:session e) :event/save {})))]
    (reset! in-body f) (-> e (h/type! :account/password "new-pass") h/save!) (reset! in-body nil) [(email e) @n]))]
  (row "7 trigger sets a value: server has" (run false)) (row "7 trigger sets a value and starts a second save: server has, times the trigger ran" (run true)))
(m/defmutation clear-it [{:account/keys [id]}] (action [{:keys [state]}] (swap! state assoc-in [:account/id id :account/password] "")))
(let [e (h/open! nil "ana") app (:app e)]
  (h/act! e #(form/start-form! app "ana" h/AccountForm {:on-saved [(clear-it {})]}))
  (let [e (assoc e :session (form/resolve-form-session-id app [:account/id "ana"]))]
    (swap! (::app/state-atom app) update ::form/form-session-ids dissoc [:account/id "ana"])
    (let [e (assoc e :session (form/resolve-form-session-id app [:account/id "ana"]))]
      (-> e (h/type! :account/password "new-pass") h/save!)
      (row "8 the :on-saved transaction clears the box: box" (pr-str (:account/password (h/props e))) "server" (pr-str (h/server-password e)) "unsaved?" (h/unsaved-changes? e)))))
(shutdown-agents) (System/exit 0)
