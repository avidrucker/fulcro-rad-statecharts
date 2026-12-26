### STORY-2: I can leave a form that I only looked at

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Sam's account, which has no address |  | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save` |
| 2 | The user: click Inventory, without changing anything |  | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save`, warning `You have unsaved changes.` |
| 3 | The user should see: the page without a "You have unsaved changes" warning | **NO** Expected: 0 Received: 1 | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save`, warning `You have unsaved changes.` |
| 4 | The user should see: the inventory list | **NO** Expected: 1 Received: 0 | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save`, warning `You have unsaved changes.` |
