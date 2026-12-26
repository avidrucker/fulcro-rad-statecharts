### PR33: the app says keep the cached rows, and they are kept

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the report |  | - |
| 2 | The user should see: one row | yes | - |
| 3 | The user: go to the inventory |  | - |
| 4 | The user: come back to the report |  | - |
| 5 | The user should see: the same time as before: 23:30:26 | **NO** Expected: "23:30:26" Received: "23:30:34" | - |
