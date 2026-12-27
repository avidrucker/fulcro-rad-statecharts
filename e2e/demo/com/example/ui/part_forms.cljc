(ns com.example.ui.part-forms
  "Added for issue 16, not part of Tony's demo: a page with two forms, and a page with two lists. Each one is started
   with the library's own `form/start-form!` or `report/start-report!`."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [com.example.model.invoice :as invoice]
   [com.example.model.item :as item]
   [com.example.model.part :as part]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.report-options :as ro]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]))

(form/defsc-form PartForm [this props]
  {fo/id         part/part-number
   fo/attributes [part/part-name]
   fo/title      (fn [_ props] (str "Part " (:part/number props)))})

(def ui-part-form (comp/factory PartForm {:keyfn :part/number}))

(defsc PartsPage [this {:ui/keys [first-part second-part]}]
  {:query         [{:ui/first-part (comp/get-query PartForm)} {:ui/second-part (comp/get-query PartForm)}]
   :ident         (fn [] [:component/id ::PartsPage])
   :initial-state {}}
  (dom/div nil
    (mapv (fn [part]
            (dom/div {:key (:part/number part) :data-part (:part/number part)} (ui-part-form part)))
      (filter :part/number [first-part second-part]))))

(defn show-parts!
  "Shows the forms of parts `a` and `b` next to each other."
  [this a b]
  (let [app (comp/any->app this)]
    (scr/route-to! app `PartsPage)
    (swap! (::app/state-atom app) update-in [:component/id ::PartsPage] assoc
      :ui/first-part [:part/number a] :ui/second-part [:part/number b])
    (form/start-form! app a PartForm)
    (form/start-form! app b PartForm)))

(report/defsc-report Items-list [this props]
  {ro/title "Items" ro/source-attribute :item/all-items ro/row-pk item/id ro/columns [item/item-name] ro/run-on-mount? true})
(report/defsc-report Invoices-list [this props]
  {ro/title "Invoices" ro/source-attribute :invoice/all-invoices ro/row-pk invoice/id ro/columns [invoice/date] ro/run-on-mount? true})

;; The names of these two differ only by the hyphen.
(report/defsc-report Re-orders [this props]
  {ro/title "Re-orders" ro/source-attribute :item/all-items ro/row-pk item/id ro/columns [item/item-name] ro/run-on-mount? true})
(report/defsc-report Reorders [this props]
  {ro/title "Reorders" ro/source-attribute :invoice/all-invoices ro/row-pk invoice/id ro/columns [invoice/date] ro/run-on-mount? true})

(def ui-items (comp/factory Items-list))
(def ui-invoices (comp/factory Invoices-list))
(def ui-re-orders (comp/factory Re-orders))
(def ui-reorders (comp/factory Reorders))

(defsc ListsPage [this {:ui/keys [items invoices re-orders reorders]}]
  {:query         [{:ui/items (comp/get-query Items-list)} {:ui/invoices (comp/get-query Invoices-list)}
                   {:ui/re-orders (comp/get-query Re-orders)} {:ui/reorders (comp/get-query Reorders)}]
   :ident         (fn [] [:component/id ::ListsPage])
   :initial-state {}}
  (dom/div nil
    (when items (dom/div {:data-list "first"} (ui-items items)))
    (when invoices (dom/div {:data-list "second"} (ui-invoices invoices)))
    (when re-orders (dom/div {:data-list "first"} (ui-re-orders re-orders)))
    (when reorders (dom/div {:data-list "second"} (ui-reorders reorders)))))

(defn- show-lists! [this k1 List1 k2 List2]
  (let [app (comp/any->app this)]
    (scr/route-to! app `ListsPage)
    (swap! (::app/state-atom app) update-in [:component/id ::ListsPage] assoc
      k1 (comp/get-ident List1 {}) k2 (comp/get-ident List2 {}))
    (report/start-report! app List1)
    (report/start-report! app List2)))

(defn show-different-lists! [this] (show-lists! this :ui/items Items-list :ui/invoices Invoices-list))
(defn show-similar-lists! [this] (show-lists! this :ui/re-orders Re-orders :ui/reorders Reorders))
