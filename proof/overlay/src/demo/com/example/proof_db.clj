(ns com.example.proof-db
  "Added for the proof package: reads the demo's Datomic database directly, past the app and its API. `serve!` offers
   the same to the browser test, on a port of its own."
  (:require
   [clojure.data.json :as json]
   [com.example.components.datomic :refer [datomic-connections]]
   [datomic.client.api :as d]
   [org.httpkit.server :as http]))

(def sally #uuid "ffffffff-ffff-ffff-ffff-000000000901")
(defn conn [] (:main datomic-connections))

(defn stored
  "The value of `attribute`, such as \"account/name\"."
  [attribute]
  (let [k (keyword attribute)] (get (d/pull (d/db (conn)) [k] [:account/id sally]) k)))

(defn reset-sally!
  "Puts the customer Sally in the database. `start` is a map from attribute to value."
  [start]
  (d/transact (conn) {:tx-data [(into {:account/id sally :account/email "sally901@example.com" :account/active? true}
                                  (map (fn [[k v]] [(keyword k) v])) start)]})
  true)

(defn tickets
  "All tickets in the database, as [id name status], by id."
  []
  (sort (map (fn [[t]] [(:ticket/id t) (:ticket/name t) (:ticket/status t)])
          (d/q '[:find (pull ?t [:ticket/id :ticket/name :ticket/status]) :where [?t :ticket/id]] (d/db (conn))))))

(defn add-tickets! [rows]
  (d/transact (conn) {:tx-data (mapv (fn [[id n status]] {:ticket/id id :ticket/name n :ticket/status status}) rows)})
  true)

(defn reset-tickets!
  "Leaves only `rows` in the database."
  [rows]
  (when-let [old (seq (tickets))]
    (d/transact (conn) {:tx-data (mapv (fn [[id]] [:db/retractEntity [:ticket/id id]]) old)}))
  (add-tickets! rows))

(defn serve!
  "A POST to /reset, /stored or /dir, with JSON in and out. For the browser test only."
  [port]
  (http/run-server
    (fn [{:keys [uri body]}]
      (let [in (some-> body slurp not-empty json/read-str)]
        {:status 200
         :body   (json/write-str
                   (case uri "/tickets" (tickets) "/add-tickets" (add-tickets! in) "/reset-tickets" (reset-tickets! in)
                     "/reset" (reset-sally! in) "/stored" (stored in) "/dir" (System/getProperty "user.dir")))}))
    {:port port :ip "127.0.0.1"}))
