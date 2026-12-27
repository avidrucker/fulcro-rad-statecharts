# Prototype: two traffic lights for a form (issue 50)

A prototype to try and to talk about. Not a proposal for Tony yet, and not a decision.

![Four moments in a real browser](two-lights.png)

| | 🟢 | 🟡 | 🔴 |
|---|---|---|---|
| **Front end:** does the form's data have what the input boxes show? | yes | not yet: the edit waits for the save to end | no: the edit was lost |
| **Back end:** does the server have what the form has? | yes | not known: an answer is missing | no |

**Try it:** start the demo of the branch `prototype/two-lights`, and press "Two lights".

## One source of truth

`save_status.cljc` keeps a few facts on the form. Both lights, the text for the user and the answer for the library are computed from them. None of them is stored, so they can't disagree.

| Who asks | Function | Gets |
|---|---|---|
| The user | `for-user` | one sentence |
| The library | `for-library` | both lights, and whether something would be lost by leaving |
| The developer | the widget `traffic-lights` | everything |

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

## What the end user could see: three ideas

Nothing is chosen. The widget shows idea 2.

1. **Three words:** "Saved", "Saving", "Not saved". The least to read. "No answer" and "lost edit" would both be "Not saved".
2. **One sentence** for each case, the seven in [map.md](map.md). Says what happened, and what to do.
3. **One small light** next to Save, the worse of the two lights, and the sentence only when it isn't green.

## How it was checked

- `save_status_spec.cljc` plays every sequence of up to 4 steps (5 for map.md) and compares both lights with the box and the database. No light was ever wrong. The first version was wrong in two cases, and this test found both.
- In Chrome, against the real server and Datomic: `proof/tests/lights.spec.js`, results in [browser.txt](browser.txt).
- All 13 mistakes planted in the prototype were caught by the tests.

## What it does not do

- **A box that writes to the form's data itself** (like those of the headless plugin): if the user types during a save, the server's answer can replace the text. Both lights are then green and right, but the text is gone. Only boxes that tell the form's chart can be helped.
- "The server has" means: what the server last confirmed to this browser. A change by somebody else does not show.
- The warning before leaving still uses today's rule. The lights only say what it should be.
- Tested with one or two fields of one existing record. New records, subforms and lists are not tested.
- Two existing tests in `form_spec.cljc` fail, because they list the chart's exact internal steps, and the prototype adds some.
- Nothing is kept in the browser's local storage, today or here. A reload loses what isn't saved.
