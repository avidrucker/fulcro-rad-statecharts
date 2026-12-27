(require '[com.fulcrologic.rad.statechart.session :as s] '[com.fulcrologic.fulcro.algorithms.tempid :as tempid] '[clojure.edn :as edn] '[cognitect.transit :as t])
(import '[java.io ByteArrayOutputStream ByteArrayInputStream])
(defn transit [x] (let [o (ByteArrayOutputStream.)] (t/write (t/writer o :json) x) (t/read (t/reader (ByteArrayInputStream. (.toByteArray o)) :json))))
(defn ok? [f x] (try (= x (f x)) (catch Throwable _ false)))
(println "== 1. a keyword that keeps the character: is it the same after EDN / after transit?")
(let [chars (map char (range 33 127)) r (for [c chars :when (not (Character/isLetterOrDigit c))] (let [k (keyword "com.fulcrologic.rad.sc" (str "a_b--x" c "y"))] [c (ok? (comp edn/read-string pr-str) k) (ok? transit k)]))]
  (println "EDN keeps: " (apply str (map first (filter second r)))) (println "EDN loses: " (apply str (map first (remove second r))))
  (println "transit loses: " (apply str (map first (remove #(nth % 2) r)))))
(doseq [x [" " "é" "日"]] (let [k (keyword "n" (str "x" x "y"))] (println (pr-str x) "EDN" (ok? (comp edn/read-string pr-str) k) "transit" (ok? transit k))))
(let [id (tempid/tempid)] (println "tempid prints as" (str id) "| as a keyword, EDN keeps it?" (ok? (comp edn/read-string pr-str) (keyword "n" (str id)))))
(println "uuid with hyphens as a keyword, EDN keeps it?" (ok? (comp edn/read-string pr-str) (keyword "n" (str (random-uuid)))))
(println "\n== 2. pairs of different idents: same session id on Tony's code?")
(doseq [[what a b] [["uuid" [:a/id #uuid "ffffffff-ffff-ffff-ffff-000000000001"] [:a/id #uuid "ffffffff-ffff-ffff-ffff-000000000002"]]
  ["tempid" [:a/id (tempid/tempid)] [:a/id (tempid/tempid)]] ["positive number" [:a/id 42] [:a/id 43]] ["negative number" [:a/id 5] [:a/id -5]] ["decimal" [:a/id 1.5] [:a/id 15]]
  ["part number" [:a/id "1-23"] [:a/id "12-3"]] ["version" [:a/id "1.10"] [:a/id "11.0"]] ["e-mail" [:a/id "jo.hn@x.com"] [:a/id "john@x.com"]] ["name" [:a/id "Jean Luc"] [:a/id "Jean-Luc"]] ["accents" [:a/id "José"] [:a/id "Jos"]]
  ["Japanese" [:a/id "東京"] [:a/id "大阪"]] ["case" [:a/id "abc"] [:a/id "ABC"]] ["string and number" [:a/id "42"] [:a/id 42]] ["keyword" [:a/id :in-stock] [:a/id :instock]] ["keyword namespace" [:a/id :a.b/c] [:a/id :ab/c]]
  ["report names" [:r/id :app.ui/Re-orders] [:r/id :app.ui/Reorders]] ["symbol" [:a/id 'a-b] [:a/id 'ab]] ["table key" [:a_b/c 1] [:a/b_c 1]]]]
  (println (format "%-18s %-5s %s" what (= (s/ident->session-id a) (s/ident->session-id b)) (pr-str (s/ident->session-id a)))))
