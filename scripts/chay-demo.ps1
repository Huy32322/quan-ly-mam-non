<#
.SYNOPSIS
    Bat do an de demo / bao ve tren may ca nhan: backend (8080) + frontend (5173) + mo trinh duyet.

.DESCRIPTION
    1. Kiem tra SQL Server va CSDL QuanLyTruongMamNonWeb (du 20 bang).
       -LamMoiDuLieu: chay lai 01 + 02 + 03 (XOA CSDL, nap lai du lieu demo sach).
    2. Mo 2 cua so PowerShell rieng: backend (mvnw spring-boot:run) va frontend (npm run dev).
       Cong nao da co ung dung chay thi dung lai, khong bat them.
    3. Cho den khi ca hai tra loi, roi mo http://localhost:5173.
       -HaiCuaSo: mo them 1 cua so Edge InPrivate (dang nhap vai tro thu hai, VD gv01 + ph01).
       -DienThoai: frontend nghe ca mang Wi-Fi (vite --host) va in dia chi http://<IP may>:5173
                   de mo tren dien thoai cung Wi-Fi. Moi may trong cung Wi-Fi deu vao duoc: chi dung khi demo.

    Tat: dong 2 cua so PowerShell, hoac chay lai voi -Dung.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File scripts\chay-demo.ps1
    powershell -ExecutionPolicy Bypass -File scripts\chay-demo.ps1 -LamMoiDuLieu -HaiCuaSo
    powershell -ExecutionPolicy Bypass -File scripts\chay-demo.ps1 -DienThoai
    powershell -ExecutionPolicy Bypass -File scripts\chay-demo.ps1 -Dung
#>
param(
    [switch]$LamMoiDuLieu,
    [switch]$HaiCuaSo,
    [switch]$DienThoai,
    [switch]$KhongMoTrinhDuyet,
    [switch]$Dung,
    [string]$SqlServer = 'localhost'
)

$ErrorActionPreference = 'Stop'
$goc = Split-Path -Parent $PSScriptRoot
$urlBackend = 'http://localhost:8080/api/public/khoi-lop'
$urlFrontend = 'http://localhost:5173/'

function Write-Buoc($s) { Write-Host "`n== $s" -ForegroundColor Cyan }
function Write-Dat($s) { Write-Host "   [OK] $s" -ForegroundColor Green }
function Write-Loi($s) { Write-Host "   [LOI] $s" -ForegroundColor Red }

function Get-TienTrinhCong([int]$cong) {
    try {
        Get-NetTCPConnection -State Listen -LocalPort $cong -ErrorAction Stop |
            Select-Object -ExpandProperty OwningProcess -Unique
    } catch { @() }
}

# Dia chi IPv4 cua may trong mang dang dung (card co gateway), de mo tu dien thoai cung Wi-Fi
function Get-DiaChiLan {
    @(Get-NetIPConfiguration -ErrorAction SilentlyContinue |
        Where-Object { $_.IPv4DefaultGateway -and $_.NetAdapter.Status -eq 'Up' } |
        ForEach-Object { $_.IPv4Address.IPAddress })
}

# Frontend dang chay co nghe ca mang (0.0.0.0 / ::) khong, hay chi localhost
function Test-NgheCaMang([int]$cong) {
    try {
        $ds = Get-NetTCPConnection -State Listen -LocalPort $cong -ErrorAction Stop
        return @($ds | Where-Object { $_.LocalAddress -in '0.0.0.0', '::' }).Count -gt 0
    } catch { return $false }
}

function Test-Url([string]$url) {
    try {
        $r = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 3
        return $r.StatusCode -eq 200
    } catch { return $false }
}

function Wait-Url([string]$url, [string]$ten, [int]$giay, $cuaSo) {
    $het = (Get-Date).AddSeconds($giay)
    while ((Get-Date) -lt $het) {
        if (Test-Url $url) { return $true }
        if ($cuaSo -and $cuaSo.HasExited) {
            Write-Loi "Cua so '$ten' da bi dong truoc khi khoi dong xong. Chay lai script."
            return $false
        }
        Start-Sleep -Seconds 2
    }
    Write-Loi "$ten chua tra loi sau $giay giay. Xem log trong cua so '$ten'."
    return $false
}

# ------------------------------------------------------------------ tat
if ($Dung) {
    Write-Buoc 'Tat backend (8080) va frontend (5173)'
    foreach ($cong in 8080, 5173) {
        $ds = @(Get-TienTrinhCong $cong)
        if ($ds.Count -eq 0) { Write-Host "   Cong ${cong}: khong co gi dang chay"; continue }
        foreach ($id in $ds) {
            $p = Get-Process -Id $id -ErrorAction SilentlyContinue
            if ($p) {
                Stop-Process -Id $id -Force
                Write-Dat "Cong ${cong}: da tat $($p.ProcessName) (PID $id)"
            }
        }
    }
    # dong luon cac cua so PowerShell do script nay mo (tieu de "Mam non - ...")
    Get-CimInstance Win32_Process -Filter "Name='powershell.exe'" |
        Where-Object { $_.CommandLine -match 'Mam non - (backend|frontend)' } |
        ForEach-Object {
            Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue
            Write-Dat "Da dong cua so PowerShell (PID $($_.ProcessId))"
        }
    exit 0
}

# ------------------------------------------------------------------ 1. CSDL
Write-Buoc '1. Co so du lieu'
if (-not (Get-Command sqlcmd -ErrorAction SilentlyContinue)) {
    Write-Loi 'Khong tim thay sqlcmd. Cai SQL Server command line tools truoc.'
    exit 1
}
if ($LamMoiDuLieu) {
    Write-Host '   Nap lai du lieu demo (01 + 02 + 03), mat khoang 30 giay...'
    foreach ($f in '01_schema.sql', '02_seed_demo.sql', '03_app_login.sql') {
        & sqlcmd -S $SqlServer -E -f 65001 -b -i (Join-Path $goc "database\$f") | Out-Null
        if ($LASTEXITCODE -ne 0) { Write-Loi "Chay $f that bai (SQL Server '$SqlServer' co dang chay?)"; exit 1 }
        Write-Dat $f
    }
}
$soBang = & sqlcmd -S $SqlServer -E -h -1 -W -b -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM QuanLyTruongMamNonWeb.INFORMATION_SCHEMA.TABLES WHERE TABLE_TYPE='BASE TABLE'" 2>$null
if ($LASTEXITCODE -ne 0) {
    Write-Loi "Khong ket noi duoc SQL Server '$SqlServer' hoac chua co CSDL QuanLyTruongMamNonWeb."
    Write-Host '   Bat dich vu SQL Server (services.msc), hoac chay lai voi -LamMoiDuLieu de tao CSDL.'
    exit 1
}
$soBang = "$soBang".Trim()
if ($soBang -ne '20') { Write-Loi "CSDL co $soBang bang (can 20). Chay lai voi -LamMoiDuLieu."; exit 1 }
Write-Dat 'SQL Server dang chay, CSDL du 20 bang'

# ------------------------------------------------------------------ 2. backend + frontend
Write-Buoc '2. Bat backend va frontend'
$javaHome = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Machine')
if (-not $javaHome) { $javaHome = $env:JAVA_HOME }
if (-not $javaHome -or -not (Test-Path (Join-Path $javaHome 'bin\java.exe'))) {
    Write-Loi 'Chua dat JAVA_HOME (can JDK 21).'
    exit 1
}

$cuaSoB = $null; $cuaSoF = $null
if (@(Get-TienTrinhCong 8080).Count -gt 0) {
    Write-Dat 'Cong 8080 da co backend chay, dung lai'
} else {
    $lenh = "`$Host.UI.RawUI.WindowTitle = 'Mam non - backend (8080)'; " +
            "`$env:JAVA_HOME = '$javaHome'; `$env:Path = '$javaHome\bin;' + `$env:Path; " +
            "Set-Location '$goc\backend'; .\mvnw.cmd spring-boot:run"
    $cuaSoB = Start-Process powershell -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', $lenh -PassThru
    Write-Dat 'Da mo cua so backend'
}

if (@(Get-TienTrinhCong 5173).Count -gt 0) {
    if ($DienThoai -and -not (Test-NgheCaMang 5173)) {
        Write-Loi 'Frontend dang chay chi cho may nay (localhost), dien thoai khong vao duoc.'
        Write-Host '   Tat no truoc: chay-demo.cmd -Dung , roi chay lai: chay-demo-dien-thoai.cmd'
        exit 1
    }
    Write-Dat 'Cong 5173 da co frontend chay, dung lai'
} else {
    $cai = ''
    if (-not (Test-Path (Join-Path $goc 'frontend\node_modules'))) { $cai = 'npm install; ' }
    $lenh = "`$Host.UI.RawUI.WindowTitle = 'Mam non - frontend (5173)'; " +
            "Set-Location '$goc\frontend'; ${cai}npm run dev$(if ($DienThoai) { ' -- --host' })"
    $cuaSoF = Start-Process powershell -ArgumentList '-NoExit', '-ExecutionPolicy', 'Bypass', '-Command', $lenh -PassThru
    Write-Dat 'Da mo cua so frontend'
}

Write-Host '   Dang cho khoi dong (lan dau co the mat 1-2 phut)...'
$okB = Wait-Url $urlBackend 'Mam non - backend (8080)' 240 $cuaSoB
$okF = Wait-Url $urlFrontend 'Mam non - frontend (5173)' 180 $cuaSoF
if (-not ($okB -and $okF)) { exit 1 }
if (-not (Test-Url 'http://localhost:5173/api/public/khoi-lop')) {
    Write-Loi 'Frontend khong chuyen tiep duoc /api sang backend.'
    exit 1
}
Write-Dat 'Backend va frontend da san sang'

# ------------------------------------------------------------------ 3. trinh duyet
if (-not $KhongMoTrinhDuyet) {
    Write-Buoc '3. Mo trinh duyet'
    Start-Process $urlFrontend
    Write-Dat "Da mo $urlFrontend"
    if ($HaiCuaSo) {
        $edge = @("${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe",
                  "$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe") |
                Where-Object { Test-Path $_ } | Select-Object -First 1
        if ($edge) {
            Start-Process $edge -ArgumentList '--inprivate', '--new-window', $urlFrontend
            Write-Dat 'Da mo them cua so Edge InPrivate (dang nhap vai tro thu hai)'
        } else {
            Write-Host '   Khong thay Edge: tu mo cua so an danh (Ctrl+Shift+N) cho vai tro thu hai.'
        }
    }
}

# ------------------------------------------------------------------ dien thoai
if ($DienThoai) {
    Write-Buoc 'Mo tren dien thoai (cung mang Wi-Fi voi may nay)'
    $diaChi = Get-DiaChiLan
    if ($diaChi.Count -eq 0) {
        Write-Loi 'May chua noi mang (Wi-Fi / LAN) nen dien thoai khong vao duoc.'
    }
    foreach ($ip in $diaChi) {
        $url = "http://${ip}:5173"
        if (Test-Url "$url/") {
            Write-Host "   Go vao trinh duyet dien thoai:  $url" -ForegroundColor Green
        } else {
            Write-Loi "$url khong tra loi (kiem tra Windows Firewall cho Node.js)"
        }
    }
    Write-Host '   Khong vao duoc: dien thoai phai cung Wi-Fi (tat 4G), Wi-Fi khong bat "cach ly thiet bi",'
    Write-Host '   Windows Firewall cho phep Node.js (lan dau Windows hoi thi bam Allow).'
}

Write-Host ''
Write-Host '   Tai khoan demo, mat khau 123456:' -ForegroundColor Yellow
Write-Host '     admin  - quan tri vien'
Write-Host '     gv01   - giao vien lop La 1'
Write-Host '     ph01   - phu huynh (2 con), hoac dang nhap bang 0912000001'
Write-Host ''
Write-Host '   Tat: dong 2 cua so "Mam non - ...", hoac chay lai script voi -Dung.'
exit 0
