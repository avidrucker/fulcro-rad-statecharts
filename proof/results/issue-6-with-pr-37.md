# Issue 6, with PR 37: after a save, the app tidies the name

**Question:** May the form say "no unsaved changes" while the screen and the database show different names?

- **The user does:** The user types "  Sally Ann " and clicks Save. The app removes the spaces on the screen.
- **What happens:** The form says "no unsaved changes". The database keeps the spaces, and they are back after a reload.
- **What was expected:** The database has what the screen shows, or the form says that it doesn't.

| Axis | Answer | Why | Avi |
|---|---|---|---|
| Whose truth is it? | 🧹 the app tidied it<br>⌨️ the user typed it | The screen shows the app's name, the database has the user's (results/rubric.md) |  |
| Do the screen and the database agree? | ❌ differ, and nothing says so | results/rubric.md |  |
| Is it the library's job? | 📚 library | The library decides what "unsaved" means. Which name to keep is the app's job | ⏳ open |
| Can the library do it today? | 💪 yes | An app can count its own change as unsaved by sending :event/attribute-changed from its trigger (issue 6, claim 10) |  |
| Where does it matter? | 🖥️ front end | The word "unsaved" exists only in the browser. The server stores what it is sent | ⏳ open |
| Who chooses the behavior? | 🚪 an escape hatch | There is no option, only the way named under "Can the library do it today?" |  |
| When does it happen? | ⏩ after it | The app's code runs in the :saved trigger |  |
| What does the original RAD do? | 🟰 the same | fulcro-rad 1.6.24, on the real server (issue 6) |  |
| How bad is it when it goes wrong? | 🔴 lost data | The app's change is lost without a warning | ⏳ open |
| Is there a clear problem statement? | 🎯 yes: steps, what happens, what was expected | See the top of this case |  |
| Is there a concrete solution? | 📝 only described | Option C is an idea: mark as saved only what the server stored. Not built. PR 37 is built, but it causes this case |  |
| Does the spec say it? | 🤐 it says nothing | It says nothing about this question. It does give the order of the steps, which PR 37 follows (quoted in the case file) |  |
| What settles it? | 🧠 it makes the most sense, with the reason written down | "No unsaved changes" tells the user that what they see is stored. That holds whichever name the app wants to keep | 📌 for now |

13 axes: 13 answered, 0 marked ➖ or 🚧, 4 not finally decided by Avi, of which 1 decided for now 📌.
