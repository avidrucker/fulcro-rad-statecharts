# Prototype: two traffic lights for a form (issues 50 and 51)

A prototype to try and to talk about. Not a proposal for Tony yet, and not a decision.

![The user typed during a slow save: the user's view, and the inspector](inspector.png)

| | 🟢 | 🟡 | 🔴 |
|---|---|---|---|
| **Front end:** does the form's data have what the input boxes show? | yes | not yet: the edit waits for the save to end | no: the edit was lost |
| **Back end:** does the server have what the form has? | yes | not known: an answer is missing | no |

## The technical demo

Start the demo of the branch `prototype/two-lights`, and press "Two lights".

- **Left, what the end user sees:** the state, what the server said, which fields it is about, and what to do. "Hide the inspector" leaves only this.
- **Right, the inspector for the maintainer:**
  - why each light has its color
  - for each field, the value in the input box, in the form's data, in what Undo goes back to, in what was sent, and in what the server confirmed. A value that differs from the form's data is marked
  - the state of the form's chart, and whether the lights and today's rule agree that the user may leave
  - a log of what happened, from where to where
- **"Try a case"** makes the server slow, makes it refuse, or loses its answer. The refusal and the lost answers are made in the browser, by `demo_server.cljc`.

Passwords are hidden in the inspector.

## One source of truth

`save_status.cljc` keeps a few facts on the form. Both lights, the text for the user and the answer for the library are computed from them. None of them is stored, so they can't disagree.

| Who asks | Function | Gets |
|---|---|---|
| The user | `for-user`, `user-details` | the state, the fields, and what to do |
| The library | `for-library` | both lights, and whether something would be lost by leaving |
| The maintainer | `why`, `places`, the log | everything, in the inspector |

All states: [map.md](map.md), made from the code.

## What moves between the browser and the server

| Moment | From, to | Fact that is written down | Front | Back |
|---|---|---|---|---|
| The form loads | database → form | this is what the server confirmed | 🟢 | 🟢 |
| The user types | box → form | | 🟢 | 🔴 |
| The user saves | form → server | this was sent, we are waiting | 🟢 | 🟡 |
| The user types during the save | box → nowhere (today) | an edit was lost | 🔴 | 🟡 |
| The same, with option 2 of issue 7 | box → waiting room | an edit waits | 🟡 | 🟡 |
| The server answers | database → form | this is what the server confirmed | | 🟢, or 🔴 if a waiting edit comes in |
| The app then tidies the name | app → form | | 🟢 | 🔴 |
| The server refuses | nothing | refused | | 🔴 |
| No answer comes | not known | no answer. What was sent is kept | | 🟡 |
| The user presses undo | Fulcro's copy → form | | 🟢 | 🟢, 🔴 or 🟡: compared again |

There are two copies on purpose. Fulcro's copy says what Undo goes back to. The new one says what the server confirmed. Today one copy answers both questions, and that is why PR 37, which changes the copy, also changes what the form says about the server.

## What the end user sees

Avi, December 27: more information rather than less, as long as it is relevant and helpful. So the user gets a colored dot (the worse of the two lights) and a full text. The seven texts are in [map.md](map.md).

## How it was checked

- `save_status_spec.cljc` plays every sequence of up to 4 steps (5 for map.md). It compares both lights with the box, the form and the database, and also the inspector's columns "Input box" and "Form's data". No light was ever wrong. The first version was wrong in two cases, and this test found both.
- In Chrome, against the real server and Datomic: `proof/tests/lights.spec.js`, results in [browser.txt](browser.txt).
- 28 mistakes were planted in the prototype. The tests catch all of them, after tests were added for the ones that they missed at first.

## What it does not do

- **A box that writes to the form's data itself** (like those of the headless plugin): if the user types during a save, the server's answer can replace the text. Both lights are then green and right, but the text is gone. Only boxes that tell the form's chart can be helped.
- **A field that the server's answer leaves out:** Fulcro then empties it in the form. The light says that the server has something else, but the texts don't explain why. Seen in a unit test with a model of the server.
- "The server has" means: what the server last confirmed to this browser. A change by somebody else does not show.
- The warning before leaving still uses today's rule. The lights only say what it should be.
- The log can't name a change that no chart was told about until the next event.
- Tested with one or two fields of one existing record. New records, subforms and lists are not tested.
- Two existing tests in `form_spec.cljc` fail, because they list the chart's exact internal steps, and the prototype adds some.
- Nothing is kept in the browser's local storage, today or here. A reload loses what isn't saved.
