(ns com.example.headless-client
  "Headless E2E test client and helpers: `test-client` builds a headless client for a test server, and `await!`
   polls the client until an async condition (HTTP round-trip, statechart transition) holds."
  (:require
   [com.example.client :as client]
   [com.example.test-server :refer [*test-port*]]
   [com.fulcrologic.fulcro.application :as app]
   [com.fulcrologic.fulcro.headless :as h]
   [com.fulcrologic.statecharts.integration.fulcro :as scf]))

(def ^:dynamic *await-timeout-ms*
  "Default time `await!` polls before failing. Generous because a cold JVM's first load can take seconds."
  10000)

(defn test-client
  "Create a headless test client connecting to http://localhost:`port`/api. With no `port`, uses
   `com.example.test-server/*test-port*`, the port the `with-test-system` fixture's server bound."
  ([] (test-client *test-port*))
  ([port] (client/init port)))

(defn idle?
  "Returns true if no request of `app` is running or being processed. An HTTP thread handles each response: it runs the
   statechart events and writes their changes to the app state, and only then does the request stop counting as active."
  [app]
  (empty? (::app/active-remotes (app/current-state app))))

(defn await!
  "Calls `h/render-frame!` on `app` until `(pred app)` is truthy and `app` is `idle?`, then returns `app`. Throws (failing
   the test) once `:timeout-ms` passes without both holding.

   Waiting for `pred` alone is not enough. While an HTTP thread is still processing a response:

   * A form is already in `:state/editing` shortly before its pristine snapshot is taken. A field that a test changes in
     between becomes part of the snapshot, and the form is not dirty.
   * `scf/send!` (and so `scr/route-to!`) only queues the event, and returns before it is processed.

   The options are:

   * `:description` - (required) What is being waited for, shown on timeout.
   * `:session-id` - (optional) The statechart session whose configuration is reported on timeout. Either a session
     id or a `(fn [app] session-id)`, which is called at timeout so ids that are only known after startup (such as a
     routed form's) are reported correctly.
   * `:timeout-ms` - (optional) Defaults to `*await-timeout-ms*` (10 s).
   * `:poll-ms` - (optional) Sleep between polls, letting HTTP threads deliver. Defaults to 20 ms."
  [app {:keys [description session-id timeout-ms poll-ms]
        :or   {poll-ms 20}} pred]
  (let [timeout-ms (or timeout-ms *await-timeout-ms*)
        deadline   (+ (System/currentTimeMillis) timeout-ms)]
    (loop []
      (h/render-frame! app)
      (cond
        (and (pred app) (idle? app)) app

        (< (System/currentTimeMillis) deadline)
        (do (Thread/sleep (long poll-ms)) (recur))

        :else
        (let [sid    (if (fn? session-id) (session-id app) session-id)
              config (when sid (scf/current-configuration app sid))]
          (throw (ex-info (str "Timed out after " timeout-ms " ms waiting for: " description
                            "; session " (pr-str sid) " is in " (pr-str config)
                            (when-not (idle? app) "; a request is still running"))
                   {:description   description
                    :session-id    sid
                    :configuration config
                    :timeout-ms    timeout-ms})))))))
