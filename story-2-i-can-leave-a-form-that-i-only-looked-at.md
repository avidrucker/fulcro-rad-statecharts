### STORY-2: I can leave a form that I only looked at

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Sam's account, which has no address |  | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user: click Inventory, without changing anything |  | page `Inventory Report` |
| 3 | The user should see: the page without a "You have unsaved changes" warning | yes | page `Inventory Report` |
| 4 | The user should see: the inventory list | yes | page `Inventory Report` |
