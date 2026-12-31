# Installing SiraHub on a Windows computer

This guide installs SiraHub from zero on one computer, for local use and evaluation. No internet hosting is needed. It takes about 30 minutes when the software below is already downloaded.

Commands are for **Windows PowerShell** (also the VS Code terminal). The same steps work on Linux with `/` in paths.

## 1. Software

| Software | Version | Tested with |
|---|---|---|
| JDK | 21 (for example Eclipse Temurin 21) | Temurin 21.0.13 |
| Apache Maven | 3.9 or newer | 3.10.3 |
| MySQL Server | 8.0 or 8.4 | 8.0.46 |
| Apache Tomcat | 10.1 (not 9, not 11) | 10.1.63 |
| Git | any recent version (or download the ZIP from GitHub) | |

During the MySQL installation, write down the password you choose for the MySQL `root` user.

Check Java and Maven in a new terminal:

```powershell
java -version     # must say 21
mvn -v            # must show Java version 21
```

If `java -version` shows another version, set `JAVA_HOME` to the JDK 21 folder for this terminal, for example:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
```

## 2. Get the code

```powershell
git clone https://github.com/6ereke7/SiraHub.git
cd SiraHub
git checkout feature/member-profiles
```

All later commands run in this `SiraHub` folder.

## 3. Create the database

`mysql.exe` is usually not on the PATH on Windows, so this guide uses its full path. Keep it in a variable:

```powershell
$mysql = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
```

Create the database with all 34 tables, the Admin account (still without a password) and the 11 job categories:

```powershell
& $mysql -u root -p --default-character-set=utf8mb4 -e "source db/schema.sql"
```

Type the MySQL root password when asked. No message means success. (PowerShell cannot use `mysql ... < file`; in Command Prompt that form also works.)

**If `sirahub_db` already exists** from an older SiraHub version, do not run `schema.sql` on it: follow "Updating an older database" in [`setup-database.md`](setup-database.md) instead.

Create a MySQL user for SiraHub (replace `choose-a-password` with your own):

```powershell
& $mysql -u root -p -e "CREATE USER 'sirahub_app'@'localhost' IDENTIFIED BY 'choose-a-password'; GRANT SELECT, INSERT, UPDATE, DELETE ON sirahub_db.* TO 'sirahub_app'@'localhost';"
```

## 4. Tell SiraHub how to reach the database

```powershell
Copy-Item src\main\resources\db.properties.example src\main\resources\db.properties
notepad src\main\resources\db.properties
```

Set the password from step 3 and save:

```properties
db.url=jdbc:mysql://localhost:3306/sirahub_db?characterEncoding=UTF-8
db.user=sirahub_app
db.password=choose-a-password
```

This file is copied into the WAR when you build, so create it **before** step 5. It is ignored by Git.

Nothing else must be configured. Without `sirahub.properties`, SiraHub stores uploaded files in `C:\Users\<you>\sirahub-uploads` (created automatically) and runs without email (see section 9).

## 5. Build

```powershell
mvn clean package
```

It must end with `BUILD SUCCESS`. This also runs the 38 unit tests and creates `target\SiraHub-1.0-SNAPSHOT.war`.

## 6. Give the Admin account a password

The Admin account is `admin@example.com`. Run this in a normal PowerShell or Command Prompt window (the password is typed hidden):

```powershell
java -cp "target\classes;$env:USERPROFILE\.m2\repository\org\mindrot\jbcrypt\0.4\jbcrypt-0.4.jar" com.sirahub.util.PasswordUtil
```

Type a password of at least 8 characters twice. The program prints one `UPDATE sirahub_db.users SET password_hash = '...' WHERE email = 'admin@example.com' AND role = 'Admin';` line. Copy that whole line, then:

```powershell
& $mysql -u root -p
```

Paste the line at the `mysql>` prompt, press Enter, check `Rows matched: 1`, and type `exit`.

If the program says "Run this in a normal terminal window", open a new Windows Terminal or Command Prompt window and run it there.

## 7. Deploy to Tomcat and start it

1. Copy `target\SiraHub-1.0-SNAPSHOT.war` into Tomcat's `webapps` folder.
2. Start Tomcat with JDK 21 (in the Tomcat folder):

   ```powershell
   $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'   # your JDK 21 folder
   .\bin\startup.bat
   ```

3. In Tomcat's `logs\catalina.<date>.log` (or the Tomcat window) look for:

   ```
   SiraHub database connection OK: MySQL 8.x.x
   ```

4. Open <http://localhost:8080/SiraHub-1.0-SNAPSHOT/> (use your Tomcat port if it is not 8080).

To stop Tomcat: `.\bin\shutdown.bat`. After any change to `db.properties`, build again and copy the new WAR.

## 8. Prepare test accounts

SiraHub contains no sample people. Create them in the browser (any made-up email works, because no email is sent):

1. **Employer:** Register > choose the role "Employer" and enter a company name.
2. **Job Seeker:** Register > choose the role "Job Seeker".
3. **HR Manager:** log in as the Employer > HR Managers > invite a name and email. The page shows an activation link: open it in another browser (or a private window), choose a password, then log in as the HR Manager.
4. **Admin:** `admin@example.com` with the password from step 6.

[`evaluation-checklist.md`](evaluation-checklist.md) walks through every role with these accounts. Use a small made-up PDF or Word file as the CV.

## 9. Email (optional, needs a mailbox)

SiraHub runs fully without email. These features need it:

| Feature | Without email |
|---|---|
| Forgot password (reset link) | The page says email is not set up. Signed-in members can still change their password in Settings. |
| Email verification and email change (Settings) | The page says email is not set up. |
| HR Manager invitation email | The activation link is shown to the Employer on screen instead (works fully). |
| Notification emails (Settings > Notifications) | Not sent. The notifications inside SiraHub still work. |

To turn email on, copy `src\main\resources\sirahub.properties.example` to `sirahub.properties`, set `mail.host`, `mail.port`, `mail.user`, `mail.password`, `mail.from` and `site.url`, then build and deploy again. For Gmail the mailbox owner creates an **app password** (2-Step Verification must be on): see step 5 of [`setup-database.md`](setup-database.md).

## 10. Problems

| Symptom | Fix |
|---|---|
| Log says `SiraHub could not connect to the database` | MySQL service is not running, or `db.properties` has a wrong password, or the WAR was built before `db.properties` existed. Fix it, build, copy the WAR again. |
| `Access denied for user 'sirahub_app'` | The password in `db.properties` differs from step 3. |
| `Unknown database 'sirahub_db'` | Step 3 was not run. |
| Admin login says the password is wrong | Step 6 was not finished: the `UPDATE` must answer `Rows matched: 1`. |
| Tomcat fails with `UnsupportedClassVersionError` | Tomcat runs with an older Java. Set `JAVA_HOME` to JDK 21 before `startup.bat`. |
| Page not found | The address must contain the WAR name: `/SiraHub-1.0-SNAPSHOT/`. |
| Port 8080 already used | Change `port="8080"` in Tomcat's `conf\server.xml`, restart, and use that port. |
