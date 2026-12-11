<#
  Khoi tao CSDL tren Azure SQL Database (hoac SQL Server bat ky) tu database/01 + 02.
  Azure SQL khong cho USE / CREATE DATABASE trong script, nen script nay:
    1. Bo phan dau cua 01_schema.sql (USE master ... CREATE DATABASE ... USE) va cac dong USE cua 02.
    2. (Neu -GhiDe) xoa moi khoa ngoai + bang cu trong CSDL dich.
    3. Chay 01 (20 bang) va 02 (du lieu demo) bang sqlcmd -d <CSDL>.
    4. Tao contained user cho ung dung (CREATE USER ... WITH PASSWORD), quyen doc/ghi.

  CSDL phai tao truoc (Azure Portal) voi collation Vietnamese_CI_AS.
  Vi du:
    powershell -ExecutionPolicy Bypass -File scripts\khoi-tao-csdl-azure.ps1 `
      -Server mamnon-sql.database.windows.net -Database QuanLyTruongMamNonWeb `
      -AdminUser sqladmin -AdminPassword '***' -AppUser mamnon_app -AppPassword '***'
  Thu tren may (Windows auth, khong tao user): -Server localhost -Database ThuAzure -WindowsAuth -BoQuaUser
#>
param(
  [Parameter(Mandatory = $true)][string]$Server,
  [Parameter(Mandatory = $true)][string]$Database,
  [string]$AdminUser,
  [string]$AdminPassword,
  [string]$AppUser = 'mamnon_app',
  [string]$AppPassword,
  [switch]$WindowsAuth,
  [switch]$BoQuaUser,
  [switch]$KhongDemo,
  [switch]$GhiDe
)
$ErrorActionPreference = 'Stop'
$goc = Split-Path -Parent $PSScriptRoot
$tam = Join-Path ([IO.Path]::GetTempPath()) ('mamnon-azure-' + [Guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tam | Out-Null
$utf8 = New-Object System.Text.UTF8Encoding($false)

if (-not $WindowsAuth -and (-not $AdminUser -or -not $AdminPassword)) { throw 'Can -AdminUser va -AdminPassword (hoac -WindowsAuth).' }
if (-not $BoQuaUser -and -not $AppPassword) { throw 'Can -AppPassword cho user ung dung (hoac -BoQuaUser).' }

function Invoke-SqlFile([string]$tep, [string]$ten, [switch]$HienKetQua) {
  $thamSo = @('-S', $Server, '-d', $Database, '-f', '65001', '-I', '-b', '-i', $tep)
  if ($WindowsAuth) { $thamSo += '-E' } else { $thamSo += @('-U', $AdminUser, '-P', $AdminPassword) }
  if ($Server -like '*.database.windows.net*') { $thamSo += '-N' }
  $ra = & sqlcmd @thamSo
  if ($LASTEXITCODE -ne 0) { $ra | Select-Object -Last 15 | Write-Host; throw "Loi khi chay $ten (exit $LASTEXITCODE)" }
  if ($HienKetQua) { $ra | Write-Host }
  Write-Host "  OK  $ten"
}
function Write-Sql([string]$ten, [string]$noiDung) {
  $tep = Join-Path $tam $ten
  [IO.File]::WriteAllText($tep, $noiDung, $utf8)
  return $tep
}

try {
  # 0. Kiem tra CSDL dich: collation + da co bang chua
  $kiem = Write-Sql '00_kiem.sql' @"
SET NOCOUNT ON;
DECLARE @col SYSNAME = CONVERT(SYSNAME, DATABASEPROPERTYEX(DB_NAME(), 'Collation'));
DECLARE @bang INT = (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0);
IF @col <> 'Vietnamese_CI_AS' THROW 50001, 'CSDL dich phai co collation Vietnamese_CI_AS', 1;
IF @bang > 0 AND '$($GhiDe.IsPresent)' <> 'True' THROW 50002, 'CSDL dich da co bang. Them -GhiDe de xoa va tao lai.', 1;
PRINT 'collation ' + @col + ', so bang hien co ' + CAST(@bang AS VARCHAR(10));
"@
  Invoke-SqlFile $kiem 'kiem tra CSDL dich'

  # 1. Xoa bang cu (chi khi -GhiDe; buoc 0 da chan neu khong co)
  if ($GhiDe) {
    $xoa = Write-Sql '00_xoa.sql' @"
SET NOCOUNT ON;
DECLARE @sql NVARCHAR(MAX) = N'';
SELECT @sql += N'ALTER TABLE ' + QUOTENAME(SCHEMA_NAME(t.schema_id)) + N'.' + QUOTENAME(t.name)
             + N' DROP CONSTRAINT ' + QUOTENAME(f.name) + N';'
FROM sys.foreign_keys f JOIN sys.tables t ON t.object_id = f.parent_object_id;
EXEC sp_executesql @sql;
SET @sql = N'';
SELECT @sql += N'DROP TABLE ' + QUOTENAME(SCHEMA_NAME(schema_id)) + N'.' + QUOTENAME(name) + N';'
FROM sys.tables WHERE is_ms_shipped = 0;
EXEC sp_executesql @sql;
"@
    Invoke-SqlFile $xoa 'xoa bang cu'
  }

  # 2. Schema: bo doan USE master ... USE QuanLyTruongMamNonWeb; GO
  $schema = [IO.File]::ReadAllText((Join-Path $goc 'database\01_schema.sql'), [Text.Encoding]::UTF8)
  $schemaMoi = [regex]::Replace($schema, '(?s)\r?\nUSE master;.*?\r?\nUSE QuanLyTruongMamNonWeb;\r?\nGO', '')
  if ($schemaMoi -eq $schema -or $schemaMoi -match '(?m)^\s*(USE |CREATE DATABASE|DROP DATABASE)') { throw 'Khong tach duoc phan dau cua 01_schema.sql' }
  Invoke-SqlFile (Write-Sql '01_schema.sql' $schemaMoi) '01_schema (20 bang)'

  # 3. Du lieu demo
  if (-not $KhongDemo) {
    $seed = [IO.File]::ReadAllText((Join-Path $goc 'database\02_seed_demo.sql'), [Text.Encoding]::UTF8)
    $seedMoi = [regex]::Replace($seed, '(?m)^USE QuanLyTruongMamNonWeb;\r?$', '')
    if ($seedMoi -match '(?m)^\s*USE ') { throw 'Con dong USE trong 02_seed_demo.sql' }
    Invoke-SqlFile (Write-Sql '02_seed_demo.sql' $seedMoi) '02_seed_demo (du lieu demo)'
  }

  # 4. Contained user cho ung dung (khong can login o master)
  if (-not $BoQuaUser) {
    if ($AppUser -notmatch '^[A-Za-z_][A-Za-z0-9_]*$') { throw 'Ten user khong hop le' }
    $mk = $AppPassword.Replace("'", "''")
    $user = Write-Sql '03_user.sql' @"
IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'$AppUser')
    CREATE USER [$AppUser] WITH PASSWORD = N'$mk';
ELSE
    ALTER USER [$AppUser] WITH PASSWORD = N'$mk';
ALTER ROLE db_datareader ADD MEMBER [$AppUser];
ALTER ROLE db_datawriter ADD MEMBER [$AppUser];
"@
    Invoke-SqlFile $user "user ung dung $AppUser (doc/ghi)"
  }

  # 5. Kiem tra ket qua
  $dem = Write-Sql '04_dem.sql' @"
SET NOCOUNT ON;
SELECT (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0) AS SoBang,
       (SELECT COUNT(*) FROM TaiKhoan) AS TaiKhoan, (SELECT COUNT(*) FROM TreEm) AS TreEm,
       (SELECT COUNT(*) FROM HoaDonHocPhi) AS HoaDon;
IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0) <> 20 THROW 50003, 'So bang khac 20', 1;
"@
  Invoke-SqlFile $dem 'dem bang (20)' -HienKetQua
  Write-Host "Xong. Dat bien moi truong backend: DB_HOST=$Server DB_NAME=$Database DB_USERNAME=$AppUser DB_TRUST_CERT=false"
}
finally {
  Remove-Item -Recurse -Force $tam -ErrorAction SilentlyContinue
}
