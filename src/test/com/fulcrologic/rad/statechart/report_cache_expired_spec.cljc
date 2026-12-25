(ns com.fulcrologic.rad.statechart.report-cache-expired-spec
  "`ro/load-cache-expired?` decides whether a report loads again when the user comes back to it. Its docstring says that
   any non-nil answer is used.

   CONTROL cases pass with or without the bug. PROVE cases fail when an answer of `false` is ignored.

   Real chart, expressions and Fulcro state. The server and the clock are faked, so nothing depends on timing."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.type-support.date-time :as dt]
   [fulcro-spec.core :refer [=> assertions component specification]]))

(defattr item-id :item/id :string {ao/identity? true})

(def answer "What the report's `ro/load-cache-expired?` returns." (atom nil))
(def asked "The `cache-looks-stale?` arguments it was called with." (atom []))

(def base-options
  {ro/columns            [item-id]
   ro/row-pk             item-id
   ro/source-attribute   :all/items
   ro/run-on-mount?      true
   ro/load-cache-seconds 60})

(def PlainReport (report/report ::PlainReport base-options))

(def DecidingReport
  (report/report ::DecidingReport
    (assoc base-options ro/load-cache-expired? (fn [_env looks-stale?] (swap! asked conj looks-stale?) @answer))))

(defn- at-second [s] #?(:clj (java.util.Date. (long (* 1000 s))) :cljs (js/Date. (* 1000 s))))

(defn come-back
  "Loads `Report` at second 1,000 with row \"old\", then enters it again. The server now has row \"new\". Options:

   * `:after-seconds` - how much later the report is entered again. The cache lasts 60 seconds.
   * `:another-item?` - whether the app has got another item meanwhile, which also makes the cache look stale."
  [Report {:keys [after-seconds another-item?]}]
  (let [now      (atom 1000)
        requests (atom [])
        app      (stx/with-synchronous-transactions
                   (rad-app/fulcro-rad-app
                     {:remotes {:remote {:transmit! (fn [_ send-node] (swap! requests conj send-node))}}}))
        reply!   (fn [n id]
                   ((::txn/result-handler (nth @requests n)) {:status-code 200 :body {:all/items [{:item/id id}]}}))]
    (reset! asked [])
    (with-redefs [dt/now (fn [] (at-second @now))]
      (rad-app/install-statecharts! app {:event-loop? :immediate})
      (report/start-report! app Report)
      (reply! 0 "old")
      (swap! now + after-seconds)
      (when another-item?
        (swap! (::app/state-atom app) assoc-in [:item/id "other"] {:item/id "other"}))
      (report/start-report! app Report)
      (let [loads (count @requests)]
        (when (= 2 loads) (reply! 1 "new"))
        {:loads loads
         :rows  (mapv second (get-in (app/current-state app) (conj (comp/get-ident Report {}) :ui/current-rows)))}))))

(def reloaded {:loads 2 :rows ["new"]})
(def kept {:loads 1 :rows ["old"]})

(def fresh {:after-seconds 10})
(def too-old {:after-seconds 61})
(def changed {:after-seconds 10 :another-item? true})

(defn come-back-answering [a options]
  (reset! answer a)
  (come-back DecidingReport options))

(specification "Coming back to a report without ro/load-cache-expired?"
  (component "CONTROL: the default rule"
    (assertions
      "keeps a fresh cache"
      (come-back PlainReport fresh) => kept
      "loads again when the cache is too old"
      (come-back PlainReport too-old) => reloaded
      "loads again when the number of items changed"
      (come-back PlainReport changed) => reloaded)))

(specification "Coming back to a report whose ro/load-cache-expired? answers nil or true"
  (component "CONTROL: nil leaves the decision to the default rule"
    (assertions
      "fresh" (come-back-answering nil fresh) => kept
      "too old" (come-back-answering nil too-old) => reloaded
      "number of items changed" (come-back-answering nil changed) => reloaded))
  (component "CONTROL: true loads again"
    (assertions
      "fresh" (come-back-answering true fresh) => reloaded
      "too old" (come-back-answering true too-old) => reloaded
      "number of items changed" (come-back-answering true changed) => reloaded)))

(specification "Coming back to a report whose ro/load-cache-expired? answers false"
  (component "CONTROL: the cache is fresh, so the default rule agrees"
    (assertions
      "keeps the cache" (come-back-answering false fresh) => kept))
  (component "PROVE: the default rule disagrees"
    (assertions
      "keeps a cache that is too old" (come-back-answering false too-old) => kept
      "keeps the cache when the number of items changed" (come-back-answering false changed) => kept)))

(specification "What ro/load-cache-expired? is told"
  (component "CONTROL"
    (assertions
      "false for a fresh cache"
      (do (come-back-answering nil fresh) @asked) => [false]
      "true for a cache that is too old"
      (do (come-back-answering nil too-old) @asked) => [true]
      "true when the number of items changed"
      (do (come-back-answering nil changed) @asked) => [true])))
