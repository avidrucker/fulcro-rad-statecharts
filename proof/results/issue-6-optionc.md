# Issue 6, with option C: trigger first, then mark only what was stored as saved

## 🔴 FAIL: 50% green

4 green, 2 red, 2 open.

- ❗ Does it follow the spec? 🙅 no, it goes against it. Tony's spec says what the library should do

**Next steps, most important first:**

1. ❗ **Does it follow the spec?** Now: 🙅 no, it goes against it. 🔧 Fix the code. This version fails until then. Wanted: Tony's spec.
2. ❗ **When something on the screen is not stored, does the form say so?** Now: ⚠️ yes, it says so. 💬 Ask a person what the code should do. Build nothing yet. Whom: Tony, with issue 25. So far: Avi, for now: the form may not say "no unsaved changes" when something is not stored. Open question: issue 25.
3. 💡 **What settles it?** Now: 🧠 it makes the most sense, with the reason written down. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
4. 💡 **Does the original RAD do the same?** Now: 🔀 no, something else. ⚖️ Fix it, or accept it and write down why. Wanted: Tony's goal for this version.

**Question:** May the form say "no unsaved changes" while the screen shows something that is not stored?

- **The user does:** The user changes a customer and clicks Save. After the save, the app's own code changes a field: it tidies the name, or it empties the password box.
- **What happens:** With Tony's code today: the form says "unsaved changes" right after the save, also for the emptied password box. With PR 37: the form says "no unsaved changes", also for the tidied name, which was never stored.
- **What was expected:** A tidied name that is not stored counts as unsaved. An emptied password box does not, if the app says that it is no change.

**Who decides what**

| | Layer | Decides here | Where to look | Whom to ask |
|---|---|---|---|---|
| 🧩 | the app | What its own code changes after a save, and which value it wants to keep | The app's own requirements | whoever owns the product |
| 📊 | this library, fulcro-rad-statecharts | Doing the same steps with a statechart | docs/ai/specs/ and the CLAUDE.md files on rad-parity | Tony |
| 👉 📐 | Fulcro RAD, the original | The steps after a save, and when the form counts as saved | The help texts in its *_options.cljc files, its code, and its Developers Guide | Tony |
| ⚛️ | Fulcro | What "unsaved" means: a field differs from the copy that was marked as saved | The help texts in its code, and the Fulcro book | Tony |
| ⚙️ | the statecharts library | nothing in this case | Its guide, and the SCXML standard that it follows | Tony |

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| 🟡 | ❗ | When something on the screen is not stored, does the form say so? | ⚠️ yes, it says so | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟢 | 💡 | Is there a false warning, when everything is stored? | 🔕 no | 5/5 | From the recorded runs | ✅ Nothing to do |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🟢 | 💡 | Is there a concrete solution? | 🔧 built and tested | 5/5 | Branch experiment/issue-43-option-c, a scratch version | ✅ Nothing to do |  |
| 🔴 | ❗ | Does it follow the spec? | 🙅 no, it goes against it | 4/5 | Requirement 2: keep how the old form tracks unsaved changes. Option C runs the steps in the old order, but it doesn't count the trigger's changes as saved, and the old form does. **Doubt:** The rule says all existing form behaviors, and names dirty tracking, but not this very case. His later review (review-forms.md) calls the saved event "Works except URL", and does not mention the other order | 🔧 Fix the code. This version fails until then |  |
| 🔴 | 💡 | Does the original RAD do the same? | 🔀 no, something else | 4/5 | The original also counts the trigger's own changes as saved (issue 6). **Doubt:** The original did not run these stories. Taken from the comparison with PR 37 | ⚖️ Fix it, or accept it and write down why |  |
| 🟢 | 💡 | Whose concern is it: where is it defined what should happen? | 📐 Fulcro RAD, the original | 4/5 | The original RAD defines the steps after a save. This library has to do the same. **Doubt:** The layers share the work, so this is the one where the rule is written, not the only one involved | ✅ Nothing to do |  |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | 3/5 | "No unsaved changes" tells the user that what they see is stored. **Doubt:** The argument sounds right, but Avi is not sure | 💬 Ask a person what the code should do. Build nothing yet | 📌 Avi: for now |
|  |  | Can the library do it today? | 💪 yes | 5/5 | The app can call Fulcro's own fs/entity->pristine* in its trigger to say that a change is no change |  |  |
|  |  | Where does it matter? | 🖥️ front end | 4/5 | The word "unsaved" exists only in the browser. **Doubt:** Only the form was looked at, not every place in the library that uses the word |  |  |
|  |  | Who chooses the behavior? | 🚪 an escape hatch | 4/5 | No option for it, only the call named above. **Doubt:** Taken from a text search for "pristine" and "dirty" in the option files, not from the documentation |  |  |
|  |  | When does it happen? | ⏩ after it | 5/5 | In the :saved trigger |  |  |
|  |  | How bad is it when it goes wrong? | 🔴 lost data | 4/5 | A change is lost without a warning. **Doubt:** It depends on what the app changes |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
