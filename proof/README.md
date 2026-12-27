# Team Axes, trial (issue 41)

Tools that handle every bug and missing feature the same way. Not part of the library. All of it is a draft for Avi to change.

1. **Stories** (`stories.json`): what the user does with the customer form, and what the app does after a save. A new form story goes here. A new kind of app behavior also needs a function in `overlay/.../proof_forms.cljc`. Stories about reports and dashboards are in `reports.json`, with their screens in `overlay/.../proof_reports.cljc`, tickets in the database, and their own runs (`STORIES=reports`) and facts (`facts_reports.py`). There, the script works out which rows belong on the screen from the database, without using the code under test. A case says `"kind": "report"` and which stories it is about.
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
  - A strict item needs a 4, the others a 3. Below that, the next step is a test, whether the answer says yes or no.
  - Anything under 5 must say what the doubt is. What the script works out from the runs is always a 5.
  - Once Avi has decided an item, his decision counts, whatever the confidence.
- The percentages, the axes and their answers are in `axes.json`.
- Open: ⏳ Avi has not decided, 📌 decided by Avi for now, 🚧 can't be checked yet. None of them counts as green.
- ➖ does not apply: needs a reason, and is left out of the score.
- Two axes are worked out from the runs and can't be typed in. The others are typed by hand, with a reason. A quote from the spec is looked up in the file.

`test_team_axes.py` and `test_reports.py` test the scripts.

## Whose concern is it?

Each case names the layer where it is defined what should happen, and what each layer decides. That tells where to look for the reference.

| | Layer | Where to look | Whom to ask |
|---|---|---|---|
| 🧩 | the app | The app's own requirements | whoever owns the product |
| 📊 | this library, fulcro-rad-statecharts | docs/ai/specs/ and the CLAUDE.md files on rad-parity | Tony |
| 📐 | Fulcro RAD, the original | The help texts in its *_options.cljc files, its code, and its Developers Guide | Tony |
| ⚛️ | Fulcro | The help texts in its code, and the Fulcro book | Tony |
| ⚙️ | the statecharts library | Its guide, and the SCXML standard that it follows | Tony |

The evidence is checked: the quoted code or help text must be in that library, in the version that `deps.edn` names. If the concern belongs to the app, Fulcro or the statecharts library, a change in this library is the wrong place.

## The decision tree: what to do next

It runs for each question on the sheet of a case. `tree.py` holds it, and the scripts and this drawing both come from there.

```mermaid
flowchart TD
  start["We check one version of the code with one question at a time. Example: Does PR 37 follow Tony's spec?"]
  start --> asked
  asked(["Is it clear what is being asked: the steps, what happens now, and what was expected?"])
  asked -->|"no"| STOP
  asked -->|"yes"| applies
  applies(["Does this question make sense for this bug or feature?"])
  applies -->|"no"| SKIP
  applies -->|"yes"| code
  code(["Do we need to know what the code does to answer it?"])
  code -->|"yes"| today
  code -->|"no"| defined
  today(["Do we know what the code does today? At least 4 of 5 sure if it is a strict requirement, 3 of 5 if not"])
  today -->|"no"| TEST
  today -->|"yes"| defined
  defined(["Is it written down or decided what the code should do?"])
  defined -->|"no"| ASK
  defined -->|"yes"| good
  good(["Does the code do that?"])
  good -->|"yes"| DONE
  good -->|"no"| strict
  strict(["Is it a strict requirement?"])
  strict -->|"yes"| FIX
  strict -->|"no"| WEIGH
  STOP["🛑 Stop. Ask first. Build and test nothing yet"]
  FIX["🔧 Fix the code. This version fails until then"]
  TEST["🔬 Write a draft claim, and prove it with a red-green, non-vacuous test"]
  ASK["💬 Ask a person what the code should do. Build nothing yet"]
  WEIGH["⚖️ Fix it, or accept it and write down why"]
  DONE["✅ Nothing to do"]
  SKIP["➖ Skip the question"]
  classDef red fill:#ffd7d5,stroke:#b42318,color:#111111
  class FIX,WEIGH red
  classDef open fill:#fff1c2,stroke:#a15c00,color:#111111
  class STOP,TEST,ASK open
  classDef green fill:#d3f5dc,stroke:#1b6e3c,color:#111111
  class DONE green
  classDef skip fill:#eeeeee,stroke:#777777,color:#111111
  class SKIP skip
  classDef start fill:#e3efff,stroke:#1f4e8c,color:#111111
  class start start
```

**First: is it clear what is being asked?** If the steps, what happens now, or what was expected is missing, the case stops there 🛑. Nothing is built, tested or scored, and no run is needed.

Nobody types in whether to test or to ask. It follows from two questions:

- **Do we know how the code behaves today?** That is a question about code, so it can be tested: one branch against another, or this library against the original.
- **Is the wanted behavior clearly defined?** That is a question about the product. A final decision or a written rule defines it (`wanted` in `axes.json`). If there is none, only a person can answer. A decision "for now" does not count.

So a case fails only if we know what the code does, and it is defined that it should do something else.

## Scenarios with sources

`scenarios/` has the rules of PRs 31 to 37 as Given, When, Then, each with one BCP 14 word, an author, who directed it and what it rests on. See `scenarios/README.md`. The result is `results/scenarios.md`.
