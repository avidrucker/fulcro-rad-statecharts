# Issue 28: a form's `:saved` trigger, and "unsaved changes"

The same situations on three versions. The server is faked: it stores what each save sends.

| Situation | Original RAD 1.6.24 | Tony's `rad-parity` 9ec570f | PR 37 (4b02d8f) |
|---|---|---|---|
| 1. The trigger empties the password box. Does the form have unsaved changes? | no | **yes** | no |
| 3. Then the user saves again. Which password does the server have? | the new one | **an empty one** | the new one |
| 4. The trigger sets an email that the server doesn't have. Unsaved changes? | no | **yes** | no |
| 5. Then the user saves again. Does the server get that email? | no | **yes** | no |
| 6. The trigger empties the box, and marks the form as saved itself. Unsaved changes? | not run | no | no |
| 7. The trigger sets an email and starts a second save. Does the server get that email? | no | no | no |
| 8. The `:on-saved` transaction empties the box. Unsaved changes? | yes | no | no |

Situation 8: the tests run transactions immediately. A real app can queue them, and that was not run.

- `this_library.clj` runs on this library. Set `SPEC` to the path of `form_saved_trigger_spec.cljc`, whose app and fake server it uses.
- `original_rad.clj` runs on the original RAD.

Both were run with babashka, with the library's test classpath.
