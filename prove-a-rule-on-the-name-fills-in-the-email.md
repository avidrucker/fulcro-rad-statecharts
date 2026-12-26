### PROVE: a rule on the name fills in the email

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: press New Account |  | name ``, email `` |
| 2 | The user: type Zoe as the name |  | name `Zoe`, email `` |
| 3 | The user should see: Zoe in the name | yes | name `Zoe`, email `` |
| 4 | The user should see: zoe@example.com in the email, filled in by the rule | **NO** Expected: "zoe@example.com" Received: "" | name `Zoe`, email `` |
