(ns com.fulcrologic.rad.statechart.saved-trigger-password-example-spec
  "SCRATCH example for issue 6: an account form with an email and a password. After each save, the app's own `:saved`
   trigger clears the password box.

   Each spec runs under both answers of the switch, :saved and :unsaved. Only the server is faked. It stores what each
   save sends, and never sends the password back."
  (:require
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [com.fulcrologic.fulcro.algorithms.tx-processing.synchronous-tx-processing :as stx]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.components :as comp :refer [defsc]]
   [com.fulcrologic.rad.attributes :as attr :refer [defattr]]
   [com.fulcrologic.rad.attributes-options :as ao]
   [com.fulcrologic.rad.form-options :as fo]
   [com.fulcrologic.rad.statechart.application :as rad-app]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.form-options :as sfo]
   [com.fulcrologic.statecharts.chart :refer [statechart]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.operations :as fops]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions specification]]))

(defattr id :account/id :string {ao/identity? true})
(defattr email :account/email :string {ao/identities #{:account/id}})
(defattr password :account/password :string {ao/identities #{:account/id}})

(def ana [:account/id "ana"])

(form/defsc-form AccountForm [this props]
  {fo/id         id
   fo/attributes [email password]
   sfo/triggers  {:saved (fn [_ _ ident] [(fops/apply-action assoc-in (conj ident :account/password) "")])}})

(form/defsc-form NoTriggerForm [this props]
  {fo/id         id
   fo/attributes [email password]})

(defsc Routes [this props]
  {:query [:ui/placeholder] :preserve-dynamic-query? true :initial-state {} :ident (fn [] [:component/id ::Routes])})

(defsc Root [this props]
  {:query [{:ui/routes (comp/get-query Routes)}] :initial-state {:ui/routes {}}})

(defsc Home [this props]
  {:query [:ui/placeholder] :initial-state {} :ident (fn [] [:component/id ::Home])})

(def routing-chart
  (statechart {:initial :state/route-root}
    (scr/routing-regions
      (scr/routes {:id :state/root :routing/root ::Routes}
        (scr/rstate {:route/target ::Home})
        (form/form-route-state {:route/target ::AccountForm})
        (form/form-route-state {:route/target ::NoTriggerForm})))))

(defn story
  "Ana opens `Form`, types a new password, and saves. Then she tries to go home. Then, if she is still on the form, she
   presses save again. Returns what she sees and what the server has at each step."
  [answer Form]
  (let [server  (atom {:account/id "ana" :account/email "ana@mail.com" :account/password "old-pass"})
        pending (atom [])
        app     (stx/with-synchronous-transactions
                  (rad-app/fulcro-rad-app
                    {:remotes {:remote {:transmit! (fn [_ send-node] (swap! pending conj send-node))}}}))
        answer! (fn []
                  (while (seq @pending)
                    (let [{::txn/keys [ast result-handler]} (first @pending)
                          {:keys [type key dispatch-key params]} (first (:children ast))]
                      (swap! pending subvec 1)
                      (when (= :call type)
                        (swap! server merge (update-vals (get-in params [::form/delta ana]
                                                           (get-in params [:com.fulcrologic.rad.form/delta ana])) :after)))
                      (result-handler {:status-code 200
                                       :body        {(if (= :call type) dispatch-key key)
                                                     (dissoc @server :account/password)}}))))
        act!    (fn [f] (binding [form/*saved-trigger-changes* answer] (f) (answer!)))
        send!   (fn [event data]
                  (act! #(scf/send! app (get-in (app/current-state app) [::form/form-session-ids ana]) event data)))
        props   #(fns/ui->props (app/current-state app) Form ana)]
    (rad-app/install-statecharts! app {:event-loop? :immediate})
    (app/set-root! app Root {:initialize-state? true})
    (rad-app/start-routing! app routing-chart)
    (act! #(scr/route-to! app (comp/class->registry-key Form) {:id "ana"}))
    (send! :event/attribute-changed {::attr/qualified-key :account/password
                                     :form-ident          ana
                                     :form-key            (comp/class->registry-key Form)
                                     :value               "new-pass"})
    (send! :event/save {})
    (let [after-save {:password-box     (:account/password (props))
                      :unsaved-changes? (fs/dirty? (props))
                      :server-password  (:account/password @server)}]
      (act! #(scr/route-to! app ::Home {}))
      (let [refused? (boolean (scr/route-denied? app))]
        (when refused? (send! :event/save {}))
        (assoc after-save
          :can-leave? (not refused?)
          :server-password-at-the-end (:account/password @server))))))

(specification "CONTROL: GIVEN an account form without a trigger, WHEN Ana changes her password, saves and leaves"
  (let [expected {:password-box               nil
                  :unsaved-changes?           false
                  :server-password            "new-pass"
                  :can-leave?                 true
                  :server-password-at-the-end "new-pass"}]
    (assertions
      "THEN she can leave, and the server has the new password, under both answers"
      (story :saved NoTriggerForm) => expected
      (story :unsaved NoTriggerForm) => expected)))

(specification "DIFFERS: GIVEN an app that clears the password box after a save, WHEN Ana changes her password and saves"
  (assertions
    "THEN under SAVED she can leave, and the server keeps the new password"
    (story :saved AccountForm)
    => {:password-box               ""
        :unsaved-changes?           false
        :server-password            "new-pass"
        :can-leave?                 true
        :server-password-at-the-end "new-pass"}
    "THEN under UNSAVED she can't leave, and pressing save again replaces her password with an empty one"
    (story :unsaved AccountForm)
    => {:password-box               ""
        :unsaved-changes?           true
        :server-password            "new-pass"
        :can-leave?                 false
        :server-password-at-the-end ""}))
