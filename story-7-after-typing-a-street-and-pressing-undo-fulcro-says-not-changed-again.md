### STORY-7: after typing a street and pressing Undo, Fulcro says "not changed" again

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Barbara's account, which has no address |  | page `Edit Account`, name `Barbara`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `changed` |
| 2 | The user: type "7 Elm Road" as the street |  | page `Edit Account`, name `Barbara`, street `7 Elm Road`, leave button `Cancel`, save button `Save`, fs/dirty? `changed` |
| 3 | The user should see: "changed" as the answer of fs/dirty? | yes | page `Edit Account`, name `Barbara`, street `7 Elm Road`, leave button `Cancel`, save button `Save`, fs/dirty? `changed` |
| 4 | The user: click the standard Undo button |  | page `Edit Account`, name `Barbara`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `changed` |
| 5 | The user should see: an empty Street box | yes | page `Edit Account`, name `Barbara`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `changed` |
| 6 | The user should see: "not changed" as the answer of fs/dirty? | **NO** Expected: "not changed" Received: "changed" | page `Edit Account`, name `Barbara`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `changed` |
