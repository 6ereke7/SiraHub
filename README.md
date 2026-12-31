# SiraHub: Online Job Recruitment and Employment Management System

SiraHub is a web platform where Job Seekers find and apply for jobs, Employers post vacancies and manage their company, HR Managers review applications and run interviews, and an Admin approves vacancies and manages the system. It is available in English and Amharic.

Built with Java 21, JSP, Java Servlets, JDBC and MySQL, packaged with Maven as a WAR and run on Apache Tomcat 10.1. No framework such as Spring is used.

The full project documents are in [`DOC/`](DOC/). Start with [`DOC/about.md`](DOC/about.md). The requirements are in [`DOC/requirements.md`](DOC/requirements.md), and the step-by-step database guide is [`DOC/setup-database.md`](DOC/setup-database.md).

## The four roles

| Role | How the account is made | What they can do |
|---|---|---|
| **Job Seeker** | Registers on the public registration page | Builds a profile (education, experience, links, photo), uploads a CV, searches open vacancies and filters them by category, location, employment type and salary range, applies with the CV and a cover letter, follows the status of each application, withdraws an application, sees interviews, posts and reposts (with a **My Posts** collection), connects and messages other members, joins groups and events. |
| **Employer** | Registers on the public registration page and creates the company profile | Edits the company profile, posts vacancies (each one waits for Admin approval), edits and closes them, reads the applications to the company's vacancies (read-only), sees reports by date range, and adds HR Managers to the company by email invitation. |
| **HR Manager** | Cannot register. The Employer invites them. They open the activation link and choose their own password. | Reviews applications, CVs and cover letters of their own company only, shortlists or rejects them, schedules, reschedules and cancels interviews, records evaluations and final decisions (Selected, Rejected, On Hold), sends announcements to applicants, and sees reports by date range. |
| **Admin** | Created by `db/schema.sql`. The password is set privately for each installation (see the setup guide). | Sees the dashboard figures, approves or rejects vacancies, closes, reopens and deletes vacancies (the approval history is kept), manages user accounts (search, activate, deactivate, block, and change between Employer and HR Manager), suspends and reactivates companies, manages job categories, sends announcements to all members or to one role, reads the Admin activity log and the account activity log (sign-ins and account changes), and sees reports on all companies by date range. |

Every member can also manage **Settings**: language, dark mode, notification choices, password, email change (confirmed by a link sent to the new address), two-step login with an authenticator app and recovery codes, the list of signed-in devices (with sign-out per device), hibernating or closing the account, and a download of their data.

## Requirements

- **JDK 21** (for example Eclipse Temurin 21)
- **Maven 3.9** or newer
- **MySQL 8.0 or 8.4**
- **Apache Tomcat 10.1** (not 9, not 11)

## Quick start (new database)

**Installing on Windows for the first time, or evaluating the project?** Follow the step-by-step [`DOC/INSTALL.md`](DOC/INSTALL.md), then [`DOC/evaluation-checklist.md`](DOC/evaluation-checklist.md). The short version for experienced users:

```sh
git clone https://github.com/6ereke7/SiraHub.git
cd SiraHub
git checkout feature/member-profiles
mysql -u root -p < db/schema.sql
```

In PowerShell, where `<` does not work, use `& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p -e "source db/schema.sql"`.

`db/schema.sql` creates the database `sirahub_db` with all **34 tables**, the Admin account (with no usable password yet) and the job categories. It inserts no sample people, companies, vacancies or applications. A new database needs **no migrations**.

Then:

1. Copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties` and fill in your MySQL user and password.
2. Build: `mvn clean package`. This also runs the unit tests.
3. Set your own Admin password with the small password program (step 4 of [`DOC/setup-database.md`](DOC/setup-database.md)).
4. Copy `target/SiraHub-1.0-SNAPSHOT.war` into Tomcat's `webapps` folder and start Tomcat.
5. Open `http://localhost:8080/SiraHub-1.0-SNAPSHOT/` (use your Tomcat port if it is not 8080). The Tomcat log says `SiraHub database connection OK` when the database settings are right.

## Updating an existing database (migrations)

A database created with an older `schema.sql` is brought up to date with the files in `db/migrations`, in order, each one once:

| Migration | What it adds |
|---|---|
| `001_professional_profiles.sql` | Profile education, experience and links |
| `002_network_messages.sql` | Connections and messages |
| `003_posts.sql` | Posts, likes and comments |
| `004_profile_page.sql` | Profile page items, company follows, profile views and statistics |
| `005_social_messaging.sql` | Reposts, message attachments and replies |
| `006_settings.sql` | Settings, email verification, hibernate and close account |
| `007_community.sql` | Member follows, notification preferences, groups and events |
| `008_admin_history.sql` | Vacancy approval history, Admin activity log, edited posts |
| `009_account_security.sql` | Email change, two-step login and signed-in devices |
| `010_activity_announcements.sql` | Account activity log and Admin announcements |

**Back up first.** The scripts and the steps are in [`db/backup/README.md`](db/backup/README.md). The migrations add tables and columns only. They remove no data and insert no sample data.

## Email (optional)

SiraHub works without email. Email is needed for password reset, email verification, changing the email address and HR Manager invitation emails. To turn it on, copy `src/main/resources/sirahub.properties.example` to `src/main/resources/sirahub.properties` and set the mail server. For Gmail, use `smtp.gmail.com`, port `587` and an **app password** of the mailbox (step 5 of the setup guide). Rebuild after changing it.

Without email, the HR Managers page shows the activation link once, so the Employer can pass it on. The other email pages say that email is not set up. Two-step login does not need email.

## Testing

- **Unit tests:** `mvn clean test` runs the JUnit 5 tests in `src/test/java` (two-step login codes, tokens, password hashing, device names, role change rules, notification types, salary search input).
- **By hand:** use a separate database for testing, never the real one. Follow the full workflow:
  1. An Employer registers and creates the company.
  2. The Employer posts a vacancy.
  3. The Admin approves it.
  4. A Job Seeker registers, uploads a CV and applies.
  5. The Employer invites an HR Manager, who activates the account.
  6. The HR Manager shortlists the application, schedules an interview and records a decision.
  7. The Job Seeker sees each change as a notification.

  Also try the same pages as the wrong role. Each must be refused with "access denied" or a sign-in page.
- Use made-up people and test files only, never real CVs or personal details.

## Project structure

```
db/schema.sql            the whole database (34 tables) and the starter data
db/migrations/           changes for databases made with an older schema.sql
db/backup/               backup and restore scripts with instructions
DOC/                     requirements, database schema, setup guide
src/main/java/com/sirahub/
    controller/          servlets: one per area, request handling only
    service/             rules, validation and transactions
    dao/                 JDBC with PreparedStatement only
    model/               data classes
    filter/              AccessFilter: sign-in, roles, CSRF token, devices
    util/                database connection, sessions, passwords, tokens
src/main/webapp/         JSP views (WEB-INF/views), CSS, JavaScript, images
src/main/resources/i18n/ English and Amharic texts
src/test/java/           JUnit 5 unit tests
```

## Security

- Passwords are stored as BCrypt hashes. Reset, invitation and email-change links are random tokens, stored only as SHA-256 hashes, and they expire.
- Every page and action is checked on the server: `AccessFilter` checks the role, and the services check that a record belongs to the user's own company or account.
- Every database query uses `PreparedStatement`. Every form that changes data has a CSRF token. Output is HTML-escaped.
- `db.properties`, `sirahub.properties`, database backups and uploaded files are ignored by Git and must never be committed.
