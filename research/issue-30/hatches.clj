;; Issue 30: can an app choose for itself whether a change by its :saved trigger counts as saved?
;; Uses the app and fake server of form_saved_trigger_spec (set SPEC to its path), without its specs.
(ns research30
  (:require [clojure.string :as str] [clojure.walk :as walk] [taoensso.timbre :as log]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs] [com.fulcrologic.rad.attributes :as attr]
   [com.fulcrologic.rad.statechart.form :as form] [com.fulcrologic.statecharts.integration.fulcro :as scf]))
(log/set-min-level! :fatal)
(def in-body (atom nil))   ; code that the trigger runs directly
(def after (atom nil))     ; what the app's own chart does with a successful save
(def chart-ran (atom 0))
(defn own-on-saved [env data n d]
  (swap! chart-ran inc)
  (let [ident (get-in data [:fulcro/actors :actor/form :ident]) ops (form/on-saved-expr env data n d)
        clean (form/mark-pristine-ops ident) others (remove #(= (:f %) (:f (first clean))) ops)]
    (case @after :clean-last (into (vec others) clean) :clean-first (into (vec clean) others) ops)))
;; the default chart, with only the "after a successful save" step replaced
(def own-chart (walk/postwalk #(if (identical? % form/on-saved-expr) own-on-saved %) form/form-chart))
(let [s (slurp (System/getenv "SPEC"))
      s (subs s 0 (str/index-of s ";; ===== Specs: without"))
      s (str/replace s "(fn [_env _data ident] (when *trigger*" "(fn [_env _data ident] (when-let [f (some-> (resolve 'research30/in-body) deref deref)] (f)) (when *trigger*")
      s (if (System/getenv "OWN") (str/replace s "sfo/triggers      {:saved" "sfo/statechart research30/own-chart sfo/triggers {:saved") s)]
  (binding [*ns* *ns*] (load-string s)))
(alias 'h 'com.fulcrologic.rad.statechart.form-saved-trigger-spec)
(defn email [{:keys [db account]}] (get-in @db [@account :account/email]))
(defn set-email [s a] (assoc-in s (conj a :account/email) "from-trigger"))
(defn clear+clean [s a] (-> s (h/clear-password a) (fs/entity->pristine* a)))
(defn row [& xs] (println (str "  " (str/join " | " xs))))
(defn both [label]
  (reset! chart-ran 0)
  (let [a (h/saved h/clear-password "ana") b (h/saved set-email "ana") ua (h/unsaved-changes? a) ub (h/unsaved-changes? b)]
    (row label "box emptied: unsaved?" ua "email set: unsaved?" ub "server after 2nd save: password" (pr-str (h/server-password (h/save! a))) "email" (email (h/save! b)) "own chart ran" @chart-ran)))
(if (System/getenv "OWN")
  (doseq [m [:default :clean-last :clean-first]] (reset! after m) (both (str "own chart, " (name m))))
  (do (both "default")
    (row "trigger marks clean itself: unsaved?" (h/unsaved-changes? (h/saved clear+clean "ana")))
    ;; the trigger reports its change as an edit, like a user typing
    (let [e (h/open! nil "ana")]
      (reset! in-body (fn [] (reset! in-body nil) (scf/send! (:app e) (:session e) :event/attribute-changed {::attr/qualified-key :account/email :form-ident @(:account e) :form-key ::h/AccountForm :value "from-trigger"})))
      (-> e (h/type! :account/password "new-pass") h/save!)
      (row "trigger reports its change as an edit: form shows" (:account/email (h/props e)) "unsaved?" (h/unsaved-changes? e))
      (row "  then Save again: server has" (email (h/save! e)) "unsaved?" (h/unsaved-changes? e)))))
(shutdown-agents) (System/exit 0)
