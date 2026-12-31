# Bizora

Bizora is a simple workspace for small businesses to manage their
**investments**, company **loans**, **products**, and **sales** in one place. It borrows the
familiar layout of a file explorer (folders, an address bar, small or large icons or a
details list) and adds its own touches: a user menu with settings, a floating
bar of commands for the selected item, and pages on a clean sheet. The accent
color is the plum from the Bizora logo, and plain-language guidance means anyone
can use it without training.

> **Current status:** Investments, company loans, and products are stored in PostgreSQL.
> Sales shows example records. Users sign in with a user name and password,
> and roles control what they can do.
> Investment movements are records only and do not transfer funds.
> Loan payments are records only and do not transfer funds.

## Using Bizora

- **Sign in**: Bizora opens on a sign-in page. Enter your user name and
  password. After signing in, Bizora shows the page you asked for. An account
  is locked after 5 wrong passwords. Menus and actions you have no permission
  for are hidden; permission changes apply at your next sign-in.
- **User menu** (top left): the signed-in user's icon and name. Open it to
  choose the default view (**Small icons**, **Large icons**, or **Details**), show or hide the
  details pane, see **Keyboard shortcuts**, open **About Bizora** (database
  and money format in use), or **Sign out**.
- **Sign out**: at the bottom of the navigation pane, or in the user menu.
  Signing out also resets the settings chosen in the user menu.
- **Home**: **New investment**, **Withdraw**, and **Add money** are in the page
  header, ready for everyday tasks.
- **Navigation pane** (left): switch between Home, Investments, Products,
  Sales, and Loans.
- **Address bar** (top): **Back**, **Forward**, **Up** (Alt+Up), and
  **Refresh**, the current location (for example *Home › Investments ›
  Sari*), and a search box that filters the current page.
- **Page header**: the page title with a count, such as *4 investments · 1
  selected*. On the right are the page's buttons (such as **New investment**),
  the switch between **Small icons**, **Large icons**, and **Details**, and the button that
  shows or hides the details pane.
- **Small icons** is the default for folder pages unless you have chosen another
  view in the current session. Quick access and request groups also use compact
  icons; history tables keep their details layout.
- **Items**: click an item to select it; double-click it, or press **Enter**,
  to open it. Right-click it for its commands, and press **Esc** to clear the
  selection.
- **Selection bar**: when you select an investment, a bar appears at the bottom
  with the investor's name and **Open**, **Add money**, and **Withdraw**. Choose **✕**
  to clear the selection.
- **Details pane** (right): information about the selected item, or totals
  for the page when nothing is selected.

Bizora remembers your view and whether the details pane is open while you use
it.

## Languages

Bizora supports English (United States) and Indonesian. The language selector
is available on the sign-in page and in the signed-in user's menu. The choice
is remembered for the current session. New sessions use Indonesian when the
browser prefers it; otherwise they use English (United States).

The shared domain's `ExchangeRate` requires the time the rate was observed. A
conversion returns a `Money` value; retain the rate separately when an audit
record is needed.

## Features

The behaviour of every menu and flow is described as [BDD scenarios](docs/bdd/README.md).

- **Home**: Quick access folders, your money at a glance (with you now, total
  invested, total withdrawn), and recent activity.
- **Investments**: record the investor's name, email and phone,
  initial amount and currency, start date, and profit-sharing percentage
  (50 by default). All fields are required, and an investor ID and email can
  each belong to only one investment.
  You enter the investor ID (up to 50 characters); each ID can belong to one
  investment. **User accounts** manages up to three account names.
- **Add money**: record more money an investor puts into an investment.
- **Withdraw money**: record money an investor takes back. Bizora shows how
  much is available and never lets an investment go below zero.
- **Close investment**: record withdrawal of its remaining balance and prevent
  further money movements. Link up to three symbolic user-account names from
  the investment page; these names are not authenticated or verified.
- **Investment tracking**: each investment has a page with the investor's
  details, current balance, totals, and full movement history.
  Totals are kept per currency; amounts in different currencies are never
  added together.
- **Loans**: record debts the company owes, with lender, principal, currency,
  borrowed date, and fixed interest per day, week, month, or year. Choose explicit
  installment due dates or a single payment due date. Installment interest is the
  fixed amount times the installment count; single-payment interest counts periods
  to the due date, rounding partial periods up. The final installment reconciles
  rounding. Record actual payments against the earliest unpaid installments and
  view schedules, payment history, overdue status, and balances per currency.
  Loan amounts retain exact precision, including fractional repayment remainders.
  The summary above the loan list shows total principal, total loan (principal plus
  planned interest), and outstanding debt per currency. These totals cover all
  saved loans, remain visible when selecting or filtering items, and update after payments.
  `LOAN_VIEW`, `LOAN_CREATE`, and `LOAN_RECORD_PAYMENT` control access and actions;
  administrators have them automatically, and custom roles can grant them.
- **Products**: a persisted catalog of raw materials, finished goods,
  subassemblies, and services, adapted from [Belian](https://github.com/agungperdana/belian).
  Create units under **Catalogs** before adding products. Open a product to edit
  its name, lifecycle and comment, and manage identifiers, dated components and
  substitutes, classifications, features, prices, costs, and supplier references.
  Catalogs also manage category hierarchies, feature definitions, and direct unit
  conversions. Price editors include currency, sale type, scope restrictions,
  quantity bounds, and order-value bounds. Dates may be left blank for open periods.
  Type and unit are fixed after product creation. No stock balances, sales
  integration, automatic price selection, or party/geography catalogs are implied.
  `PRODUCT_VIEW`, `PRODUCT_CREATE`, `PRODUCT_UPDATE`, `PRODUCT_REMOVE`, and
  `PRODUCT_MANAGE_CATALOGS` control access; administrators have them automatically.
  View-only users can inspect all relationships and catalog conversions without
  mutation controls.
- **Sales**: recent orders with items, channel, date, and amount, plus total
  sales and average order. *(Example data.)*
- **Investor** (under **Investments**): users with the `INVESTOR` role, and only
  they, see this page with the investments linked to their user name, their
  history and profit shares, and those investments' user accounts.
- **Profit**: **Record profit** on an investment takes the business profit and
  records the investor's share by the profit-sharing percentage. It does not
  change the balance.
- **Close, reopen, remove**: closing an investment disables its investor
  accounts and **Reopen** enables them again. Only a closed investment can be
  removed, which also deletes those accounts. Accounts with another role, or
  still used by another investment, are left alone.
- **Requests**: investors ask on the **Investor** page to add money, withdraw,
  or close an investment. Staff handle them under **Investments > Requests**
  (**Manage requests**); approving also needs the permission for the action.
  An approved withdrawal of the whole balance also closes the investment; the
  investor is warned before asking for it. Requests appear as folders, grouped
  and colored by status; selecting one shows its details and actions on the
  right. The menu counts the requests still waiting for an answer.
- **Responsive layout**: on tablets and phones the details pane moves below
  the items and the navigation pane becomes a bottom bar.

## Product domain

The source model is Belian's `src/main/java/com/kratonsolution/belian/products/dm`.
Its JPA mappings, version fields, Lombok setters, formatting, and UI reference
contracts are not copied into the domain. UUID identities and symbolic external
references follow Bizora's existing conventions.

| Belian concept | Bizora DDD representation |
| --- | --- |
| Product name, type, lifecycle dates, comment | `Product`, `ProductName`, `ProductType`, `ProductLifecycle` |
| Multiple identification codes | Immutable `Set<ProductIdentification>` with validated `ProductCode` values |
| Component / substitute, quantity, dates, note | Owned `ProductComponent` entries referencing `ProductId` |
| Category hierarchy and classifications | Independent `ProductCategory` entities with parent IDs; owned dated classifications |
| Feature definitions and applicability | Independent `ProductFeature` entities; owned dated applicability with feature categories |
| Prices, sales types, geography, category, organization, customer, feature, quantity and order-value breaks | `PriceComponent`, `PriceScope`, `SaleType`, `QuantityBreak`, `OrderValue`, and shared `Money` |
| Estimated costs, cost types, geography, feature, party | `ProductCost`, `ProductCostType`, `CostScope`, and shared `Money` |
| Suppliers, dates, notes | Owned `ProductSupplier` entries referencing `PartyId` |
| Units, dimensions, conversion factors | `UnitOfMeasure` aggregate, `UnitOfMeasureId`, `UOMType`, and `UOMFactor` |

All Product collections and conversion factors are exposed as immutable set
snapshots. Entries are added, replaced, or removed through aggregate operations;
owned relationship IDs are distinct from the referenced product/catalog/party IDs.
Only finished goods and subassemblies can have components. Quantities are positive
amounts of the component's unit required per one unit of the parent product.
Direct self-references and overlapping periods for the same component product and
relationship type are rejected; non-overlapping periods and distinct relationship
types may coexist.

Effective relationship dates and quantity/order-value bounds are inclusive, with
null effective-date boundaries representing open periods. Lifecycle introduction
is inclusive, while discontinuation and support discontinuation take effect on
their dates. Only one primary category can be effective at a time. Repeated
category, feature, or supplier references must have non-overlapping periods.

Price and cost scopes match typed references; absent restrictions are explicit
wildcards. Currency, sale type, effective date, quantity, and order-value conditions
are checked without inventing a price-selection policy. `pricesOn` returns
effective price entries with newest starts first. Unit conversions use direct
positive multiplication factors between units of the same dimension; no implicit
conversion chains or affine temperature conversions are performed.

Belian's enum spelling is normalized (for example `FINISH_GOODS` becomes
`FINISHED_GOODS`, and `SUBASSEMBLY` replaces the earlier `SEMI_FINISHED_GOODS`);
`COUNT` supports units such as pieces. A Product now references a unit catalog ID
instead of a free-text unit, and its former single code is replaced by typed
identifications. The transactional application layer validates local catalog and
component references, prevents category cycles and component cycles whose effective
periods intersect, and blocks deletion of referenced records. A database-backed
management lock serializes relationship/catalog writes so concurrent changes cannot
bypass graph validation or overwrite relationship additions. Amounts, quantities,
thresholds, and conversion factors retain up to 12 decimal places without database
rounding. Identifiers are unique by type and code within a product, not globally.
Names need not be globally unique.

Flyway migration `V14__create_product_tables.sql` creates relational product,
relationship, and catalog tables. JPA records and versions stay outside the domain;
aggregates are reconstructed through their validated operations. Party and
geography identifiers remain symbolic external references and are not authenticated
or checked against an external catalog.

## Technology

| Area           | Technology                         |
|----------------|------------------------------------|
| Language       | Java 21                            |
| Framework      | Spring Boot 4.2                    |
| User interface | Vaadin 25 (server-side Java UI)    |
| Persistence    | Jakarta Persistence (JPA), Hibernate, PostgreSQL |
| Money          | JSR 354 Money API, Moneta          |
| Migrations     | Flyway                             |
| Build          | Gradle 9 (wrapper included)        |

## Project structure

```text
Bizora\
├── shared\                   Shared domain value objects, including Money and exchange rates
├── security\                 Users, roles, permissions and sign-in (DDD)
│   └── src\main\
│       ├── java\com\adp\bizora\security\
│       │   ├── domain\                      User and Role aggregates, repository interfaces
│       │   ├── application\                 Transactional use cases
│       │   └── infrastructure\              JPA persistence and password hashing
│       └── resources\db\migration\           Flyway scripts for user and role tables
├── investment\               Investments: open, add money, withdraw money (DDD)
│   └── src\main\
│       ├── java\com\adp\bizora\investment\
│       │   ├── domain\                      Investment aggregate, value objects, repository interface
│       │   ├── application\                 Transactional use cases
│       │   └── infrastructure\persistence\  JPA implementation of the repository
│       └── resources\db\migration\           Flyway scripts for investment tables
├── loan\                     Company loans (DDD)
│   └── src\main\
│       ├── java\com\adp\bizora\loan\
│       │   ├── domain\                      Loan aggregate, installments, payments, repository interface
│       │   ├── application\                 Transactional creation and payment use cases
│       │   └── infrastructure\persistence\  JPA records and repository
│       └── resources\db\migration\           Flyway scripts for loan tables
├── products\                 Product management (DDD)
│   └── src\main\
│       ├── java\com\adp\bizora\products\
│       │   ├── domain\                      Product, relationships, catalogs, repository ports
│       │   ├── application\                 Transactional product and catalog commands
│       │   └── infrastructure\persistence\  Relational JPA records and repositories
│       └── resources\db\migration\           Flyway scripts for product and catalog tables
├── web\                      Vaadin UI and Spring Boot application entry point
│   └── src\main\
│       ├── java\com\adp\bizora\
│       │   ├── BizoraApplication.java   Application starter
│       │   └── ui\                      Layout, Home, Products, Sales, Loans
│       │       ├── investment\          Investments pages and dialogs
│       │       ├── loan\                Company loans page and dialogs
│       │       ├── products\            Product and catalog editors
│       │       ├── security\            Users and Roles pages and dialogs
│       │       └── component\           Shared UI helpers (icons, money format)
│       └── resources\
│           ├── application.yaml         Application configuration
│           ├── icons\                   Logo, brand assets, ui\ and color\ icons
│           └── static\styles\bizora.css Cozy theme stylesheet
├── database\setup.sql        Database, user, password, and privilege setup
├── build-logic\              Shared Gradle convention plugins
├── gradle\libs.versions.toml Dependency and plugin versions
├── settings.gradle           Module list and repositories
└── gradle.properties         Gradle settings
```

## Initial setup

### 1. Install prerequisites

- **JDK 21 or later.** Gradle itself requires Java 17 or later to run.
- **PostgreSQL 15 or later.** Older versions work, but grant broader default
  privileges on the `public` schema.
- Administrator access to the PostgreSQL server (for example, the `postgres`
  user) to create the database and application user.
- A SQL tool to run the setup script: IntelliJ IDEA's Database tool, DataGrip,
  pgAdmin, DBeaver, or `psql` (included with the
  [PostgreSQL installer](https://www.postgresql.org/download/)).

Point `JAVA_HOME` at your JDK 21 installation before running Gradle:

```powershell
$env:JAVA_HOME = 'C:\path\to\jdk-21'
```

### 2. Create the database, user, and privileges

All database setup is in one plain SQL file, `database\setup.sql`, which runs in
any SQL tool. It creates:

| Item               | Default   | Purpose                                         |
|--------------------|-----------|-------------------------------------------------|
| Application user   | `bizora`  | Login used by Bizora; no administrative rights  |
| Password           | `bizora`  | Password for the application user               |
| Database           | `bizora`  | Stores the application's data; owned by `bizora`|

Use a fresh database: migrations from older investment versions are not included.
The application user owns the `bizora` database, so it can create and manage the
application's tables. You don't create tables yourself: Bizora creates and
upgrades them automatically with Flyway when it starts. It cannot create other databases or roles, and other
non-administrator users cannot connect to the `bizora` database.

**IntelliJ IDEA / DataGrip:**

1. In the **Database** tool window, add a PostgreSQL data source that connects
   as an administrator (for example, user `postgres`, database `postgres`).
2. Open `database\setup.sql`, choose that data source for the editor, and make
   sure the transaction mode in the toolbar is **Auto** (auto-commit).
3. Select all (`Ctrl+A`) and execute (`Ctrl+Enter`) to run the whole file.
4. Add a second data source for the application, using user `bizora`,
   password `bizora`, and database `bizora`.

pgAdmin and DBeaver work the same way: connect as an administrator to the
`postgres` database, with auto-commit on, and run the whole script.

**psql**, from the project root (on Windows, use the full path, for example
`& 'C:\Program Files\PostgreSQL\17\bin\psql.exe'`, if `psql` is not on your
`PATH`):

```powershell
psql -U postgres -d postgres -f database\setup.sql
```

> **Security:** The default password `bizora` is for local development only.
> For a shared or production server, change the `app_password` value in step 1
> of the script before running it, and use the same value for
> `BIZORA_DB_PASSWORD` in step 3 below.

To use names other than `bizora`, replace them throughout the script and set
`BIZORA_DB_URL` and `BIZORA_DB_USERNAME` to match.

Running the script again resets the user's password and reapplies the
privileges, which is also how to change the password. Existing data is kept.
On a rerun, `CREATE DATABASE` reports that the database already exists; you can
safely ignore that error. In IntelliJ, choose **Ignore** to continue.

### 3. Configure the application

Bizora reads its database connection from environment variables. The defaults
match the setup script, so a local setup with the defaults needs no
configuration.

| Variable             | Default                                   |
|----------------------|-------------------------------------------|
| `BIZORA_DB_URL`      | `jdbc:postgresql://localhost:5432/bizora` |
| `BIZORA_DB_USERNAME` | `bizora`                                  |
| `BIZORA_DB_PASSWORD` | `bizora`                                  |
| `BIZORA_SERVER_ADDRESS` | `127.0.0.1` (this computer only)       |

Bizora serves plain HTTP, so put it behind HTTPS before setting
`BIZORA_SERVER_ADDRESS` to a network address.

To create the first administrator, set `BIZORA_ADMIN_USERNAME` and
`BIZORA_ADMIN_PASSWORD` before starting Bizora. They are used only while no
administrator exists, so you can remove them afterwards.

If you changed any value in step 2, set the matching variable. For example, in
PowerShell for the current session:

```powershell
$env:BIZORA_DB_PASSWORD = [Net.NetworkCredential]::new('', (Read-Host 'Database password' -AsSecureString)).Password
```

On macOS or Linux, use `export BIZORA_DB_PASSWORD=...`. Keep real passwords out
of version-controlled files.

New investments use Indonesian rupiah (for example, `Rp 10.000.000`) unless
another currency is chosen. Other currencies are shown with their code, such
as `USD 2.500,00`. To change the default, edit `bizora` in
`web/src/main/resources/application.yaml`:

```yaml
bizora:
  currency:
    code: IDR           # ISO 4217 code of the default currency
    symbol: Rp          # shown before amounts in the default currency
    locale: id-ID       # number format: thousands and decimal separators
    fraction-digits: 0  # decimals shown
```

#### Company name

To show your company's name in Bizora, set `BIZORA_COMPANY_NAME` (or
`bizora.company-name` in `application.yaml`):

```powershell
$env:BIZORA_COMPANY_NAME = 'PT Maju Jaya Sejahtera'
```

The name then appears beside the logo at the top left, with "Bizora" under it.
It also appears on the sign-in page ("Sign in to PT Maju Jaya Sejahtera"), in
the user menu and About dialog, and in the browser tab title (for example
"Home · PT Maju Jaya Sejahtera"). Leave it empty to show only "Bizora".

### 4. Run Bizora

```powershell
.\gradlew.bat :web:bootRun
```

On macOS or Linux, use `./gradlew :web:bootRun`. Bizora opens in your browser at
<http://localhost:8080>. The first run downloads dependencies, Node.js, and
frontend packages, which can take several minutes. On first start, Bizora
creates its tables in the `bizora` database.

### 5. Start using it

1. Sign in with the first administrator's user name and password.
2. On **Home**, choose **New investment**. Enter the investor ID and name, initial
   amount, currency, start date and profit-sharing percentage.
3. On the investment's page, choose **Add money** when the investor adds more.
4. Use **Withdraw** when an investor takes money back.
5. Open **Investments** to see all investments and the totals.
An investor's email becomes one of the investment's (at most three) user
accounts. A few moments later Bizora creates a user with the email as both user
name and initial password, unless that user already exists. **Anyone who knows
the email can sign in**, so change these passwords (**Users**) before others can
reach Bizora. The new user gets the `INVESTOR` role, which starts without
permissions.

6. Use **Roles** to add roles and choose their permissions, and **Users** to add
   users, assign roles, change passwords, and disable or unlock accounts.

Users and roles are stored in the database, with passwords hashed (bcrypt). The
built-in `ADMIN` role has every permission. Anyone who may edit users or roles
can give themselves more rights, so grant those permissions carefully. Investors
need no permission for their own investments on the **Investor** page.

## Development

| Task                           | Command                         |
|--------------------------------|---------------------------------|
| Run the application            | `gradlew.bat :web:bootRun`      |
| Run the `web` module's tests   | `gradlew.bat :web:test`         |
| Run the `investment` tests     | `gradlew.bat :investment:test`  |
| Run all tests                  | `gradlew.bat test`              |
| Build all modules              | `gradlew.bat build`             |

On macOS or Linux, replace `gradlew.bat` with `./gradlew`. Tests use an
in-memory H2 database, so they don't need PostgreSQL.

### Database migrations

Each module owns its tables and keeps its Flyway scripts in
`src/main/resources/db/migration`. Flyway runs them in version order when the
application starts, and Hibernate then validates the entities against the
schema (`ddl-auto: validate`). When adding a script:

- Never edit a script that has already run; add a new one instead.
- Version numbers must be unique across **all** modules (`V1` and `V2` are used
  by investment, `V3` by security). The current schema targets fresh databases and
  does not migrate data from earlier investment implementations.

### Investment module design

The `investment` module follows domain-driven design:

- **Domain** (`domain`): `Investment` owns the history and account-name
  references, enforces positive movements in one currency, and derives its
  balance from history. `InvestmentRepository` defines how investments are
  stored. Shared `Money` is in the `shared` module.
- **Application** (`application`): `InvestmentService` runs each use case in a
  transaction and depends only on the domain.
- **Persistence** (`infrastructure.persistence`): `JpaInvestmentRepository`
  reconstructs the aggregate, locks it before changes, and writes its history
  and account-name references. A unique constraint enforces one investment per
  investor ID. To replace JPA, provide another `InvestmentRepository` that
  takes part in Spring transactions.

### Brand assets and icons

`web/src/main/resources/icons` contains the logo and brand images (SVG with PNG
exports). `ui\` contains the Fluent-style line icons for commands, and
`color\` contains the full-color item icons (folder, home, product, receipt,
deposit, withdrawal, wallet). See `BIZORA-ASSETS-README.txt` in that folder
for the color palette and how to regenerate the PNG files.

### Build configuration

- `gradle/libs.versions.toml` defines dependency aliases and plugin versions.
  Spring Boot dependency management and the Vaadin BOM provide versions for
  their managed libraries.
- `build-logic` contains the `bizora.java-conventions` plugin, which sets the
  Java 21 toolchain and JUnit Platform for Java modules.
- `settings.gradle` lists the modules, centralizes plugin and dependency
  repositories, and includes the shared build logic.
- `gradle.properties` contains non-secret Gradle settings. The build cache is
  enabled.

### Adding a module

1. Create the module directory with its own `build.gradle`.
2. Add it to `settings.gradle`, for example `include 'domain'`.
3. Apply `id 'bizora.java-conventions'` in its `plugins` block.
4. Declare its dependencies using aliases from `libs`.
5. To use it in the application, add `implementation project(':domain')` to
   `web/build.gradle`.

Application settings belong in `web/src/main/resources/application.yaml` or
environment variables, not in Gradle build files.

## License

Bizora is licensed under the [Apache License, Version 2.0](LICENSE).
Third-party dependencies and assets remain subject to their respective licenses.

### What this means

You may use Bizora for personal or commercial purposes, modify it, and
redistribute it in source or compiled form. You may charge for your distribution
or services, and you are not required to publish your modifications.

When redistributing Bizora or a derivative work:

- Include a copy of the Apache License 2.0.
- Clearly mark files you have changed.
- Retain applicable copyright, patent, trademark, and attribution notices.
- If the distribution includes a `NOTICE` file, preserve its applicable
  attribution notices as required by the license.

The license includes a patent grant from contributors for patent claims covered
by their contributions. That grant terminates if you initiate patent litigation
alleging that the work or an incorporated contribution infringes a patent.
It does not grant rights to use contributors' trademarks, except for reasonable
attribution and describing the origin of the work.

Bizora is provided **"AS IS"**, without warranties. The license limits
contributors' liability, subject to applicable law and any separate written
agreement. Third-party dependencies and assets have their own license obligations;
the Apache license does not replace those.

This is a plain-language summary, not legal advice. The full [LICENSE](LICENSE)
text governs.

## Troubleshooting

| Problem | Solution |
|---------|----------|
| `Gradle requires JVM 17 or later to run` | Set `JAVA_HOME` to a JDK 21 installation. |
| `psql` is not recognized | Use the full path, for example `C:\Program Files\PostgreSQL\17\bin\psql.exe`, or add that folder to `PATH`. |
| `password authentication failed for user "postgres"` | Use the administrator password set when PostgreSQL was installed. |
| `password authentication failed for user "bizora"` | Make sure the setup script ran successfully as an administrator, selecting and running the whole file. Then make `BIZORA_DB_PASSWORD` match the script's password. |
| `Connection refused` on startup | Start PostgreSQL, or set `BIZORA_DB_URL` to the correct host and port. |
| `permission denied for database "bizora"` | Connect as the `bizora` user, or grant `CONNECT` on the database to the user you are using. |
| `Schema-validation: missing table` on startup | Make sure Flyway ran: the `bizora` user must own the `bizora` database (rerun `database\setup.sql`). |
