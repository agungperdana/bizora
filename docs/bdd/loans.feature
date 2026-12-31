Feature: Managing company loans

  Loans tracks debts the company owes. It does not lend money or transfer funds.

  Scenario: Create an installment loan
    Given a user with LOAN_VIEW and LOAN_CREATE
    When the user records a loan with principal 1000 and fixed monthly interest 20
    And chooses five explicit installment due dates
    Then the total payable is 1100
    And each installment is 220 with its own due date
    And the loan remains available after refreshing

  Scenario: Record an actual payment
    Given a user with LOAN_VIEW and LOAN_RECORD_PAYMENT
    And a loan with five installments of 220
    When the user records a payment of 500
    Then the first two installments are paid
    And the third installment has 60 paid and 160 remaining
    And the payment appears in payment history after refreshing
    And no funds are transferred

  Scenario: Create a single-payment loan
    When the user records a loan with no installments and a loan due date
    Then the full principal plus planned interest is due on that date
    And partial interest periods count as full periods

  Scenario: Reject an invalid payment
    Given an outstanding balance of 100
    When the user attempts to record 101
    Then the error is shown and neither payment nor installment history changes

  Scenario: Keep balances in their currency
    Given saved loans include IDR and USD balances
    Then the overview shows a separate outstanding total per currency

  Scenario: Keep loan totals visible above the list
    Given a loan with principal 1000 and planned interest 100
    And recorded payments total 300
    Then the top summary shows total principal 1000, total loan 1100 and total outstanding 800
    And each currency is shown separately
    When a loan is selected or the list is filtered
    Then the summary still covers all saved loans
    When another payment is recorded
    Then refreshing updates the outstanding total

  Scenario: Protect access and mutations
    Given a user without LOAN_VIEW
    Then the Loans menu item is hidden and the route and read operations are denied
    Given a user with only LOAN_VIEW
    Then the saved loan history is visible
    And create and payment actions are hidden and denied by the service

  Scenario: Present loan terms in supported languages
    When the user switches between English and Indonesian
    Then loan labels, payment-plan hints, statuses, and validation messages use that language
