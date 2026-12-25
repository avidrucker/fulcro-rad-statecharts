(ns com.example.headless-ab-tests
  "Runs the two demo scenarios that failed intermittently many times, alternating between the original
   `ident->session-id` and the fixed one, and prints how often each fails. Not for merging."
  (:require
   [clojure.string :as str]
   [clojure.test :refer [use-fixtures]]
   [com.example.headless-client :refer [await! test-client]]
   [com.example.test-server :refer [with-test-system]]
   [com.example.ui.account-forms :refer [AccountForm]]
   [com.example.ui.inventory-report :refer [InventoryReport]]
   [com.fulcrologic.fulcro.algorithms.form-state :as fs]
   [com.fulcrologic.fulcro.algorithms.normalized-state :as fns]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.rad.ids :refer [new-uuid]]
   [com.fulcrologic.rad.statechart.form :as form]
   [com.fulcrologic.rad.statechart.session :as session]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]
   [com.fulcrologic.statecharts.integration.fulcro.routing :as scr]
   [fulcro-spec.core :refer [=> assertions specification]]))

(use-fixtures :once (with-test-system))

(def fixed session/ident->session-id)

(defn original
  "`ident->session-id` as it is on rad-parity 9ec570f."
  [[k v]]
  (let [v-str (str/replace (cond
                             (keyword? v) (if-let [ns (namespace v)]
                                            (str "KW." ns ".." (name v))
                                            (str "KW." (name v)))
                             :else (str v))
                #"[^a-zA-Z0-9]" "")]
    (keyword session/session-ns (str (namespace k) "_" (name k) "--" v-str))))

(def ident [:account/id (new-uuid 100)])
(defn at? [app k] (contains? (scf/current-configuration app scr/session-id) k))

(defn sequential
  "The steps of \"sequential navigation between pages\". True when its last check would pass."
  []
  (let [app (test-client)]
    (h/render-frame! app)
    (h/click-on-text! app "Inventory")
    (h/render-frame! app)
    (h/click-on-text! app "Invoices")
    (h/render-frame! app)
    (scr/route-to! app AccountForm {:id (new-uuid 100)})
    (h/render-frame! app)
    (let [ok? (at? app :com.example.ui.account-forms/AccountForm)]
      (when-not ok?
        (Thread/sleep 1000)
        (println "AB-FAIL sequential; a second later the route is right:" (at? app :com.example.ui.account-forms/AccountForm)))
      ok?)))

(defn guard
  "The steps of \"cancel route change on dirty form\" up to its first check. True when that check would pass."
  []
  (let [app (test-client)
        seen (fn [when-]
               (let [s (app/current-state app)
                     p (fns/ui->props s AccountForm ident)]
                 {:at     when-         :name (:account/name p) :pristine-name (get-in p [::fs/config ::fs/pristine-state :account/name])
                  :dirty? (fs/dirty? p)}))]
    (h/render-frame! app)
    (scr/route-to! app AccountForm {:id (new-uuid 100)})
    (h/render-frame! app)
    (await! app {:description "editing"}
      #(contains? (scf/current-configuration % (form/resolve-form-session-id % ident)) :state/editing))
    (swap! (::app/state-atom app)
      (fn [s] (-> s
                (update-in ident merge {:account/id (new-uuid 100) :account/name "Tony" :account/email "tony@example.com"})
                (fs/add-form-config* AccountForm ident)
                (assoc-in (conj ident :account/name) "Dirty Data"))))
    (let [a (seen "after dirtying")]
      (h/render-frame! app)
      (let [b (seen "before routing")]
        (scr/route-to! app InventoryReport)
        (h/render-frame! app)
        (let [ok? (at? app :routing-info/open)]
          (when-not ok?
            (let [c (seen "after routing")]
              (Thread/sleep 1000)
              (println "AB-FAIL guard" (pr-str a b c {:later-open?      (at? app :routing-info/open)
                                                      :later-inventory? (at? app :com.example.ui.inventory-report/InventoryReport)}))))
          ok?)))))

(defn failures
  "Runs `scenario` `n` times with each function, alternating. Returns the number of failures of each."
  [scenario n]
  (reduce
    (fn [acc i]
      (reduce (fn [acc [k f]]
                (with-redefs [session/ident->session-id f]
                  (let [ok? (try (scenario) (catch Throwable t (println "AB-ERROR" (ex-message t)) false))]
                    (cond-> acc (not ok?) (update k inc)))))
        acc (cond-> [[:original original] [:fixed fixed]] (odd? i) reverse)))
    {:original 0 :fixed 0} (range n)))

(defn idents-used
  "Runs `f`. Returns every ident that `ident->session-id` was called with meanwhile."
  [f]
  (let [seen (atom #{})]
    (with-redefs [session/ident->session-id (fn [i] (swap! seen conj i) (fixed i))]
      (f))
    @seen))

(defn changed
  "The idents whose session id the fix changes."
  [idents]
  (into #{} (remove #(= (original %) (fixed %))) idents))

(specification "Which session ids the two scenarios use before the check that failed"
  (let [dirty-form   (idents-used
                       (fn []
                         (let [app (test-client)]
                           (h/render-frame! app)
                           (scr/route-to! app AccountForm {:id (new-uuid 100)})
                           (h/render-frame! app)
                           (await! app {:description "editing"}
                             #(contains? (scf/current-configuration % (form/resolve-form-session-id % ident)) :state/editing))
                           (swap! (::app/state-atom app)
                             (fn [s] (-> s
                                       (fs/add-form-config* AccountForm ident)
                                       (assoc-in (conj ident :account/name) "Dirty Data"))))
                           (h/render-frame! app)
                           ;; The guard decides here, and blocks the route.
                           (scr/route-to! app InventoryReport)
                           (assert (at? app :routing-info/open)))))
        to-a-report  (idents-used
                       (fn []
                         (let [app (test-client)]
                           (h/render-frame! app)
                           (scr/route-to! app InventoryReport))))]
    (println "TRACE dirty form:" (pr-str dirty-form) "report:" (pr-str to-a-report))
    (assertions
      "CONTROL: routing to a report uses a session id that the fix changes, so the comparison can tell them apart"
      (count (changed to-a-report)) => 1
      "the dirty-form scenario uses only the account's ident"
      dirty-form => #{ident}
      "the fix does not change that session id"
      (changed dirty-form) => #{})))
