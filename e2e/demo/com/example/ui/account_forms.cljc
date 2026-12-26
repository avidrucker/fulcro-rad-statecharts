(ns com.example.ui.account-forms
  "Account form with address subforms. Ported from fulcro-rad-demo with
   blob/avatar/file/tag fields removed and converted to statecharts."
  (:require
   #?(:clj  [com.fulcrologic.fulcro.dom-server :as dom]
      :cljs [com.fulcrologic.fulcro.dom :as dom])
   [com.example.model.account :as account]
   [com.example.ui.address-forms :refer [AddressForm]]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.form :as form]))

(defn standard-buttons
  "Added for issue 15, not part of Tony's demo. Shows the library's own `form/standard-controls`, which the demo doesn't
   use. Their labels, their enabled state and their actions all come from the library."
  [this]
  (dom/div {:data-story "standard-buttons"}
    "The library's standard buttons: "
    (mapv (fn [k]
            (let [{:keys [label disabled? action]} (get form/standard-controls k)]
              (dom/button {:key        (name k)
                           :data-story (name k)
                           :disabled   (boolean (when disabled? (disabled? this)))
                           :onClick    (fn [_] (action this))}
                (label this))))
      [:com.fulcrologic.rad.form/done :com.fulcrologic.rad.form/undo :com.fulcrologic.rad.form/save])))

(form/defsc-form AccountForm [this props]
  {fo/id             account/id
   fo/attributes     [account/name
                      account/role
                      account/email
                      account/active?
                      account/primary-address
                      account/addresses]
   fo/default-values {:account/active?         true
                      :account/primary-address {}
                      :account/addresses       [{}]}
   fo/route-prefix   "account"
   fo/title          "Edit Account"
   fo/subforms       {:account/primary-address {fo/ui                                         AddressForm
                                                fo/title                                      "Primary Address"
                                                :com.fulcrologic.rad.form/autocreate-on-load? true}
                      :account/addresses       {fo/ui            AddressForm
                                                fo/title         "Additional Addresses"
                                                fo/sort-children (fn [addresses] (sort-by :address/zip addresses))
                                                fo/can-delete?   (fn [parent _] (< 1 (count (:account/addresses (comp/props parent)))))
                                                fo/can-add?      (fn [parent _]
                                                                   (and
                                                                     (< (count (:account/addresses (comp/props parent))) 4)
                                                                     :prepend))}}}
  (dom/div nil
    (standard-buttons this)
    (dom/div nil "Fulcro's own check, fs/dirty?: "
      (dom/b {:data-story "dirty"} (if (fs/dirty? props) "changed" "not changed")))
    (form/render-layout this props)))

(form/defsc-form BriefAccountForm [this props]
  {fo/id             account/id
   fo/attributes     [account/name
                      account/role
                      account/email
                      account/active?]
   fo/default-values {:account/active? true}})
