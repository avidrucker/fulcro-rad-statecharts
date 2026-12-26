### STORY-1: Undo changes only the part where I click it

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the forms of parts 1-23 and 12-3 |  | part 1-23 `Bolt A`, part 12-3 `Gear` |
| 2 | The user: type "Bolt B" as the name of part 1-23 |  | part 1-23 `Bolt B`, part 12-3 `Gear` |
| 3 | The user: type "Gear B" as the name of part 12-3 |  | part 1-23 `Bolt B`, part 12-3 `Gear B` |
| 4 | The user: click Undo at part 1-23 |  | part 1-23 `Bolt B`, part 12-3 `` |
| 5 | The user should see: no more "Bolt B" at part 1-23 | **NO** Expected: not "Bolt B" Received: "Bolt B" | part 1-23 `Bolt B`, part 12-3 `` |
| 6 | The user should see: still "Gear B" at part 12-3 | **NO** Expected: "Gear B" Received: "" | part 1-23 `Bolt B`, part 12-3 `` |
