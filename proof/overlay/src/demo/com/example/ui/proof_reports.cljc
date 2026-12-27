(ns com.example.ui.proof-reports
  "Added for the proof package, not part of the library or its demo: the reports and the dashboard of the stories."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [com.example.model.proof :as m]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.container :as container]
   [com.fulcrologic.rad.statechart.container-options :as co]
   [com.fulcrologic.rad.statechart.control :as control]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.statechart.report-options :as sro]
   [com.fulcrologic.rad.statechart.server-paginated-report :as spr]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]))

(def status-filter
  {:status {:type :string :label "Status" :default-value "all" :onChange (fn [this _] (control/run! this))}})

(report/defsc-report TicketList [this props]
  {ro/title            "Tickets"
   ro/source-attribute :ticket/all
   ro/row-pk           m/ticket-id
   ro/columns          [m/ticket-name]
   ro/column-headings  {:ticket/name "Ticket"}
   ro/run-on-mount?    true
   ro/controls         status-filter})

(report/defsc-report KeptList [this props]
  {ro/title               "Tickets, and the app says: keep the rows"
   ro/source-attribute    :ticket/all
   ro/row-pk              m/ticket-id
   ro/columns             [m/ticket-name]
   ro/column-headings     {:ticket/name "Ticket"}
   ro/run-on-mount?       true
   ro/load-cache-expired? (fn [_env _looks-stale?] false)
   ro/controls            status-filter})

(report/defsc-report PagedList [this props]
  {ro/title            "Tickets, 2 on a page"
   ro/source-attribute :ticket/paged
   ro/row-pk           m/ticket-id
   ro/columns          [m/ticket-name]
   ro/column-headings  {:ticket/name "Ticket"}
   ro/page-size        2
   ro/paginate?        true
   ro/run-on-mount?    true
   ro/controls         {:status {:type :string :label "Status"}}
   sro/statechart      spr/server-paginated-report-statechart})

(def ui-ticket-list (comp/factory TicketList))

(container/defsc-container Dashboard [this {:keys [tickets]}]
  {co/children {:tickets TicketList}}
  (when tickets (ui-ticket-list tickets)))

(def screens {"list" TicketList "kept list" KeptList "paged list" PagedList "dashboard" Dashboard})
(def ui {TicketList ui-ticket-list KeptList (comp/factory KeptList) PagedList (comp/factory PagedList) Dashboard (comp/factory Dashboard)})

(defsc ReportPage [this {:ui/keys [shown list kept paged dashboard]}]
  {:query         [:ui/shown {:ui/list (comp/get-query TicketList)} {:ui/kept (comp/get-query KeptList)}
                   {:ui/paged (comp/get-query PagedList)} {:ui/dashboard (comp/get-query Dashboard)}]
   :ident         (fn [] [:component/id ::ReportPage])
   :initial-state {}}
  (let [props (get {"list" list "kept list" kept "paged list" paged "dashboard" dashboard} shown)]
    (dom/div nil (when props ((ui (screens shown)) props)))))

(defonce chosen (atom {:screen "list" :link ""}))

(defn open!
  "Goes to the page with the `screen` in it. `link` is the status in the link that the user follows, or \"\"."
  [app-ish screen link]
  (let [app    (comp/any->app app-ish)
        Screen (screens screen)
        params (if (= "" link) {} {:status link})]
    (scr/route-to! app `ReportPage)
    (swap! (::app/state-atom app)
      (fn [s]
        (-> s
          (update-in [:component/id ::ReportPage] assoc :ui/shown screen
            ({"list" :ui/list "kept list" :ui/kept "paged list" :ui/paged "dashboard" :ui/dashboard} screen) (comp/get-ident Screen {}))
          ;; The dashboard stores its child under the child's registry key, but queries for it under `:tickets`.
          (cond-> (= screen "dashboard")
            (assoc-in (conj (comp/get-ident Dashboard {}) :tickets) (comp/get-ident TicketList {:com.fulcrologic.rad.report/id :tickets}))))))
    (case screen
      "dashboard" (container/start-container! app Screen {:route-params params})
      "paged list" (spr/start-server-paginated-report! app Screen {:route-params params})
      (report/start-report! app Screen {:route-params params}))))
