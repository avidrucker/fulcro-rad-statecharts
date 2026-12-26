### PROVE: an invalid email shows a message while typing

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: press New Account |  | name ``, email `` |
| 2 | The user: type Zoe as the name |  | name `Zoe`, email `` |
| 3 | The user should see: no message yet | yes | name `Zoe`, email `` |
| 4 | The user: type bob@example.com as the email, which must start with zoe |  | name `Zoe`, email `bob@example.com` |
| 5 | The user should see: a message at the email | **NO** Expected: visible | name `Zoe`, email `bob@example.com` |
