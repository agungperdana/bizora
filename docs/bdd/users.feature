Feature: Manage users

  Background:
    Given a user with USER_VIEW is on the Users page

  Scenario: Create a user
    Given the user has USER_CREATE
    When a unique user name, a password and its confirmation are saved with roles
    Then the user is created

  Scenario Outline: Refused new user
    When <situation>
    Then the user is not created

    Examples:
      | situation                                |
      | the user name is already taken           |
      | the password is shorter than 8 characters |
      | the password is longer than 72 bytes     |
      | the confirmation does not match          |

  Scenario: Change roles
    Given the user has USER_UPDATE
    When a user is opened and other roles are saved
    Then the new roles apply from that user's next sign in

  Scenario: Change a password
    Given the user has USER_UPDATE
    When the current password and a different new password are entered
    Then the password is changed

  Scenario: Disable and enable
    Given the user has USER_UPDATE
    When a user is disabled
    Then that user cannot sign in
    When the user is enabled
    Then that user can sign in again

  Scenario: Unlock
    Given the user has USER_UPDATE and an account is locked
    When it is unlocked
    Then the user can sign in again

  Scenario: Keep an administrator
    Given only one active administrator exists
    When that account is disabled or loses the ADMIN role
    Then "At least one active administrator is required" is shown
