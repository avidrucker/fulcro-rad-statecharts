### STORY-6: Fulcro itself says that a form that I only looked at has not changed

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Sam's account, which has no address |  | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `changed` |
| 2 | The user should see: "not changed" as the answer of fs/dirty? | **NO** Expected: "not changed" Received: "changed" | page `Edit Account`, name `Sam`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `changed` |
