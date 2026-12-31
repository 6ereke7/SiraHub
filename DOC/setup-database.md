# Database Setup for Developers

SiraHub reads database settings from `src/main/resources/db.properties`. That file is ignored by Git, so each developer keeps their own settings and password locally.

For a new checkout: copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties`, then change the values for your MySQL server. The MySQL driver is packaged inside the WAR, so there is no Tomcat `setenv` file and no driver jar to copy into Tomcat.

**Requirements:** JDK 21, Apache Tomcat 10.1, MySQL 8 (8.0 or 8.4), Maven 3.9 or newer.

A shorter Windows walk-through for a first installation is [`INSTALL.md`](INSTALL.md).

## 1. Create the database

From the project folder:

```
mysql -u root -p < db/schema.sql
```

In Windows PowerShell, `<` does not work and `mysql.exe` is usually not on the PATH. Use:

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p --default-character-set=utf8mb4 -e "source db/schema.sql"
```

This creates the `sirahub_db` database with all 34 tables and the starter data: the Admin account (without a usable password, see step 4) and the job categories. It adds no sample users, companies, vacancies or applications.

A database created with the current `schema.sql` needs **no migrations**. They are only for a database made with an older version: see "Updating an older database" below.

## 2. Create a MySQL user for SiraHub (recommended)

Use a dedicated user instead of `root`:

```sql
CREATE USER 'sirahub_app'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON sirahub_db.* TO 'sirahub_app'@'localhost';
```

## 3. Create the local config file

Copy the example file:

```sh
cp src/main/resources/db.properties.example src/main/resources/db.properties
```

On Windows:

```bat
copy src\main\resources\db.properties.example src\main\resources\db.properties
```

Then edit `src/main/resources/db.properties`:

```properties
db.url=jdbc:mysql://localhost:3306/sirahub_db?characterEncoding=UTF-8
db.user=sirahub_app
db.password=choose-a-password
```

| Setting | Meaning |
|---|---|
| `db.url` | JDBC URL of your MySQL server. Change host and port if they are different. |
| `db.user` | MySQL user from step 2. |
| `db.password` | Password of that user. Use an empty value if your local user has no password. |

Never commit `src/main/resources/db.properties`. Commit changes to `db.properties.example` only.

## 4. Set your private admin password

The admin account (`admin@example.com`) is created **without a usable password**. Nobody can log in to it until you set one for your installation.

1. Build the project once, from the project folder: `mvn clean package`
2. Run the password program in a normal terminal window (JDK 21).

   Windows Command Prompt:

   ```bat
   java -cp "target\classes;%USERPROFILE%\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar" com.sirahub.util.PasswordUtil
   ```

   Windows PowerShell (the VS Code terminal):

   ```powershell
   java -cp "target\classes;$env:USERPROFILE\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar" com.sirahub.util.PasswordUtil
   ```

   Linux:

   ```sh
   java -cp "target/classes:$HOME/.m2/repository/org/mindrot/jbcrypt/0.4/jbcrypt-0.4.jar" com.sirahub.util.PasswordUtil
   ```

3. Type a new password twice. It is not shown on the screen. Choose a long one that you use nowhere else.
4. The program prints an `UPDATE` command that contains only the BCrypt hash. Open MySQL with `mysql -u root -p`, paste the command and press Enter. MySQL must answer `Rows matched: 1`.

Never commit the password or its hash, and do not share them.

**Databases created before this change:** older versions of `schema.sql` contained a default admin password that is public in the Git history. Do this step on every such database to replace it.

## 5. Password reset emails, "Remember me" and the CV folder (optional)

SiraHub runs without this step. Then the "Forgot password?" page says that it cannot send emails, and "Remember me" ends when Tomcat restarts.

Copy the example file. Git ignores the copy:

```bat
copy src\main\resources\sirahub.properties.example src\main\resources\sirahub.properties
```

| Setting | Meaning |
|---|---|
| `remember.secret` | Random text of at least 32 characters. It signs the "Remember me" cookies. Changing it logs everyone out. |
| `mail.host`, `mail.port` | Mail server. For Gmail: `smtp.gmail.com` and `587`. |
| `mail.user`, `mail.password` | Login at the mail server. Gmail needs an **app password**, not the normal password. |
| `mail.from` | Sender of the emails, normally the same address as `mail.user`. |
| `upload.dir` | Folder for uploaded CVs: see step 6. |
| `site.url` | The address people open SiraHub with, for example `http://localhost:8081/SiraHub-1.0-SNAPSHOT`. The link in the email starts with it. |

Email is needed for password reset, email verification, changing the email address (Settings > Security) and HR Manager invitation emails. Without it, the HR Managers page shows the activation link so the Employer can pass it on, and the other pages say that email is not set up. Two-step login works without email: it uses an authenticator app.

To create a Gmail app password, the owner of the mailbox turns on 2-Step Verification for the Google account, opens <https://myaccount.google.com/apppasswords>, creates a password for "SiraHub" and puts it in `mail.password`.

The connection to the mail server is always encrypted. Only for a test server without encryption, add `mail.starttls=false`.

Never commit `src/main/resources/sirahub.properties`. Commit changes to `sirahub.properties.example` only.

## 6. Uploaded CVs and backups

SiraHub stores the CVs of Job Seekers as files, outside the project and outside Tomcat's `webapps`. The database only contains their random file names.

The folder is `upload.dir` in `sirahub.properties`. Write the path with `/`, because a backslash has a special meaning in that file:

```properties
upload.dir=C:/Users/your-name/sirahub-uploads
```

Without this setting, SiraHub uses the folder `sirahub-uploads` in the home folder of the user who runs Tomcat. If Tomcat runs as a Windows service, that is not your own home folder, so set `upload.dir`. SiraHub creates the folder with the first CV. The user who runs Tomcat must be allowed to write in it, and nobody else needs access.

- Never put the folder inside the project, `webapps` or a shared folder. CVs are personal data and must not get into Git.
- Do not rename, move or delete single files: an application would lose its CV.
- To move the folder, stop Tomcat, move it with all its files, change `upload.dir`, then build and deploy again.

**Backup.** The database and the folder belong together, so save both at the same time:

1. Stop Tomcat, so nothing changes during the backup.
2. Save the database. MySQL asks for the password: `mysqldump -u root -p --single-transaction --default-character-set=utf8mb4 --result-file=sirahub_db.sql sirahub_db`
3. Copy the whole folder. On Windows: `robocopy "%USERPROFILE%\sirahub-uploads" "D:\backup\sirahub-uploads" /E`
4. Start Tomcat. Keep the backup private, outside the project, and on another disk.

**Restore.** Stop Tomcat, load the database file with `mysql -u root -p --default-character-set=utf8mb4 sirahub_db < sirahub_db.sql`, copy the saved files back into the folder, and start Tomcat. Restoring replaces the current data of the database.

## 7. Build and deploy

```
mvn clean package
```

Deploy `target/SiraHub-1.0-SNAPSHOT.war` to Tomcat's `webapps` folder (SiraHub then opens at `http://localhost:8080/SiraHub-1.0-SNAPSHOT/`), or deploy it from your IDE. Rebuild after changing `db.properties` or `sirahub.properties`, because both files are copied into the WAR.

## 8. Start Tomcat and check the log

When the connection works, the log shows:

```
SiraHub database connection OK: MySQL 8.x.x
```

If it shows `SiraHub could not connect to the database`, check that MySQL is running, `db.properties` exists, its three values are correct, and the WAR was rebuilt after the change.

## Updating an older database (migrations)

`db/migrations` holds the changes made to the schema since the first version, one file each. Run them only on a database created with an older `schema.sql`, in order, each one once. A database created with the current `schema.sql` already has all of them.

| Migration | What it adds |
|---|---|
| `001_professional_profiles.sql` | Profile education, experience and links |
| `002_network_messages.sql` | Connections and messages |
| `003_posts.sql` | Posts, likes and comments |
| `004_profile_page.sql` | Profile page items, company follows, profile views, post impressions, search appearances |
| `005_social_messaging.sql` | Reposts, message attachments and replies |
| `006_settings.sql` | Settings, email verification, hibernate and close account |
| `007_community.sql` | Member follows, notification preferences, groups and events |
| `008_admin_history.sql` | Vacancy approval history, Admin activity log, edited posts |
| `009_account_security.sql` | Email change, two-step login and signed-in devices |
| `010_activity_announcements.sql` | Account activity log and Admin announcements |

To see whether a database needs them, count its tables: `SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = 'sirahub_db';`. The current version has 34. A database from the first version has 8 and needs all ten migrations; the current code does not run on it until they are applied.

1. Stop Tomcat and **back up the database first**, with the scripts and steps in `db/backup/README.md`.
2. Apply each file, for example: `mysql -u root -p sirahub_db < db/migrations/001_professional_profiles.sql`, then 002, and so on up to 010.
3. Build, deploy and start Tomcat (steps 7 and 8).

None of the migrations removes data or inserts sample data.
