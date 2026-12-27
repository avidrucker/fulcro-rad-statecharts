# Issue 5, with PR 36

## 🔴 FAIL: 25% green

2 green, 2 red, 4 open.

- ❗ Does it follow the spec? 🙅 no, it goes against it. Tony's spec says what the library should do

**Next steps, most important first:**

1. ❗ **Does it follow the spec?** Now: 🙅 no, it goes against it. 🔧 Fix the code. This version fails until then. Wanted: Tony's spec.
2. ❗ **After coming back, do the rows fit the filter and the page on the screen?** Now: ✅ yes. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi, or Tony. So far: Nobody wrote this down for coming back to a report.
3. 💡 **After coming back, is the user's filter still there?** Now: ✅ yes. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi, or Tony. So far: Reports keep it. For dashboards, see "Does it follow the spec?".
4. 💡 **Is it the library's job?** Now: 📚 library. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
5. 💡 **What settles it?** Now: 🧠 it makes the most sense, with the reason written down. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
6. 💡 **Does the original RAD do the same?** Now: 🔀 no, something else. ⚖️ Fix it, or accept it and write down why. Wanted: Tony's goal for this version.

**Question:** When the user comes back to a dashboard, is the filter that they typed still there?

- **The user does:** The user opens a dashboard, types "paid" in its filter, leaves, and comes back without a link.
- **What happens:** With Tony's code today: the filter is back at "all", and all tickets are shown.
- **What was expected:** The filter is still "paid", as in a report outside a dashboard.

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| 🟡 | ❗ | After coming back, do the rows fit the filter and the page on the screen? | ✅ yes | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟡 | 💡 | After coming back, is the user's filter still there? | ✅ yes | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| ➖ | 💡 | If the app says to keep the rows, are they kept? | ➖ does not apply |  | From the recorded runs | ➖ Skip the question |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🟢 | 💡 | Is there a concrete solution? | 🔧 built and tested | 5/5 | PR 36 | ✅ Nothing to do |  |
| 🔴 | ❗ | Does it follow the spec? | 🙅 no, it goes against it | 4/5 | Coming back fills in the filters anew. PR 36 keeps the typed value. **Doubt:** The spec's example fills in values from the link, the history or the default, and not from the screen. No sentence says that a typed value must go | 🔧 Fix the code. This version fails until then |  |
| 🔴 | 💡 | Does the original RAD do the same? | 🔀 no, something else | 4/5 | The original's container never looks at the value on the screen. **Doubt:** Read in the code of fulcro-rad 1.6.24, not run | ⚖️ Fix it, or accept it and write down why |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | 3/5 | The app has no part in it. **Doubt:** It is an opinion about how the work is divided | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | 3/5 | A report outside a dashboard keeps it. **Doubt:** Avi has not looked at this case yet | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
|  |  | Can the library do it today? | 💪 yes | 4/5 | The app can put the value in the link. **Doubt:** The story with a new link shows that a link wins. Nobody tried it for this purpose |  |  |
|  |  | Where does it matter? | 🖥️ front end | 5/5 | The filter lives in the browser |  |  |
|  |  | Who chooses the behavior? | 🏛️ fixed by the library | 4/5 | No option for it. **Doubt:** From reading the code |  |  |
|  |  | When does it happen? | ➖ does not apply |  | Nothing is saved in this case |  |  |
|  |  | How bad is it when it goes wrong? | 🟡 looks only | 4/5 | The user types the filter again. The rows fit the filter that is shown. **Doubt:** Easy to overlook that the filter has changed |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
