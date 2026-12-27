# Issue 5, Tony's code as it is

## 🟡 NEEDS A HUMAN: 25% green

2 green, 1 red, 5 open.


**Next steps, most important first:**

1. ❗ **After coming back, do the rows fit the filter and the page on the screen?** Now: ✅ yes. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi, or Tony. So far: Nobody wrote this down for coming back to a report.
2. ❗ **Does it follow the spec?** Now: 🤐 the spec says nothing. 💬 Ask a person what the code should do. Build nothing yet. Whom: Tony. So far: Tony's spec.
3. 💡 **After coming back, is the user's filter still there?** Now: ↩️ no, it is back at the default. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi, or Tony. So far: Reports keep it. For dashboards, see "Does it follow the spec?".
4. 💡 **Is it the library's job?** Now: 📚 library. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
5. 💡 **What settles it?** Now: 🧠 it makes the most sense, with the reason written down. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
6. 💡 **Is there a concrete solution?** Now: 🕳️ none. ⚖️ Fix it, or accept it and write down why. Wanted: Avi asked for this axis.

**Question:** When the user comes back to a dashboard, is the filter that they typed still there?

- **The user does:** The user opens a dashboard, types "paid" in its filter, leaves, and comes back without a link.
- **What happens:** With Tony's code today: the filter is back at "all", and all tickets are shown.
- **What was expected:** The filter is still "paid", as in a report outside a dashboard.

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| 🟡 | ❗ | After coming back, do the rows fit the filter and the page on the screen? | ✅ yes | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟡 | 💡 | After coming back, is the user's filter still there? | ↩️ no, it is back at the default | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| ➖ | 💡 | If the app says to keep the rows, are they kept? | ➖ does not apply |  | From the recorded runs | ➖ Skip the question |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🔴 | 💡 | Is there a concrete solution? | 🕳️ none | 5/5 | Nothing is changed | ⚖️ Fix it, or accept it and write down why |  |
| 🟡 | ❗ | Does it follow the spec? | 🤐 the spec says nothing | 4/5 | No requirement says what happens to a typed filter. rp-05 requirement 1 asks for a test of coming back to a dashboard, without saying what must be there. container-statechart.md has a comment in an example, "re-initialize params". For reports, his code and the original use that same step, and there it keeps the typed value. **Doubt:** The example in container-statechart.md, taken by itself, points to the default | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟢 | 💡 | Does the original RAD do the same? | 🟰 yes | 4/5 | The original has no step for coming back. Its container fills in the link, the history or the default when it starts. **Doubt:** Read in the code of fulcro-rad 1.6.24, not run | ✅ Nothing to do |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | 3/5 | The app has no part in it. **Doubt:** It is an opinion about how the work is divided | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | 3/5 | A report outside a dashboard keeps it. **Doubt:** Avi has not looked at this case yet | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
|  |  | Can the library do it today? | 💪 yes | 4/5 | The app can put the value in the link. **Doubt:** The story with a new link shows that a link wins. Nobody tried it for this purpose |  |  |
|  |  | Where does it matter? | 🖥️ front end | 5/5 | The filter lives in the browser |  |  |
|  |  | Who chooses the behavior? | 🏛️ fixed by the library | 4/5 | No option for it. **Doubt:** From reading the code |  |  |
|  |  | When does it happen? | ➖ does not apply |  | Nothing is saved in this case |  |  |
|  |  | How bad is it when it goes wrong? | 🟡 looks only | 4/5 | The user types the filter again. The rows fit the filter that is shown. **Doubt:** Easy to overlook that the filter has changed |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
