(ns com.example.proof-db
  "Added for the proof package: reads the demo's Datomic database directly, past the app and its API. `serve!` offers
   the same to the browser test, on a port of its own."
  (:require
   [com.example.components.datomic :refer [datomic-connections]]
   [datomic.client.api :as d]
   [org.httpkit.server :as http]))

(def sally #uuid "ffffffff-ffff-ffff-ffff-000000000901")
(defn conn [] (:main datomic-connections))

(defn stored-name [] (:account/name (d/pull (d/db (conn)) [:account/name] [:account/id sally])))

(defn reset-sally!
  "Puts the customer Sally in the database, as she is at the start of the story."
  []
  (d/transact (conn) {:tx-data [{:account/id      sally :account/name          "Sally"    :account/email "sally901@example.com"
                                 :account/active? true  :password/hashed-value "old-pass"}]})
  (stored-name))

(defn serve! [port]
  (http/run-server (fn [{:keys [uri]}] {:status 200 :body (pr-str (case uri "/reset" (reset-sally!) "/name" (stored-name)
                                                                    "/dir" (System/getProperty "user.dir")))})
    {:port port :ip "127.0.0.1"}))
