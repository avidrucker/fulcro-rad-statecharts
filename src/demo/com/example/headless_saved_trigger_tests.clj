(ns com.example.headless-saved-trigger-tests
  "SCRATCH experiment for issue 6, part 3: the same question against a real server. The client talks over HTTP to the
   demo's web server, which stores accounts in Datomic. Nothing is faked, and the statecharts run on their normal,
   asynchronous event loop.

   Each story runs under both answers of the switch, and on the original form of fulcro-rad 1.6.24."
  (:require
   [clojure.string :as str]
   [clojure.test :refer [use-fixtures]]
   [com.example.components.datomic :refer [datomic-connections]]
   [com.example.headless-client :refer [await!]]
   [com.example.model.account :as account]
   [com.example.test-server :refer [*test-port* with-test-system]]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.fulcro.networking.http-kit-driver :as hd]
   [com.fulcrologic.fulcro.networking.http-remote :as net]
   [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form :as original]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [datomic.client.api :as d]
   [fulcro-spec.core :refer [=> assertions specification]]))

(use-fixtures :once (with-test-system))

;; The demo's password is a required field. This is the same field without that rule.
(defattr optional-password :password/hashed-value :string
  {ao/identities #{:account/id} ao/schema :production})

(def change
  "What the app's trigger does after a save: a function of the Fulcro state and the ident of the account."
  (atom nil))

(defn- apply-change [state-map ident] (@change state-map ident))

(form/defsc-form RequiredForm [this props]
  {fo/id         account/id
   fo/attributes [account/name account/password]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action apply-change ident)])}})

(form/defsc-form OptionalForm [this props]
  {fo/id         account/id
   fo/attributes [account/name optional-password]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action apply-change ident)])}})

(original/defsc-form OriginalRequiredForm [this props]
  {fo/id         account/id
   fo/attributes [account/name account/password]
   fo/triggers   {:saved (fn [env ident] (uism/apply-action env apply-change ident))}})

(original/defsc-form OriginalOptionalForm [this props]
  {fo/id         account/id
   fo/attributes [account/name optional-password]
   fo/triggers   {:saved (fn [env ident] (uism/apply-action env apply-change ident))}})

(def originals {RequiredForm OriginalRequiredForm OptionalForm OriginalOptionalForm})

(defn clear-password [state-map ident] (assoc-in state-map (conj ident :password/hashed-value) ""))
(defn tidy-name [state-map ident] (update-in state-map (conj ident :account/name) str/trim))
(defn show-message [state-map ident] (assoc-in state-map (conj ident :ui/message) "Saved!"))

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
        (form/form-route-state {:route/target ::RequiredForm})
        (form/form-route-state {:route/target ::OptionalForm})))))

(defn conn [] (:main datomic-connections))

(defn in-database
  "The name and password of the account in Datomic."
  [ident]
  (let [r (d/pull (d/db (conn)) [:account/name :password/hashed-value] ident)]
    [(:account/name r) (:password/hashed-value r)]))

(defn new-account! []
  (let [id (random-uuid)]
    (d/transact (conn) {:tx-data [{:account/id            id
                                   :account/name          "Sally"
                                   :account/email         (str "sally" id "@example.com")
                                   :account/active?       true
                                   :password/hashed-value "old-pass"}]})
    [:account/id id]))

(defn new-client []
  (let [app (h/build-test-app
              {:root-class Root
               :remotes    {:remote (net/fulcro-http-remote
                                      {:url                (str "http://localhost:" *test-port* "/api")
                                       :http-driver        (hd/make-http-kit-driver)
                                       :request-middleware (net/wrap-fulcro-request)})}})]
    (rad-app/install-statecharts! app {:event-loop? true})
    (app/mount! app Root :app)
    app))

(defn settle!
  "Waits until nothing has changed for half a second."
  [app]
  (loop [seen (app/current-state app) quiet 0 tries 0]
    (h/render-frame! app)
    (Thread/sleep 50)
    (let [now (app/current-state app)]
      (cond
        (and (= now seen) (>= quiet 10) (empty? (::app/active-remotes now))) app
        (> tries 400) (throw (ex-info "The app never settled" {}))
        :else (recur now (if (= now seen) (inc quiet) 0) (inc tries))))))

(defn start-story
  "The user opens the form of a new account in the database. Returns functions for what the user can do and see."
  [answer Form trigger]
  (alter-var-root #'form/*saved-trigger-changes* (constantly (if (= answer :original) :unsaved answer)))
  (reset! change trigger)
  (let [original? (= answer :original)
        Form      (if original? (originals Form) Form)
        app       (new-client)
        ident     (new-account!)
        send!     (fn [event data]
                    (if original?
                      (uism/trigger! app ident event data)
                      (scf/send! app (form/resolve-form-session-id app ident) event data))
                    (settle! app))
        props     #(fns/ui->props (app/current-state app) Form ident)]
    (rad-app/start-routing! app routing-chart)
    (settle! app)
    (if original?
      (original/start-form! app (second ident) Form)
      (scr/route-to! app (comp/class->registry-key Form) {:id (second ident)}))
    (await! app {:description "the account has loaded"} (fn [_] (= "old-pass" (:password/hashed-value (props)))))
    (settle! app)
    {:type!      (fn [k v] (send! :event/attribute-changed {::attr/qualified-key k                               :form-ident ident :value v
                                                            :form-key            (comp/class->registry-key Form)}))
     :save!      (fn [] (send! :event/save {}))
     :look       (fn [] {:screen   ((juxt :account/name :password/hashed-value) (props))
                         :unsaved? (fs/dirty? (props))
                         :database (in-database ident)})
     :can-leave? (fn []
                   (when-not original?
                     (scr/route-to! app ::Home {})
                     (settle! app)
                     (not (scr/route-denied? app))))}))

(defn story
  "The user types `edits` and saves. Then, in one run, tries to leave. In another run, saves again without edits. In a
   third, changes only the name to \"Sara\" and saves."
  [answer Form trigger edits]
  (let [begin (fn [] (let [{:keys [type! save!] :as s} (start-story answer Form trigger)]
                       (doseq [[k v] edits] (type! k v))
                       (save!)
                       s))
        a (begin) b (begin) c (begin)]
    {:after-save    ((:look a))
     :can-leave?    ((:can-leave? a))
     :save-again    (do ((:save! b)) ((:look b)))
     :save-new-name (do ((:type! c) :account/name "Sara") ((:save! c)) ((:look c)))}))

(specification "record"
  (doseq [[label Form trigger edits]
          [["message only" OptionalForm show-message {:password/hashed-value "new-pass"}]
           ["clear, optional password" OptionalForm clear-password {:password/hashed-value "new-pass"}]
           ["clear, required password" RequiredForm clear-password {:password/hashed-value "new-pass"}]
           ["tidy name" OptionalForm tidy-name {:account/name "  Sally Ann "}]]
          answer [:saved :unsaved :original]]
    (println "RESULT" label answer (try (pr-str (story answer Form trigger edits))
                                     (catch Throwable t (str "THREW " (ex-message t) " " (first (.getStackTrace t)))))))
  (assertions "recorded" true => true))
