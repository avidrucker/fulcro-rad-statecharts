(ns com.example.headless-refused-save-tests
  "What a form does when the real server refuses a save. The demo's database allows each email once, so saving Tony's
   account with Sally's email is refused. The server's reply holds the error and also the account as it was before."
  (:require
   [clojure.test :refer [use-fixtures]]
   [com.example.headless-client :refer [await! test-client]]
   [com.example.headless-form-tests :refer [entity-data form-session-id route-to-form!]]
   [com.example.test-server :refer [with-test-system]]
   [com.example.ui.account-forms :refer [AccountForm]]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.rad.attributes :as attr]
   [com.fulcrologic.rad.ids :refer [new-uuid]]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [fulcro-spec.core :refer [=> assertions specification]]))

(use-fixtures :each (with-test-system))

(def tony [:account/id (new-uuid 100)])

(defn typed-and-saved
  "The user opens Tony's account, types `name` and `email`, and clicks Save. Returns the app when the reply is in."
  [name email]
  (let [app (test-client)]
    (h/render-frame! app)
    (route-to-form! app AccountForm tony)
    (doseq [[k v] {:account/name name :account/email email}]
      (scf/send! app (form-session-id app tony) :event/attribute-changed {::attr/qualified-key k :form-ident tony :value v})
      (await! app {:description (str k " typed")} #(= v (get (entity-data % tony) k))))
    (scf/send! app (form-session-id app tony) :event/save)
    (await! app {:description "the form is ready again"}
      #(contains? (scf/current-configuration % (form-session-id % tony)) :state/editing))))

(defn screen
  "What the user sees: the two fields, whether there is an error, and whether the form has unsaved changes."
  [app]
  (let [{:account/keys [name email] :com.fulcrologic.rad.form/keys [errors]} (entity-data app tony)]
    {:name     name
     :email    email
     :error?   (boolean (seq errors))
     :unsaved? (fs/dirty? (fns/ui->props (app/current-state app) AccountForm tony))}))

(specification "CONTROL: GIVEN Tony's account, WHEN the user saves a free email"
  (assertions
    "THEN the form shows the new values, without an error or unsaved changes"
    (screen (typed-and-saved "Ton" "tony@example.org")) => {:name "Ton" :email "tony@example.org" :error? false :unsaved? false}))

(specification "PROVE: GIVEN Tony's account, WHEN the user saves Sally's email and the server refuses"
  (assertions
    "THEN the form shows the error, keeps what the user typed, and still has unsaved changes"
    (screen (typed-and-saved "Sally" "sally@example.com")) => {:name "Sally" :email "sally@example.com" :error? true :unsaved? true}))
