### STORY-5: I am warned before I lose an address that I typed

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open Barbara's account, which has no address |  | page `Edit Account`, name `Barbara`, street `(empty)`, leave button `Done`, save button `Save (greyed out)`, fs/dirty? `not changed` |
| 2 | The user: type "7 Elm Road" as the street |  | page `Edit Account`, name `Barbara`, street `7 Elm Road`, leave button `Cancel`, save button `Save`, fs/dirty? `changed` |
| 3 | The user should see: a button "Cancel", not "Done" | yes | page `Edit Account`, name `Barbara`, street `7 Elm Road`, leave button `Cancel`, save button `Save`, fs/dirty? `changed` |
| 4 | The user: click Inventory, without saving |  | page `Edit Account`, name `Barbara`, street `7 Elm Road`, leave button `Cancel`, save button `Save`, fs/dirty? `changed`, warning `You have unsaved changes.` |
| 5 | The user should see: the warning "You have unsaved changes" | yes | page `Edit Account`, name `Barbara`, street `7 Elm Road`, leave button `Cancel`, save button `Save`, fs/dirty? `changed`, warning `You have unsaved changes.` |
