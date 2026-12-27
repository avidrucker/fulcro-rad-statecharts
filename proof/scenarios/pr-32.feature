@PR-32 @issue-1
Feature: Two forms that are open at the same time stay apart

  Background:
    Given the app itself starts a form for part "1-23" and one for part "12-3", on one page
    And the user types a new name in both

  Scenario: Undo
    When the user clicks Undo for one of the two
    Then the other form MUST still show the name that the user typed
      # Author: Claude | Directed by: ??? | Status: proposal | Rests on: issue 18
      # Checked by: test "Undoing one of two open forms changes only the part that the user undid"

  Scenario: Save
    When the user clicks Save for part "1-23"
    Then the server MUST receive part "1-23" and no other part
      # Author: Claude | Directed by: ??? | Status: proposal | Rests on: issue 18
      # Checked by: test "Saving one of two open forms sends the part that the user saved"

  Scenario: The reason for both
    When both forms get their session id
    Then the two session ids MUST NOT be the same
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/session-id-convention.md:54 "a deterministic, collision-free conversion"
      # Checked by: test "GIVEN many different ids, WHEN each gets a session id, THEN no two session ids are the same"
