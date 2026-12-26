### STORY-2: Save stores the part where I click it

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the forms of parts 1-23 and 12-3 |  | part 1-23 `Bolt A`, part 12-3 `Gear` |
| 2 | The user: type "Bolt C" as the name of part 1-23 |  | part 1-23 `Bolt C`, part 12-3 `Gear` |
| 3 | The user: type "Gear C" as the name of part 12-3 |  | part 1-23 `Bolt C`, part 12-3 `Gear C` |
| 4 | The user: click Save at part 1-23 |  | part 1-23 `Bolt C`, part 12-3 `Gear C` |
| 5 | The user: reload the page |  | - |
| 6 | The user: open both forms again |  | part 1-23 `Bolt A`, part 12-3 `Gear C` |
| 7 | The user should see: the name "Bolt C" at part 1-23, from the database | **NO** Expected: "Bolt C" Received: "Bolt A" | part 1-23 `Bolt A`, part 12-3 `Gear C` |
