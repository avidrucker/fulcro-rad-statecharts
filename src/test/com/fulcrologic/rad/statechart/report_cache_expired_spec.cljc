(ns com.fulcrologic.rad.statechart.report-cache-expired-spec
  "`ro/load-cache-expired?` decides whether a report's cache has expired whenever it returns a non-nil value."
  (:require
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [fulcro-spec.core :refer [=> assertions specification]]))

(defattr item-id :item/id :string {ao/identity? true})

(defn expired?
  "Is the cache expired, when `load-cache-expired?` returns `answer` and the cache is stale (never loaded) or fresh?"
  [k answer stale?]
  (let [Report (report/report k
                 {ro/columns             [item-id]
                  ro/row-pk              item-id
                  ro/source-attribute    :all/items
                  ro/load-cache-seconds  100000
                  ro/load-cache-expired? (fn [_env _looks-stale?] answer)})]
    (report/cache-expired? {}
      {:fulcro/actors      {:actor/report (scf/actor Report)}
       :fulcro/state-map   {}
       :last-load-time     (when-not stale? #?(:clj (System/currentTimeMillis) :cljs (js/Date.now)))
       :raw-items-in-table 0}
      nil nil)))

(specification "ro/load-cache-expired?"
  (assertions
    "true expires a fresh cache"
    (expired? ::ReturnsTrue true false) => true
    "false keeps a stale cache"
    (expired? ::ReturnsFalse false true) => false
    "nil leaves the decision to the default rule: stale"
    (expired? ::ReturnsNilStale nil true) => true
    "nil leaves the decision to the default rule: fresh"
    (expired? ::ReturnsNilFresh nil false) => false))
