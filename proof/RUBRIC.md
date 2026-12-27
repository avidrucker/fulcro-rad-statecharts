# Rubric (draft, issue 40)

Each question gets two checks:
- **Fact:** read by a script from a recorded run, or from a file. No opinion.
- **Decision:** what should be the case. Claude gives an opinion, Avi decides. Until then it is ⏳ open, which never counts as passed.

"Built" means that a script checks it. The other answers are typed by hand, with a reason. All of it is a draft for Avi to change.

| # | Question | Answers | Fact, by script | Decision, by Avi |
|---|---|---|---|---|
| 1 | Whose truth is it? | ⌨️ the user typed it, 🧹 the app tidied it, 🗄️ the server had it | who wrote the value on the screen, and the one in the database (**built**) | whose value should win |
| 2 | Do the screen and the database agree? | ✅ same, ⚠️ differ and the form says so, ❌ differ and nothing says so | compare the two (**built**) | none: ❌ is always worth a look |
| 3 | Is it the library's job? | 📚 library, 🧩 app, ❔ the spec doesn't say | is the quoted sentence really in Tony's spec? | whose job it should be |
| 4 | Can the library do it today? | 💪 yes, 🚫 no | does a test that uses it pass? | none |
| 5 | Where does it matter? | 🖥️ front end, ☁️ back end, 🤝 both, ⚪ neither | does the front end check it? Does the back end, when the request skips the browser? | where it should be checked |
| 6 | Who chooses the behavior? | 🏛️ fixed by the library, 🎛️ an option, 🚪 an escape hatch | do both settings give different results in a test? | who should choose |
| 7 | When does it happen? | ⏪ before the save, ▶️ during it, ⏩ after it | the order in the recorded events | when it should happen |
| 8 | What does the original RAD do? | 🟰 the same, 🔀 something else, ❔ not run | the same story on the original | none |
| 9 | How bad is it when it goes wrong? | 🔴 lost data, 🟠 false warning, 🟡 looks only | none | how bad it is |
| 10 | Is there a clear problem statement? | 🎯 yes, 🌫️ no | are the steps, what happens and what was expected all written down? (**built**) | none |
| 11 | Is there a concrete solution? | 🔧 built and tested, 📝 only described, 🕳️ none | does the branch exist, and do its tests pass? | none |
| 12 | Does the spec say it? | 📜 yes, 🤐 it says nothing, ⚔️ it contradicts itself | is the quoted sentence really in Tony's spec? (**built**) | none |
| 13 | What settles it? | 📜 the spec, 🧑‍💼 whoever owns the product, 🧠 it makes the most sense, with the reason written down | is there a reason? (**built**) | is the reason good enough? |

## Marks that fit every question

| Mark | Meaning |
|---|---|
| ➖ | does not apply here. Needs a reason |
| 🚧 | applies, but can't be checked yet. Needs a reason |
| ⏳ | open: Avi has not decided |
| 📌 | decided by Avi for now, not final. Never counts as passed |
| ❓ | nobody answered. The sheet is rejected |

➖ and 🚧 are never counted as passed.

**Security (question 5):** a front-end check is a help for the user, because a request can skip the browser. The back end must check for itself.

## Files

- `axes.json`: the questions and their answers, for the scripts
- `case.py`: checks one case against all questions. `cases/issue-6-with-pr-37.json` is the first, and its sheet is `results/issue-6-with-pr-37.md`
- `test_case.py`: the tests of `case.py`
- `rubric.py`: questions 1 and 2. Run `python3 proof/rubric.py tony pr37`. Last result: `results/rubric.md`
- `decisions.json`: the decisions, with Claude's opinion and Avi's answer
- `test_rubric.py`: the tests of the rubric itself

## Limits of question 1

- A value belongs to somebody only if it is exactly the text that they wrote. If two wrote the same text, the script refuses to answer.
- What each one wrote is typed into the script by hand, for each story.
- 🗄️ only appears as the value from before the story. No story yet has a server that changes a value while saving.
