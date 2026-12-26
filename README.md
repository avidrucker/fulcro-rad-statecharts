| Story | tony-main | tony-rad-parity | pr-34 | new-not-dirty |
|---|---|---|---|---|
| CONTROL-1: an account that already has an address can be opened and left | yes | yes | yes | yes |
| CONTROL-2: a change to an address that already exists is saved | yes | yes | yes | yes |
| STORY-1: an account without an address shows an empty address to fill in | **NO**: should have seen an empty Street box | **NO**: should have seen an empty Street box | yes | yes |
| STORY-2: I can leave a form that I only looked at | yes | yes | yes | yes |
| STORY-3: a form that I only looked at says that nothing has changed | yes | yes | yes | yes |
| STORY-4: the address that I type is saved | **CAN'T**: type "5 Oak Avenue" as the street | **CAN'T**: type "5 Oak Avenue" as the street | yes | yes |
| STORY-5: I am warned before I lose an address that I typed | **CAN'T**: type "7 Elm Road" as the street | **CAN'T**: type "7 Elm Road" as the street | yes | yes |
| STORY-6: Fulcro itself says that a form that I only looked at has not changed | yes | yes | **NO**: should have seen "not changed" as the answer of fs/dirty? | yes |
| STORY-7: after typing a street and pressing Undo, Fulcro says "not changed" again | **CAN'T**: type "7 Elm Road" as the street | **CAN'T**: type "7 Elm Road" as the street | **NO**: should have seen "not changed" as the answer of fs/dirty? | yes |
