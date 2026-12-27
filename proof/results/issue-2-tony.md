# Issue 2, Tony's code as it is

## 🟡 NEEDS A HUMAN: 57% green

4 green, 2 red, 1 open.


**Next steps, most important first:**

1. 💡 **What settles it?** Now: 📜 the spec. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
2. 💡 **If the app says to keep the rows, are they kept?** Now: 🔄 no, they are loaded again. ⚖️ Fix it, or accept it and write down why. Wanted: The help text of ro/load-cache-expired? in fulcro-rad 1.6.24: any answer but nil is used.
3. 💡 **Is there a concrete solution?** Now: 🕳️ none. ⚖️ Fix it, or accept it and write down why. Wanted: Avi asked for this axis.

**Question:** If the app answers false in ro/load-cache-expired?, must the report keep its rows?

- **The user does:** The app says in ro/load-cache-expired?: the rows never expire (it returns false). The user opens the report, leaves, and comes back.
- **What happens:** With Tony's code today: the rows are loaded again, as if the app had said nothing.
- **What was expected:** The rows are kept, because the app said so.

**Who decides what**

| | Layer | Decides here | Where to look | Whom to ask |
|---|---|---|---|---|
| 🧩 | the app | Whether its rows are still good: it answers true, false or nil | The app's own requirements | whoever owns the product |
| 📊 | this library, fulcro-rad-statecharts | Asking the app, and acting on the answer | docs/ai/specs/ and the CLAUDE.md files on rad-parity | Tony |
| 👉 📐 | Fulcro RAD, the original | What the three answers mean | The help texts in its *_options.cljc files, its code, and its Developers Guide | Tony |
| ⚛️ | Fulcro | nothing in this case | The help texts in its code, and the Fulcro book | Tony |
| ⚙️ | the statecharts library | nothing in this case | Its guide, and the SCXML standard that it follows | Tony |

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| ➖ | ❗ | After coming back, do the rows fit the filter and the page on the screen? | ➖ does not apply |  | From the recorded runs | ➖ Skip the question |  |
| ➖ | 💡 | After coming back, is the user's filter still there? | ➖ does not apply |  | This case is not about the filter | ➖ Skip the question |  |
| 🔴 | 💡 | If the app says to keep the rows, are they kept? | 🔄 no, they are loaded again | 5/5 | From the recorded runs | ⚖️ Fix it, or accept it and write down why |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🔴 | 💡 | Is there a concrete solution? | 🕳️ none | 5/5 | Nothing is changed | ⚖️ Fix it, or accept it and write down why |  |
| 🟢 | ❗ | Does it follow the spec? | 📜 yes | 4/5 | rp-10 requirement 12 names `boolean` as the way the standard report does it. `boolean` treats false like no answer. **Doubt:** The requirement is about incrementally loaded reports and takes the standard report as the example to follow. The help text of the original RAD says the opposite: any answer but nil is used. So this may be an oversight | ✅ Nothing to do |  |
| 🟢 | 💡 | Does the original RAD do the same? | 🟰 yes | 4/5 | The same line is in the original. **Doubt:** Read in the code of fulcro-rad 1.6.24, not run | ✅ Nothing to do |  |
| 🟢 | 💡 | Whose concern is it: where is it defined what should happen? | 📐 Fulcro RAD, the original | 4/5 | The option and its help text belong to the original RAD. This library reads the same option. **Doubt:** The layers share the work, so this is the one where the rule is written, not the only one involved | ✅ Nothing to do |  |
| 🟡 | 💡 | What settles it? | 📜 the spec | 3/5 | Tony wrote it down in rp-10 requirement 12. **Doubt:** Avi has not looked at this case yet | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
|  |  | Can the library do it today? | 🚫 no | 5/5 | Not for false. Only true, which forces a load, works |  |  |
|  |  | Where does it matter? | 🖥️ front end | 5/5 | The rows are kept in the browser |  |  |
|  |  | Who chooses the behavior? | 🎛️ an option | 5/5 | ro/load-cache-expired? |  |  |
|  |  | When does it happen? | ➖ does not apply |  | Nothing is saved in this case |  |  |
|  |  | How bad is it when it goes wrong? | 🟡 looks only | 4/5 | An extra load. The rows are right. **Doubt:** It costs more when the load is slow |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
