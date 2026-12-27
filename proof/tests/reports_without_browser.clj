(ns reports-without-browser
  "The stories in reports.json, without a browser. Usage: reports_without_browser.clj <fake|real> <output file>.
   Runs the demo's own page. The screen is read from what the page draws, and the filter and the buttons are used
   through it. `fake` and `real` are as in without_browser.clj."
  (:require
   [clojure.data.json :as json]
   [clojure.java.io :as io]
   [clojure.string :as str]
   [com.example.model.proof :as m]
   [com.example.proof-db :as db]
   [com.example.system :as sys]
   [com.example.test-server :refer [*test-port* with-test-system]]
   [com.example.ui.inventory-report :refer [InventoryReport]]
   [com.example.ui.proof-reports :as reports]
   [com.example.ui.ui :refer [Root]]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.fulcro.headless.hiccup :as hic]
   [com.fulcrologic.fulcro.networking.http-kit-driver :as hd]
   [com.fulcrologic.fulcro.networking.http-remote :as net]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [edn-query-language.core :as eql]
   [taoensso.timbre :as log]))

(def stories (json/read-str (slurp (io/file (.getParentFile (.getParentFile (io/file *file*))) "reports.json"))))

;; ----- The fake server: a list of tickets -----
(def fake-db (atom []))
(defn fake-remote []
  {:transmit!
   (fn [_ {::txn/keys [ast result-handler]}]
     (let [tickets (map (fn [[id n status]] {:ticket/id id :ticket/name n :ticket/status status}) @fake-db)
           answer  (fn [{:keys [key params]}]
                     (case key
                       :ticket/all [key (m/matching tickets params)]
                       :ticket/paged [key (m/one-page tickets params)]
                       :item/all-items [key []] ; the page that the user goes to in between
                       :category/all-categories [key []]
                       (throw (ex-info "The stories ask for nothing else" {:key key}))))]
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

(defn drawn [app kind] (hic/find-all (h/hiccup-frame app) #(= kind (hic/element-attr % :data-rad-type))))
(defn screen
  "What the user sees: the filter, the names in the rows, and the page as \"1 of 2\"."
  [app]
  [(some-> (hic/find-by-id (h/hiccup-frame app) "control-status") (hic/element-attr :value))
   (mapv hic/element-text (drawn app "report-row"))
   (or (some-> (first (drawn app "pagination-info")) hic/element-text (str/replace "Page " "")) "1 of 1")])

(defn run-stories [kind]
  (let [fake? (= kind "fake")
        reset #(if fake? (reset! fake-db (vec %)) (db/reset-tickets! %))
        add   #(if fake? (swap! fake-db conj %) (db/add-tickets! [%]))
        all   #(if fake? (sort @fake-db) (db/tickets))
        rows  (atom [])]
    (doseq [{:strs [id steps] on-screen "screen"} (get stories "stories")]
      (reset (get stories "start"))
      (let [app (h/build-test-app {:root-class Root :remotes {:remote (if fake? (fake-remote) (real-remote))}})]
        (app/mount! app Root :app)
        (sys/start! app {:event-loop? true})
        (settle! app)
        (doseq [{what "do" :strs [text link ticket look]} steps]
          (case what
            "open" (reports/open! app on-screen (or link ""))
            "filter" (hic/invoke-handler! (hic/find-by-id (h/hiccup-frame app) "control-status") :onChange text)
            "next" (hic/click! (first (drawn app "pagination-next")))
            "leave" (scr/route-to! app InventoryReport)
            "add" (add ticket))
          (settle! app)
          (when (= what "leave") (assert (= ["Inventory Report"] (mapv hic/element-text (drawn app "report-title"))) "left the report"))
          (when look (swap! rows conj (-> [id look] (into (screen app)) (conj (all))))))))
    @rows))

(let [[kind out] *command-line-args*
      rows       (do (log/set-min-level! :error)
                   (if (= kind "fake") (run-stories kind)
                     (let [r (atom nil)] ((with-test-system) #(reset! r (run-stories kind))) @r)))]
  (spit out (str/join (map #(str (json/write-str %) "\n") rows)))
  (shutdown-agents) (System/exit 0))
