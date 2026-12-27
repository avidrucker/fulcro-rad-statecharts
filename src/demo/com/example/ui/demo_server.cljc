(ns com.example.ui.demo-server
  "PROTOTYPE (issue 51): lets a person choose how the server behaves when the \"Two lights\" form is saved, to show each
   case by hand. Only requests that save a form are changed, and only if something other than `:normal` is chosen."
  (:require
   [com.fulcrologic.fulcro.algorithms.tx-processing :as txn]
   [edn-query-language.core :as eql]))

(def behaviors
  [[:normal "answers at once"]
   [:slow "answers after 5 seconds"]
   [:refuses "refuses"]
   [:stored-no-answer "stores it, but the answer is lost"]
   [:no-answer "never gets it"]])
(defonce behavior (atom :normal))

(defn- later [ms f] #?(:cljs (js/setTimeout f ms) :clj (do ms (f))))
(defn- save-key [ast]
  (some (fn [{:keys [dispatch-key]}] (when (and (symbol? dispatch-key) (= "save-form" (name dispatch-key))) dispatch-key))
    (if (= :root (:type ast)) (:children ast) [ast])))

(defn with-demo-server
  "Wraps a Fulcro remote."
  [{:keys [transmit!] :as remote}]
  (assoc remote :transmit!
    (fn [this {::txn/keys [ast result-handler] :as node}]
      (let [k         (save-key ast)
            no-answer (fn [& _] (result-handler {:status-code 500 :transaction (eql/ast->query ast) :body {}}))]
        (case (if k @behavior :normal)
          :normal           (transmit! this node)
          :slow             (later 5000 #(transmit! this node))
          :refuses          (later 600 #(result-handler {:status-code 200                                              :transaction (eql/ast->query ast)
                                                         :body        {k {:com.fulcrologic.rad.form/errors
                                                                          [{:message "This name is already taken."}]}}}))
          :stored-no-answer (transmit! this (assoc node ::txn/result-handler no-answer))
          :no-answer        (later 600 no-answer))))))
