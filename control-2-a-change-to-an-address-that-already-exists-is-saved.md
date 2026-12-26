### CONTROL-2: a change to an address that already exists is saved

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Tony's account, which has an address |  | page `Edit Account`, name `Tony`, street `222 Other`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user: type "9 New Street" as the street |  | page `Edit Account`, name `Tony`, street `9 New Street`, leave button `Cancel`, save button `Save`, fs/dirty? `changed` |
| 3 | The user: click Save |  | page `Edit Account`, name `Tony`, street `9 New Street`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 4 | The user: reload the page |  | - |
| 5 | The user: open Tony's account again |  | page `Edit Account`, name `Tony`, street `9 New Street`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 6 | The user should see: the street "9 New Street" | yes | page `Edit Account`, name `Tony`, street `9 New Street`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
