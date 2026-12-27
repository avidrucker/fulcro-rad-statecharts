(ns com.fulcrologic.rad.statechart.old-route-values-spec
  "RULE: when the user comes back to a screen, only the route values of this visit count. Those of the first visit are
   not used again.

   The example is an invoice report with a status filter. The user first opens it through a link for \"late\" invoices,
   and then chooses \"paid\".

   How to read the specs:

   * CONTROL - works with or without the bug, which shows that the test itself is sound.
   * PROVE - fails with the bug.
   * GUARD - works with the bug, and fails for a fix that ignores too much.

   The charts, routing and Fulcro state are real. The server and the clock are faked. The report loads again on every
   visit, and `:asks-for` is the status that it asks the server for."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.control :as-alias control]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.container :as container]
   [com.fulcrologic.rad.statechart.container-options :as co]
   [com.fulcrologic.rad.statechart.incrementally-loaded-report :as ilr]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.statechart.server-paginated-report :as spr]
   [com.fulcrologic.rad.type-support.date-time :as dt]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions component specification]]))

;; ===== Screens =====

(defattr invoice-id :invoice/id :string {ao/identity? true})

(report/defsc-report Invoices [this props]
  {ro/columns          [invoice-id]
   ro/row-pk           invoice-id
   ro/source-attribute :all/invoices
   ro/run-on-mount?    true
   ro/controls         {:status {:type :string :local? true :default-value "open"}}})

(container/defsc-container Dashboard [this props]
  {co/children {:invoices Invoices}})

(defsc Home [this props]
  {:query [:ui/placeholder] :initial-state {} :ident (fn [] [:component/id ::Home])})

(defsc Routes [this props]
  {:query [:ui/placeholder] :preserve-dynamic-query? true :initial-state {} :ident (fn [] [:component/id ::Routes])})

(defsc Root [this props]
  {:query [{:ui/routes (comp/get-query Routes)}] :initial-state {:ui/routes {}}})

(def routing-chart
  (statechart {:initial :state/route-root}
    (scr/routing-regions
      (scr/routes {:id :state/root :routing/root ::Routes}
        (scr/rstate {:route/target ::Home})
        (report/report-route-state {:route/target ::Invoices})))))

;; ===== Harness =====

(defn new-app []
  (let [pending (atom [])
        app     (stx/with-synchronous-transactions
                  (rad-app/fulcro-rad-app
                    {:remotes {:remote {:transmit! (fn [_ send-node] (swap! pending conj send-node))}}}))]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    (app/set-root! app Root {:initialize-state? true})
    (rad-app/start-routing! app routing-chart)
    {:app app :pending pending :now (atom 1000) :asked (atom nil)}))

(def ways-to-open
  "How an app can open the invoices: a function of the app and the options."
  {:route       (fn [app {:keys [route-params]}] (scr/route-to! app ::Invoices (or route-params {})))
   :start       (fn [app options] (report/start-report! app Invoices options))
   :paginated   (fn [app options] (spr/start-server-paginated-report! app Invoices options))
   :incremental (fn [app options] (ilr/start-incrementally-loaded-report! app Invoices options))
   :container   (fn [app options] (container/start-container! app Dashboard options))})

(defn act!
  "Does `f` a minute later, and lets the server answer."
  [{:keys [app pending now asked]} f]
  (swap! now + 60)
  (with-redefs [dt/now (fn [] #?(:clj (java.util.Date. (long (* 1000 @now))) :cljs (js/Date. (* 1000 @now))))]
    (f app)
    (while (seq @pending)
      (let [{::txn/keys [ast result-handler]} (first @pending)
            {:keys [key params]} (first (:children ast))]
        (swap! pending subvec 1)
        (reset! asked (:status params))
        (result-handler {:status-code 200 :body {key []}})))))

(defn report-ident [way]
  (comp/get-ident Invoices (if (= way :container) {:com.fulcrologic.rad.report/id :invoices} {})))

(defn parameter [{:keys [app]} way k]
  (get-in (app/current-state app) (conj (report-ident way) :ui/parameters k)))

(defn choose! [{:keys [app]} way status]
  (swap! (::app/state-atom app) assoc-in (conj (report-ident way) :ui/parameters :status) status))

(defn come-back
  "The user opens the invoices with `first-options`, chooses \"paid\", goes to the home screen, and comes back with
   `options`."
  [way first-options options]
  (let [env   (new-app)
        open! (ways-to-open way)]
    (act! env #(open! % first-options))
    (let [first-filter (parameter env way :status)]
      (choose! env way "paid")
      (act! env #(scr/route-to! % ::Home))
      (act! env #(open! % options))
      {:first first-filter :now (parameter env way :status) :asks-for @(:asked env)})))

(def late {:route-params {:status "late"}})

;; ===== Specs =====

(specification "CONTROL: GIVEN the user first opened the invoices without a link, WHEN they choose \"paid\" and come back"
  (assertions
    "THEN the filter is still \"paid\", for every way to open them"
    (into {} (map (fn [way] [way (come-back way {} {})])) (keys ways-to-open))
    => (zipmap (keys ways-to-open) (repeat {:first "open" :now "paid" :asks-for "paid"}))))

(specification "CONTROL: GIVEN the user first opened the report by routing to \"late\", WHEN they choose \"paid\" and come back"
  (assertions
    "THEN the filter is still \"paid\""
    (come-back :route late {}) => {:first "late" :now "paid" :asks-for "paid"}))

(specification "PROVE: GIVEN the user first opened the invoices through a link for \"late\", WHEN they choose \"paid\" and come back"
  (let [expected {:first "late" :now "paid" :asks-for "paid"}]
    (component "to a dashboard with the report in it"
      (assertions
        "THEN the filter is still \"paid\""
        (come-back :container late {}) => expected
        (come-back :container late {:route-params {}}) => expected))
    (component "to a report that the app starts itself"
      (assertions
        "THEN the filter of a standard report is still \"paid\""
        (come-back :start late {}) => expected
        "THEN the filter of a server-paginated report is still \"paid\""
        (come-back :paginated late {}) => expected
        "THEN the filter of an incrementally loaded report is still \"paid\""
        (come-back :incremental late {}) => expected))))

(specification "PROVE: GIVEN a dashboard with a report in it, WHEN the user comes back through a new link"
  (assertions
    "THEN the new link sets the filter"
    (come-back :container late {:route-params {:status "new"}}) => {:first "late" :now "new" :asks-for "new"}
    "THEN it also does so if the first visit had no link"
    (come-back :container {} {:route-params {:status "new"}}) => {:first "open" :now "new" :asks-for "new"}))

(specification "PROVE: GIVEN the user first opened a report on page 3, WHEN the app sets its parameters again without a page"
  (let [env  (new-app)
        page :com.fulcrologic.rad.report/current-page]
    (act! env #(report/start-report! % Invoices {:route-params {page 3 :status "late"}}))
    (choose! env :start "paid")
    (act! env #(scf/send! % (report/report-session-id Invoices) :event/set-ui-parameters {}))
    (assertions
      "THEN the page and the filter of the first visit are not used again"
      [(parameter env :start page) (parameter env :start :status)] => [1 "paid"])))

(specification "GUARD: GIVEN a report, WHEN the user comes back through a new link"
  (let [expected {:first "late" :now "new" :asks-for "new"}
        new-link {:route-params {:status "new"}}]
    (assertions
      "THEN the new link sets the filter"
      (come-back :route late new-link) => expected
      (come-back :start late new-link) => expected
      (come-back :paginated late new-link) => expected
      (come-back :incremental late new-link) => expected)))
