(ns without-browser
  "The story without a browser. Usage: without_browser.clj <fake|real> <output file>.
   `fake`: a server made of a map, which answers at once (a fast unit test). `real`: the demo's own web server over HTTP,
   with its Datomic database. Everything else is the same: forms, charts, routing, and what is recorded."
  (:require
   [clojure.string :as str]
   [com.example.proof-db :as db]
   [com.example.test-server :refer [*test-port* with-test-system]]
   [com.example.ui.proof-forms :refer [MessageForm TidyForm]]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.fulcro.networking.http-kit-driver :as hd]
   [com.fulcrologic.fulcro.networking.http-remote :as net]
   [com.fulcrologic.rad.attributes :as attr]
   [com.fulcrologic.rad.form :as rad-form]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [edn-query-language.core :as eql]
   [taoensso.timbre :as log]))

(defsc Routes [this props]
  {:query [:ui/x] :preserve-dynamic-query? true :initial-state {} :ident (fn [] [:component/id ::Routes])})
(defsc Root [this props] {:query [{:ui/routes (comp/get-query Routes)}] :initial-state {:ui/routes {}}})
(defsc Home [this props] {:query [:ui/x] :initial-state {} :ident (fn [] [:component/id ::Home])})

(def routing
  (statechart {:initial :state/route-root}
    (scr/routing-regions
      (scr/routes {:id :state/root :routing/root ::Routes}
        (scr/rstate {:route/target ::Home})
        (form/form-route-state {:route/target TidyForm})
        (form/form-route-state {:route/target MessageForm})))))

(def ident [:account/id db/sally])

;; ----- The fake server: a name, and answers to exactly the two kinds of request that the story sends -----
(def fake-name (atom nil))
(defn fake-remote []
  {:transmit!
   (fn [_ {::txn/keys [ast result-handler]}]
     (let [answer (fn [{:keys [type key params dispatch-key]}]
                    (cond
                      (= type :call) (do (assert (str/ends-with? (name dispatch-key) "save-form") dispatch-key)
                                         ;; A save without changes stores nothing, as on the real server.
                                       (when-let [change (get-in params [::rad-form/delta ident :account/name])]
                                         (reset! fake-name (:after change)))
                                       [dispatch-key {:account/id db/sally :account/name @fake-name}])
                      (= key ident) [key {:account/id db/sally :account/name @fake-name}]
                      :else (throw (ex-info "The story sends nothing else" {:key key}))))]
       (result-handler {:status-code 200                                                                     :transaction (eql/ast->query ast)
                        :body        (into {} (map answer) (if (= :root (:type ast)) (:children ast) [ast]))})))})

(defn real-remote []
  (net/fulcro-http-remote {:url                (str "http://localhost:" *test-port* "/api") :http-driver (hd/make-http-kit-driver)
                           :request-middleware (net/wrap-fulcro-request)}))

(defn settle!
  "Waits until nothing has changed for a while and no request is open."
  [app]
  (loop [seen (app/current-state app) quiet 0 tries 0]
    (h/render-frame! app)
    (Thread/sleep 25)
    (let [now (app/current-state app) same? (= now seen)]
      (cond (and same? (>= quiet 12) (empty? (::app/active-remotes now))) app
        (> tries 1200) (throw (ex-info "The app never settled" {}))
        :else (recur now (if same? (inc quiet) 0) (inc tries))))))

(defn open
  "Opens Sally's form in a new app, as a page load does."
  [kind Form]
  (let [app (h/build-test-app {:root-class Root :remotes {:remote (if (= kind "fake") (fake-remote) (real-remote))}})]
    (rad-app/install-statecharts! app {:event-loop? true})
    (app/mount! app Root :app)
    (rad-app/start-routing! app routing)
    (settle! app)
    (scr/route-to! app (comp/class->registry-key Form) {:id db/sally})
    (settle! app)))

(defn run-story [kind]
  (let [stored  (if (= kind "fake") #(deref fake-name) db/stored-name)
        reset   (if (= kind "fake") #(reset! fake-name "Sally") db/reset-sally!)
        rows    (atom [])
        props   (fn [app Form] (fns/ui->props (app/current-state app) Form ident))
        look    (fn [arm step app Form]
                  (swap! rows conj [arm step (:account/name (props app Form)) (if (fs/dirty? (props app Form)) "yes" "no") (stored)]))
        send!   (fn [app event data] (scf/send! app (form/resolve-form-session-id app ident) event data) (settle! app))
        type!   (fn [app Form v] (send! app :event/attribute-changed {::attr/qualified-key :account/name                   :form-ident ident :value v
                                                                      :form-key            (comp/class->registry-key Form)}))
        save!   (fn [app] (send! app :event/save {}))
        leave   (fn [arm app] (scr/route-to! app ::Home {}) (settle! app)
                  (swap! rows conj [arm "leave" (if (scr/route-denied? app) "refused" "allowed")]))]
    (doseq [[arm Form typed] [["message" MessageForm "Sally Ann"] ["tidy" TidyForm "  Sally Ann "]]]
      (reset)
      (let [app (open kind Form)]
        (look arm "opened" app Form)
        (type! app Form typed) (save! app) (look arm "saved" app Form)
        (save! app) (look arm "saved again" app Form)
        (look arm "reloaded" (open kind Form) Form))
      (reset)
      (let [app (open kind Form)] (type! app Form typed) (save! app) (leave arm app)))
    ;; Known to be unsaved, on every version: the user types and does not click Save.
    (reset)
    (let [app (open kind TidyForm)]
      (type! app TidyForm "Sara") (look "not saved" "typed" app TidyForm) (leave "not saved" app))
    @rows))

(let [[kind out] *command-line-args*]
  (log/set-min-level! :error)
  (spit out (str/join (map #(str (pr-str %) "\n")
                        (if (= kind "fake") (run-story kind)
                          (let [r (atom nil)] ((with-test-system) #(reset! r (run-story kind))) @r)))))
  (print (slurp out)) (flush)
  (shutdown-agents) (System/exit 0))
