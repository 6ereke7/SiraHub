<#
.SYNOPSIS
    Backs up the SiraHub database to one .sql file, then proves the file can be restored.

.DESCRIPTION
    1. mysqldump writes the whole database (structure and rows) to backups\<database>-<date-time>.sql,
       in one consistent snapshot (--single-transaction), without locking the site.
    2. The file is restored into a scratch database (<database>_backup_check) on the same server.
    3. Every table of the scratch copy is compared with the original: same tables, same row counts and the
       same CHECKSUM TABLE values. Then the scratch database is dropped.
    4. A .sha256 file is written next to the backup, so a later restore can tell whether the file changed.
    The original database is only read. Nothing in it is changed.

    Stop Tomcat first if you want the backup to match the moment exactly (otherwise rows written during the
    check make the comparison report a difference, and the backup itself is still a consistent snapshot).

    Uploaded files (CVs, photos, post media, message attachments) are not in the database: copy the upload
    folder (upload.dir in sirahub.properties; by default %USERPROFILE%\sirahub-uploads) together with the backup.

.EXAMPLE
    .\backup-database.ps1
    Backs up sirahub_db on localhost:3306 as root, asking for the password once.

.EXAMPLE
    .\backup-database.ps1 -Port 3307 -Database sirahub_preview -BinDir 'C:\tools\mysql\bin' -NoPassword
    For a test server without a root password.
#>
param(
    [string]$Database = 'sirahub_db',
    [string]$HostName = '127.0.0.1',
    [int]$Port = 3306,
    [string]$User = 'root',
    [string]$OutDir = (Join-Path $PSScriptRoot 'backups'),
    [string]$BinDir = 'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    [switch]$NoPassword
)
$ErrorActionPreference = 'Stop'
if ($Database -notmatch '^[A-Za-z0-9_]+$') { throw "Database name '$Database' is not allowed." }
$mysql = Join-Path $BinDir 'mysql.exe'
$dump = Join-Path $BinDir 'mysqldump.exe'
foreach ($exe in $mysql, $dump) { if (-not (Test-Path $exe)) { throw "Not found: $exe. Pass -BinDir with the MySQL bin folder." } }

# The password goes into a temporary option file readable only through this account, never onto the command line.
$cnf = Join-Path $env:TEMP ('sirahub-backup-' + [guid]::NewGuid().ToString('N') + '.cnf')
$lines = @('[client]', "host=$HostName", "port=$Port", "user=$User", 'default-character-set=utf8mb4')
if (-not $NoPassword) {
    $secure = Read-Host "MySQL password for $User@${HostName}:$Port" -AsSecureString
    $plain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR([Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure))
    $lines += 'password="' + $plain.Replace('\', '\\').Replace('"', '\"') + '"'
}
[IO.File]::WriteAllLines($cnf, $lines)

function Invoke-Sql([string]$db, [string]$sql) {
    $cmdArgs = @("--defaults-extra-file=$cnf", '-N', '-B')
    if ($db) { $cmdArgs += $db }
    $out = & $mysql @cmdArgs -e $sql
    if ($LASTEXITCODE -ne 0) { throw "mysql failed: $sql" }
    return $out
}

$check = "${Database}_backup_check"
try {
    $exists = Invoke-Sql '' "SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = '$Database'"
    if ("$exists".Trim() -ne '1') { throw "Database $Database does not exist on ${HostName}:$Port." }
    New-Item -ItemType Directory -Force $OutDir | Out-Null
    $file = Join-Path $OutDir ("$Database-" + (Get-Date -Format 'yyyy-MM-dd_HHmmss') + '.sql')

    Write-Host "1/4 Writing $file"
    & $dump "--defaults-extra-file=$cnf" --single-transaction --routines --triggers --events --hex-blob `
        --set-gtid-purged=OFF --no-tablespaces "--result-file=$file" $Database
    if ($LASTEXITCODE -ne 0) { throw 'mysqldump failed; the backup is not usable.' }
    $tail = Get-Content $file -Tail 1
    if ($tail -notmatch 'Dump completed') { throw 'The backup file is incomplete.' }

    Write-Host "2/4 Restoring it into the scratch database $check"
    Invoke-Sql '' "DROP DATABASE IF EXISTS $check; CREATE DATABASE $check CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci" | Out-Null
    & $mysql "--defaults-extra-file=$cnf" $check -e ("source " + $file.Replace('\', '/'))
    if ($LASTEXITCODE -ne 0) { throw 'The backup could not be restored; it is not usable.' }

    Write-Host '3/4 Comparing every table'
    $tables = Invoke-Sql '' "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = '$Database' AND TABLE_TYPE = 'BASE TABLE' ORDER BY 1"
    $copied = Invoke-Sql '' "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = '$check' AND TABLE_TYPE = 'BASE TABLE' ORDER BY 1"
    if (($tables -join ',') -ne ($copied -join ',')) { throw 'The restored copy has different tables.' }
    $differences = 0; $rows = 0
    foreach ($t in $tables) {
        $a = Invoke-Sql $Database "SELECT COUNT(*) FROM ``$t``; CHECKSUM TABLE ``$t``"
        $b = Invoke-Sql $check "SELECT COUNT(*) FROM ``$t``; CHECKSUM TABLE ``$t``"
        $countA = $a[0]; $sumA = ($a[1] -split "`t")[1]; $countB = $b[0]; $sumB = ($b[1] -split "`t")[1]
        $rows += [int]$countA
        if ($countA -ne $countB -or $sumA -ne $sumB) { $differences++; Write-Warning "$t differs: $countA/$sumA rows/checksum, restored $countB/$sumB" }
    }
    if ($differences -gt 0) { throw "$differences table(s) differ. Stop Tomcat and run the backup again." }
    Write-Host "    $($tables.Count) tables and $rows rows restored identically."

    Write-Host '4/4 Writing the checksum file'
    $hash = (Get-FileHash $file -Algorithm SHA256).Hash
    Set-Content -Path "$file.sha256" -Value "$hash  $(Split-Path $file -Leaf)" -Encoding ascii
    Write-Host ''
    Write-Host "Backup verified: $file"
    Write-Host 'Copy it, its .sha256 file and the upload folder to a second place (an external drive, for example).'
}
finally {
    try { Invoke-Sql '' "DROP DATABASE IF EXISTS $check" | Out-Null } catch { Write-Warning "Could not drop $check; drop it by hand." }
    Remove-Item $cnf -Force -ErrorAction SilentlyContinue
}
