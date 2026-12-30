Feature: Manage roles

  Background:
    Given a user with ROLE_VIEW is on the Roles page

  Scenario: Browse roles
    Then ADMIN and INVESTOR are listed first

  Scenario: Create a role
    Given the user has ROLE_CREATE
    When a unique name of up to 50 characters is saved with permissions
    Then the role is created with its name in upper case

  Scenario Outline: Refused new role
    When a role named <name> is saved
    Then "<message>" is shown

    Examples:
      | name                 | message                     |
      | of an existing role X | Role X already exists       |
      | ADMIN                | The ADMIN role is built in  |

  Scenario: Edit permissions
    Given the user has ROLE_UPDATE
    When the permissions of a role are changed and saved
    Then they apply to its users from their next sign in

  Scenario: ADMIN cannot be edited
    When the ADMIN role is selected
    Then editing its permissions is disabled
    And it always has every permission
