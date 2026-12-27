# Issue 6, with PR 37

## 🔴 FAIL: 50% green

4 green, 1 red, 3 open.

- ❗ When something on the screen is not stored, does the form say so? ❌ no, nothing says so. The user loses something without a warning

**Next steps, most important first:**

1. ❗ **When something on the screen is not stored, does the form say so?** 🔧 Fix it. The case fails until then. Now: ❌ no, nothing says so
2. ❗ **Does it follow the spec?** 💬 Ask the person who knows what it means: Tony. Does "preserve dirty tracking" also cover a field that the app changes after a save? We say "📜 yes" with 3/5. The rule names dirty tracking, but not this case. Tony's own code does it the other way, and he has not said why
3. 💡 **Is it the library's job?** 🙋 Avi decides. Now: 📚 library
4. 💡 **What settles it?** 🙋 Avi decides. Now: 🧠 it makes the most sense, with the reason written down

**Question:** May the form say "no unsaved changes" while the screen shows something that is not stored?

- **The user does:** The user changes a customer and clicks Save. After the save, the app's own code changes a field: it tidies the name, or it empties the password box.
- **What happens:** With Tony's code today: the form says "unsaved changes" right after the save, also for the emptied password box. With PR 37: the form says "no unsaved changes", also for the tidied name, which was never stored.
- **What was expected:** A tidied name that is not stored counts as unsaved. An emptied password box does not, if the app says that it is no change.

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| 🔴 | ❗ | When something on the screen is not stored, does the form say so? | ❌ no, nothing says so | 5/5 | From the recorded runs | 🔧 Fix it. The case fails until then |  |
| 🟢 | 💡 | Is there a false warning, when everything is stored? | 🔕 no | 5/5 | From the recorded runs | ✅ Nothing to do |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🟢 | 💡 | Is there a concrete solution? | 🔧 built and tested | 5/5 | PR 37 | ✅ Nothing to do |  |
| 🟡 | ❗ | Does it follow the spec? | 📜 yes | 3/5 | Requirement 2: keep how the old form tracks unsaved changes. PR 37 gives the same results as the old form. **Doubt:** The rule names dirty tracking, but not this case. Tony's own code does it the other way, and he has not said why | 💬 Ask the person who knows what it means |  |
| 🟢 | 💡 | Does the original RAD do the same? | 🟰 yes | 5/5 | Same results as fulcro-rad 1.6.24 on the real server (issue 6) | ✅ Nothing to do |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | 3/5 | The library decides what "unsaved" means. Which value to keep is the app's choice. **Doubt:** It is an opinion about how the work is divided | 🙋 Avi decides | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | 3/5 | "No unsaved changes" tells the user that what they see is stored. **Doubt:** The argument sounds right, but Avi is not sure | 🙋 Avi decides | 📌 Avi: for now |
|  |  | Can the library do it today? | 💪 yes | 5/5 | The app can call Fulcro's own fs/entity->pristine* in its trigger to say that a change is no change |  |  |
|  |  | Where does it matter? | 🖥️ front end | 4/5 | The word "unsaved" exists only in the browser. **Doubt:** Only the form was looked at, not every place in the library that uses the word |  |  |
|  |  | Who chooses the behavior? | 🚪 an escape hatch | 4/5 | No option for it, only the call named above. **Doubt:** Taken from a text search for "pristine" and "dirty" in the option files, not from the documentation |  |  |
|  |  | When does it happen? | ⏩ after it | 5/5 | In the :saved trigger |  |  |
|  |  | How bad is it when it goes wrong? | 🔴 lost data | 4/5 | A change is lost without a warning. **Doubt:** It depends on what the app changes |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
