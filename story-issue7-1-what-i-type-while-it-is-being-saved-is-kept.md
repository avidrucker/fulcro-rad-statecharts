### STORY ISSUE7-1: what I type while it is being saved is kept

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the note |  | - |
| 2 | The user: type "ask for Ann" on a slow connection |  | - |
| 3 | The user: click Save, and type " or Bob" while it is being saved |  | - |
| 4 | The user should see: "ask for Ann or Bob" | yes | - |
| 5 | The user should see: "Unsaved changes: yes", because " or Bob" was not saved yet | **NO** Expected: "yes" Received: "no" | - |
| 6 | The user: click Save again |  | - |
| 7 | The user: reload the page |  | - |
| 8 | The user: open the note |  | - |
| 9 | The user should see: "ask for Ann or Bob", now from the server | **NO** Expected: "ask for Ann or Bob" Received: "ask for Ann" | - |
