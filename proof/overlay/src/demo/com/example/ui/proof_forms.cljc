(ns com.example.ui.proof-forms
  "Added for the proof package, not part of the library or its demo: a customer's name, with two versions of what the
   app does after a save. The unit test, the real-server test and the browser all use these same forms."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [clojure.string :as str]
   [com.example.model.account :as account]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]))

(defn- unsaved [props]
  (dom/div nil "Unsaved changes: " (dom/b {:data-story "unsaved"} (if (fs/dirty? props) "yes" "no"))))

(defn tidy-name [state-map ident] (update-in state-map (conj ident :account/name) str/trim))
(defn show-message [state-map ident] (assoc-in state-map (conj ident :ui/message) "Saved!"))

(form/defsc-form TidyForm [this props]
  {fo/id           account/id
   fo/attributes   [account/name]
   fo/route-prefix "tidy"
   fo/title        "Customer"
   sfo/triggers    {:saved (fn [_env _data ident] [(fops/apply-action tidy-name ident)])}}
  (dom/div nil (form/render-layout this props) (unsaved props)))

(form/defsc-form MessageForm [this props]
  {fo/id           account/id
   fo/attributes   [account/name]
   fo/route-prefix "message"
   fo/title        "Customer"
   sfo/triggers    {:saved (fn [_env _data ident] [(fops/apply-action show-message ident)])}}
  (dom/div nil (form/render-layout this props) (unsaved props)))
