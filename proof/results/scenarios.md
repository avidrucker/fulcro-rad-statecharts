# The rules of PRs 31 to 37, and where each one comes from

Made by `scenarios.py` from the files in `proof/scenarios`. Do not edit.

20 rules. ✅ settled: 8, 👓 our reading: 3, 📌 for now: 1, ❓ open question: 3, 💡 proposal: 4, ⚔️ disputed: 1.

## Look here first (11)

| PR | Rule | Why |
|---|---|---|
| 32 | Then the other form MUST still show the name that the user typed | directed by: ??? |
| 32 | Then the server MUST receive part "1-23" and no other part | directed by: ??? |
| 33 | Then the report MUST NOT load the rows again | directed by: ???, a source says otherwise |
| 33 | Then the report MUST load the rows again | directed by: ??? |
| 34 | Then the server MUST receive the new address with that street | directed by: ??? |
| 35 | Then page 2 MUST show only tickets that fit the filter "paid" | directed by: ??? |
| 35 | Then page 2 MUST show the tickets that are on page 2 in the database now | directed by: ??? |
| 36 | Then the filter SHOULD still be "paid" | directed by: ??? |
| 36 | Then the filter MUST be "all" | directed by: ??? |
| 37 | Then the server MUST NOT receive an empty password | directed by: ??? |
| 37 | Then the form MUST NOT say "no unsaved changes" while the tidy name is not stored | a source says otherwise, the PR does not meet it |

## All rules

| PR | Rule | Status | Author | Directed by | Rests on | Met by Tony's code | Met with the PR |
|---|---|---|---|---|---|---|---|
| 31 | Then the build MUST finish with 0 warnings | ✅ settled | Claude | Avi | Tony's spec: [rp-01-test-harness-and-packaging.md, line 59](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/rad-parity/rp-01-test-harness-and-packaging.md#L59) "compile with 0 warnings" | **no** | yes |
| 31 | And the tests MUST pass | ✅ settled | Claude | Avi | Tony's spec: [rp-01b-test-harness-followups.md, line 46](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/rad-parity/rp-01b-test-harness-followups.md#L46) "CLJS `ci-tests` + karma are green" | **no** | yes |
| 32 | Then the other form MUST still show the name that the user typed | 💡 proposal | Claude | ??? | [issue 18](https://github.com/avidrucker/fulcro-rad-statecharts/issues/18) | **no** | yes |
| 32 | Then the server MUST receive part "1-23" and no other part | 💡 proposal | Claude | ??? | [issue 18](https://github.com/avidrucker/fulcro-rad-statecharts/issues/18) | **no** | yes |
| 32 | Then the two session ids MUST NOT be the same | ✅ settled | Claude | Avi | Tony's spec: [session-id-convention.md, line 54](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/session-id-convention.md#L54) "a deterministic, collision-free conversion" | **no** | yes |
| 33 | Then the report MUST NOT load the rows again | ⚔️ disputed | Claude | ??? | original RAD: report_options.cljc, line 541 "(NO NIL PUNNING!)". **Against:** Tony's spec: [rp-10-report-options-parity.md, line 72](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/rad-parity/rp-10-report-options-parity.md#L72) "uses `boolean`, like the standard chart" | **no** | yes |
| 33 | Then the report MUST load the rows again | ✅ settled | Claude | ??? | original RAD: report_options.cljc, line 540 "returns a non-nil result, THEN it will be used" | yes | yes |
| 34 | Then the form MUST show an empty address to fill in | ✅ settled | Claude | Avi | Tony's spec: [rp-07-form-lifecycle-parity.md, line 36](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md#L36) "The autocreated child has form config" | **no** | yes |
| 34 | And the form MUST NOT have unsaved changes | ✅ settled | Claude | Avi | Tony's spec: [rp-07-form-lifecycle-parity.md, line 36](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md#L36) "is **not** dirty and doesn't block routing" | **no** | yes |
| 34 | Then the app MUST let the user leave without a warning | ✅ settled | Claude | Avi | Tony's spec: [rp-07-form-lifecycle-parity.md, line 36](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md#L36) "is **not** dirty and doesn't block routing" | **no** | yes |
| 34 | Then the server MUST receive the new address with that street | 💡 proposal | Claude | ??? | [issue 3](https://github.com/avidrucker/fulcro-rad-statecharts/issues/3) | **no** | yes |
| 35 | Then page 2 MUST show only tickets that fit the filter "paid" | ❓ open question | Claude | ??? | [issue 23](https://github.com/avidrucker/fulcro-rad-statecharts/issues/23) | **no** | yes |
| 35 | Then page 2 MUST show the tickets that are on page 2 in the database now | ❓ open question | Claude | ??? | [issue 23](https://github.com/avidrucker/fulcro-rad-statecharts/issues/23) | **no** | yes |
| 35 | Then the report MUST NOT load them again | ✅ settled | Claude | Avi | Tony's spec: [report-statechart.md, line 80](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/report-statechart.md#L80) "navigating to a cached page avoids re-load" | yes | yes |
| 36 | Then the filter SHOULD still be "paid" | ❓ open question | Claude | ??? | [issue 24](https://github.com/avidrucker/fulcro-rad-statecharts/issues/24) | **no** | yes |
| 36 | Then the filter MUST be "open" | 👓 our reading | Claude | Avi | Tony's spec: [container-statechart.md, line 31](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/container-statechart.md#L31) "from route params, history params, or defaults" | yes | yes |
| 36 | Then the filter MUST be "all" | 👓 our reading | Claude | ??? | original RAD: report_options.cljc, line 192 "the in-state value to be retained" | yes | yes |
| 37 | Then the form MUST NOT have unsaved changes | 👓 our reading | Claude | Avi | Tony's spec: [form-statechart.md, line 18](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/form-statechart.md#L18) "Preserve all existing form behaviors" | **no** | yes |
| 37 | Then the server MUST NOT receive an empty password | 💡 proposal | Claude | ??? | [issue 6](https://github.com/avidrucker/fulcro-rad-statecharts/issues/6) | **no** | yes |
| 37 | Then the form MUST NOT say "no unsaved changes" while the tidy name is not stored | 📌 for now | Claude | Avi | [issue 40](https://github.com/avidrucker/fulcro-rad-statecharts/issues/40#issuecomment-8124026354). **Against:** Tony's spec: [form-statechart.md, line 18](https://github.com/fulcrologic/fulcro-rad-statecharts/blob/9ec570f/docs/ai/specs/form-statechart.md#L18) "Preserve all existing form behaviors" | yes | **no** |
