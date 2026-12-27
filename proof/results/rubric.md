## Fact: whose name is it?

| Story | Step | tony: screen | tony: database | tony: do they agree? | pr37: screen | pr37: database | pr37: do they agree? |
|---|---|---|---|---|---|---|---|
| message | opened | 🗄️ server | 🗄️ server | ✅ same | 🗄️ server | 🗄️ server | ✅ same |
| message | saved | ⌨️ user | ⌨️ user | ✅ same | ⌨️ user | ⌨️ user | ✅ same |
| message | saved again | ⌨️ user | ⌨️ user | ✅ same | ⌨️ user | ⌨️ user | ✅ same |
| message | reloaded | ⌨️ user | ⌨️ user | ✅ same | ⌨️ user | ⌨️ user | ✅ same |
| tidy | opened | 🗄️ server | 🗄️ server | ✅ same | 🗄️ server | 🗄️ server | ✅ same |
| tidy | saved | 🧹 app | ⌨️ user | ⚠️ differ, the form says so | 🧹 app | ⌨️ user | ❌ differ, and nothing says so |
| tidy | saved again | 🧹 app | 🧹 app | ✅ same | 🧹 app | ⌨️ user | ❌ differ, and nothing says so |
| tidy | reloaded | 🧹 app | 🧹 app | ✅ same | ⌨️ user | ⌨️ user | ✅ same |
| not saved | typed | ⌨️ user | 🗄️ server | ⚠️ differ, the form says so | ⌨️ user | 🗄️ server | ⚠️ differ, the form says so |

## Decision: whose name should it be?

| | Question | Claude (opinion) | Avi (decides) | tony | pr37 |
|---|---|---|---|---|---|
| D1 | Once the form says "no unsaved changes", whose name should be in the database? | 🧹 app | ➖ not ours to decide: Whoever builds the app chooses this. The library can't know which name the app wants to keep. | ➖ | ➖ |
| D2 | May the form say "no unsaved changes" while the screen and the database show different names? | no | ⏳ not decided | ⏳ open. By Claude's opinion: met | ⏳ open. By Claude's opinion: not met |
