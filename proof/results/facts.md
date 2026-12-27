| Story | Step | tony | pr37 | optionc |
|---|---|---|---|---|
| message | saved | ✅  | ✅  | ✅  |
| message | saved again | ✅  | ✅  | ✅  |
| message | reloaded | ✅  | ✅  | ✅  |
| not saved | typed | ⚠️ name: ⌨️/🗄️ | ⚠️ name: ⌨️/🗄️ | ⚠️ name: ⌨️/🗄️ |
| tidy | saved | ⚠️ name: 🧹/⌨️ | ❌ name: 🧹/⌨️ | ⚠️ name: 🧹/⌨️ |
| tidy | saved again | ✅  | ❌ name: 🧹/⌨️ | ✅  |
| tidy | reloaded | ✅  | ✅  | ✅  |
| password | saved | ⚠️ password: 🧹/⌨️ | ❌ password: 🧹/⌨️ | ⚠️ password: 🧹/⌨️ |
| password | saved again | ⚠️ password: 🧹/⌨️ | ❌ password: 🧹/⌨️ | ⚠️ password: 🧹/⌨️ |
| password | reloaded | ✅  | ✅  | ✅  |
| password, said | saved | 🙈 password: 🧹/⌨️ | 🙈 password: 🧹/⌨️ | 🙈 password: 🧹/⌨️ |
| password, said | saved again | 🙈 password: 🧹/⌨️ | 🙈 password: 🧹/⌨️ | 🙈 password: 🧹/⌨️ |
| password, said | reloaded | ✅  | ✅  | ✅  |
| both, said | saved | ⚠️ name: 🧹/⌨️, password: 🧹/⌨️ | ❌ name: 🧹/⌨️, password: 🧹/⌨️ | ⚠️ name: 🧹/⌨️, password: 🧹/⌨️ |
| message | leave after it | allowed | allowed | allowed |
| not saved | leave after it | refused | refused | refused |
| tidy | leave after it | refused | allowed | refused |
| password | leave after it | refused | allowed | refused |
| password, said | leave after it | allowed | allowed | allowed |

✅ all is stored, and the form says so, ⚠️ something is not stored, and the form says so, ❌ something is not stored, and nothing says so, 🙈 differs on purpose: the app said so, 🔔 false warning: all is stored. For a value that differs: who wrote it on the screen / in the database (🗄️ was there before, ⌨️ user, 🧹 app).

Setup for tony: trusted

Setup for pr37: trusted

Setup for optionc: trusted
