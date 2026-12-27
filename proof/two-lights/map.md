# Every state of a form

Made by `map.clj`. Do not edit. `·` did not come up in any sequence of up to 5 steps.

The four rows are in K-map order: from one row to the next, one answer changes. "This" is what the form holds now. Without an open question to the server, "This was sent?" doesn't matter, so those rows are the same.

## 🟢 Front end: the form has what the boxes show

Each cell: the back-end light, and what the user could see.

| Server confirmed this? | This was sent? | No save open | Refused | Waiting | No answer |
|---|---|---|---|---|---|
| yes | yes | 🟢 A | 🟢 A | 🟡 B | 🟡 C |
| yes | no | 🟢 A | 🟢 A | 🟡 D | 🟡 C |
| no | no | 🔴 E | 🔴 F | 🟡 D | 🟡 C |
| no | yes | 🔴 E | 🔴 F | 🟡 B | 🟡 C |

## 🟡 Front end: an edit waits for the save to end

Each cell: the back-end light, and what the user could see.

| Server confirmed this? | This was sent? | No save open | Refused | Waiting | No answer |
|---|---|---|---|---|---|
| yes | yes | · | · | 🟡 D | · |
| yes | no | · | · | · | · |
| no | no | · | · | · | · |
| no | yes | · | · | 🟡 D | · |

## 🔴 Front end: an edit was lost

Each cell: the back-end light, and what the user could see.

| Server confirmed this? | This was sent? | No save open | Refused | Waiting | No answer |
|---|---|---|---|---|---|
| yes | yes | 🟢 G | 🟢 G | 🟡 G | 🟡 G |
| yes | no | 🟢 G | 🟢 G | · | · |
| no | no | · | 🔴 G | · | · |
| no | yes | · | 🔴 G | 🟡 G | 🟡 G |

## What the user could see

- **A** Saved
- **B** Saving...
- **C** No answer. We can't tell if your changes were saved.
- **D** Saving. Your newest change is not saved yet.
- **E** Unsaved changes
- **F** Not saved: the server refused it.
- **G** Your last change was not taken in. Please type it again.

## Was a light ever wrong?

| | States looked at | Front wrong | Back wrong | Today's "no unsaved changes" wrong | The shortest way to that |
|---|---|---|---|---|---|
| the box tells the chart | 2931 | 0 | 0 | 459 | save, type-x |
| the box tells the chart, and edits during a save wait | 2931 | 0 | 0 | 218 | save, type-x |
| the box tells the chart, and the app tidies the name | 2931 | 0 | 0 | 375 | save, type-x |
| the box tells the chart, edits wait, and the app tidies the name | 2931 | 0 | 0 | 211 | save, type-x |
| the box writes to the form's data | 2931 | 0 | 0 | 32 | type-x, save, type-s, no-answer-but-stored |
| the box writes to the form's data, and the app tidies the name | 2931 | 0 | 0 | 35 | type-x, save, type-s, no-answer-but-stored |
