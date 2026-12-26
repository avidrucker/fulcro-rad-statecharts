### PROVE: a typed quantity changes the subtotal and the total

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the list of invoices |  | - |
| 2 | The user: open Barbara's invoice: 10 Building Blocks at 20 |  | quantity `10`, price `20.0`, subtotal `200.0`, total `200` |
| 3 | The user should see: total 200 | yes | quantity `10`, price `20.0`, subtotal `200.0`, total `200` |
| 4 | The user: type 12 in the quantity |  | quantity `12`, price `20.0`, subtotal `240`, total `240` |
| 5 | The user should see: subtotal 240, because 12 times 20 is 240 | yes | quantity `12`, price `20.0`, subtotal `240`, total `240` |
| 6 | The user should see: total 240 | yes | quantity `12`, price `20.0`, subtotal `240`, total `240` |
