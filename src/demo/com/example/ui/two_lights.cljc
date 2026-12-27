(ns com.example.ui.two-lights
  "PROTOTYPE (issue 50): a widget for developers with two traffic lights, and a small form to try it on.
   Open the demo, and press \"Two lights\". `traffic-lights` works in any form that has `save-status/facts-key` in its
   `fo/query-inclusion`."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [clojure.string :as str]
   [com.example.model.account :as account]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.fulcro.dom.events :as evt]
   [com.fulcrologic.fulcro.dom.inputs :as inputs]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.save-status :as save-status]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]))

;; ===== The widget =====

(def ^:private colors {:red "#d62828" :yellow "#f4b400" :green "#2a9d4b"})
(def ^:private meaning
  {:front {:green "The form has what the boxes show" :yellow "Typed, waits for the save to end" :red "Typed, but the form lost it"}
   :back  {:green "The server has the same" :yellow "Not known: an answer is missing" :red "The server has something else"}})

(defn- traffic-light [which title lit]
  (dom/div {:key (name which) :data-light (name which) :data-lit (name lit) :style {:textAlign "center" :width 150}}
    (dom/div {:style {:fontWeight 700 :marginBottom 6}} title)
    (dom/div {:style {:background "#222" :borderRadius 14 :padding 8 :display "inline-block"}}
      (mapv (fn [c]
              (dom/div {:key   (name c)
                        :style {:width     30                                            :height 30 :borderRadius 15 :margin "5px" :background (if (= c lit) (colors c) "#555")
                                :boxShadow (when (= c lit) (str "0 0 12px " (colors c)))}}))
        [:red :yellow :green]))
    (dom/div {:style {:fontSize 13 :marginTop 6 :minHeight 34}} (get-in meaning [which lit]))))

(defn traffic-lights
  "The two lights of the form instance `this`, what the user could see, and what the form says today."
  [this]
  (let [{:keys [front back user nothing-to-lose? questions]} (save-status/status (app/current-state this) (comp/get-ident this))]
    (dom/div {:data-story "lights"
              :style      {:display "flex" :gap 12 :border "1px solid #bbb" :borderRadius 8 :padding 12 :fontFamily "sans-serif" :maxWidth 700}}
      (traffic-light :front "Front end" front)
      (traffic-light :back "Back end" back)
      (dom/div {:style {:fontSize 14 :lineHeight 1.6}}
        (dom/div nil "The user could see: " (dom/b {:data-story "user"} user))
        (dom/div nil "The library knows: " (dom/b {:data-story "library"} (if nothing-to-lose? "safe to leave" "warn before leaving")))
        (dom/div nil "Today the form says: " (dom/b {:data-story "today"} (if (fs/dirty? (comp/props this)) "unsaved changes" "no unsaved changes")))
        (dom/div {:style {:color "#777" :fontSize 12}} (pr-str questions))))))

;; ===== A form to try it on =====

(defonce tidy? (atom false))
(def ^:private ui-text
  (comp/factory (inputs/StringBufferedInput ::Text {:model->string #(or % "") :string->model identity})))

(form/defsc-form LightsForm [this props]
  {fo/id              account/id
   fo/attributes      [account/name account/password]
   fo/query-inclusion [save-status/facts-key]
   fo/route-prefix    "two-lights"
   fo/title           "Two lights"
   sfo/triggers       {:saved (fn [_ _ ident]
                                (when @tidy? [(fops/apply-action update-in (conj ident :account/name) str/trim)]))}}
  (let [env (form/rendering-env this props)
        row {:style {:margin "8px 0"}}]
    (dom/div {:style {:fontFamily "sans-serif"}}
      (dom/div row
        "Name: "
        (ui-text {:data-story "name"                                     :value (:account/name props)
                  :onChange   #(form/input-changed! env :account/name %)
                  :onBlur     #(form/input-blur! env :account/name %)})
        (dom/small nil " tells the form's chart"))
      (dom/div (assoc row :data-story "password")
        (form/render-field env account/password)
        (dom/small nil " writes to the form's data itself"))
      (dom/div row
        (dom/button {:data-story "save" :onClick #(form/save! env)} "Save")
        (dom/button {:data-story "undo" :onClick #(form/undo-all! env)} "Undo")
        " During a save, an edit to the name is "
        (dom/select {:data-story "during-save"                                                          :defaultValue (name @save-status/edits-during-save)
                     :onChange   #(reset! save-status/edits-during-save (keyword (evt/target-value %)))}
          (dom/option {:value "lose"} "lost (as today)")
          (dom/option {:value "hold"} "held until it ends"))
        " After a save, the app "
        (dom/select {:data-story "after"                                         :defaultValue (if @tidy? "tidy" "nothing")
                     :onChange   #(reset! tidy? (= "tidy" (evt/target-value %)))}
          (dom/option {:value "nothing"} "does nothing")
          (dom/option {:value "tidy"} "tidies the name")))
      (traffic-lights this))))
