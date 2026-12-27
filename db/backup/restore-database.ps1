<#
.SYNOPSIS
    Restores a SiraHub backup made by backup-database.ps1.

.DESCRIPTION
    By default the backup goes into a NEW database (sirahub_db_restored), so you can look at it first and the
    current database is not touched. With -ReplaceTarget the target database is emptied and replaced; you must
    type its name to confirm, and the script refuses to do it without a checksum match.

    Steps: check the file against its .sha256; create the target; restore; report each table's row count.
    Stop Tomcat before replacing the database the site uses, and start it again afterwards.

.EXAMPLE
    .\restore-database.ps1 -File .\backups\sirahub_db-2026-12-25_101500.sql
    Restores into sirahub_db_restored, next to the current database, to look at it.

.EXAMPLE
    .\restore-database.ps1 -File .\backups\sirahub_db-2026-12-25_101500.sql -Target sirahub_db -ReplaceTarget
    Puts sirahub_db back to the state of the backup (after you type sirahub_db to confirm).
#>
param(
    [Parameter(Mandatory = $true)][string]$File,
    [string]$Target = 'sirahub_db_restored',
    [switch]$ReplaceTarget,
    [string]$HostName = '127.0.0.1',
    [int]$Port = 3306,
    [string]$User = 'root',
    [string]$BinDir = 'C:\Program Files\MySQL\MySQL Server 8.0\bin',
    [switch]$NoPassword,
    [switch]$Force
)
$ErrorActionPreference = 'Stop'
if ($Target -notmatch '^[A-Za-z0-9_]+$') { throw "Database name '$Target' is not allowed." }
$File = (Resolve-Path $File).Path
$mysql = Join-Path $BinDir 'mysql.exe'
if (-not (Test-Path $mysql)) { throw "Not found: $mysql. Pass -BinDir with the MySQL bin folder." }

$sumFile = "$File.sha256"
if (Test-Path $sumFile) {
    $expected = ((Get-Content $sumFile -TotalCount 1) -split '\s+')[0]
    if ((Get-FileHash $File -Algorithm SHA256).Hash -ne $expected) { throw 'The backup file does not match its .sha256 checksum. It may be damaged.' }
    Write-Host 'Checksum OK.'
} elseif ($ReplaceTarget) {
    throw "No $sumFile found. Replacing a database needs a checked backup."
} else {
    Write-Warning 'No .sha256 file: the file cannot be checked.'
}
if ((Get-Content $File -Tail 1) -notmatch 'Dump completed') { throw 'The backup file is incomplete.' }

$cnf = Join-Path $env:TEMP ('sirahub-restore-' + [guid]::NewGuid().ToString('N') + '.cnf')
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
try {
    $exists = "$(Invoke-Sql '' "SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = '$Target'")".Trim() -eq '1'
    if ($exists -and -not $ReplaceTarget) { throw "Database $Target already exists. Choose another -Target, or add -ReplaceTarget." }
    if ($exists) {
        if (-not $Force) {
            $answer = Read-Host "This deletes everything now in $Target and puts the backup in its place. Type $Target to continue"
            if ($answer -cne $Target) { throw 'Not confirmed; nothing was changed.' }
        }
        Invoke-Sql '' "DROP DATABASE $Target" | Out-Null
    }
    Invoke-Sql '' "CREATE DATABASE $Target CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci" | Out-Null
    Write-Host "Restoring into $Target ..."
    & $mysql "--defaults-extra-file=$cnf" $Target -e ("source " + $File.Replace('\', '/'))
    if ($LASTEXITCODE -ne 0) { throw "The restore failed. $Target may be incomplete." }
    $tables = Invoke-Sql '' "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = '$Target' AND TABLE_TYPE = 'BASE TABLE' ORDER BY 1"
    foreach ($t in $tables) { Write-Host ("    {0,-24} {1,8} rows" -f $t, (Invoke-Sql $Target "SELECT COUNT(*) FROM ``$t``")) }
    Write-Host "Restored $($tables.Count) tables into $Target."
    if ($Target -ne 'sirahub_db' -and -not $ReplaceTarget) {
        Write-Host "The site still uses its own database. Drop $Target when you no longer need it: DROP DATABASE $Target;"
    }
}
finally {
    Remove-Item $cnf -Force -ErrorAction SilentlyContinue
}
