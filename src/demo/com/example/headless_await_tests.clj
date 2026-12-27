(ns com.example.headless-await-tests
  "Tests of `await!`: when it returns, the HTTP thread has finished with the response, so a test can go on safely.

   The gap is about 1 ms long, so by chance a test rarely lands in it. `hold!` makes it long: it pauses the HTTP thread
   right after a chart enters a state.

   * CONTROL - the thread isn't paused. Passes with or without the wait for `idle?`.
   * PROVE - the thread is paused. Fails if `await!` only waits for the predicate."
  (:require
   [clojure.test :refer [use-fixtures]]
   [com.example.headless-client :refer [await! test-client]]
   [com.example.test-server :refer [with-test-system]]
   [com.example.ui.account-forms :refer [AccountForm]]
   [com.example.ui.inventory-report :refer [InventoryReport]]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.rad.ids :refer [new-uuid]]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.report :as report]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions specification]]))

(use-fixtures :once (with-test-system))

(def account [:account/id (new-uuid 100)])

(defn form-editing? [app]
  (contains? (scf/current-configuration app (form/resolve-form-session-id app account)) :state/editing))

(defn report-ready? [app]
  (contains? (scf/current-configuration app (report/report-session-id InventoryReport)) :state/ready))

(defn hold!
  "Pauses the HTTP thread for 500 ms when `(pred app)` first becomes true. Returns an atom that says if that happened."
  [app pred]
  (let [test-thread (Thread/currentThread)
        held?       (atom false)]
    (add-watch (::app/state-atom app) ::hold
      (fn [_ _ _ _]
        (when (and (not= test-thread (Thread/currentThread)) (pred app) (compare-and-set! held? false true))
          (Thread/sleep 500))))
    held?))

(defn edit-after-load
  "Opens an account, waits for the form, and changes the name. With `hold?`, the HTTP thread pauses before the form's
   pristine snapshot."
  [hold?]
  (let [app   (test-client)
        held? (if hold? (hold! app form-editing?) (atom false))]
    (scr/route-to! app AccountForm {:id (second account)})
    (await! app {:description "form in :state/editing"} form-editing?)
    (swap! (::app/state-atom app) assoc-in (conj account :account/name) "Changed")
    ;; Let the HTTP thread finish in every case, so that only the moment of the change differs
    (Thread/sleep 700)
    {:held? @held? :dirty? (fs/dirty? (fns/ui->props (app/current-state app) AccountForm account))}))

(defn leave-after-load
  "Opens the inventory report, waits for its rows, and routes to a form. With `hold?`, the HTTP thread pauses while it is
   still processing the report's event."
  [hold?]
  (let [app   (test-client)
        held? (if hold? (hold! app report-ready?) (atom false))]
    (scr/route-to! app InventoryReport)
    (await! app {:description "report in :state/ready"} report-ready?)
    (scr/route-to! app AccountForm {:id (second account)})
    {:held?    @held?
     :at-form? (contains? (scf/current-configuration app scr/session-id) :com.example.ui.account-forms/AccountForm)}))

(specification "GIVEN a form that has loaded, WHEN a test changes a field"
  (assertions
    "CONTROL: THEN the form is dirty"
    (edit-after-load false) => {:held? false :dirty? true}
    "PROVE: THEN the form is dirty, even if the HTTP thread is slow to take the pristine snapshot"
    (edit-after-load true) => {:held? true :dirty? true}))

(specification "GIVEN a report that has loaded, WHEN a test routes to a form"
  (assertions
    "CONTROL: THEN the route has changed when `route-to!` returns"
    (leave-after-load false) => {:held? false :at-form? true}
    "PROVE: THEN the route has changed when `route-to!` returns, even if the HTTP thread is slow to finish the report"
    (leave-after-load true) => {:held? true :at-form? true}))
