### STORY-3: a form that I only looked at says that nothing has changed

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Sam's account, which has no address |  | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save` |
| 2 | The user should see: a button "Done", not "Cancel" | **NO** Expected: "Done" Received: "Cancel" | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save` |
| 3 | The user should see: a Save button that is greyed out | **NO** Expected: disabled Received: enabled | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Cancel`, save button `Save` |
