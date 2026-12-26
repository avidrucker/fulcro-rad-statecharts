### STORY-4: the address that I type is saved

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Sally's account, which has no address |  | page `Edit Account`, name `Sally`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user: type "5 Oak Avenue" as the street |  | page `Edit Account`, name `Sally`, street `5 Oak Avenue`, leave button `Cancel`, save button `Save`, fs/dirty? `changed` |
| 3 | The user: click Save |  | page `Edit Account`, name `Sally`, street `5 Oak Avenue`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 4 | The user: reload the page |  | - |
| 5 | The user: open Sally's account again |  | page `Edit Account`, name `Sally`, street `5 Oak Avenue`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 6 | The user should see: the street "5 Oak Avenue", from the database | yes | page `Edit Account`, name `Sally`, street `5 Oak Avenue`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
