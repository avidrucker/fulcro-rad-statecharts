# Issue 4, Tony's code as it is

## 🟡 NEEDS A HUMAN: 29% green

2 green, 1 red, 4 open.


**Next steps, most important first:**

1. ❗ **After coming back, do the rows fit the filter and the page on the screen?** Now: ❌ no, they belong to another filter. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi, or Tony. So far: Nobody wrote this down for coming back to a report.
2. ❗ **Does it follow the spec?** Now: 🤐 the spec says nothing. 💬 Ask a person what the code should do. Build nothing yet. Whom: Tony. So far: Tony's spec.
3. 💡 **Is it the library's job?** Now: 📚 library. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
4. 💡 **What settles it?** Now: 🧠 it makes the most sense, with the reason written down. 💬 Ask a person what the code should do. Build nothing yet. Whom: Avi. So far: Avi decides.
5. 💡 **Is there a concrete solution?** Now: 🕳️ none. ⚖️ Fix it, or accept it and write down why. Wanted: Avi asked for this axis.

**Question:** When the user comes back to a report with pages, may a page show rows from the visit before?

- **The user does:** A report shows 2 tickets on a page. The user opens it through a link to the open tickets, looks at page 2, leaves, comes back through a link to the paid tickets, and goes to page 2. Or: comes back to the open tickets after somebody added one.
- **What happens:** With Tony's code today: page 2 shows open tickets under the filter "paid". Or: page 2 shows the rows from before, so one ticket is on no page.
- **What was expected:** Every page shows the tickets that fit the filter, as they are in the database now.

| | | Axis | Answer | Confidence | Why | Next step | Avi |
|---|---|---|---|---|---|---|---|
| 🟡 | ❗ | After coming back, do the rows fit the filter and the page on the screen? | ❌ no, they belong to another filter | 5/5 | From the recorded runs | 💬 Ask a person what the code should do. Build nothing yet |  |
| ➖ | 💡 | After coming back, is the user's filter still there? | ➖ does not apply |  | This case is not about the filter | ➖ Skip the question |  |
| ➖ | 💡 | If the app says to keep the rows, are they kept? | ➖ does not apply |  | From the recorded runs | ➖ Skip the question |  |
| 🟢 | ❗ | Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | 4/5 | See above. **Doubt:** Claude wrote what was expected. Nobody else has confirmed it | ✅ Nothing to do |  |
| 🔴 | 💡 | Is there a concrete solution? | 🕳️ none | 5/5 | Nothing is changed | ⚖️ Fix it, or accept it and write down why |  |
| 🟡 | ❗ | Does it follow the spec? | 🤐 the spec says nothing | 4/5 | rp-04 requirement 6 empties the pages for Run, with a test that a stale page isn't shown. Coming back is not mentioned there. His review of reports (review-reports.md) lists coming back as "parity", so as nothing to repair. **Doubt:** A review is not a requirement, but it shows that he saw this step and reported no problem | 💬 Ask a person what the code should do. Build nothing yet |  |
| 🟢 | 💡 | Does the original RAD do the same? | 🟰 yes | 4/5 | handle-resume-report doesn't empty the pages either. **Doubt:** Read in the code of fulcro-rad 1.6.24, not run | ✅ Nothing to do |  |
| 🟡 | 💡 | Is it the library's job? | 📚 library | 3/5 | The app has no part in it. **Doubt:** It is an opinion about how the work is divided | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
| 🟡 | 💡 | What settles it? | 🧠 it makes the most sense, with the reason written down | 3/5 | Rows under the filter "paid" that are not paid can't be right. **Doubt:** Avi has not looked at this case yet | 💬 Ask a person what the code should do. Build nothing yet | ⏳ Avi has not decided |
|  |  | Can the library do it today? | 💪 yes | 4/5 | The app can send :event/filter, which empties the pages. **Doubt:** Seen in PR 35's own control test, not in these stories |  |  |
|  |  | Where does it matter? | 🖥️ front end | 5/5 | The pages are kept in the browser |  |  |
|  |  | Who chooses the behavior? | 🏛️ fixed by the library | 4/5 | No option for it. **Doubt:** From reading the code |  |  |
|  |  | When does it happen? | ➖ does not apply |  | Nothing is saved in this case |  |  |
|  |  | How bad is it when it goes wrong? | 🟣 wrong data on the screen | 5/5 | Rows that don't fit the filter, or a ticket that is on no page |  |  |

❗ strict: if it fails, the case fails. 💡 nice to have. Lines without a light only describe the case.
