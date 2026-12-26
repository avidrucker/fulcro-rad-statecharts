### STORY-1: an account without an address shows an empty address to fill in

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Sam's account, which has no address |  | page `Edit Account`, name `Sam`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user should see: an empty Street box | **NO** Expected: "" | page `Edit Account`, name `Sam`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
