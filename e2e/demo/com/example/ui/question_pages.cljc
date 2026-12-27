(ns com.example.ui.question-pages
  "Added for the question pictures, not part of Tony's demo: one screen for each question."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [com.example.model.question :as q]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.fulcro.dom.events :as evt]
   [com.fulcrologic.rad.control :as-alias rad.control]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.container :as container]
   [com.fulcrologic.rad.statechart.container-options :as co]
   [com.fulcrologic.rad.statechart.control :as control]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.rad.statechart.report-options :as sro]
   [com.fulcrologic.rad.statechart.incrementally-loaded-report :as ilr]
   [com.fulcrologic.rad.statechart.server-paginated-report :as spr]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]))

;; PR 33: the app says that the cached rows never expire.
(report/defsc-report CachedReport [this props]
  {ro/title               "Rows from the server"
   ro/source-attribute    :tick/all
   ro/row-pk              q/tick-id
   ro/columns             [q/tick-time]
   ro/column-headings     {:tick/time "Sent at"}
   ro/run-on-mount?       true
   ro/load-cache-expired? (fn [_env _looks-stale?] false)})

;; PR 35: a report whose pages come from the server, one by one.
(report/defsc-report PagedReport [this props]
  {ro/title            "Bills"
   ro/source-attribute :bill/paged
   ro/row-pk           q/bill-id
   ro/columns          [q/bill-name]
   ro/column-headings  {:bill/name "Bill"}
   ro/page-size        2
   ro/paginate?        true
   ro/run-on-mount?    true
   ro/controls         {:paged-status {:type :string :label "Status"}}
   ro/load-options     (fn [_env] {})
   sro/statechart      spr/server-paginated-report-statechart})

;; PR 36: a report with a filter, in a container.
(report/defsc-report BillReport [this props]
  {ro/title            "Bills"
   ro/source-attribute :bill/all
   ro/row-pk           q/bill-id
   ro/columns          [q/bill-name]
   ro/column-headings  {:bill/name "Bill"}
   ro/run-on-mount?    true
   ro/controls         {:status {:type          :string
                                 :label         "Status"
                                 :default-value "all"
                                 :onChange      (fn [this _] (control/run! this))}}})

(def ui-bill-report (comp/factory BillReport))

(container/defsc-container BillContainer [this {:keys [bills]}]
  {co/children            {:bills BillReport}
   ::rad.control/controls {:period {:type :string :default-value "month"}}}
  (when bills (ui-bill-report bills)))

(def ui-cached (comp/factory CachedReport))
(def ui-paged (comp/factory PagedReport))
(def ui-container (comp/factory BillContainer))

(defsc QuestionPage [this {:ui/keys [shown cached paged container]}]
  {:query         [:ui/shown
                   {:ui/cached (comp/get-query CachedReport)}
                   {:ui/paged (comp/get-query PagedReport)}
                   {:ui/container (comp/get-query BillContainer)}]
   :ident         (fn [] [:component/id ::QuestionPage])
   :initial-state {}}
  (dom/div nil
    (case shown
      :cached (when cached (ui-cached cached))
      :paged (when paged (ui-paged paged))
      :container (when container (ui-container container))
      nil)))

(defn- show! [this k Screen]
  (let [app (comp/any->app this)]
    (scr/route-to! app `QuestionPage)
    (swap! (::app/state-atom app) update-in [:component/id ::QuestionPage] assoc
      :ui/shown k (keyword "ui" (name k)) (comp/get-ident Screen {}))
    app))

(defn show-cached! [this] (report/start-report! (show! this :cached CachedReport) CachedReport))
(defn show-paged! [this status]
  (spr/start-server-paginated-report! (show! this :paged PagedReport) PagedReport {:route-params {:paged-status status}}))
(defn show-container!
  "The container stores its child under the child's registry key, but queries for it under `:bills`. So this puts it there."
  [this]
  (let [app (show! this :container BillContainer)]
    (swap! (::app/state-atom app) assoc-in (conj (comp/get-ident BillContainer {}) :bills)
      (comp/get-ident BillReport {:com.fulcrologic.rad.report/id :bills}))
    (container/start-container! app BillContainer {})))

;; Issue 12: a dashboard with a filtered report. The app opens it through a link, which can hold a status.
(report/defsc-report LinkedReport [this props]
  {ro/title            "Invoices"
   ro/source-attribute :bill12/all
   ro/row-pk           q/bill12-id
   ro/columns          [q/bill12-name]
   ro/column-headings  {:bill12/name "Invoice"}
   ro/run-on-mount?    true
   ro/controls         {:status {:type          :string
                                 :local?        true
                                 :label         "Status"
                                 :default-value "all"
                                 :onChange      (fn [this _] (control/run! this))}}})

(def ui-linked-report (comp/factory LinkedReport))

(container/defsc-container Dashboard [this {:keys [invoices]}]
  {co/children {:invoices LinkedReport}}
  (when invoices (ui-linked-report invoices)))

(def ui-dashboard (comp/factory Dashboard))

(defsc DashboardPage [this {:ui/keys [dashboard]}]
  {:query         [{:ui/dashboard (comp/get-query Dashboard)}]
   :ident         (fn [] [:component/id ::DashboardPage])
   :initial-state {}}
  (dom/div nil (when dashboard (ui-dashboard dashboard))))

(defn show-dashboard!
  "Goes to the dashboard. `route-params` are the values in the link, if there are any."
  [this route-params]
  (let [app (comp/any->app this)]
    (scr/route-to! app `DashboardPage)
    (swap! (::app/state-atom app)
      (fn [s] (-> s
                (assoc-in [:component/id ::DashboardPage :ui/dashboard] (comp/get-ident Dashboard {}))
                (assoc-in (conj (comp/get-ident Dashboard {}) :invoices)
                  (comp/get-ident LinkedReport {:com.fulcrologic.rad.report/id :invoices})))))
    (container/start-container! app Dashboard {:route-params route-params})))

;; PR 37: the form empties the note after it was saved.
(form/defsc-form TaskForm [this props]
  {fo/id           q/task-id
   fo/attributes   [q/task-name q/task-note]
   fo/route-prefix "task"
   fo/title        "Task"
   sfo/triggers    {:saved (fn [_env _data form-ident]
                             [(fops/apply-action assoc-in (conj form-ident :task/note) "")])}})

;; PR 37, second picture: after a save, the app fills in a value that the server doesn't have.
(form/defsc-form FollowUpForm [this props]
  {fo/id           q/task-id
   fo/attributes   [q/task-name q/task-note]
   fo/route-prefix "follow-up"
   fo/title        "Follow-up"
   sfo/triggers    {:saved (fn [_env _data form-ident]
                             [(fops/apply-action assoc-in (conj form-ident :task/note) "call again on Monday")])}}
  (dom/div nil
    (form/render-layout this props)
    (dom/div nil "Unsaved changes: " (dom/b {:data-story "dirty"} (if (fs/dirty? props) "yes" "no")))))

;; Issue 7: a form whose note uses the library's own `form/input-changed!`. The demo's text boxes don't use it.
(form/defsc-form NoteForm [this {:task/keys [name note] :as props}]
  {fo/id           q/task-id
   fo/attributes   [q/task-name q/task-note]
   fo/route-prefix "note"
   fo/title        "Note"}
  (let [env (form/rendering-env this)]
    (dom/div nil
      (dom/h2 nil (str name))
      (dom/div nil "Note "
        (dom/input {:id "note" :size 32 :value (or note "")
                    :onChange (fn [e] (form/input-changed! env :task/note (evt/target-value e)))}))
      (dom/button {:data-story "save" :onClick (fn [_] (form/save! env))} "Save")
      (dom/div nil "Unsaved changes: " (dom/b {:data-story "dirty"} (if (fs/dirty? props) "yes" "no"))))))

;; Issue 8: a report that searches again after each letter.
(report/defsc-report SearchReport [this props]
  {ro/title            "Search invoices"
   ro/source-attribute :found/all
   ro/row-pk           q/bill12-id
   ro/columns          [q/bill12-name]
   ro/column-headings  {:bill12/name "Invoice"}
   ro/run-on-mount?    true
   ro/controls         {:starts-with {:type          :string
                                      :local?        true
                                      :label         "Starts with"
                                      :default-value ""
                                      :onChange      (fn [this _] (control/run! this))}}})

;; Issue 11: an incrementally loaded report, whose rows stay good for a minute.
(report/defsc-report ChunkedReport [this props]
  {ro/title              "Rows in chunks"
   ro/source-attribute   :chunk/all
   ro/row-pk             q/bill12-id
   ro/columns            [q/bill12-name]
   ro/column-headings    {:bill12/name "Invoice"}
   ro/run-on-mount?      true
   ro/load-cache-seconds 60
   sro/statechart        ilr/incrementally-loaded-report-statechart})

(def ui-chunked (comp/factory ChunkedReport))

(defsc ChunkedPage [this {:ui/keys [chunked]}]
  {:query         [{:ui/chunked (comp/get-query ChunkedReport)}]
   :ident         (fn [] [:component/id ::ChunkedPage])
   :initial-state {}}
  (dom/div nil (when chunked (ui-chunked chunked))))

(defn show-chunked! [this]
  (let [app (comp/any->app this)]
    (scr/route-to! app `ChunkedPage)
    (swap! (::app/state-atom app) assoc-in [:component/id ::ChunkedPage :ui/chunked] (comp/get-ident ChunkedReport {}))
    (ilr/start-incrementally-loaded-report! app ChunkedReport)))
