### PR36: the filter that I typed in a container is still there when I come back

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the container |  | - |
| 2 | The user should see: the filter "all" | yes | - |
| 3 | The user: type "paid" as the status |  | - |
| 4 | The user should see: the filter "paid" and 4 bills | yes | - |
| 5 | The user: go to the inventory |  | - |
| 6 | The user: come back to the container |  | - |
| 7 | The user should see: the filter "paid" | **NO** Expected: "paid" Received: "all" | - |
