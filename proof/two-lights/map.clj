;; Writes the map of all states (map.md). Everything in it is computed: the lights by `save-status`, and which states can
(ns two-lights-map)
;; happen by playing every sequence of steps. Usage: map.clj <steps> <output file>
(require '[clojure.string :as str] '[com.fulcrologic.rad.statechart.save-status :as status]
  '[com.fulcrologic.rad.statechart.save-status-spec :as t] '[taoensso.timbre :as log])
(log/set-min-level! :fatal)
(let [[n out] *command-line-args*
      results  (doall (for [[what [tells edits app]] t/ways] [what (t/play-with (parse-long n) tells edits app)]))
      ;; What was last sent matters only while an answer is missing.
      key-of   (fn [{:keys [request] :as q}] (cond-> q (not (#{:waiting :no-answer} request)) (dissoc :sent?)))
      seen     (into #{} (mapcat (fn [[_ r]] (map key-of (keys (:seen r))))) results)
      dot      {:green "🟢" :yellow "🟡" :red "🔴"}
      qs       (for [typed [:taken :held :lost], c [true false], s [true false], r [nil :refused :waiting :no-answer]]
                 {:typed typed :confirmed? c :sent? s :request r})
      texts    (into {} (map-indexed (fn [i x] [x (char (+ 65 i))])) (distinct (map status/for-user (filter (comp seen key-of) qs))))
      cell     (fn [q] (if (seen (key-of q)) (str (dot (status/back q)) " " (texts (status/for-user q))) "·"))
      table    (fn [typed]
                 (str/join "\n"
                   (into ["| Server confirmed this? | This was sent? | No save open | Refused | Waiting | No answer |" "|---|---|---|---|---|---|"]
                     (for [[c s] [[true true] [true false] [false false] [false true]]]
                       (str "| " (if c "yes" "no") " | " (if s "yes" "no") " | "
                         (str/join " | " (for [r [nil :refused :waiting :no-answer]] (cell {:typed typed :confirmed? c :sent? s :request r}))) " |")))))]
  (spit out
    (str "# Every state of a form\n\nMade by `map.clj`. Do not edit. `·` did not come up in any sequence of up to " n " steps.\n\n"
      "The four rows are in K-map order: from one row to the next, one answer changes. \"This\" is what the form holds now. "
      "Without an open question to the server, \"This was sent?\" doesn't matter, so those rows are the same.\n\n"
      (str/join "\n\n" (for [[k title] [[:taken "🟢 Front end: the form has what the boxes show"] [:held "🟡 Front end: an edit waits for the save to end"] [:lost "🔴 Front end: an edit was lost"]]]
                         (str "## " title "\n\nEach cell: the back-end light, and what the user could see.\n\n" (table k))))
      "\n\n## What the user could see\n\n" (str/join "\n" (for [[x l] (sort-by val texts)] (str "- **" l "** " x)))
      "\n\n## Was a light ever wrong?\n\n| | States looked at | Front wrong | Back wrong | Today's \"no unsaved changes\" wrong | The shortest way to that |\n|---|---|---|---|---|---|\n"
      (str/join "\n" (for [[what {:keys [looks count first]}] (sort-by key (into {} results))]
                       (str "| " what " | " looks " | " (:front count 0) " | " (:back count 0) " | " (:today count 0) " | " (str/join ", " (map name (:today first))) " |")))
      "\n")))
(shutdown-agents) (System/exit 0)
