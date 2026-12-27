(ns com.example.model.proof
  "Added for the proof package, not part of the library or its demo: tickets with a status, stored in Datomic."
  (:require
   #?@(:clj [[com.fulcrologic.rad.database-adapters.datomic-options :as do]
             [datomic.client.api :as d]])
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.wsscode.pathom.connect :as pc]))

(defattr ticket-id :ticket/id :string {ao/identity? true ao/schema :production})
(defattr ticket-name :ticket/name :string {ao/identities #{:ticket/id} ao/schema :production})
(defattr ticket-status :ticket/status :string {ao/identities #{:ticket/id} ao/schema :production})

(defn matching
  "The tickets with the status in `params`, by id. No status, or \"all\", means every ticket."
  [tickets {:keys [status]}]
  (into [] (filter #(contains? #{nil "" "all" (:ticket/status %)} status)) (sort-by :ticket/id tickets)))

(defn one-page
  "The part of the matching tickets that a server-paginated report asks for."
  [tickets {:indexed-access/keys [options] :as params}]
  (let [{:keys [limit offset]} options, rows (matching tickets params)]
    {:total (count rows) :results (into [] (comp (drop (or offset 0)) (take limit)) rows)}))

#?(:clj
   (defn- in-database [env]
     (map first (d/q '[:find (pull ?t [:ticket/id :ticket/name :ticket/status]) :where [?t :ticket/id]]
                  (deref (get-in env [do/databases :production]))))))

(defattr all-tickets :ticket/all :ref
  {ao/target    :ticket/id
   ::pc/output  [{:ticket/all [:ticket/id :ticket/name :ticket/status]}]
   ::pc/resolve (fn [{:keys [query-params] :as env} _] #?(:clj {:ticket/all (matching (in-database env) query-params)}))})

(defattr paged-tickets :ticket/paged :ref
  {ao/target    :ticket/id
   ::pc/output  [{:ticket/paged [:total {:results [:ticket/id :ticket/name :ticket/status]}]}]
   ::pc/resolve (fn [{:keys [query-params] :as env} _] #?(:clj {:ticket/paged (one-page (in-database env) query-params)}))})

(def attributes [ticket-id ticket-name ticket-status all-tickets paged-tickets])
