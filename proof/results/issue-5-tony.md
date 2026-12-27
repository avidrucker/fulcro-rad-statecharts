# Issue 5, Tony's code as it is

## 🟡 NEEDS A HUMAN: 38% green

3 green, 1 red, 4 open.


**Next steps, most important first:**

1. ❗ **After coming back, do the rows fit the filter and the page on the screen?** Now: ✅ yes. 💬 Ask a person what the code should do. Build nothing yet. Whom: Tony, with issue 23. So far: Open question: issue 23 ("should page 2 show rows of an earlier filter?"). Avi: this is a product question.
2. ❗ **Does it follow the spec?** Now: 🤐 the spec says nothing. 💬 Ask a person what the code should do. Build nothing yet. Whom: Tony. So far: Tony's spec.
3. 💡 **After coming back, is the user's filter still there?** Now: ↩️ no, it is back at the default. 💬 Ask a person what the code should do. Build nothing yet. Whom: Tony, with issue 24. So far: Open question: issue 24 ("should a container keep the filter that the user typed?").
4. 💡 **What settles it?** Now: 🧠 it makes the most sense, with the reason written down. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
5. 💡 **Is there a concrete solution?** Now: 🕳️ none. ⚖️ Fix it, or accept it and write down why. Wanted: Avi asked for this axis.

**Question:** When the user comes back to a dashboard, is the filter that they typed still there?

- **The user does:** The user opens a dashboard, types "paid" in its filter, leaves, and comes back without a link.
- **What happens:** With Tony's code today: the filter is back at "all", and all tickets are shown.
- **What was expected:** The filter is still "paid", as in a report outside a dashboard.

**Who decides what**

| | Layer | Decides here | Where to look | Whom to ask |
|---|---|---|---|---|
| 🧩 | the app | Which filters the dashboard has, and their defaults | The app's own requirements | whoever owns the product |
| 👉 📊 | this library, fulcro-rad-statecharts | What happens when the user comes back to a dashboard | docs/ai/specs/ and the CLAUDE.md files on rad-parity | Tony |
| 📐 | Fulcro RAD, the original | How a dashboard fills in its filters when it starts | The help texts in its *_options.cljc files, its code, and its Developers Guide | Tony |
| ⚛️ | Fulcro | nothing in this case | The help texts in its code, and the Fulcro book | Tony |
| ⚙️ | the statecharts library | nothing in this case | Its guide, and the SCXML standard that it follows | Tony |

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| 🟡 | ❗ | After coming back, do the rows fit the filter and the page on the screen? | ✅ yes | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟡 | 💡 | After coming back, is the user's filter still there? | ↩️ no, it is back at the default | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| ➖ | 💡 | If the app says to keep the rows, are they kept? | ➖ does not apply |  | From the recorded runs | ➖ Skip the question |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🔴 | 💡 | Is there a concrete solution? | 🕳️ none | 5/5 | Nothing is changed | ⚖️ Fix it, or accept it and write down why |  |
| 🟡 | ❗ | Does it follow the spec? | 🤐 the spec says nothing | 4/5 | No requirement says what happens to a typed filter. rp-05 requirement 1 asks for a test of coming back to a dashboard, without saying what must be there. container-statechart.md has a comment in an example, "re-initialize params". For reports, his code and the original use that same step, and there it keeps the typed value. The help text of ro/controls in the original RAD says it for reports: with :retain?, the value on the screen goes before the default. **Doubt:** The example in container-statechart.md, taken by itself, points to the default | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟢 | 💡 | Does the original RAD do the same? | 🟰 yes | 4/5 | The original has no step for coming back. Its container fills in the link, the history or the default when it starts. **Doubt:** Read in the code of fulcro-rad 1.6.24, not run | ✅ Nothing to do |  |
| 🟢 | 💡 | Whose concern is it: where is it defined what should happen? | 📊 this library, fulcro-rad-statecharts | 4/5 | A step for coming back to a dashboard exists only here. The original has none, it starts the dashboard anew. **Doubt:** The layers share the work, so this is the one where the rule is written, not the only one involved | ✅ Nothing to do |  |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | 3/5 | A report outside a dashboard keeps it. **Doubt:** Avi has not looked at this case yet | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
|  |  | Can the library do it today? | 💪 yes | 4/5 | The app can put the value in the link. **Doubt:** The story with a new link shows that a link wins. Nobody tried it for this purpose |  |  |
|  |  | Where does it matter? | 🖥️ front end | 5/5 | The filter lives in the browser |  |  |
|  |  | Who chooses the behavior? | 🏛️ fixed by the library | 4/5 | No option for it. **Doubt:** From reading the code |  |  |
|  |  | When does it happen? | ➖ does not apply |  | Nothing is saved in this case |  |  |
|  |  | How bad is it when it goes wrong? | 🟡 looks only | 4/5 | The user types the filter again. The rows fit the filter that is shown. **Doubt:** Easy to overlook that the filter has changed |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
