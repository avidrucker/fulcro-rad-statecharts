(ns com.example.model.question
  "Added for the question pictures, not part of Tony's demo: made-up rows for the reports, and tasks with a note."
  (:require
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.wsscode.pathom.connect :as pc]))

;; A report that shows when the server sent its rows.
(defattr tick-id :tick/id :string {ao/identity? true})
(defattr tick-time :tick/time :string {ao/identities #{:tick/id}})
(defattr ticks :tick/all :ref
  {ao/target    :tick/id
   ::pc/output  [{:tick/all [:tick/id :tick/time]}]
   ::pc/resolve (fn [_ _]
                  #?(:clj {:tick/all [{:tick/id "tick" :tick/time (.format (java.text.SimpleDateFormat. "HH:mm:ss") (java.util.Date.))}]}))})

;; Bills with a status.
(defattr bill-id :bill/id :string {ao/identity? true})
(defattr bill-name :bill/name :string {ao/identities #{:bill/id}})

(def bills
  (vec (for [status ["open" "paid"] n (range 1 5)]
         {:bill/id (str status "-" n) :bill/name (str status " bill " n) :status status})))

(defn matching [{:keys [status paged-status]}]
  (into [] (comp (filter #(or (contains? #{nil "" "all"} (or paged-status status)) (= (or paged-status status) (:status %)))) (map #(dissoc % :status))) bills))

(defattr all-bills :bill/all :ref
  {ao/target    :bill/id
   ::pc/output  [{:bill/all [:bill/id :bill/name]}]
   ::pc/resolve (fn [{:keys [query-params]} _] {:bill/all (matching query-params)})})

;; Issue 12: invoices with a status.
(defattr bill12-id :bill12/id :string {ao/identity? true})
(defattr bill12-name :bill12/name :string {ao/identities #{:bill12/id}})
(defattr all-bills12 :bill12/all :ref
  {ao/target    :bill12/id
   ::pc/output  [{:bill12/all [:bill12/id :bill12/name]}]
   ::pc/resolve (fn [{:keys [query-params]} _]
                  {:bill12/all (vec (for [status ["late" "paid" "new"] n (range 1 4)
                                          :when (contains? #{nil "" "all" status} (:status query-params))]
                                      {:bill12/id (str status "-" n) :bill12/name (str status " invoice " n)}))})})

(defattr paged-bills :bill/paged :ref
  {ao/target    :bill/id
   ::pc/output  [{:bill/paged [:total {:results [:bill/id :bill/name]}]}]
   ::pc/resolve (fn [{:keys [query-params]} _]
                  (let [{:keys [limit offset]} (:indexed-access/options query-params)
                        rows (matching query-params)]
                    {:bill/paged {:total (count rows) :results (vec (take limit (drop offset rows)))}}))})

;; A record with a note.
(defattr task-id :task/id :string {ao/identity? true ao/schema :production})
(defattr task-name :task/name :string {ao/identities #{:task/id} ao/schema :production})
(defattr task-note :task/note :string {ao/identities #{:task/id} ao/schema :production})

(def attributes [tick-id tick-time ticks bill-id bill-name all-bills paged-bills task-id task-name task-note
                 bill12-id bill12-name all-bills12])
