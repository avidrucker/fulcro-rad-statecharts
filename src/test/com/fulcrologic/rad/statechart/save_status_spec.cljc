(ns com.fulcrologic.rad.statechart.save-status-spec
  "PROTOTYPE (issue 50). RULE: neither light ever says something that isn't true.

   The test plays every possible sequence of steps: the user types, saves, presses undo, and the server answers, refuses,
   or gives no answer (with the change stored, or not). It keeps its own record of what the input box shows and what the
   database holds, which the lights can't see, and compares after each step.

   The form, its chart and Fulcro are real. The server and the input box are models."
  (:require
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.save-status :as status]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(defattr id :lights/id :string {ao/identity? true})
(defattr label :lights/name :string {ao/identities #{:lights/id}})
(def ident [:lights/id "1"])
(def name-path (conj ident :lights/name))

(def after-save "What the app does to the name after a save: a function, or nil." (atom nil))
(form/defsc-form LightsForm [this props]
  {fo/id        id,                                                                                                      fo/attributes [label]
   sfo/triggers {:saved (fn [_ _ i] (when-let [f @after-save] [(fops/apply-action update-in (conj i :lights/name) f)]))}})

(defn open! []
  (let [requests (atom []), db (atom "s")
        a        (stx/with-synchronous-transactions
                   (rad-app/fulcro-rad-app {:remotes {:remote {:transmit! (fn [_ r] (swap! requests conj r))}}}))]
    (rad-app/install-statecharts! a {:event-loop? :immediate})
    (form/start-form! a "1" LightsForm)
    (let [env {:app a :db db :requests requests :box (atom "s") :unanswered? (atom false)}
          [{::txn/keys [result-handler]}] @requests]
      (reset! requests [])
      (result-handler {:status-code 200 :body {ident {:lights/id "1" :lights/name @db}}})
      env)))

(defn state [env] (app/current-state (:app env)))
(defn form-name [env] (get-in (state env) name-path))
(defn- send! [{:keys [app]} event data] (scf/send! app (form/resolve-form-session-id app ident) event data))

(def box-tells
  "How the input box reports what the user types: to the form's `:chart` (`form/input-changed!`), or directly to the
   form's `:data`, as the boxes of the headless plugin do in a browser." (atom :chart))

(defn- type!
  "Types in the box, and leaves it."
  [{:keys [app box] :as env} text]
  (if (= :data @box-tells)
    (do (swap! (::app/state-atom app) assoc-in name-path text) (reset! box text))
    (let [data {::attr/qualified-key :lights/name :form-ident ident :form-key ::LightsForm :value text}]
      (when (not= text (form-name env)) (send! env :event/attribute-changed data))
      (reset! box text)
      (send! env :event/blur data))))

(defn- answer! [{:keys [requests db unanswered?]} {:keys [store? how]}]
  (let [{::txn/keys [ast result-handler]} (first @requests)
        {:keys [dispatch-key params]} (first (:children ast))
        after (get-in params [:com.fulcrologic.rad.form/delta ident :lights/name])]
    (reset! requests [])
    (when (and store? after) (reset! db (:after after)))
    (reset! unanswered? (or (= how :none) (and @unanswered? (= how :refuse))))
    (result-handler
      (case how
        :ok {:status-code 200 :body {dispatch-key {:lights/id "1" :lights/name @db}}}
        :refuse {:status-code 200 :body {dispatch-key {:com.fulcrologic.rad.form/errors [{:message "No"}]}}}
        :none {:status-code 500 :body {}}))))

(def steps
  {:type-x               #(type! % "x")
   :type-s               #(type! % "s")
   :save                 #(send! % :event/save {})
   :undo                 #(send! % :event/reset {})
   :server-ok            #(answer! % {:store? true :how :ok})
   :server-refuses       #(answer! % {:store? false :how :refuse})
   :no-answer-but-stored #(answer! % {:store? true :how :none})
   :no-answer-not-stored #(answer! % {:store? false :how :none})})
(def other-answers
  "Only for single tests, not in the sequences."
  {:server-changes-it      (fn [{:keys [requests db]}]
                             (let [{::txn/keys [ast result-handler]} (first @requests)]
                               (reset! requests []) (reset! db "X")
                               (result-handler {:status-code 200 :body {(:dispatch-key (first (:children ast))) {:lights/id "1" :lights/name "X"}}})))
   :server-ok-without-name (fn [{:keys [requests db] :as env}]
                             (let [{::txn/keys [ast result-handler]} (first @requests)]
                               (reset! requests []) (reset! db (form-name env))
                               (result-handler {:status-code 200 :body {(:dispatch-key (first (:children ast))) {:lights/id "1"}}})))})
(def answers #{:server-ok :server-refuses :no-answer-but-stored :no-answer-not-stored})

(defn step! [{:keys [box] :as env} step]
  (let [before (form-name env)]
    ((get (merge steps other-answers) step) env)
    ;; A box shows the form's value again as soon as that value changes.
    (when (not= before (form-name env)) (reset! box (form-name env)))
    env))

(defn lies
  "What the lights, and today's \"unsaved changes\", say that isn't true."
  [{:keys [box db requests unanswered?] :as env}]
  (let [{:keys [front back]} (status/status (state env) ident)
        held       (form-name env), taken? (= @box held), same? (= held @db)
        missing?   (or (seq @requests) @unanswered?)
        place      (first (status/places (state env) ident))
        unsaved?   (fs/dirty? (fns/ui->props (state env) LightsForm ident))]
    (cond-> #{}
      (not= [@box held] ((juxt :box :form) place)) (conj :places)
      (not= taken? (= :green front)) (conj :front)
      (case back :green (not same?) :red same? :yellow (not missing?)) (conj :back)
      (and (not unsaved?) (not (and taken? same?))) (conj :today))))

(defn play
  "Plays every sequence of `n` steps. Returns how many states were looked at, the first sequence for each kind of lie, how
   often each was told, and every combination of answers that came up."
  [n]
  (let [result (atom {:looks 0 :first {} :count {} :seen {}})
        replay (fn [path] (reduce step! (open!) path))
        look!  (fn [env path]
                 (swap! result
                   (fn [r] (reduce (fn [r lie] (-> r (update-in [:count lie] (fnil inc 0)) (update-in [:first lie] #(if (and % (<= (count %) (count path))) % path))))
                             (-> r (update :looks inc)
                               (update-in [:seen (status/questions (state env) ident)] #(or % path)))
                             (lies env)))))
        visit  (fn visit [path]
                 (let [env (replay path)]
                   (look! env path)
                   (when (< (count path) n)
                     (let [open? (seq @(:requests env))]
                       (doseq [s (keys steps) :when (if open? (not= s :save) (not (answers s)))]
                         (visit (conj path s)))))))]
    (visit [])
    @result))

(def tidy (fn [n] (str n "!")))
(defn play-with [n tells edits app-does]
  (reset! box-tells tells) (reset! status/edits-during-save edits) (reset! after-save app-does)
  (try (play n) (finally (reset! box-tells :chart) (reset! status/edits-during-save :lose) (reset! after-save nil))))
(def ways
  {"the box tells the chart"                                          [:chart :lose nil]
   "the box tells the chart, and edits during a save wait"            [:chart :hold nil]
   "the box tells the chart, and the app tidies the name"             [:chart :lose tidy]
   "the box tells the chart, edits wait, and the app tidies the name" [:chart :hold tidy]
   "the box writes to the form's data"                                [:data :lose nil]
   "the box writes to the form's data, and the app tidies the name"   [:data :lose tidy]})

(defn after "The front and back light, and the text for the user, after `path`." [path]
  (let [{:keys [front back user]} (status/status (state (reduce step! (open!) path)) ident)] [front back user]))

(specification "The lights, step by step"
  (assertions
    "CONTROL: GIVEN nothing was typed" (after []) => [:green :green "Saved"]
    "GIVEN the user typed" (after [:type-x]) => [:green :red "Unsaved changes"]
    "GIVEN the save is on its way" (after [:type-x :save]) => [:green :yellow "Saving..."]
    "GIVEN the server confirmed it" (after [:type-x :save :server-ok]) => [:green :green "Saved"]
    "GIVEN the server refused it"
    (after [:type-x :save :server-refuses]) => [:green :red "Not saved: the server refused it."]
    "GIVEN the server stored something else, and said so, THEN the form has that too"
    (after [:type-x :save :server-changes-it]) => [:green :green "Saved"]
    "GIVEN no answer came"
    (after [:type-x :save :no-answer-but-stored]) => [:green :yellow "No answer. We can't tell if your changes were saved."]
    "GIVEN no answer came, WHEN the user presses undo, THEN it is still not known what the server holds"
    (second (after [:type-x :save :no-answer-but-stored :undo])) => :yellow
    "GIVEN no answer came, WHEN the next save is refused, THEN it is still not known either"
    (second (after [:type-x :save :no-answer-but-stored :save :server-refuses])) => :yellow)
  (reset! after-save tidy)
  (assertions
    "GIVEN the app tidied the name after the save, THEN the server does not have the tidy name"
    (after [:type-x :save :server-ok]) => [:green :red "Unsaved changes"]
    "GIVEN an edit was lost, and the app then changed the field, WHEN the user presses undo, THEN no edit is missing on the screen"
    (first (after [:type-x :save :type-s :server-ok :undo])) => :green)
  (reset! after-save nil))

(specification "Typing during a save"
  (assertions
    "GIVEN an edit was lost, and the save was refused, WHEN undo changes the field, THEN the box shows the form's value again"
    (first (after [:type-x :save :type-s :server-refuses])) => :red
    (first (after [:type-x :save :type-s :server-refuses :undo])) => :green
    "GIVEN the library as it is, THEN the edit is lost, and stays lost after the save"
    (after [:type-x :save :type-s]) => [:red :yellow "Your last change was not taken in. Please type it again."]
    (first (after [:type-x :save :type-s :server-ok])) => :red)
  (reset! status/edits-during-save :hold)
  (assertions
    "GIVEN edits wait, THEN the edit is held, and taken in after the save"
    (after [:type-x :save :type-s]) => [:yellow :yellow "Saving. Your newest change is not saved yet."]
    (after [:type-x :save :type-s :server-ok]) => [:green :red "Unsaved changes"])
  (reset! status/edits-during-save :lose)
  (reset! box-tells :data)
  (assertions
    "GIVEN the box writes to the form's data, THEN only the server is behind"
    (after [:type-x :save :type-s]) => [:green :yellow "Saving. Your newest change is not saved yet."]
    "GIVEN the server's answer has the field, THEN it replaces the text in the box, and both lights are right"
    (after [:type-x :save :type-s :server-ok]) => [:green :green "Saved"]
    "GIVEN the server's answer does not have the field, THEN Fulcro empties it in the form, and the light says that the server has something else"
    (after [:type-x :save :type-s :server-ok-without-name]) => [:green :red "Unsaved changes"])
  (reset! box-tells :chart))

(defn row "The values in every place, after `path`." [path]
  (dissoc (first (status/places (state (reduce step! (open!) path)) ident)) :path))

(specification "For the inspector: where each value is"
  (assertions
    "GIVEN the user typed, THEN Undo and the server have the older value"
    (row [:type-x]) => {:box "x" :form "x" :undo "s" :sent ::status/nothing :confirmed "s"}
    "GIVEN an edit was lost during a save, THEN only the box has it"
    (row [:type-x :save :type-s]) => {:box "s" :form "x" :undo "s" :sent "x" :confirmed "s"}
    "GIVEN the server confirmed, THEN nothing is under way"
    (row [:type-x :save :server-ok]) => {:box "x" :form "x" :undo "x" :sent ::status/nothing :confirmed "x"}
    "GIVEN no answer came, THEN what was sent is still shown"
    (row [:type-x :save :no-answer-but-stored]) => {:box "x" :form "x" :undo "s" :sent "x" :confirmed "s"})
  (reset! box-tells :data)
  (assertions
    "GIVEN the server's answer does not have the field, THEN Undo goes back to nothing, and not to what the server has"
    (row [:type-x :save :type-s :server-ok-without-name]) => {:box nil :form nil :undo nil :sent ::status/nothing :confirmed "x"})
  (reset! box-tells :chart))

(defn details "What the user could see, after `path`." [path]
  ((juxt :light :paths :advice) (status/user-details (state (reduce step! (open!) path)) ident)))

(specification "For the user: which fields, and what to do"
  (assertions
    "GIVEN all is saved, THEN there is nothing to say" (details []) => [:green [] nil]
    "GIVEN the user typed" (details [:type-x]) => [:red [name-path] "Press Save to keep them."]
    "GIVEN the save is on its way" (details [:type-x :save]) => [:yellow [name-path] "Please keep this page open."]
    "GIVEN an edit was lost, THEN the worse light counts"
    (details [:type-x :save :type-s]) => [:red [name-path] "The page shows text that will not be saved."]
    "GIVEN the server refused" (details [:type-x :save :server-refuses]) => [:red [name-path] "Change it, and press Save again."]
    "GIVEN no answer came" (details [:type-x :save :no-answer-but-stored]) => [:yellow [name-path] "Press Save again to make sure."]))

(defn log "The log after `path`: what happened, the fields, other changed fields, and both lights." [path]
  (reset! status/keep-log? true)
  (try (mapv (juxt :what (comp #(mapv peek %) :paths) (comp #(mapv peek %) :also) :lights)
         (get-in (state (reduce step! (open!) path)) (conj ident status/facts-key :log)))
    (finally (reset! status/keep-log? false))))

(specification "For the maintainer: the log"
  (assertions
    "CONTROL: GIVEN nobody asked for a log, THEN there is none"
    (get-in (state (step! (open!) :type-x)) (conj ident status/facts-key :log)) => nil
    "GIVEN an ordinary save, THEN each step is there, and typing on is one entry"
    (log [:type-x :type-s :type-x :save :server-ok :undo])
    => [[:loaded [] [] [:green :green]] [:typed [:lights/name] [] [:green :red]] [:sent [:lights/name] [] [:green :yellow]]
        [:saved [:lights/name] [] [:green :green]] [:undone [] [] [:green :green]]]
    "GIVEN a lost edit and a refusal"
    (subvec (log [:type-x :save :type-s :server-refuses]) 3) => [[:lost [:lights/name] [] [:red :yellow]] [:refused [] [] [:red :red]]]
    "GIVEN undo changes a field" (peek (log [:type-x :undo])) => [:undone [:lights/name] [] [:green :green]]
    "GIVEN no answer" (peek (log [:type-x :save :no-answer-not-stored])) => [:no-answer [] [] [:green :yellow]])
  (reset! after-save tidy)
  (assertions
    "GIVEN the app changes the name after a save, THEN the log says that it was the app"
    (peek (log [:type-x :save :server-ok])) => [:app-wrote [:lights/name] [] [:green :red]])
  (reset! after-save nil)
  (reset! status/edits-during-save :hold)
  (assertions
    "GIVEN an edit that waits, THEN the log says when it came in"
    (subvec (log [:type-x :save :type-s :server-ok]) 3)
    => [[:held [:lights/name] [] [:yellow :yellow]] [:saved [:lights/name] [] [:yellow :green]] [:held-came-in [:lights/name] [] [:green :red]]])
  (reset! status/edits-during-save :lose)
  (reset! box-tells :data)
  (assertions
    "GIVEN a box that does not tell the chart, THEN the next entry says that something else changed"
    (subvec (log [:type-x :save :type-s :server-refuses]) 1)
    => [[:sent [:lights/name] [:lights/name] [:green :yellow]] [:refused [] [:lights/name] [:green :green]]])
  (reset! box-tells :chart))

(specification "PROVE: GIVEN every sequence of 4 steps, WHEN the lights are compared with the box and the database"
  (doseq [[what [tells edits app-does]] ways]
    (let [{:keys [looks first]} (play-with 4 tells edits app-does)]
      (component what
        (assertions
          "THEN many states were looked at" (> looks 300) => true
          "THEN no light ever said something untrue" (dissoc first :today) => {})))))
