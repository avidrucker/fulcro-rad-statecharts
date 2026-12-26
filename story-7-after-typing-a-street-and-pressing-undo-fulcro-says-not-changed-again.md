### STORY-7: after typing a street and pressing Undo, Fulcro says "not changed" again

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Barbara's account, which has no address |  | page `Edit Account`, name `Barbara`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user: type "7 Elm Road" as the street | **CAN'T** | page `Edit Account`, name `Barbara`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
