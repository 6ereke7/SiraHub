# Database Setup for Developers

SiraHub reads database settings from `src/main/resources/db.properties`. That file is ignored by Git, so each developer keeps their own settings and password locally.

For a new checkout: copy `src/main/resources/db.properties.example` to `src/main/resources/db.properties`, then change the values for your MySQL server. The MySQL driver is packaged inside the WAR, so there is no Tomcat `setenv` file and no driver jar to copy into Tomcat.

**Requirements:** JDK 21, Apache Tomcat 10.1, MySQL 8 (8.0 or 8.4), Maven.

## 1. Create the database

From the project folder:

```
mysql -u root -p < db/schema.sql
```

This creates the `sirahub_db` database, its 8 tables and the starter data.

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

Deploy `target/SiraHub.war` to Tomcat's `webapps` folder, or deploy it from your IDE. Rebuild after changing `db.properties` or `sirahub.properties`, because both files are copied into the WAR.

## 8. Start Tomcat and check the log

When the connection works, the log shows:

```
SiraHub database connection OK: MySQL 8.x.x
```

If it shows `SiraHub could not connect to the database`, check that MySQL is running, `db.properties` exists, its three values are correct, and the WAR was rebuilt after the change.
