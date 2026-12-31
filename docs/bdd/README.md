# Bizora behaviour (BDD)

Gherkin scenarios describing what each menu and flow does. They are documentation only; no test runner
executes them, so update them together with the behaviour.

| Menu | Feature file | Who sees it |
| --- | --- | --- |
| Sign in / sign out | [authentication](authentication.feature) | Everyone |
| Menu and view options | [navigation](navigation.feature) | Signed-in users |
| Home | [home](home.feature) | Signed-in users |
| Investments > All investments | [investments](investments.feature) | `INVESTMENT_VIEW_ALL` |
| Investment details | [investment-details](investment-details.feature) | `INVESTMENT_VIEW_ALL` |
| Investments > Investor | [investor](investor.feature) | `INVESTOR` role |
| Investments > Requests | [requests](requests.feature) | `INVESTMENT_REQUEST_MANAGE` |
| Loans | [loans](loans.feature) | `LOAN_VIEW` |
| Products | [products](products.feature) | `PRODUCT_VIEW` |
| Sales | [sales](sales.feature) | Signed-in users |
| Administration > Users | [users](users.feature) | `USER_VIEW` |
| Administration > Roles | [roles](roles.feature) | `ROLE_VIEW` |

## End-to-end flow

1. An administrator signs in and creates an investment.
2. A user account named after the investor's email is registered in the background with the `INVESTOR` role.
3. The investor signs in (first password: the user name) and sends a request.
4. Staff approve or reject the request on the Requests page.
5. A full withdrawal or an approved closing request closes the investment and disables its accounts.
6. A closed investment can be reopened or removed.

Note: the Users page is where passwords are changed, so an investor cannot change the first password
without help from someone with `USER_UPDATE`.
