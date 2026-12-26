### CONTROL: a typed quantity is shown and saved

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: open the list of invoices |  | - |
| 2 | The user: open Sam's invoice |  | quantity `2`, price `12.50`, subtotal `25.00`, total `50` |
| 3 | The user: type 3 in the quantity of the first line |  | quantity `3`, price `12.50`, subtotal `37.5`, total `62.5` |
| 4 | The user should see: quantity 3 | yes | quantity `3`, price `12.50`, subtotal `37.5`, total `62.5` |
| 5 | The user: press Save |  | quantity `3`, price `12.50`, subtotal `37.5`, total `62.5` |
| 6 | The user: go back to the list |  | - |
| 7 | The user: open Sam's invoice again |  | quantity `3`, price `12.50`, subtotal `37.5`, total `62.5` |
| 8 | The user should see: quantity 3, which came from the server | yes | quantity `3`, price `12.50`, subtotal `37.5`, total `62.5` |
