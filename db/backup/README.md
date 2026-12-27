# Backing up and restoring the SiraHub database

Two PowerShell scripts in this folder. Both use the MySQL tools in
`C:\Program Files\MySQL\MySQL Server 8.0\bin` (change with `-BinDir`) and ask for the MySQL password once.
The password is put in a temporary option file that is deleted afterwards, never on the command line.

| Script | What it does |
|---|---|
| `backup-database.ps1` | Writes the whole database to `backups\<database>-<date-time>.sql`, restores that file into a scratch database, compares every table (row count and `CHECKSUM TABLE`), drops the scratch database and writes a `.sha256` file. The original is only read. |
| `restore-database.ps1` | Checks the file against its `.sha256`, then restores it. By default into a **new** database (`sirahub_db_restored`), so nothing in use is touched. `-ReplaceTarget` replaces an existing database after you type its name. |

`backups\` is in `.gitignore`: backups contain member data and must never be committed.

Uploaded files (CVs, photos, post media, message attachments) are not in the database. Copy the upload folder
too (`upload.dir` in `sirahub.properties`; by default `%USERPROFILE%\sirahub-uploads`).

## Before applying migrations to the real database

1. Stop Tomcat (`bin\shutdown.bat`), so nothing writes during the backup.
2. Back up and verify:
   ```powershell
   cd C:\Users\hp\Desktop\SiraHub\db\backup
   .\backup-database.ps1
   ```
   It must end with `Backup verified`. Copy the `.sql`, its `.sha256` and the upload folder to a second place.
3. Apply the migrations in order (each one once):
   ```powershell
   $m = 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe'
   foreach ($f in Get-ChildItem ..\migrations\0*.sql | Sort-Object Name) {
       Write-Host "Applying $($f.Name)"
       & $m -u root -p --default-character-set=utf8mb4 sirahub_db -e "source $($f.FullName.Replace('\','/'))"
       if ($LASTEXITCODE -ne 0) { Write-Host "Stopped at $($f.Name)"; break }
   }
   ```
4. Deploy the new WAR and start Tomcat.

## Going back

If anything is wrong after the migrations:

1. Stop Tomcat.
2. Put the database back exactly as it was:
   ```powershell
   .\restore-database.ps1 -File .\backups\sirahub_db-<date-time>.sql -Target sirahub_db -ReplaceTarget
   ```
   Type `sirahub_db` when asked. Account grants are kept by MySQL when a database is replaced.
3. Put the previous WAR back in Tomcat's `webapps` folder (the copy in Tomcat's `backup-2026-12-24` folder) and
   start Tomcat.

## Looking at a backup without touching anything

```powershell
.\restore-database.ps1 -File .\backups\sirahub_db-<date-time>.sql
```
This creates `sirahub_db_restored` next to the real database. Drop it afterwards: `DROP DATABASE sirahub_db_restored;`
