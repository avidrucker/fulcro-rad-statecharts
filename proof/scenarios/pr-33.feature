@PR-33 @issue-2
Feature: The app can say that a report's rows are still good

  Background:
    Given a report that has loaded its rows
    And the library would load them again, because they are old
    And the user leaves the report

  Scenario: The app says that the rows are still good
    Given the app's `ro/load-cache-expired?` answers false
    When the user comes back to the report
    Then the report MUST NOT load the rows again
      # Author: Claude | Directed by: ??? | Status: disputed | Rests on: rad com/fulcrologic/rad/report_options.cljc "(NO NIL PUNNING!)" | Against: spec docs/ai/specs/rad-parity/rp-10-report-options-parity.md:72 "uses `boolean`, like the standard chart"
      # Checked by: test "GIVEN a loaded report whose ro/load-cache-expired? answers false, WHEN the user comes back to it"

  Scenario: The app has no opinion
    Given the app's `ro/load-cache-expired?` answers nil
    When the user comes back to the report
    Then the report MUST load the rows again
      # Author: Claude | Directed by: ??? | Status: settled | Rests on: rad com/fulcrologic/rad/report_options.cljc "returns a non-nil result, THEN it will be used"
      # Checked by: test "GIVEN a loaded report whose ro/load-cache-expired? answers nil or true, WHEN the user comes back to it"
