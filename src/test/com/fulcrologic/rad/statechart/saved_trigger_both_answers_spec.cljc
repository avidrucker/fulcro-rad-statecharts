(ns com.fulcrologic.rad.statechart.saved-trigger-both-answers-spec
  "SCRATCH experiment for issue 6. It compares two answers to one question.

   QUESTION: a form is saved, and then its own `:saved` trigger changes a field. How does that change count?

   * Answer SAVED - as already saved.
   * Answer UNSAVED - as an unsaved change. This is what the library does now.

   Each claim about the answers is one spec, and runs under both. The original form of fulcro-rad 1.6.24 runs through
   the same steps.

   How to read the specs:

   * CONTROL - both answers give the same result.
   * DIFFERS - the answers give different results. If the switch did nothing, or were reversed, the spec would fail.

   The example is an invoice with a total, which the user edits, and a note, which the trigger changes. The charts,
   expressions, routing and Fulcro state are real. Only the server is faked: it stores what each save sends, and
   answers saves and loads with what it has stored."
  (:require
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form :as original]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.session :as session]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions specification]]))

;; ===== Model =====

(defattr id :invoice/id :string {ao/identity? true})
(defattr total :invoice/total :string {ao/identities #{:invoice/id}})
(defattr note :invoice/note :string {ao/identities #{:invoice/id}})

(def invoice [:invoice/id "i1"])

(defn count-save
  "The change of a trigger that gives a new value after each save."
  [state-map ident]
  (let [n (inc (get-in state-map [::saves] 0))]
    (-> state-map
      (assoc ::saves n)
      (assoc-in (conj ident :invoice/note) (str "save " n)))))

(form/defsc-form PlainForm [this props]
  {fo/id id fo/attributes [total note]})

(form/defsc-form NoteForm [this props]
  {fo/id         id
   fo/attributes [total note]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action assoc-in (conj ident :invoice/note) "from trigger")])}})

(form/defsc-form CountingForm [this props]
  {fo/id         id
   fo/attributes [total note]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action count-save ident)])}})

(form/defsc-form MessageForm [this props]
  {fo/id         id
   fo/attributes [total note]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action assoc-in (conj ident :ui/message) "Saved!")])}})

(form/defsc-form MarksItselfSavedForm [this props]
  {fo/id         id
   fo/attributes [total note]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action assoc-in (conj ident :invoice/note) "from trigger")
                                          (fops/apply-action fs/entity->pristine* ident)])}})

;; The trigger doesn't change the note itself. It sends the form the event that a user's edit sends.
(form/defsc-form EditsLikeAUserForm [this props]
  {fo/id         id
   fo/attributes [total note]
   sfo/triggers  {:saved (fn [{:fulcro/keys [app]} _ ident]
                           (scf/send! app (session/ident->session-id ident) :event/attribute-changed
                             {::attr/qualified-key :invoice/note
                              :form-ident          ident
                              :form-key            ::EditsLikeAUserForm
                              :value               "from trigger"})
                           [])}})

(original/defsc-form OriginalPlainForm [this props]
  {fo/id id fo/attributes [total note]})

(original/defsc-form OriginalNoteForm [this props]
  {fo/id         id
   fo/attributes [total note]
   fo/triggers   {:saved (fn [env ident]
                           (uism/apply-action env assoc-in (conj ident :invoice/note) "from trigger"))}})

(original/defsc-form OriginalCountingForm [this props]
  {fo/id         id
   fo/attributes [total note]
   fo/triggers   {:saved (fn [env ident] (uism/apply-action env count-save ident))}})

(def originals {PlainForm OriginalPlainForm NoteForm OriginalNoteForm CountingForm OriginalCountingForm})

;; ===== Harness =====

(defn new-env
  "An app with the invoice on the server. `answer` is :saved, :unsaved, or :original for fulcro-rad 1.6.24."
  [answer Form]
  (let [server  (atom {:invoice/id "i1" :invoice/total "10" :invoice/note "from server"})
        saves   (atom [])
        pending (atom [])
        app     (stx/with-synchronous-transactions
                  (rad-app/fulcro-rad-app
                    {:remotes {:remote {:transmit! (fn [_ send-node] (swap! pending conj send-node))}}}))]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    {:app     app
     :Form    (if (= answer :original) (get originals Form) Form)
     :answer  answer
     :server  server
     :saves   saves
     :pending pending}))

(defn answer-requests! [{:keys [server saves pending]}]
  (while (seq @pending)
    (let [{::txn/keys [ast result-handler]} (first @pending)
          {:keys [type key dispatch-key params]} (first (:children ast))]
      (swap! pending subvec 1)
      (if (= :call type)
        (let [sent (update-vals (get-in params [::original/delta invoice]) :after)]
          (swap! saves conj sent)
          (swap! server merge sent)
          (result-handler {:status-code 200 :body {dispatch-key @server}}))
        (result-handler {:status-code 200 :body {key @server}})))))

(defn act!
  "Does `f`, and lets the server answer, with the switch set to the answer of `env`."
  [{:keys [answer] :as env} f]
  (binding [form/*saved-trigger-changes* (if (= answer :original) form/*saved-trigger-changes* answer)]
    (f)
    (answer-requests! env))
  env)

(defn open! [{:keys [app Form answer] :as env}]
  (act! env #(if (= answer :original)
               (original/start-form! app "i1" Form)
               (form/start-form! app "i1" Form))))

(defn send! [{:keys [app answer] :as env} event data]
  (act! env #(if (= answer :original)
               (uism/trigger! app invoice event data)
               (scf/send! app (session/ident->session-id invoice) event data))))

(defn edit! [{:keys [Form] :as env} field value]
  (send! env :event/attribute-changed
    {::attr/qualified-key field
     :form-ident          invoice
     :form-key            (comp/class->registry-key Form)
     :value               value}))

(defn save! [env] (send! env :event/save {}))
(defn undo! [env] (send! env :event/reset {}))
(defn reload! [env] (send! env :event/reload {}))

(defn unsaved-changes? [{:keys [app Form]}]
  (fs/dirty? (fns/ui->props (app/current-state app) Form invoice)))

(defn on-screen [{:keys [app]} field]
  (get-in (app/current-state app) (conj invoice field)))

(defn on-server [{:keys [server]} field] (get @server field))

(defn edited-and-saved
  "The user opens `Form`, changes the total to 20, and saves."
  [answer Form]
  (-> (new-env answer Form) (open!) (edit! :invoice/total "20") (save!)))

(defn under-each
  "What `f` returns under each answer, and in the original."
  [f]
  {:saved (f :saved) :unsaved (f :unsaved) :original (f :original)})

;; ===== Harness for routing =====

(defsc Routes [this props]
  {:query [:ui/placeholder] :preserve-dynamic-query? true :initial-state {} :ident (fn [] [:component/id ::Routes])})

(defsc Root [this props]
  {:query [{:ui/routes (comp/get-query Routes)}] :initial-state {:ui/routes {}}})

(defsc Home [this props]
  {:query [:ui/placeholder] :initial-state {} :ident (fn [] [:component/id ::Home])})

(def routing-chart
  (statechart {:initial :state/route-root}
    (scr/routing-regions
      (scr/routes {:id :state/root :routing/root ::Routes}
        (scr/rstate {:route/target ::Home})
        (form/form-route-state {:route/target ::PlainForm})
        (form/form-route-state {:route/target ::NoteForm})))))

(defn leave-after-save
  "The user routes to `Form`, changes the total, saves if `save?`, and then goes to the home screen. Returns whether
   the routing refuses to leave the form."
  [answer Form save?]
  (let [{:keys [app] :as env} (new-env answer Form)
        send-routed! (fn [event data]
                       (act! env #(scf/send! app (get-in (app/current-state app) [::form/form-session-ids invoice])
                                    event data)))]
    (app/set-root! app Root {:initialize-state? true})
    (rad-app/start-routing! app routing-chart)
    (act! env #(scr/route-to! app (comp/class->registry-key Form) {:id "i1"}))
    (send-routed! :event/attribute-changed {::attr/qualified-key :invoice/total
                                            :form-ident          invoice
                                            :form-key            (comp/class->registry-key Form)
                                            :value               "20"})
    (when save? (send-routed! :event/save {}))
    (act! env #(scr/route-to! app ::Home {}))
    (boolean (scr/route-denied? app))))

;; ===== Controls =====

(specification "CONTROL: GIVEN a form without a trigger, WHEN the user changes the total and saves"
  (assertions
    "THEN the form has no unsaved changes"
    (under-each #(unsaved-changes? (edited-and-saved % PlainForm))) => {:saved false :unsaved false :original false}
    "THEN the server has the new total"
    (under-each #(on-server (edited-and-saved % PlainForm) :invoice/total)) => {:saved "20" :unsaved "20" :original "20"}))

(specification "CONTROL: GIVEN a form without a trigger, WHEN the user changes the total and does not save"
  (assertions
    "THEN the form has unsaved changes"
    (under-each #(-> (new-env % PlainForm) (open!) (edit! :invoice/total "20") (unsaved-changes?)))
    => {:saved true :unsaved true :original true}))

(specification "CONTROL: GIVEN a trigger that changes something that is not a field, WHEN the user saves"
  (let [message (fn [answer] (let [env (edited-and-saved answer MessageForm)]
                               [(on-screen env :ui/message) (unsaved-changes? env)]))]
    (assertions
      "THEN the message is there, and the form has no unsaved changes"
      (message :saved) => ["Saved!" false]
      (message :unsaved) => ["Saved!" false])))

(specification "CONTROL: the user leaves a form without a trigger"
  (assertions
    "GIVEN the total was changed but not saved, THEN the routing refuses to leave"
    (mapv #(leave-after-save % PlainForm false) [:saved :unsaved]) => [true true]
    "GIVEN the total was changed and saved, THEN the routing lets the user leave"
    (mapv #(leave-after-save % PlainForm true) [:saved :unsaved]) => [false false]))

;; ===== Claims =====

(specification "CLAIM 1, DIFFERS: GIVEN a trigger that changes the note, WHEN the user saves"
  (assertions
    "THEN the note on the screen is the trigger's (the same for both answers)"
    (under-each #(on-screen (edited-and-saved % NoteForm) :invoice/note))
    => {:saved "from trigger" :unsaved "from trigger" :original "from trigger"}
    "THEN the form has unsaved changes only under UNSAVED"
    (under-each #(unsaved-changes? (edited-and-saved % NoteForm))) => {:saved false :unsaved true :original false}))

(specification "CLAIM 2, DIFFERS: GIVEN a trigger that changes the note, WHEN the user saves and goes to another screen"
  (assertions
    "THEN the routing refuses to leave only under UNSAVED"
    (leave-after-save :saved NoteForm true) => false
    (leave-after-save :unsaved NoteForm true) => true))

(specification "CLAIM 3, CONTROL: GIVEN a trigger that changes the note, WHEN the user saves once"
  (assertions
    "THEN the server does not have the trigger's note, under either answer"
    (under-each #(on-server (edited-and-saved % NoteForm) :invoice/note))
    => {:saved "from server" :unsaved "from server" :original "from server"}))

(specification "CLAIM 4, DIFFERS: GIVEN a trigger that changes the note, WHEN the user saves twice"
  (let [twice (fn [answer] (save! (edited-and-saved answer NoteForm)))]
    (assertions
      "THEN the server gets the note only under UNSAVED"
      (under-each #(on-server (twice %) :invoice/note))
      => {:saved "from server" :unsaved "from trigger" :original "from server"}
      "THEN the form has no unsaved changes, under either answer, because the trigger sets the same note again"
      (under-each #(unsaved-changes? (twice %))) => {:saved false :unsaved false :original false})))

(specification "CLAIM 5, DIFFERS: GIVEN the user saved, WHEN they change only the total again and save"
  (assertions
    "THEN the save contains the note too, but only under UNSAVED"
    (under-each #(-> (edited-and-saved % NoteForm) (edit! :invoice/total "30") (save!) :saves deref last))
    => {:saved    {:invoice/total "30"}
        :unsaved  {:invoice/total "30" :invoice/note "from trigger"}
        :original {:invoice/total "30"}}))

(specification "CLAIM 6, CONTROL: GIVEN the user saved once, WHEN the form loads again from the server"
  (assertions
    "THEN the trigger's note is gone, under either answer"
    (mapv #(on-screen (reload! (edited-and-saved % NoteForm)) :invoice/note) [:saved :unsaved])
    => ["from server" "from server"]))

(specification "CLAIM 7, DIFFERS: GIVEN the user saved, WHEN they press undo"
  (assertions
    "THEN the trigger's note is undone only under UNSAVED"
    (under-each #(on-screen (undo! (edited-and-saved % NoteForm)) :invoice/note))
    => {:saved "from trigger" :unsaved "from server" :original "from trigger"}
    "THEN the saved total stays, under either answer"
    (under-each #(on-screen (undo! (edited-and-saved % NoteForm)) :invoice/total))
    => {:saved "20" :unsaved "20" :original "20"}))

(specification "CLAIM 8, DIFFERS: GIVEN a trigger that sets a new note after each save, WHEN the user saves three times"
  (let [after-each-save (fn [answer]
                          (let [env (edited-and-saved answer CountingForm)]
                            [(unsaved-changes? env)
                             (unsaved-changes? (save! env))
                             (unsaved-changes? (save! env))]))]
    (assertions
      "THEN under UNSAVED the form has unsaved changes after every save, so the user can't get rid of them by saving"
      (under-each after-each-save)
      => {:saved [false false false] :unsaved [true true true] :original [false false false]})))

(specification "CLAIM 9, CONTROL: GIVEN a trigger that changes the note and marks the form as saved itself"
  (assertions
    "WHEN the user saves, THEN the form has no unsaved changes, so under UNSAVED an app can choose SAVED for itself"
    (mapv #(unsaved-changes? (edited-and-saved % MarksItselfSavedForm)) [:saved :unsaved]) => [false false]))

(specification "CLAIM 10, CONTROL: GIVEN a trigger that changes the note by sending the form a normal edit event"
  (let [once  #(edited-and-saved % EditsLikeAUserForm)
        twice #(save! (once %))]
    (assertions
      "WHEN the user saves, THEN the form has unsaved changes, so under SAVED an app can choose UNSAVED for itself"
      (mapv #(unsaved-changes? (once %)) [:saved :unsaved]) => [true true]
      "WHEN the user saves again, THEN the server gets the note"
      (mapv #(on-server (twice %) :invoice/note) [:saved :unsaved]) => ["from trigger" "from trigger"])))
