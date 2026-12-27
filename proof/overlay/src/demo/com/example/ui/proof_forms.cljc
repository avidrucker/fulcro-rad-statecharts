(ns com.example.ui.proof-forms
  "Added for the proof package, not part of the library or its demo: a customer form, and what the app can do after a
   save. A story in `stories.json` picks one of `after-save` by name. All three ways of running a story use this form."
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

(defn- empty-password [state-map ident] (assoc-in state-map (conj ident :password/hashed-value) ""))
(defn- tidy-name [state-map ident] (update-in state-map (conj ident :account/name) str/trim))

(def after-save
  {"show a message"                     (fn [s ident] (assoc-in s (conj ident :ui/message) "Saved!"))
   "tidy the name"                      tidy-name
   "empty the password box"             empty-password
   ;; `entity->pristine*` is Fulcro's own function. With it, the app says that the empty box is not a change.
   "empty the password box, and say so" (fn [s ident] (-> s (empty-password ident) (fs/entity->pristine* ident)))
   "empty the password box, say so, and tidy the name"
   (fn [s ident] (-> s (empty-password ident) (fs/entity->pristine* ident) (tidy-name ident)))})

(defonce chosen (atom "show a message"))
(defn- run-chosen [state-map ident] ((get after-save @chosen) state-map ident))

(form/defsc-form CustomerForm [this props]
  {fo/id           account/id
   fo/attributes   [account/name account/password]
   fo/route-prefix "customer"
   fo/title        "Customer"
   sfo/triggers    {:saved (fn [_env _data ident] [(fops/apply-action run-chosen ident)])}}
  (dom/div nil
    (form/render-layout this props)
    (dom/div nil "Unsaved changes: " (dom/b {:data-story "unsaved"} (if (fs/dirty? props) "yes" "no")))))
