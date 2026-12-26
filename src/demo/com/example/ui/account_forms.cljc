(ns com.example.ui.account-forms
  "Account form with address subforms. Ported from fulcro-rad-demo with
   blob/avatar/file/tag fields removed and converted to statecharts."
  (:require
   [clojure.string :as str]
   [com.example.model.account :as account]
   [com.example.ui.address-forms :refer [AddressForm]]
   [com.fulcrologic.fulcro.components :as comp]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]))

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
   ;; Added for issue 13, not part of Tony's demo: a change of the name fills in the email.
   sfo/triggers      {:on-change (fn [_env _data form-ident k _old-value new-value]
                                   (when (= k :account/name)
                                     [(fops/apply-action assoc-in (conj form-ident :account/email)
                                        (str (str/lower-case (first (str/split (str new-value) #"\s"))) "@example.com"))]))}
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
                                                                     :prepend))}}})

(form/defsc-form BriefAccountForm [this props]
  {fo/id             account/id
   fo/attributes     [account/name
                      account/role
                      account/email
                      account/active?]
   fo/default-values {:account/active? true}})
