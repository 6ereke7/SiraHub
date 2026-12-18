# Database Setup for Developers

SiraHub connects to MySQL through a connection pool that Tomcat creates from
`src/main/webapp/META-INF/context.xml`. That file contains **no password**:
Tomcat reads the connection settings from three environment variables.

Do these steps once on each computer that runs SiraHub. Nothing in these steps
is committed to Git. **Never commit a database password.**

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

## 3. Set your private admin password

The admin account (`admin@example.com`) is created **without a usable
password**. Nobody can log in to it until you set one for your installation.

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

3. Type a new password twice. It is not shown on the screen. Choose a long one
   that you use nowhere else.
4. The program prints an `UPDATE` command that contains only the BCrypt hash.
   Open MySQL with `mysql -u root -p`, paste the command and press Enter. MySQL
   must answer `Rows matched: 1`.

Never commit the password or its hash, and do not share them.

**Databases created before this change:** older versions of `schema.sql`
contained a default admin password that is public in the Git history. Do this
step on every such database to replace it.

## 4. Copy the MySQL driver into Tomcat

Copy `mysql-connector-j-9.7.0.jar` into Tomcat's `lib` folder (`<Tomcat>\lib`).

After you have built the project once with Maven, the jar is already on your
computer in:

```
%USERPROFILE%\.m2\repository\com\mysql\mysql-connector-j\9.7.0\
```

The driver is not packed into the WAR, because Tomcat's connection pool loads it.

## 5. Create Tomcat's `setenv` file

Create `<Tomcat>\bin\setenv.bat` with the content below, using your own password.
Tomcat runs this file automatically when it starts, also when it is started
from NetBeans. The file stays on your computer only.

```bat
set "CATALINA_OPTS=%CATALINA_OPTS% -Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource"
set "SIRAHUB_DB_URL=jdbc:mysql://localhost:3306/sirahub_db?characterEncoding=UTF-8"
set "SIRAHUB_DB_USER=sirahub_app"
set "SIRAHUB_DB_PASSWORD=your-password"
```

If your password contains a `%` character, write it as `%%` in this file.

On Linux, create `<Tomcat>/bin/setenv.sh` instead:

```sh
CATALINA_OPTS="$CATALINA_OPTS -Dorg.apache.tomcat.util.digester.PROPERTY_SOURCE=org.apache.tomcat.util.digester.EnvironmentPropertySource"
export SIRAHUB_DB_URL='jdbc:mysql://localhost:3306/sirahub_db?characterEncoding=UTF-8'
export SIRAHUB_DB_USER='sirahub_app'
export SIRAHUB_DB_PASSWORD='your-password'
```

| Setting | Meaning |
|---|---|
| `PROPERTY_SOURCE` | Lets Tomcat fill `${SIRAHUB_DB_...}` in `context.xml` from environment variables |
| `SIRAHUB_DB_URL` | Database address. `characterEncoding=UTF-8` makes the driver use utf8mb4, so Amharic text is stored correctly. |
| `SIRAHUB_DB_USER` | MySQL user from step 2 |
| `SIRAHUB_DB_PASSWORD` | Password of that user |

## 6. Start Tomcat and check the log

Build and deploy SiraHub, then start Tomcat. When the connection works, the log
shows:

```
SiraHub database connection OK: MySQL 8.x.x
```

If it shows `SiraHub could not connect to the database` instead, the message
lists what to check: that MySQL is running, the three environment variables,
the `PROPERTY_SOURCE` setting, and the driver jar in Tomcat's `lib` folder.
