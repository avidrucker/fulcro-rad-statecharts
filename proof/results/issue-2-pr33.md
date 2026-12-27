# Issue 2, with PR 33

## 🔴 FAIL: 43% green

3 green, 2 red, 2 open.

- ❗ Does it follow the spec? 🙅 no, it goes against it. Tony's spec says what the library should do

**Next steps, most important first:**

1. ❗ **Does it follow the spec?** Now: 🙅 no, it goes against it. 🔧 Fix the code. This version fails until then. Wanted: Tony's spec.
2. 💡 **Is it the library's job?** Now: 📚 library. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
3. 💡 **What settles it?** Now: 📜 the spec. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
4. 💡 **Does the original RAD do the same?** Now: 🔀 no, something else. ⚖️ Fix it, or accept it and write down why. Wanted: Tony's goal for this version.

**Question:** If the app answers false in ro/load-cache-expired?, must the report keep its rows?

- **The user does:** The app says in ro/load-cache-expired?: the rows never expire (it returns false). The user opens the report, leaves, and comes back.
- **What happens:** With Tony's code today: the rows are loaded again, as if the app had said nothing.
- **What was expected:** The rows are kept, because the app said so.

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| ➖ | ❗ | After coming back, do the rows fit the filter and the page on the screen? | ➖ does not apply |  | From the recorded runs | ➖ Skip the question |  |
| ➖ | 💡 | After coming back, is the user's filter still there? | ➖ does not apply |  | This case is not about the filter | ➖ Skip the question |  |
| 🟢 | 💡 | If the app says to keep the rows, are they kept? | ✅ yes | 5/5 | From the recorded runs | ✅ Nothing to do |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🟢 | 💡 | Is there a concrete solution? | 🔧 built and tested | 5/5 | PR 33 | ✅ Nothing to do |  |
| 🔴 | ❗ | Does it follow the spec? | 🙅 no, it goes against it | 4/5 | rp-10 requirement 12 names `boolean` as the way the standard report does it. PR 33 takes it out. **Doubt:** The requirement is about incrementally loaded reports and takes the standard report as the example to follow. The help text of the original RAD says the opposite: any answer but nil is used. So this may be an oversight | 🔧 Fix the code. This version fails until then |  |
| 🔴 | 💡 | Does the original RAD do the same? | 🔀 no, something else | 4/5 | The original ignores false too. **Doubt:** Read in the code of fulcro-rad 1.6.24, not run | ⚖️ Fix it, or accept it and write down why |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | 3/5 | The app has no part in it. **Doubt:** It is an opinion about how the work is divided | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 📜 the spec | 3/5 | Tony wrote it down in rp-10 requirement 12. **Doubt:** Avi has not looked at this case yet | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
|  |  | Can the library do it today? | 🚫 no | 5/5 | Not for false. Only true, which forces a load, works |  |  |
|  |  | Where does it matter? | 🖥️ front end | 5/5 | The rows are kept in the browser |  |  |
|  |  | Who chooses the behavior? | 🎛️ an option | 5/5 | ro/load-cache-expired? |  |  |
|  |  | When does it happen? | ➖ does not apply |  | Nothing is saved in this case |  |  |
|  |  | How bad is it when it goes wrong? | 🟡 looks only | 4/5 | An extra load. The rows are right. **Doubt:** It costs more when the load is slow |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
