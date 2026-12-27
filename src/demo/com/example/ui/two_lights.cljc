(ns com.example.ui.two-lights
  "PROTOTYPE (issues 50 and 51): a technical demo for the maintainer of the library. On the left is exactly what the end
   user would see. On the right is an inspector: both traffic lights and their reasons, every place where a value is, and
   a log. Open the demo, and press \"Two lights\".

   `inspector` works in any form that has `save-status/facts-key` in its `fo/query-inclusion`. For the log, set
   `save-status/keep-log?` to true before the form starts."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [clojure.string :as str]
   [com.example.model.account :as account]
   [com.example.ui.demo-server :as demo-server]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.fulcro.dom.events :as evt]
   [com.fulcrologic.fulcro.dom.inputs :as inputs]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.save-status :as save-status]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]))

(def ^:private colors {:red "#d62828" :yellow "#f4b400" :green "#2a9d4b"})
(def ^:private label {:account/name "Name" :password/hashed-value "Password"})
(defn- labels [paths] (str/join ", " (map #(let [k (peek %)] (get label k (name k))) paths)))
(def ^:private secret "Values that the inspector must not show." #{:password/hashed-value})

;; ===== What the user sees =====

(defn user-status
  "The status line for the end user."
  [this]
  (let [{:keys [light text paths advice]} (save-status/user-details (app/current-state this) (comp/get-ident this))
        errors (when (= :red light) (form/server-errors this))]
    (dom/div {:data-story "user-status"                                                                                                           :data-lit (name light)
              :style      {:display "flex" :gap 10 :marginTop 14 :padding 10 :background "#f6f6f6" :borderLeft (str "6px solid " (colors light))}}
      (dom/div {:style {:width 14 :height 14 :borderRadius 7 :marginTop 3 :flexShrink 0 :background (colors light)}})
      (dom/div nil
        (dom/b {:data-story "user"} text)
        (when (seq errors) (dom/div {:data-story "errors"} "The server says: " (str/join " " (map :message errors))))
        (when (and (seq paths) (not= :green light)) (dom/div {:data-story "fields"} "It is about: " (labels paths)))
        (when advice (dom/div {:data-story "advice"} advice))))))

;; ===== The inspector =====

(def ^:private title {:style {:fontWeight 700 :margin "14px 0 6px"}})
(def ^:private code {:style {:fontWeight 400 :color "#888" :fontFamily "monospace" :fontSize 11}})
(def ^:private cell {:padding "4px 8px" :border "1px solid #ddd" :textAlign "left" :verticalAlign "top"})
(defn- heading [text source] (dom/div title text " " (dom/span code source)))
(defn- table [story columns rows]
  (dom/table {:data-story story :style {:borderCollapse "collapse" :fontSize 13 :width "100%"}}
    (dom/thead nil (dom/tr nil (mapv #(dom/th {:key % :style (assoc cell :background "#f0f0f0")} %) columns)))
    (dom/tbody nil rows)))

(defn- traffic-light [which heading lit reason]
  (dom/div {:key (name which) :data-light (name which) :data-lit (name lit) :style {:display "flex" :gap 10 :flex 1}}
    (dom/div {:style {:background "#222" :borderRadius 12 :padding 6 :alignSelf "flex-start"}}
      (mapv (fn [c]
              (dom/div {:key   (name c)
                        :style {:width     22                                            :height 22 :borderRadius 11 :margin 4 :background (if (= c lit) (colors c) "#555")
                                :boxShadow (when (= c lit) (str "0 0 10px " (colors c)))}}))
        [:red :yellow :green]))
    (dom/div {:style {:fontSize 13}} (dom/b nil heading) (dom/div {:data-story (str "why-" (name which))} reason))))

(defn- dot [c] (dom/span {:key (name c) :style {:display "inline-block" :width 11 :height 11 :borderRadius 6 :marginRight 4 :background (colors c)}}))

(defn- shown [k v]
  (cond (= ::save-status/nothing v) "-" (nil? v) "nothing" (secret k) "•••" :else (pr-str v)))

(defn- places-table [rows]
  (table "places" ["Field" "Input box" "Form's data" "Undo goes back to" "Sent, no answer yet" "Server confirmed"]
    (mapv (fn [{:keys [path form] :as row}]
            (let [k (peek path)]
              (dom/tr {:key (pr-str path) :data-field (name k)}
                (dom/td {:style cell} (labels [path]))
                (mapv (fn [place]
                        (let [v (get row place), differs? (not (or (= v form) (= v ::save-status/nothing)))]
                          (dom/td {:key   (name place)                                                         :data-place (name place) :data-differs (str differs?)
                                   :style (cond-> cell differs? (assoc :background "#fde2e2" :fontWeight 700))}
                            (shown k v) (when differs? " ≠"))))
                  [:box :form :undo :sent :confirmed]))))
      rows)))

(def ^:private happened
  {:created      ["The form made a new record" "form"]
   :loaded       ["The server sent the record" "database → form"]
   :typed        ["The user typed" "box → form"]
   :lost         ["The user typed during a save. The edit was lost" "box → nowhere"]
   :held         ["The user typed during a save. The edit waits" "box → waiting"]
   :held-came-in ["The waiting edit came in" "waiting → form"]
   :sent         ["The form sent a save" "form → server"]
   :saved        ["The server confirmed the save" "server → form"]
   :refused      ["The server refused the save" "server → form"]
   :no-answer    ["The save got no answer" "?"]
   :app-wrote    ["The app changed the form" "app → form"]
   :undone       ["Undo" "Fulcro's copy → form"]})

(defn- log-table [log]
  (let [start (:at (first log))]
    (table "log" ["#" "Seconds" "What happened" "From → to" "Fields" "Front, back"]
      (mapv (fn [{:keys [n at what paths also lights]}]
              (let [[text way] (happened what)]
                (dom/tr {:key n :data-what (name what)}
                  (dom/td {:style cell} (str n))
                  (dom/td {:style cell} (str (/ (#?(:clj quot :cljs (fn [a b] (js/Math.round (/ a b)))) (- at start) 100) 10.0)))
                  (dom/td {:style cell} text)
                  (dom/td {:style (assoc cell :whiteSpace "nowrap")} way)
                  (dom/td {:style cell} (labels paths)
                    (when (seq also) (dom/div {:style {:color "#b00020"}} "also changed, by the app or by a box that does not tell the chart: " (labels also))))
                  (dom/td {:style (assoc cell :whiteSpace "nowrap")} (map dot lights)))))
        (reverse log)))))

(defn inspector
  "Everything a maintainer needs, for the form instance `this`."
  [this]
  (let [state-map (app/current-state this)
        ident     (comp/get-ident this)
        {:keys [front back questions nothing-to-lose?]} (save-status/status state-map ident)
        why       (save-status/why questions)
        today?    (fs/dirty? (comp/props this))
        chart     (scf/current-configuration this (form/resolve-form-session-id this ident))]
    (dom/div {:data-story "inspector"}
      (heading "The two lights" "save-status/front, back, why")
      (dom/div {:style {:display "flex" :gap 16}}
        (traffic-light :front "Front end: does the form have what the boxes show?" front (:front why))
        (traffic-light :back "Back end: does the server have what the form has?" back (:back why)))
      (heading "Where each value is" "save-status/places")
      (places-table (save-status/places state-map ident))
      (heading "What the library knows" "save-status/for-library, form/form-busy?")
      (table "library" ["Question" "Answer"]
        (mapv (fn [[q a story warn?]]
                (dom/tr {:key q} (dom/td {:style cell} q)
                  (dom/td {:style (cond-> cell warn? (assoc :background "#fde2e2" :fontWeight 700)) :data-story story} a)))
          [["State of the form's chart" (str/join ", " (sort (map name chart))) "chart" false]
           ["The last save" (case (:request questions) nil "no question open" :waiting "waiting for an answer" :refused "refused" :no-answer "got no answer") "request" false]
           ["By the lights, may the user leave without a warning?" (if nothing-to-lose? "yes" "no") "library" false]
           ["By today's rule, fs/dirty?, may the user leave?" (str (if today? "no" "yes") (when (= today? nothing-to-lose?) ". The two rules disagree")) "today" (= today? nothing-to-lose?)]]))
      (heading "What happened, newest first" "save-status/log*")
      (log-table (get-in state-map (conj ident save-status/facts-key :log))))))

;; ===== The demo =====

(defonce tidy? (atom false))
(defonce inspect? (atom true))
(def ^:private ui-text
  (comp/factory (inputs/StringBufferedInput ::Text {:model->string #(or % "") :string->model identity})))

(defn- choice [story text value options choose!]
  (dom/label {:key story :style {:display "block" :margin "4px 0"}} text " "
    (dom/select {:data-story story :defaultValue (name value) :onChange #(choose! (keyword (evt/target-value %)))}
      (mapv (fn [[k t]] (dom/option {:key (name k) :value (name k)} t)) options))))

(form/defsc-form LightsForm [this props]
  {fo/id              account/id
   fo/attributes      [account/name account/password]
   fo/field-labels    {:password/hashed-value "Password"}
   fo/query-inclusion [save-status/facts-key]
   fo/route-prefix    "two-lights"
   fo/title           "Two lights"
   sfo/triggers       {:saved (fn [_ _ ident]
                                (when @tidy? [(fops/apply-action update-in (conj ident :account/name) str/trim)]))}}
  (let [env  (form/rendering-env this props)
        card {:border "1px solid #bbb" :borderRadius 8 :padding 14}]
    (dom/div {:style {:fontFamily "sans-serif" :fontSize 14 :display "flex" :gap 16 :alignItems "flex-start" :marginTop 10}}
      (dom/div {:style {:width 330 :flexShrink 0}}
        (dom/div {:style {:fontWeight 700 :marginBottom 6}} "What the end user sees")
        (dom/div {:data-story "user-view" :style card}
          (dom/div {:style {:marginBottom 10}}
            (dom/label nil "Name "
              (ui-text {:data-story "name"                                     :value (:account/name props)
                        :onChange   #(form/input-changed! env :account/name %)
                        :onBlur     #(form/input-blur! env :account/name %)})))
          (dom/div {:data-story "password" :style {:marginBottom 10}} (form/render-field env account/password))
          (dom/button {:data-story "save" :onClick #(form/save! env)} "Save")
          (dom/button {:data-story "undo" :onClick #(form/undo-all! env) :style {:marginLeft 6}} "Undo")
          (user-status this))
        (dom/button {:data-story "toggle"                                                   :style {:marginTop 10}
                     :onClick    (fn [] (swap! inspect? not) (app/force-root-render! this))}
          (if @inspect? "Hide the inspector" "Show the inspector")))
      (when @inspect?
        (dom/div {:style {:flex 1}}
          (dom/div {:style {:fontWeight 700 :marginBottom 6}} "Inspector, for the maintainer")
          (dom/div {:style card}
            (heading "Try a case" "demo only")
            (choice "server" "When I save, the server" @demo-server/behavior demo-server/behaviors #(reset! demo-server/behavior %))
            (choice "during-save" "If I edit the name during a save, the edit" @save-status/edits-during-save
              [[:lose "is lost (as today)"] [:hold "waits until it ends"]] #(reset! save-status/edits-during-save %))
            (choice "after" "After a save, the app" (if @tidy? :tidy :nothing)
              [[:nothing "does nothing"] [:tidy "removes extra spaces from the name"]] #(reset! tidy? (= :tidy %)))
            (dom/div {:style {:fontSize 12 :color "#777"}}
              "The name box tells the form's chart what is typed. The password box writes to the form's data itself, like all boxes of the headless plugin.")
            (inspector this)))))))
