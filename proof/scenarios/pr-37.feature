@PR-37 @issue-6
Feature: Right after a save

  Scenario: The app empties the password box after a save
    Given the app empties the password box in its `:saved` trigger
    When the user types a new password and clicks Save
    Then the form MUST NOT have unsaved changes
      # Author: Claude | Directed by: Avi | Status: our reading | Rests on: spec docs/ai/specs/form-statechart.md:18 "Preserve all existing form behaviors"
      # Checked by: test "PROVE: GIVEN an app that clears the password box after a save, WHEN the user saves a new password"

  Scenario: The user saves something else afterwards
    Given the app has emptied the password box after a save
    When the user changes only the email and clicks Save
    Then the server MUST NOT receive an empty password
      # Author: Claude | Directed by: ??? | Status: proposal | Rests on: issue 6
      # Checked by: test "PROVE: GIVEN an app that clears the password box after a save, WHEN the user then saves a new email"

  Scenario: The app tidies the name after a save
    Given the app removes extra spaces from the name in its `:saved` trigger
    When the user types "  Sally Ann " and clicks Save
    Then the form MUST NOT say "no unsaved changes" while the tidy name is not stored
      # Author: Claude | Directed by: Avi | Status: for now | Rests on: issue 40#8124026354 | Against: spec docs/ai/specs/form-statechart.md:18 "Preserve all existing form behaviors"
      # Checked by: story "tidy", step "saved"
