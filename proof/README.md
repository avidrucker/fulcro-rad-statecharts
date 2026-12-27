# Team Axes, trial (issue 41)

Tools that handle every bug and missing feature the same way. Not part of the library. All of it is a draft for Avi to change.

1. **Stories** (`stories.json`): what the user does with the customer form, and what the app does after a save. A new form story goes here. A new kind of app behavior also needs a function in `overlay/.../proof_forms.cljc`. Reports and dashboards don't fit yet.
2. **Runs** (`run_all.sh <name>=<git ref> ...`): each story three ways, with the same rows recorded: `fake` (unit test), `real` (the demo's web server and Datomic, no browser), `browser` (Chrome with that same server). Ports 3000 and 3001 must be free. About 4 minutes for each version.
3. **Facts** (`facts.py <name> ...`): who wrote each value (⌨️ user, 🧹 app, 🗄️ was there before), whether the form's word is true, and whether the setup can be trusted. No opinions.
4. **Score** (`case.py cases/<case>.json`): one sheet with all axes, and the result.

## The score

| Result | When |
|---|---|
| 🔴 fail | a strict ❗ item is red, or the setup can't be trusted, or fewer than 50% of the settled items are green |
| 🟢 clear | at least 80% of all scored items are green, and no strict item is open |
| 🟡 needs a human | everything else. The sheet lists what to decide |

- **Strict ❗** now: "When something on the screen is not stored, does the form say so?" and "Is there a clear problem statement?". Everything else is nice to have 💡. A case can change this, with a reason.
- The percentages, the axes and their answers are in `axes.json`.
- Open: ⏳ Avi has not decided, 📌 decided by Avi for now, 🚧 can't be checked yet. None of them counts as green.
- ➖ does not apply: needs a reason, and is left out of the score.
- Two axes are worked out from the runs and can't be typed in. The others are typed by hand, with a reason. A quote from the spec is looked up in the file.

`test_team_axes.py` tests the scripts.
