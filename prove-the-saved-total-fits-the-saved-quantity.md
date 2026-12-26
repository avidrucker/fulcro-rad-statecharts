### PROVE: the saved total fits the saved quantity

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the list of invoices |  | - |
| 2 | The user should see: Sally's invoice for 6 Robots at 89.99 has total $539.94 | yes | - |
| 3 | The user: open that invoice |  | quantity `6`, price `89.99`, subtotal `539.94`, total `539.94` |
| 4 | The user: type 7 in the quantity |  | quantity `7`, price `89.99`, subtotal `539.94`, total `539.94` |
| 5 | The user: press Save |  | quantity `7`, price `89.99`, subtotal `539.94`, total `539.94` |
| 6 | The user: go back to the list |  | - |
| 7 | The user should see: total $629.93 in the list, because 7 times 89.99 is 629.93 | **NO** Expected: "$629.93" Received: "$539.94" | - |
