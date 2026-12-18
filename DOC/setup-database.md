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

## 5. Build and deploy

```
mvn clean package
```

Deploy `target/SiraHub.war` to Tomcat's `webapps` folder, or deploy it from your IDE. Rebuild after changing `db.properties`, because the file is copied into the WAR.

## 6. Start Tomcat and check the log

When the connection works, the log shows:

```
SiraHub database connection OK: MySQL 8.x.x
```

If it shows `SiraHub could not connect to the database`, check that MySQL is running, `db.properties` exists, its three values are correct, and the WAR was rebuilt after the change.
