(ns com.fulcrologic.rad.statechart.save-status
  "PROTOTYPE (issue 50 of avidrucker/fulcro-rad-statecharts). Two traffic lights for a form:

   * front: does the form's data hold what the user typed?
   * back:  does the server hold what the form holds?

   There is one source of truth: `facts`, kept on the form's entity under `:ui/save-facts`. The form's chart writes them
   down when something is sent, answered, typed or lost. Both lights, the text for the user (`for-user`) and the answer
   for the library (`for-library`) are computed from them, and none of them is stored.

   The facts don't use Fulcro's pristine copy, because that copy answers another question (\"what does Undo go back
   to?\"), and an app may change it.

   The browser can't see the database. \"The server holds\" means: what the server last confirmed to this browser."
  (:require
   [clojure.walk :as walk]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]))

(def facts-key :ui/save-facts)

(defonce ^{:doc "What happens to an edit that reaches the chart during a save: `:lose` (as in the library today) or
                 `:hold` (option 2 of issue 7: take it in when the save ends). A switch for the prototype only."}
  edits-during-save (atom :lose))

;; ===== What the form holds =====

(defn snapshot
  "The values of all fields of the form at `form-ident` and its subforms: `{ident {field value}}`, without nils."
  ([state-map form-ident] (snapshot state-map form-ident {}))
  ([state-map form-ident so-far]
   (let [entity                 (get-in state-map form-ident)
         {::fs/keys [fields subforms]} (get-in state-map (::fs/config entity))
         children               (mapcat (fn [k] (let [v (get entity k)] (if (and (vector? v) (keyword? (first v))) [v] v)))
                                  (keys subforms))
         values                 (into {} (remove (comp nil? val)) (select-keys entity (concat fields (keys subforms))))]
     (reduce (fn [acc child] (if (contains? acc child) acc (snapshot state-map child acc)))
       (assoc so-far form-ident values)
       (remove nil? children)))))

(defn- answered-values
  "`sent`, with the real ids for tempids, and with the values that the server's `reply` has for the same fields."
  [sent reply]
  (let [ids      (or (:tempids reply) {})
        sent     (walk/postwalk #(get ids % %) sent)
        entities (filter map? (tree-seq coll? seq reply))
        plain?   (fn [v] (not (or (map? v) (and (coll? v) (some map? v)))))]
    (into {}
      (map (fn [[[id-key id :as ident] values]]
             (let [known (some #(when (= id (get % id-key)) %) entities)]
               [ident (into values (filter (fn [[k v]] (and (some? v) (plain? v)))) (select-keys known (keys values)))])))
      sent)))

;; ===== Writing the facts down. Each is a function of the Fulcro state, for the form's chart. =====

(defn- tell* [state-map form-ident f & args] (apply update-in state-map (conj form-ident facts-key) f args))

(defn created* [state-map form-ident] (tell* state-map form-ident (constantly {:confirmed nil})))
(defn loaded* [state-map form-ident] (tell* state-map form-ident (constantly {:confirmed (snapshot state-map form-ident)})))
(defn sent* [state-map form-ident]
  (tell* state-map form-ident
    (fn [facts] (assoc facts :sent (snapshot state-map form-ident) :request :waiting
                  ;; If an earlier save got no answer, a refusal of this one says nothing about the earlier one.
                  :earlier-unknown? (= :no-answer (:request facts))))))
(defn saved* [state-map form-ident reply]
  (tell* state-map form-ident
    (fn [{:keys [sent] :as facts}] (-> facts (dissoc :sent :request :earlier-unknown?) (assoc :confirmed (answered-values sent reply))))))
(defn failed*
  "`refused?` is true if the server said no, and false if there was no usable answer. Then nobody here knows whether the
   server has stored it, so `:sent` stays."
  [state-map form-ident refused?]
  (tell* state-map form-ident
    (fn [facts] (if (and refused? (not (:earlier-unknown? facts))) (-> facts (dissoc :sent) (assoc :request :refused)) (assoc facts :request :no-answer)))))

(defn edit-in-save*
  "The user typed `value` during a save, and the form's data did not get it."
  [state-map form-ident {:keys [value] field-ident :form-ident k :com.fulcrologic.rad.attributes/qualified-key :as event}]
  (let [path (conj field-ident k), now (get-in state-map path)]
    (tell* state-map form-ident update :edits
      (fn [edits] (if (= now value) (dissoc edits path)
                    (assoc edits path {:typed value :form-had now :fate (if (= :hold @edits-during-save) :held :lost) :event event}))))))
(defn edit-taken* [state-map form-ident path] (tell* state-map form-ident update :edits dissoc path))
(defn save-over*
  "The save has ended. Forgets lost edits that the input box no longer shows: it shows the form's value again as soon as
   that value changes, for example because the app changed it."
  [state-map form-ident]
  (tell* state-map form-ident update :edits
    (fn [edits] (into {} (filter (fn [[path {:keys [form-had]}]] (= form-had (get-in state-map path)))) edits))))
(defn blurred*
  "The user left an input box that shows `value`. If the form has that value, no edit is missing."
  [state-map form-ident path value]
  (cond-> state-map (= value (get-in state-map path)) (edit-taken* form-ident path)))

(defn held-events
  "The edits that wait for the end of the save."
  [state-map form-ident]
  (keep (fn [[_ {:keys [fate event]}]] (when (= :held fate) event)) (get-in state-map (conj form-ident facts-key :edits))))

;; ===== The questions, and everything that is computed from them =====

(defn questions
  "The answers that decide everything that is shown:
   * `:typed`      `:taken`, `:held` or `:lost`: what happened to what the user typed
   * `:confirmed?` does the form hold what the server last confirmed?
   * `:sent?`      does the form hold what was last sent? Matters only while the answer is missing
   * `:request`    nil, `:waiting`, `:refused` or `:no-answer`"
  [state-map form-ident]
  (let [{:keys [confirmed sent request edits]} (get-in state-map (conj form-ident facts-key))
        now   (snapshot state-map form-ident)
        ;; An input box shows the form's value again as soon as that value changes.
        fates (into #{} (keep (fn [[path {:keys [form-had fate]}]]
                                (when (= form-had (get-in state-map path)) fate))) edits)]
    {:typed      (cond (fates :lost) :lost (fates :held) :held :else :taken)
     :confirmed? (= now confirmed)
     :sent?      (= now sent)
     :request    request}))

(defn front [{:keys [typed]}] (case typed :taken :green :held :yellow :lost :red))
(defn back [{:keys [confirmed? request]}]
  (cond (#{:waiting :no-answer} request) :yellow confirmed? :green :else :red))

(defn for-user
  "What a user could see. A first draft."
  [{:keys [typed sent? request] :as q}]
  (cond
    (= typed :lost)                              "Your last change was not taken in. Please type it again."
    (and (= request :waiting) (= typed :held))   "Saving. Your newest change is not saved yet."
    (and (= request :waiting) (not sent?))       "Saving. Your newest change is not saved yet."
    (= request :waiting)                         "Saving..."
    (= request :no-answer)                       "No answer. We can't tell if your changes were saved."
    (= :green (back q))                          "Saved"
    (= request :refused)                         "Not saved: the server refused it."
    :else                                        "Unsaved changes"))

(defn for-library
  "What the library itself needs to know, for example before it lets the user leave."
  [q]
  {:front (front q) :back (back q) :nothing-to-lose? (= [:green :green] [(front q) (back q)])})

(defn status
  "All of it, for the form at `form-ident`."
  [state-map form-ident]
  (let [q (questions state-map form-ident)] (assoc (for-library q) :questions q :user (for-user q))))
