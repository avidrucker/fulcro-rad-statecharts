# Issue 33: the same tests with real queues, and real server replies

Run each with the test and demo classpath of the version to check, from its folder.

- `run_with_queues.clj <test namespace>…`: runs test files unchanged. `MODE=instant` is how they are written. `MODE=queued` uses Fulcro's normal transaction queue, and a chart event queue that is read later. Everything settles after each user step.
  Check of the setup itself: the false bug of issue 11 (`repro/incremental-report-cache`) fails with `instant` and passes with `queued`.
- `record_real_replies.clj`: prints what the demo's real server answers to a load, a save, a create, a refused save and a report.
- `failed_reload_pr35.clj`, `failed_reload_pr36.clj`: the server fails while the user comes back.
