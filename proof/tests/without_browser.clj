(ns without-browser
  "The stories in stories.json, without a browser. Usage: without_browser.clj <fake|real> <output file>.
   `fake`: a server made of a map, which answers at once (a fast unit test). `real`: the demo's own web server over HTTP,
   with its Datomic database. Everything else is the same: forms, charts, routing, and what is recorded."
  (:require
   [clojure.data.json :as json]
   [clojure.java.io :as io]
   [clojure.string :as str]
   [com.example.proof-db :as db]
   [com.example.test-server :refer [*test-port* with-test-system]]
   [com.example.ui.proof-forms :refer [after-save chosen CustomerForm]]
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
        (form/form-route-state {:route/target CustomerForm})))))

;; ----- The stories, as data -----
(def stories (json/read-str (slurp (io/file (.getParentFile (.getParentFile (io/file *file*))) "stories.json"))))
(def attribute (get stories "fields"))
(def field-names (keys attribute))
(def start (into {} (map (fn [[f v]] [(attribute f) v])) (get stories "start")))
(def ident [:account/id db/sally])

;; ----- The fake server: a map, and answers to exactly the two kinds of request that the stories send -----
(def fake-db (atom nil))
(defn fake-remote []
  {:transmit!
   (fn [_ {::txn/keys [ast result-handler]}]
     (let [customer #(assoc @fake-db :account/id db/sally)
           answer   (fn [{:keys [type key params dispatch-key]}]
                      (cond
                        (= type :call) (do (assert (str/ends-with? (name dispatch-key) "save-form") dispatch-key)
                                         ;; Stores what changed. A save without changes stores nothing, as on the real server.
                                         (swap! fake-db merge (update-vals (get-in params [::rad-form/delta ident]) :after))
                                         [dispatch-key (customer)])
                        (= key ident) [key (customer)]
                        :else (throw (ex-info "The stories send nothing else" {:key key}))))]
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

(defn run-stories
  "Runs every story. A row is [story, step, field, on the screen, unsaved?, stored], or [story, \"leave\", result]."
  [kind]
  (let [stored #(if (= kind "fake") (get @fake-db (keyword %)) (db/stored %))
        reset  #(if (= kind "fake") (reset! fake-db (update-keys start keyword)) (db/reset-sally! start))
        props  (fn [app] (fns/ui->props (app/current-state app) CustomerForm ident))
        send!  (fn [app event data] (scf/send! app (form/resolve-form-session-id app ident) event data) (settle! app))
        rows   (atom [])]
    (doseq [{:strs [id after_save runs]} (get stories "stories"), steps runs]
      (assert (contains? after-save after_save) after_save)
      (reset! chosen after_save)
      (reset)
      (reduce
        (fn [app {what "do" field "type" :strs [text look]}]
          (let [app (cond
                      field (send! app :event/attribute-changed {::attr/qualified-key (keyword (attribute field))             :form-ident ident
                                                                 :value               text
                                                                 :form-key            (comp/class->registry-key CustomerForm)})
                      (= what "save") (send! app :event/save {})
                      (= what "reload") (open kind CustomerForm)
                      (= what "leave") (do (scr/route-to! app ::Home {}) (settle! app)
                                         (swap! rows conj [id "leave" (if (scr/route-denied? app) "refused" "allowed")])
                                         app))]
            (when look
              (doseq [f field-names]
                (swap! rows conj [id look f (get (props app) (keyword (attribute f))) (if (fs/dirty? (props app)) "yes" "no")
                                  (stored (attribute f))])))
            app))
        (open kind CustomerForm) steps))
    @rows))

(let [[kind out] *command-line-args*
      rows       (do (log/set-min-level! :error)
                   (if (= kind "fake") (run-stories kind)
                     (let [r (atom nil)] ((with-test-system) #(reset! r (run-stories kind))) @r)))]
  (spit out (str/join (map #(str (json/write-str %) "\n") rows)))
  (shutdown-agents) (System/exit 0))
