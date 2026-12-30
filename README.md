# Bizora

Bizora is a simple workspace for small businesses to manage their
**investments**, **products**, and **sales** in one place. It borrows the
familiar layout of a file explorer (folders, an address bar, large icons or a
details list) and adds its own touches: a user menu with settings, a floating
bar of commands for the selected item, and pages on a clean sheet. The accent
color is the plum from the Bizora logo, and plain-language guidance means anyone
can use it without training.

> **Current status:** Investments are stored in PostgreSQL. Products and Sales
> show example records. Users sign in with a user name and password, and roles
> control what they can do.
> Investment movements are records only and do not transfer funds.

## Using Bizora

- **Sign in**: Bizora opens on a sign-in page. Enter your user name and
  password. After signing in, Bizora shows the page you asked for. An account
  is locked after 5 wrong passwords. Menus and actions you have no permission
  for are hidden; permission changes apply at your next sign-in.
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
- **Products**: your catalog with category, code, stock, price, and a "Low
  stock" badge, plus totals. *(Example data.)*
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
├── web\                      Vaadin UI and Spring Boot application entry point
│   └── src\main\
│       ├── java\com\adp\bizora\
│       │   ├── BizoraApplication.java   Application starter
│       │   └── ui\                      Layout, Home, Products, Sales
│       │       ├── investment\          Investments pages and dialogs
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
