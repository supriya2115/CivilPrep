# CivilPrep

CivilPrep is a full-stack learning project for civil-services students and local
libraries. Students can plan study tasks, discover libraries, book seats, and
take mock tests. Admins, library owners, and staff have separate library
management workflows. AI chat and Contact are sample-only frontend features.

## Technology

- Java 21 and Spring Boot
- Spring Web, Spring Data JPA, Spring Security, and Flyway
- MySQL
- HTML, CSS, JavaScript, and Bootstrap 5

## Requirements

- JDK 21
- MySQL 8+
- A modern browser
- Python 3 (or VS Code Live Server) to serve the frontend

## Database safety first

The backend requires an explicit JDBC URL and credentials; it has no default
connection to `civilprep_db`. Flyway is disabled unless
`CIVILPREP_FLYWAY_ENABLED=true` is explicitly set. The original database must
not be used until its schema and migration history have been reconciled, its
backup has been restored to an isolated test database, and the migration has
passed there.

For a fresh local development install, create a **new, empty** schema instead:

```sql
CREATE DATABASE civilprep_dev
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

Flyway creates the tables in that empty schema when the backend starts. Never
substitute the original database name for this new development database.

### Restore a backup to a separate test database

First create a separate, disposable schema (for example
`civilprep_test_restore`) and confirm the name before restoring:

```sql
CREATE DATABASE civilprep_test_restore
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

Example restore command from PowerShell, replacing the path with the verified
backup location:

```powershell
cmd.exe /c "mysql -u root -p civilprep_test_restore < C:\Backups\civilprep-backup.sql"
```

Check the restore in MySQL Workbench or with read-only queries: confirm the
expected tables exist and compare row counts in the existing data tables with
the recorded pre-backup counts. A successful dump or restore command alone is
not proof that the backup is usable. Do not point the backend at the original
database to test a restore or migration.

## Backend setup

In PowerShell, configure the connection to a **new local development schema**,
then run Spring Boot. Enable Flyway only when you intend to apply the checked-in
migrations to that schema:

```powershell
Set-Location C:\path\to\CivilPrep\backend\civilprep
$env:CIVILPREP_DB_URL = 'jdbc:mysql://localhost:3306/civilprep_dev'
$env:CIVILPREP_DB_USERNAME = 'your-local-mysql-user'
$env:CIVILPREP_DB_PASSWORD = 'your-local-mysql-password'
$env:CIVILPREP_FLYWAY_ENABLED = 'true'
.\mvnw.cmd spring-boot:run
```

Keep credentials in local environment variables; do not commit them or paste
them into source files. For an existing backup or non-empty schema, do not
enable Flyway until the schema has been reconciled and the migration has been
tested on a restored copy. `baseline-on-migrate` records a baseline; it does not
prove that a database matches V1.

## Frontend setup

From the project root, start a static server:

```powershell
Set-Location C:\path\to\CivilPrep
py -m http.server 5501
```

Open `http://localhost:5501` in a browser. The backend CORS configuration
allows `http://localhost:5501` and `http://127.0.0.1:5501`. The frontend API
client connects to the backend at `http://localhost:8080`.

## Configuration

| Variable / setting | Purpose |
| --- | --- |
| `CIVILPREP_DB_URL` | Required backend JDBC URL; no schema is selected by default. |
| `CIVILPREP_DB_USERNAME`, `CIVILPREP_DB_PASSWORD` | Backend database credentials. |
| `CIVILPREP_FLYWAY_ENABLED` | Opt in to Flyway migration at startup; defaults to `false`. |
| `CIVILPREP_ADMIN_EMAIL`, `CIVILPREP_ADMIN_PASSWORD_HASH` | Optional configured Admin login; use a locally generated BCrypt hash. |
| `CIVILPREP_SUPER_ADMIN_PROVISION_ENABLED` | Set to `true` only for intentional one-time local Super Admin provisioning. |
| `CIVILPREP_SUPER_ADMIN_EMAIL`, `CIVILPREP_SUPER_ADMIN_PASSWORD_HASH` | Super Admin identity and BCrypt hash when provisioning is enabled. Disable provisioning afterward. |
| `CIVILPREP_MATERIAL_STORAGE_DIR` | Private directory for uploaded study-material PDFs. Defaults to `~/.civilprep/study-materials`. |
| `CIVILPREP_PASSWORD_RESET_BASE_URL` | Frontend reset-password URL used in reset emails. |
| `CIVILPREP_MAIL_FROM` and `SPRING_MAIL_*` | Sender and SMTP configuration for password-reset email. |
| `CIVILPREP_TEST_DB_URL` | Optional loopback test URL matching `jdbc:mysql://localhost:3306/civilprep_test_*` (or `127.0.0.1`). |
| `CIVILPREP_TEST_DB_USERNAME`, `CIVILPREP_TEST_DB_PASSWORD` | Credentials for that isolated test schema. |

Uploaded files are limited to 20 MB. The mock-test sample seeder is enabled by
default; it can be disabled for an application run with
`--civilprep.mock-test.seed-enabled=false`.

## Accounts

- Students register through `register.html`.
- Library owners register through `library-owner-register.html`; new libraries
  require Super Admin review.
- Staff accounts are created by an assigned library owner.
- Admin credentials are supplied locally through the environment variables
  above. No real demo passwords are stored in this repository.

## API overview

- `/api/students` — student registration, sign-in, profile, and password changes
- `/api/auth` — platform sign-in, CSRF, sign-out, and password reset
- `/api/libraries`, `/api/bookings` — library discovery, seat availability,
  student bookings, and cancellation
- `/api/study-tasks` — student planner tasks
- `/api/mock-tests`, `/api/mock-test-attempts` — tests and attempt history
- `/api/study-materials`, `/api/admin/study-materials` — study-material access
  and Admin uploads
- `/api/admin` — platform administration and summaries
- `/api/owner` — owner library, staff, seat, membership, and payment workflows
- `/api/staff` — assigned-library booking, seat, membership, and payment
  workflows
- `/api/library-owners/register` — public library-owner registration

The project records offline Cash/UPI payments only; it does not process online
payments. AI chat returns clearly labeled sample responses, and the Contact
form does not send or store messages.

## Tests

Database-backed tests are guarded so they run only when
`CIVILPREP_TEST_DB_URL` points to a loopback schema named `civilprep_test_*`.
Use an empty, disposable test schema; Flyway applies migrations there and
Hibernate validates the mappings.

```powershell
Set-Location C:\path\to\CivilPrep\backend\civilprep
$env:CIVILPREP_TEST_DB_URL = 'jdbc:mysql://localhost:3306/civilprep_test_local'
$env:CIVILPREP_TEST_DB_USERNAME = 'your-local-mysql-user'
$env:CIVILPREP_TEST_DB_PASSWORD = 'your-local-mysql-password'
.\mvnw.cmd test
```

Never set the test URL to `civilprep_db`. The original database migration
was applied after backup and isolated-database validation. Use a separate
database for fresh development and testing.
