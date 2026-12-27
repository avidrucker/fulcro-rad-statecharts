# Issue 6, with option C: trigger first, then mark only what was stored as saved

## 🟡 NEEDS A HUMAN: 50% green

4 green, 1 red, 3 open.

- Decide or find out: Does the original RAD do the same? (🔀 no, something else)
- Decide or find out: Is it the library's job? (📚 library, ⏳ Avi has not decided)
- Decide or find out: What settles it? (🧠 it makes the most sense, with the reason written down, 📌 Avi: for now)
- 💡 Red, not strict: Does it follow the spec? 🙅 no, it goes against it

**Question:** May the form say "no unsaved changes" while the screen shows something that is not stored?

- **The user does:** The user changes a customer and clicks Save. After the save, the app's own code changes a field: it tidies the name, or it empties the password box.
- **What happens:** With Tony's code today: the form says "unsaved changes" right after the save, also for the emptied password box. With PR 37: the form says "no unsaved changes", also for the tidied name, which was never stored.
- **What was expected:** A tidied name that is not stored counts as unsaved. An emptied password box does not, if the app says that it is no change.

| | | Axis | Answer | Why | Avi |
|---|---|---|---|---|---|
| 🟢 | ❗ | When something on the screen is not stored, does the form say so? | ⚠️ yes, it says so | From the recorded runs |  |
| 🟢 | 💡 | Is there a false warning, when everything is stored? | 🔕 no | From the recorded runs |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | See above |  |
| 🟢 | 💡 | Is there a concrete solution? | 🔧 built and tested | Branch experiment/issue-43-option-c, a scratch version |  |
| 🔴 | 💡 | Does it follow the spec? | 🙅 no, it goes against it | Requirement 2: keep how the old form tracks unsaved changes. Option C runs the steps in the old order, but it doesn't count the trigger's changes as saved, and the old form does |  |
| 🟡 | 💡 | Does the original RAD do the same? | 🔀 no, something else | The original also counts the trigger's own changes as saved (issue 6) |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | The library decides what "unsaved" means. Which value to keep is the app's choice | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | "No unsaved changes" tells the user that what they see is stored | 📌 Avi: for now |
|  |  | Can the library do it today? | 💪 yes | The app can call Fulcro's own fs/entity->pristine* in its trigger to say that a change is no change |  |
|  |  | Where does it matter? | 🖥️ front end | The word "unsaved" exists only in the browser |  |
|  |  | Who chooses the behavior? | 🚪 an escape hatch | No option for it, only the call named above |  |
|  |  | When does it happen? | ⏩ after it | In the :saved trigger |  |
|  |  | How bad is it when it goes wrong? | 🔴 lost data | A change is lost without a warning |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
