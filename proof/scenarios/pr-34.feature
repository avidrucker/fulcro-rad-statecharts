@PR-34 @issue-3
Feature: A form creates a missing address by itself

  Background:
    Given a form for a person, with `autocreate-on-load?` for the address
    And a person without an address on the server

  Scenario: The user opens the form
    When the user opens the form
    Then the form MUST show an empty address to fill in
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md:36 "The autocreated child has form config"
      # Checked by: test "PROVE: GIVEN a form with autocreate for the home address, WHEN the server sends no address"
    And the form MUST NOT have unsaved changes
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md:36 "is **not** dirty and doesn't block routing"
      # Checked by: test "PROVE: GIVEN an address was created on load, WHEN the user opens the form"

  Scenario: The user changes nothing and leaves
    When the user opens the form and goes to another page
    Then the app MUST let the user leave without a warning
      # Author: Claude | Directed by: Avi | Status: settled | Rests on: spec docs/ai/specs/rad-parity/rp-07-form-lifecycle-parity.md:36 "is **not** dirty and doesn't block routing"
      # Checked by: test "PROVE: GIVEN an address was created on load, WHEN the user changes nothing and leaves"

  Scenario: The user fills in the address
    When the user opens the form, types a street and clicks Save
    Then the server MUST receive the new address with that street
      # Author: Claude | Directed by: ??? | Status: proposal | Rests on: issue 3
      # Checked by: test "PROVE: GIVEN a new home address that was created on load, WHEN the user types a street and saves"
