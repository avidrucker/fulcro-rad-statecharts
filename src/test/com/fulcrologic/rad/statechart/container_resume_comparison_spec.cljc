(ns com.fulcrologic.rad.statechart.container-resume-comparison-spec
  "Runs the steps of issue 5 on the original container of fulcro-rad (UI state machines): the user opens a dashboard,
   changes its status filter from \"open\" to \"paid\", and comes back later.

   This spec is only for the reproduction of issue 5. It is not part of the fix."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.rad.attributes :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.container :as original]
   [com.fulcrologic.rad.control :as control]
   [com.fulcrologic.rad.report :as original-report]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.routing.history :as history]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [fulcro-spec.core :refer [=> assertions specification]]))

(defattr invoice-id :invoice/id :string {ao/identity? true})

(def InvoiceReport
  (original-report/report ::InvoiceReport
    {ro/columns          [invoice-id]
     ro/row-pk           invoice-id
     ro/source-attribute :all/invoices
     ro/controls         {:status {:type :string :default-value "open"}}}))

(original/defsc-container Dashboard [this props]
  {::original/children {:invoices InvoiceReport}
   ::control/controls  {}})

(defn status-after-return
  "The status filter when the user comes back. `url-params` are the parameters in the URL at that time."
  [url-params]
  (let [app  (stx/with-synchronous-transactions (rad-app/fulcro-rad-app {}))
        path [::control/id :status ::control/value]]
    (original/start-container! app Dashboard {})
    (swap! (::app/state-atom app) assoc-in path "paid")
    (history/install-route-history! app
      (reify history/RouteHistory
        (-push-route! [_ _ _])
        (-replace-route! [_ _ _])
        (-back! [_])
        (-undo! [_ _ _])
        (-add-route-listener! [_ _ _])
        (-remove-route-listener! [_ _])
        (-current-route [_] {:route [] :params url-params})))
    (original/start-container! app Dashboard {})
    (get-in (app/current-state app) path)))

(specification "FINDING: GIVEN the original container of fulcro-rad, WHEN the user chose \"paid\" and comes back"
  (assertions
    "THEN the filter is still \"paid\" when the URL contains it"
    (status-after-return {:status "paid"}) => "paid"
    "THEN the filter is \"open\" again when the URL does not contain it"
    (status-after-return {}) => "open"))
