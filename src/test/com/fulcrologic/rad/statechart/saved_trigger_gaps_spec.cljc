(ns com.fulcrologic.rad.statechart.saved-trigger-gaps-spec
  "SCRATCH experiment for issue 6, part 2: the cases that the first experiment left out. These are triggers that change
   subforms, forms for new records, and saves that fail.

   Each story runs under both answers of the switch, and on the original form of fulcro-rad 1.6.24.

   * CONTROL - both answers give the same result.
   * DIFFERS - the answers give different results.

   The example is an order with a title, an address (a to-one subform) and lines (a to-many subform). The address and
   the lines have a note. The user only ever changes the title. Only the server is faked: it stores what each save
   sends, gives new records an id, and answers with what it has stored."
  (:require
   [clojure.walk :as walk]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tempid :as tempid]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form :as original]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.session :as session]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
   [fulcro-spec.core :refer [=> assertions specification]]))

;; ===== Model =====

(defattr address-id :address/id :string {ao/identity? true})
(defattr address-note :address/note :string {ao/identities #{:address/id}})
(defattr line-id :line/id :string {ao/identity? true})
(defattr line-note :line/note :string {ao/identities #{:line/id}})
(defattr order-id :order/id :string {ao/identity? true})
(defattr title :order/title :string {ao/identities #{:order/id}})
(defattr note :order/note :string {ao/identities #{:order/id}})
(defattr address :order/address :ref {ao/identities #{:order/id} ao/target :address/id ao/cardinality :one})
(defattr lines :order/lines :ref {ao/identities #{:order/id} ao/target :line/id ao/cardinality :many})

(form/defsc-form AddressForm [this props]
  {fo/id address-id fo/attributes [address-note] fo/default-values {:address/note "from user"}})

(form/defsc-form LineForm [this props]
  {fo/id line-id fo/attributes [line-note] fo/default-values {:line/note "from user"}})

(original/defsc-form OriginalAddressForm [this props]
  {fo/id address-id fo/attributes [address-note] fo/default-values {:address/note "from user"}})

(original/defsc-form OriginalLineForm [this props]
  {fo/id line-id fo/attributes [line-note] fo/default-values {:line/note "from user"}})

;; ===== What the triggers change. Each one is a function of the Fulcro state and the ident of the order. =====

(defn no-change [state-map _] state-map)

(defn change-order [state-map order]
  (assoc-in state-map (conj order :order/note) "from trigger"))

(defn change-address [state-map order]
  (assoc-in state-map (conj (get-in state-map (conj order :order/address)) :address/note) "from trigger"))

(defn change-lines [state-map order]
  (reduce (fn [s line] (assoc-in s (conj line :line/note) "from trigger"))
    state-map
    (get-in state-map (conj order :order/lines))))

(defn add-line
  "Adds a third line, as a new record."
  [state-map order]
  (let [line [:line/id (tempid/tempid)]]
    (if (< 2 (count (get-in state-map (conj order :order/lines))))
      state-map
      (-> state-map
        (assoc-in line {:line/id (second line) :line/note "from trigger"})
        (update-in (conj order :order/lines) (fnil conj []) line)
        (fs/add-form-config* LineForm line)))))

(defn remove-first-line [state-map order]
  (update-in state-map (conj order :order/lines) #(if (< 1 (count %)) (vec (rest %)) %)))

(defn change-address-and-mark-saved [state-map order]
  (-> state-map (change-address order) (fs/entity->pristine* order)))

;; The trigger of the forms. A story sets it.
(def ^:dynamic *change* no-change)

;; When true, the trigger also sends the form the event that a user's edit of the order's note sends.
(def ^:dynamic *edit-note?* false)

(defn note-edit [order form-key]
  {::attr/qualified-key :order/note :form-ident order :form-key form-key :value "from trigger"})

(form/defsc-form OrderForm [this props]
  {fo/id             order-id
   fo/attributes     [title note address lines]
   fo/default-values {:order/title "" :order/note "from user" :order/address {} :order/lines [{} {}]}
   fo/subforms       {:order/address {fo/ui AddressForm} :order/lines {fo/ui LineForm}}
   sfo/triggers      {:saved (fn [{:fulcro/keys [app]} {:keys [_sessionid]} ident]
                               (when *edit-note?*
                                 (scf/send! app _sessionid :event/attribute-changed (note-edit ident ::OrderForm)))
                               [(fops/apply-action *change* ident)])}})

(original/defsc-form OriginalOrderForm [this props]
  {fo/id             order-id
   fo/attributes     [title note address lines]
   fo/default-values {:order/title "" :order/note "from user" :order/address {} :order/lines [{} {}]}
   fo/subforms       {:order/address {fo/ui OriginalAddressForm} :order/lines {fo/ui OriginalLineForm}}
   fo/triggers       {:saved (fn [env ident]
                               (cond-> (uism/apply-action env *change* ident)
                                 *edit-note?* (uism/trigger ident :event/attribute-changed
                                                (note-edit ident ::OriginalOrderForm))))}})

;; ===== Server =====

(def initial-db
  {[:order/id "o1"]   {:order/id      "o1"
                       :order/title   "old title"
                       :order/note    "from user"
                       :order/address [:address/id "a1"]
                       :order/lines   [[:line/id "l1"] [:line/id "l2"]]}
   [:address/id "a1"] {:address/id "a1" :address/note "from user"}
   [:line/id "l1"]    {:line/id "l1" :line/note "from user"}
   [:line/id "l2"]    {:line/id "l2" :line/note "from user"}})

(defn ident? [db v] (and (vector? v) (= 2 (count v)) (contains? db v)))

(defn tree
  "The entity at `ident` in `db`, with its children in place."
  [db ident]
  (update-vals (get db ident)
    (fn [v]
      (cond
        (ident? db v) (tree db v)
        (vector? v) (mapv #(tree db %) v)
        :else v))))

(defn store
  "Stores a save's delta. Returns the new db, and the ids given to new records."
  [db delta]
  (let [tempids (into {} (map-indexed (fn [n id] [id (str "new-" (+ n (count db)))]))
                  (sort-by str (filter tempid/tempid? (map second (keys delta)))))]
    [(reduce-kv (fn [db [id-key id :as ident] fields]
                  (update db ident merge {id-key id} (update-vals fields :after)))
       db
       (walk/postwalk #(if (tempid/tempid? %) (get tempids % %) %) delta))
     tempids]))

;; ===== Harness =====

(defn new-env [answer change]
  {:answer  answer
   :change  change
   :db      (atom initial-db)
   :saves   (atom [])
   :pending (atom [])
   :fail?   (atom false)
   :order   (atom nil)
   :session (atom nil)
   :Form    (if (= answer :original) OriginalOrderForm OrderForm)})

(defn with-app [{:keys [pending] :as env}]
  (let [app (stx/with-synchronous-transactions
              (rad-app/fulcro-rad-app
                {:remotes {:remote {:transmit! (fn [_ send-node] (swap! pending conj send-node))}}}))]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    (assoc env :app app)))

(defn answer-requests! [{:keys [db saves pending order fail?]}]
  (while (seq @pending)
    (let [{::txn/keys [ast result-handler]} (first @pending)
          {:keys [type key dispatch-key params]} (first (:children ast))]
      (swap! pending subvec 1)
      (cond
        (not= :call type) (result-handler {:status-code 200 :body {key (tree @db key)}})
        @fail? (result-handler {:status-code 500 :body {}})
        :else (let [delta (::original/delta params)
                    [new-db tempids] (store @db delta)
                    [id-key id] @order]
                (swap! saves conj delta)
                (reset! db new-db)
                (reset! order [id-key (get tempids id id)])
                (result-handler {:status-code 200
                                 :body        {dispatch-key (assoc (tree new-db @order) :tempids tempids)}}))))))

(defn act! [{:keys [answer change] :as env} f]
  (binding [*change*                      change
            form/*saved-trigger-changes* (if (= answer :original) form/*saved-trigger-changes* answer)]
    (f)
    (answer-requests! env))
  env)

(defn open! [{:keys [app answer order session Form] :as env} id]
  (reset! order [:order/id id])
  (reset! session (session/ident->session-id [:order/id id]))
  (act! env #(if (= answer :original)
               (original/start-form! app id Form)
               (form/start-form! app id Form))))

(defn send! [{:keys [app answer order session] :as env} event data]
  (act! env #(if (= answer :original)
               (uism/trigger! app @order event data)
               (scf/send! app @session event data))))

(defn type-title! [{:keys [Form order] :as env} value]
  (send! env :event/attribute-changed {::attr/qualified-key :order/title
                                       :form-ident          @order
                                       :form-key            (comp/class->registry-key Form)
                                       :value               value}))

(defn save! [env] (send! env :event/save {}))
(defn reload! [env] (send! env :event/reload {}))
(defn undo! [env] (send! env :event/reset {}))

(defn unsaved-changes? [{:keys [app Form order]}]
  (fs/dirty? (fns/ui->props (app/current-state app) Form @order)))

(defn notes
  "The notes of an order tree: its own, its address's, and those of its lines."
  [{:order/keys [note address lines]}]
  [note (:address/note address) (mapv :line/note lines)])

(defn on-screen [{:keys [app Form order]}] (notes (fns/ui->props (app/current-state app) Form @order)))
(defn on-server [{:keys [db order]}] (notes (tree @db @order)))

(defn saved-once
  "The user opens order o1, or a new order if `new?`, types a title and saves."
  [answer change new?]
  (-> (with-app (new-env answer change))
    (open! (if new? (tempid/tempid) "o1"))
    (type-title! "new title")
    (save!)))

(defn under-each [f] {:saved (f :saved) :unsaved (f :unsaved) :original (f :original)})

(defn story
  "What happens in the story of `saved-once`, and then with an undo, or with a second save."
  [change new?]
  (fn [answer]
    (let [env   (saved-once answer change new?)
          first {:screen (on-screen env) :unsaved? (unsaved-changes? env) :server (on-server env)}]
      (assoc first
        :screen-after-undo (on-screen (undo! (saved-once answer change new?)))
        :server-after-2nd-save (on-server (save! env))))))

;; ===== Specs =====

(def user "from user")
(def trig "from trigger")
(def as-typed [user user [user user]])

(defn kept
  "The story when the trigger's change counts as saved. `changed` are the notes after that change."
  [changed]
  {:screen changed :unsaved? false :server as-typed :screen-after-undo changed :server-after-2nd-save as-typed})

(defn waiting
  "The story when the trigger's change counts as unsaved."
  [changed]
  {:screen changed :unsaved? true :server as-typed :screen-after-undo as-typed :server-after-2nd-save changed})

(defn differs [changed] {:saved (kept changed) :unsaved (waiting changed) :original (kept changed)})

(specification "CONTROL: GIVEN a trigger that changes nothing, WHEN the user saves an order"
  (assertions
    "THEN an existing order has no unsaved changes, under both answers"
    (under-each (story no-change false)) => {:saved (kept as-typed) :unsaved (kept as-typed) :original (kept as-typed)}
    "THEN a new order has none either"
    (under-each (story no-change true)) => {:saved (kept as-typed) :unsaved (kept as-typed) :original (kept as-typed)}))

(specification "DIFFERS: GIVEN the trigger changes the order itself, WHEN the user saves"
  (assertions
    "THEN for a new order, the change is unsaved only under UNSAVED"
    (under-each (story change-order true)) => (differs [trig user [user user]])))

(specification "DIFFERS: GIVEN the trigger changes the address, a to-one subform, WHEN the user saves"
  (assertions
    "THEN for an existing order, the change is unsaved only under UNSAVED"
    (under-each (story change-address false)) => (differs [user trig [user user]])
    "THEN for a new order, the same"
    (under-each (story change-address true)) => (differs [user trig [user user]])))

(specification "DIFFERS: GIVEN the trigger changes every line, a to-many subform, WHEN the user saves"
  (assertions
    "THEN for an existing order, the changes are unsaved only under UNSAVED"
    (under-each (story change-lines false)) => (differs [user user [trig trig]])
    "THEN for a new order, the same"
    (under-each (story change-lines true)) => (differs [user user [trig trig]])))

(specification "DIFFERS: GIVEN the trigger removes a line, WHEN the user saves"
  (assertions
    "THEN for an existing order, the removal is unsaved only under UNSAVED"
    (under-each (story remove-first-line false)) => (differs [user user [user]])
    "THEN for a new order, the same"
    (under-each (story remove-first-line true)) => (differs [user user [user]])))

(specification "EXCEPTION: GIVEN the trigger adds a line that is a new record, WHEN the user saves"
  (let [added   [user user [user user trig]]
        pick    #(select-keys % [:unsaved? :server :server-after-2nd-save])
        same    {:unsaved? true :server as-typed :server-after-2nd-save added}
        results (fn [new?] (under-each (story add-line new?)))]
    (assertions
      "THEN the form has unsaved changes even under SAVED, and the next save sends the line"
      (update-vals (results false) pick) => {:saved same :unsaved same :original same}
      "THEN for a new order, the same"
      (update-vals (results true) pick) => {:saved same :unsaved same :original same}
      "THEN undo removes the line only under UNSAVED"
      (update-vals (results false) :screen-after-undo) => {:saved added :unsaved as-typed :original added})))

(defn failed-then-saved
  "The server refuses the first save. Then the user saves again, and it works."
  [new?]
  (fn [answer]
    (let [env   (doto (with-app (new-env answer change-address))
                  (open! (if new? (tempid/tempid) "o1"))
                  (type-title! "new title"))
          _     (reset! (:fail? env) true)
          _     (save! env)
          first {:screen (on-screen env) :unsaved? (unsaved-changes? env)}]
      (reset! (:fail? env) false)
      (save! env)
      {:refused first
       :retried {:screen (on-screen env)                                :unsaved? (unsaved-changes? env)
                 :title  (:order/title (tree @(:db env) @(:order env)))}})))

(specification "GIVEN the trigger changes the address, WHEN the server refuses the first save and accepts the second"
  (let [refused  {:screen as-typed :unsaved? true}
        retried  (fn [unsaved?] {:screen [user trig [user user]] :unsaved? unsaved? :title "new title"})
        expected {:saved    {:refused refused :retried (retried false)}
                  :unsaved  {:refused refused :retried (retried true)}
                  :original {:refused refused :retried (retried false)}}]
    (assertions
      "THEN after the refusal the user's changes are still unsaved and the trigger did not run, under both answers"
      (under-each (failed-then-saved false)) => expected
      "THEN for a new order, the same"
      (under-each (failed-then-saved true)) => expected)))

(specification "CONTROL: the comparisons with the original that the first experiment left out"
  (assertions
    "WHEN the form loads again after a save, THEN the trigger's change is gone"
    (under-each #(on-screen (reload! (saved-once % change-address false))))
    => {:saved as-typed :unsaved as-typed :original as-typed}
    "GIVEN the trigger marks the form as saved itself, THEN there are no unsaved changes, so UNSAVED can opt in to SAVED"
    (under-each #(unsaved-changes? (saved-once % change-address-and-mark-saved false)))
    => {:saved false :unsaved false :original false}
    "GIVEN the trigger sends a normal edit event, THEN there are unsaved changes, so SAVED can opt in to UNSAVED"
    (binding [*edit-note?* true] (under-each #(unsaved-changes? (saved-once % no-change false))))
    => {:saved true :unsaved true :original true}
    "AND the next save sends that edit"
    (binding [*edit-note?* true] (under-each #(on-server (save! (saved-once % no-change false)))))
    => {:saved [trig user [user user]] :unsaved [trig user [user user]] :original [trig user [user user]]}))
