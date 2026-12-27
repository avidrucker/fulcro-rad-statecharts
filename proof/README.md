# Proof package, trial: issue 6 / PR 37

One story, run three ways, on Tony's code (`rad-parity`, 9ec570f) and on PR 37 (4b02d8f). A trial for issue 39, not part of the library.

**Story:** the app removes extra spaces from a name in its `:saved` trigger. The user types `"  Sally Ann "` and clicks Save.

| Way | Server | Screen | Database read |
|---|---|---|---|
| `fake` | a map in the test | none | the map |
| `real` | the demo's web server | none | directly from Datomic |
| `browser` | the demo's web server | Chrome | directly from Datomic |

All three use the same forms (`overlay/.../proof_forms.cljc`) and record the same 12 rows.

Run: `bash proof/run_all.sh tony=<ref> pr37=<ref>`, then `python3 proof/compare.py tony pr37` and `python3 proof/picture.py`. It needs ports 3000 and 3001. The results are in `results/`.

**The setup is trusted only if** all of these hold (`compare.py` checks them):
- the three ways record the same 12 rows
- a form that only shows a message after a save looks right (known to work)
- a typed name that was not saved looks unsaved, and leaving is refused (known to be unsaved)

`results/faulty/` holds two results of mistakes that were made while building this. `compare.py` rejects both.
