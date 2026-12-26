### PROVE: an invalid email shows a message while typing

| # | Step | Result | On the screen |
|---|---|---|---|
| 1 | The user: press New Account |  | name ``, email `` |
| 2 | The user: type Zoe as the name |  | name `Zoe`, email `zoe@example.com` |
| 3 | The user should see: no message yet | yes | name `Zoe`, email `zoe@example.com` |
| 4 | The user: type bob@example.com as the email, which must start with zoe |  | name `Zoe`, email `bob@example.com`, email message `Must use your lower-case first name as the email address name.` |
| 5 | The user should see: a message at the email | yes | name `Zoe`, email `bob@example.com`, email message `Must use your lower-case first name as the email address name.` |
