### CONTROL-1: an account that already has an address can be opened and left

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Tony's account, which has an address |  | page `Edit Account`, name `Tony`, street `222 Other`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user should see: the street "222 Other" | yes | page `Edit Account`, name `Tony`, street `222 Other`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 3 | The user: click Inventory |  | page `Inventory Report` |
| 4 | The user should see: the inventory list | yes | page `Inventory Report` |
