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

- **Strict ❗** now: "When something on the screen is not stored, does the form say so?", "Is there a clear problem statement?" and "Does it follow the spec?". Everything else is nice to have 💡. A case can change this, with a reason.
- **Confidence**, 1 to 5, stands next to each answer. The answer itself stays a plain yes or no.
  - 5: a run or a script shows exactly this. 4: something very close to it. 3: it follows by reasoning. 2: a weak sign. 1: a guess.
  - A strict item needs a 4, the others a 3. Below that, the answer counts as open, whether it says yes or no. It must say what is missing: data, or what the data means and whom to ask.
  - Anything under 5 must say what the doubt is. What the script works out from the runs is always a 5.
  - Once Avi has decided an item, his decision counts, whatever the confidence.
- The percentages, the axes and their answers are in `axes.json`.
- Open: ⏳ Avi has not decided, 📌 decided by Avi for now, 🚧 can't be checked yet. None of them counts as green.
- ➖ does not apply: needs a reason, and is left out of the score.
- Two axes are worked out from the runs and can't be typed in. The others are typed by hand, with a reason. A quote from the spec is looked up in the file.

`test_team_axes.py` tests the scripts.

## The decision tree: what to do next

It runs for each item. `tree.py` holds it, and the scripts and this drawing both come from there.

```mermaid
flowchart TD
  applies(["Does the item apply here?"])
  applies -->|"no"| SKIP
  applies -->|"yes"| known
  known(["Is there an answer?"])
  known -->|"no"| TEST
  known -->|"yes"| whose
  whose(["Is it a matter of opinion?"])
  whose -->|"yes"| decided
  whose -->|"no"| sure
  decided(["Has Avi decided?"])
  decided -->|"not finally"| ASK_AVI
  decided -->|"agrees"| DONE
  decided -->|"disagrees"| strict
  sure(["Are we sure enough? Strict items need 4, others 3"])
  sure -->|"yes"| good
  sure -->|"no"| missing
  missing(["What is missing?"])
  missing -->|"data"| TEST
  missing -->|"what the data means"| ASK
  good(["Is the answer good?"])
  good -->|"yes"| DONE
  good -->|"no"| strict
  good -->|"can't say"| ACCEPT
  strict(["Is the item strict?"])
  strict -->|"yes"| FIX
  strict -->|"no"| WEIGH
  FIX["🔧 Fix it. The case fails until then"]
  TEST["🔬 Get the data: run a test, or look it up"]
  ASK["💬 Ask the person who knows what it means"]
  ASK_AVI["🙋 Avi decides"]
  ACCEPT["🙋 Avi decides whether this is acceptable"]
  WEIGH["⚖️ Fix it, or accept it and write down why"]
  DONE["✅ Nothing to do"]
  SKIP["➖ Nothing to do, does not apply"]
  classDef red fill:#ffd7d5,stroke:#b42318,color:#111111
  class FIX,WEIGH red
  classDef open fill:#fff1c2,stroke:#a15c00,color:#111111
  class TEST,ASK,ASK_AVI,ACCEPT open
  classDef green fill:#d3f5dc,stroke:#1b6e3c,color:#111111
  class DONE green
  classDef skip fill:#eeeeee,stroke:#777777,color:#111111
  class SKIP skip
```

| What can go wrong | What the tree does |
|---|---|
| We say yes, but it's wrong | A yes that we are not sure of is never green |
| We say no, but it's wrong | A no that we are not sure of never fails a case |
| There is no data | 🔬 get it |
| There is data, but its meaning is unclear | 💬 ask the person who knows |
