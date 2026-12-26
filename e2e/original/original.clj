;; The situations of issues 15 and 16 on the original RAD (fulcro-rad 1.6.24, UI state machines). Only the server is faked.
(ns original
  (:require [com.fulcrologic.fulcro.algorithms.form-state :as fs] [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tempid :as tempid] [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx] [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp] [com.fulcrologic.fulcro.ui-state-machines :as uism]
   [com.fulcrologic.rad.application :as rad-app] [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao] [com.fulcrologic.rad.form :as form] [com.fulcrologic.rad.form-options :as fo]
   [taoensso.timbre :as log]))
(log/set-min-level! :fatal)
(defattr pn :part/number :string {ao/identity? true})
(defattr pname :part/name :string {ao/identities #{:part/number}})
(form/defsc-form PartForm [this props] {fo/id pn fo/attributes [pname] fo/route-prefix "part"})
(defattr aid :address/id :uuid {ao/identity? true})
(defattr street :address/street :string {ao/identities #{:address/id}})
(defattr pid :person/id :string {ao/identity? true})
(defattr person-name :person/name :string {ao/identities #{:person/id}})
(defattr home :person/home :ref {ao/identities #{:person/id} ao/target :address/id ao/cardinality :one})
(form/defsc-form AddressForm [this props] {fo/id aid fo/attributes [street] fo/route-prefix "address"})
(form/defsc-form PersonForm [this props] {fo/id pid fo/attributes [person-name home] fo/route-prefix "person"
  fo/subforms {:person/home {fo/ui AddressForm ::form/autocreate-on-load? true}}})
(defn env [] (let [reqs (atom [])]
  {:reqs reqs :app (stx/with-synchronous-transactions (rad-app/fulcro-rad-app {:remotes {:remote {:transmit! (fn [_ n] (swap! reqs conj n))}}}))}))
(defn req [{:keys [reqs]}] (-> @reqs first ::txn/ast :children first))
(defn answer! [{:keys [reqs] :as e} v] (let [k (or (:key (req e)) (:dispatch-key (req e))) h (::txn/result-handler (first @reqs))] (swap! reqs subvec 1) (h {:status-code 200 :body {k v}})))
(defn state [{:keys [app]}] (app/current-state app))
(defn change! [{:keys [app]} master cls ident k v]
  (uism/trigger! app master :event/attribute-changed {::attr/qualified-key k :form-ident ident :form-key (comp/class->registry-key cls) :value v}))
(defn two [] (let [{:keys [app] :as e} (env)]
  (doseq [[n nm] [["1-23" "Bolt"] ["12-3" "Gear"]]] (form/start-form! app n PartForm) (answer! e {:part/number n :part/name nm}))
  (doseq [[n nm] [["1-23" "Bolt B"] ["12-3" "Gear B"]]] (change! e [:part/number n] PartForm [:part/number n] :part/name nm)) e))
(defn part [e n] (get-in (state e) [:part/number n :part/name]))
(let [e (two)] (println "both edited" (part e "1-23") (part e "12-3"))
  (uism/trigger! (:app e) [:part/number "1-23"] :event/reset) (println "after undo at 1-23:" (part e "1-23") "/" (part e "12-3")))
(let [e (two)] (uism/trigger! (:app e) [:part/number "1-23"] :event/save) (println "save at 1-23 sends:" (-> (req e) :params ::form/delta)))
(defn ann [] (let [{:keys [app] :as e} (env)] (form/start-form! app "ann" PersonForm) (answer! e {:person/id "ann" :person/name "Ann"}) e))
(let [e (ann) props #(fns/ui->props (state e) PersonForm [:person/id "ann"]) home #(get-in (state e) [:person/id "ann" :person/home])]
  (println "address created?" (home) "exists?" (some? (get-in (state e) (home))) "| untouched form, fs/dirty?:" (fs/dirty? (props)))
  (println "control: form without autocreate, fs/dirty?:" (let [x (env)] (form/start-form! (:app x) "1-23" PartForm) (answer! x {:part/number "1-23" :part/name "Bolt"}) (fs/dirty? (fns/ui->props (state x) PartForm [:part/number "1-23"]))))
  (change! e [:person/id "ann"] AddressForm (home) :address/street "5 Oak") (println "after typing, dirty?" (fs/dirty? (props)))
  (uism/trigger! (:app e) [:person/id "ann"] :event/save) (println "save sends:" (-> (req e) :params ::form/delta)))
(shutdown-agents) (System/exit 0)
