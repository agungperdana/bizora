# Bizora

Bizora is a simple workspace for small businesses to manage their
**investments**, **products**, and **sales** in one place. It borrows the
familiar layout of a file explorer (folders, an address bar, large icons or a
details list) and adds its own touches: a user menu with settings, a floating
bar of commands for the selected item, and pages on a clean sheet. The accent
color is the plum from the Bizora logo, and plain-language guidance means anyone
can use it without training.

> **Current status:** **Investments** is fully working and stores its data in
> PostgreSQL. **Products** and **Sales** show example records to preview their
> design; they aren't saved yet.

## Using Bizora

- **Sign in**: Bizora opens on a sign-in page. Enter a user name and password,
  or choose **Continue with Google**. Sign-in isn't checked yet: any user name
  and password (or the Google button) opens Bizora, and no user accounts are
  stored. After signing in, Bizora shows the page you asked for.
- **User menu** (top left): the signed-in user's icon and name. Open it to
  choose the default view (**Large icons** or **Details**), show or hide the
  details pane, see **Keyboard shortcuts**, open **About Bizora** (database
  and money format in use), or **Sign out**.
- **Sign out**: at the bottom of the navigation pane, or in the user menu.
  Signing out also resets the settings chosen in the user menu.
- **Home**: **New investment**, **Withdraw**, and **Add money** are in the page
  header, ready for everyday tasks.
- **Navigation pane** (left): switch between Home, Investments, Products, and
  Sales.
- **Address bar** (top): **Back**, **Forward**, **Up** (Alt+Up), and
  **Refresh**, the current location (for example *Home › Investments ›
  Sari*), and a search box that filters the current page.
- **Page header**: the page title with a count, such as *4 investments · 1
  selected*. On the right are the page's buttons (such as **New investment**),
  the switch between **Large icons** and **Details**, and the button that
  shows or hides the details pane.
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

## Features

- **Home**: Quick access folders, your money at a glance (with you now, total
  invested, total withdrawn), and recent activity.
- **Investments**: record each investment with the investor's identity number
  (NIK, passport, or other ID), name, optional email, and optional phone, plus
  the initial amount in any currency. Bizora recognizes whether a phone number
  is mobile or landline.
- **Add money**: record more money an investor puts into an investment.
- **Withdraw money**: record money an investor takes back. Bizora shows how
  much is available and never lets an investment go below zero.
- **Investment tracking**: each investment has a page with the investor's
  details, current balance, totals, and full history with a running balance.
  Totals are kept per currency; amounts in different currencies are never
  added together.
- **Products**: your catalog with category, code, stock, price, and a "Low
  stock" badge, plus totals. *(Example data.)*
- **Sales**: recent orders with items, channel, date, and amount, plus total
  sales and average order. *(Example data.)*
- **Responsive layout**: on tablets and phones the details pane moves below
  the items and the navigation pane becomes a bottom bar.

## Technology

| Area           | Technology                         |
|----------------|------------------------------------|
| Language       | Java 21                            |
| Framework      | Spring Boot 4.2                    |
| User interface | Vaadin 25 (server-side Java UI)    |
| Persistence    | Jakarta Persistence (JPA), Hibernate, PostgreSQL |
| Money          | JSR 354 Money API, Moneta          |
| Phone numbers  | libphonenumber                     |
| Migrations     | Flyway                             |
| Build          | Gradle 9 (wrapper included)        |

## Project structure

```text
Bizora\
├── investment\               Investments: open, add money, withdraw money (DDD)
│   └── src\main\
│       ├── java\com\adp\bizora\investment\
│       │   ├── domain\                  Investment aggregate, value objects, repository port
│       │   ├── application\             InvestmentService use cases, commands, read models
│       │   └── infrastructure\persistence\  JPA repository, attribute converters, data migration
│       └── resources\db\migration\           Flyway scripts for investment tables
├── web\                      Vaadin UI and Spring Boot application entry point
│   └── src\main\
│       ├── java\com\adp\bizora\
│       │   ├── BizoraApplication.java   Application starter
│       │   └── ui\                      Layout, Home, Products, Sales
│       │       ├── investment\          Investments pages and dialogs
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
  phone-region: ID      # country of phone numbers typed without a country code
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

1. Sign in with any user name and password, or choose **Continue with Google**.
2. On **Home**, choose **New investment**. Enter the investor's identity
   number and name (email and phone are optional) and the initial amount.
3. On the investment's page, choose **Add money** when the investor adds more.
4. Use **Withdraw** when an investor takes money back.
5. Open **Investments** to see all investments and the totals.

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
- Version numbers must be unique across **all** modules (for example, `V1`,
  `V2`, and `V3` are taken by `investment`).

Upgrading from the first version keeps your data:

- `V2` renames the old tables to `legacy_investor` and
  `legacy_investment_transaction`, unchanged, and creates the investment
  tables.
- `V3` (`V3__Carry_over_legacy_investors`, a Java migration in
  `infrastructure.persistence.migration`) turns each investor with at least
  one deposit into an investment.
  - Their first deposit becomes the initial amount, and later deposits and
    withdrawals become its history.
  - Amounts are in `bizora.currency.code`.
  - Phone numbers and emails are copied when they are valid.
  - The identity number is set to `LEGACY-<old id>`, because the old records
    had none.

Investors without any deposit, notes on investors and first deposits, and
invalid phone numbers or emails remain only in the legacy tables. After
checking the upgrade, you can remove those tables with
`DROP TABLE legacy_investment_transaction; DROP TABLE legacy_investor;`.

### Investment module design

The `investment` module follows domain-driven design:

- **Domain** (`domain`): the `Investment` aggregate root owns its `Movement`
  entities (money added or withdrawn) and enforces the rules: positive amounts
  in the investment's currency, no future dates, and no withdrawal above the
  balance. `InvestmentId`, `Investor`, `IdentityNumber`, `EmailAddress`, and
  `PhoneNumber` are value objects. Money is a JSR 354 `MonetaryAmount`.
- **Application** (`application`): `InvestmentService` runs the use cases in
  transactions and returns read models (`InvestmentSummary`, `Activity`,
  `PortfolioSummary`).
- **Infrastructure** (`infrastructure.persistence`): `JpaInvestmentRepository`
  implements the domain's `InvestmentRepository` with the standard
  `EntityManager`, and JPA attribute converters store value objects and
  currencies.

Mappings use only standard `jakarta.persistence` annotations. The module
compiles against the Jakarta Persistence and Money APIs only; their
implementations, Hibernate and Moneta, are runtime dependencies.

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
