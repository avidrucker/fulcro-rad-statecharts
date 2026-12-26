### STORY-3: Save leaves the other part alone

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the forms of parts 1-23 and 12-3 |  | part 1-23 `Bolt C`, part 12-3 `Gear` |
| 2 | The user: type "Bolt D" as the name of part 1-23 |  | part 1-23 `Bolt D`, part 12-3 `Gear` |
| 3 | The user: type "Gear D" as the name of part 12-3 |  | part 1-23 `Bolt D`, part 12-3 `Gear D` |
| 4 | The user: click Save at part 1-23 |  | part 1-23 `Bolt D`, part 12-3 `Gear D` |
| 5 | The user: reload the page |  | - |
| 6 | The user: open both forms again |  | part 1-23 `Bolt D`, part 12-3 `Gear` |
| 7 | The user should see: no "Gear D" at part 12-3, because I never saved it | yes | part 1-23 `Bolt D`, part 12-3 `Gear` |
