# Issue 6, with PR 37

## 🔴 FAIL: 62% green

5 green, 1 red, 2 open.

- ❗ When something on the screen is not stored, does the form say so? ❌ no, nothing says so. The user loses something without a warning

**Question:** May the form say "no unsaved changes" while the screen shows something that is not stored?

- **The user does:** The user changes a customer and clicks Save. After the save, the app's own code changes a field: it tidies the name, or it empties the password box.
- **What happens:** With Tony's code today: the form says "unsaved changes" right after the save, also for the emptied password box. With PR 37: the form says "no unsaved changes", also for the tidied name, which was never stored.
- **What was expected:** A tidied name that is not stored counts as unsaved. An emptied password box does not, if the app says that it is no change.

| | | Axis | Answer | Why | Avi |
|---|---|---|---|---|---|
| 🔴 | ❗ | When something on the screen is not stored, does the form say so? | ❌ no, nothing says so | From the recorded runs |  |
| 🟢 | 💡 | Is there a false warning, when everything is stored? | 🔕 no | From the recorded runs |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | See above |  |
| 🟢 | 💡 | Is there a concrete solution? | 🔧 built and tested | PR 37 |  |
| 🟢 | 💡 | Does it follow the spec? | 📜 yes | Requirement 2: keep how the old form tracks unsaved changes. PR 37 gives the same results as the old form |  |
| 🟢 | 💡 | Does the original RAD do the same? | 🟰 yes | Same results as fulcro-rad 1.6.24 on the real server (issue 6) |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | The library decides what "unsaved" means. Which value to keep is the app's choice | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | "No unsaved changes" tells the user that what they see is stored | 📌 Avi: for now |
|  |  | Can the library do it today? | 💪 yes | The app can call Fulcro's own fs/entity->pristine* in its trigger to say that a change is no change |  |
|  |  | Where does it matter? | 🖥️ front end | The word "unsaved" exists only in the browser |  |
|  |  | Who chooses the behavior? | 🚪 an escape hatch | No option for it, only the call named above |  |
|  |  | When does it happen? | ⏩ after it | In the :saved trigger |  |
|  |  | How bad is it when it goes wrong? | 🔴 lost data | A change is lost without a warning |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
