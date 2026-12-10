# ============================================================================
# KIEM TRA TONG THE CUOI MOI NGAY
#   powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1
#   (them -BoQuaSmoke de bo qua buoc chay thu backend that)
#
# Cac buoc:
#   1. CSDL      : du 20 bang + chay database\04_test_rang_buoc.sql (khong duoc co dong FAIL:)
#   2. Backend   : mvnw test (doc ket qua tu target\surefire-reports)
#   3. Frontend  : oxlint (canh bao cung tinh la loi) + vite build
#   4. Smoke test: dong goi jar, chay that o cong 18080, goi cac API mau va so ma HTTP
#
# Log chi tiet: .kiem-tra\*.log   |   Ma thoat: 0 = tat ca PASS, 1 = co loi
# ============================================================================
param([switch]$BoQuaSmoke)

$ErrorActionPreference = 'Continue'
$root = Split-Path -Parent $PSScriptRoot
$logDir = Join-Path $root '.kiem-tra'
New-Item -ItemType Directory -Force $logDir | Out-Null

# Dung JDK cai cho toan may (khong phu thuoc PATH cu cua terminal dang mo)
$machineJava = [Environment]::GetEnvironmentVariable('JAVA_HOME', 'Machine')
if ($machineJava) {
    $env:JAVA_HOME = $machineJava.TrimEnd('\')
    $env:Path = "$env:JAVA_HOME\bin;$env:Path"
}

$ketQua = New-Object System.Collections.Generic.List[object]
function Ghi-KetQua([string]$buoc, [bool]$ok, [string]$chiTiet) {
    $ketQua.Add([pscustomobject]@{ Buoc = $buoc; KetQua = $(if ($ok) { 'PASS' } else { 'FAIL' }); ChiTiet = $chiTiet })
    $mau = if ($ok) { 'Green' } else { 'Red' }
    Write-Host ("[{0}] {1} - {2}" -f $(if ($ok) { 'PASS' } else { 'FAIL' }), $buoc, $chiTiet) -ForegroundColor $mau
}

# ---------------------------------------------------------------- 1. CSDL
Write-Host "`n== 1. Co so du lieu ==" -ForegroundColor Cyan
$soBang = (sqlcmd -S localhost -E -h -1 -W -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM QuanLyTruongMamNonWeb.sys.tables" | Out-String).Trim()
Ghi-KetQua 'CSDL: so bang' ($soBang -eq '20') "co $soBang/20 bang"

$sqlLog = Join-Path $logDir 'csdl.log'
sqlcmd -S localhost -E -f 65001 -b -i (Join-Path $root 'database\04_test_rang_buoc.sql') *> $sqlLog
$sqlExit = $LASTEXITCODE
$dongSql = Get-Content $sqlLog -Encoding UTF8
$soPass = @($dongSql | Where-Object { $_ -like 'PASS:*' }).Count
$soFail = @($dongSql | Where-Object { $_ -like 'FAIL:*' }).Count
Ghi-KetQua 'CSDL: rang buoc' ($sqlExit -eq 0 -and $soFail -eq 0 -and $soPass -gt 0) "$soPass dat, $soFail loi (log: .kiem-tra\csdl.log)"

# ---------------------------------------------------------------- 2. Backend
Write-Host "`n== 2. Backend (mvnw test) ==" -ForegroundColor Cyan
$backend = Join-Path $root 'backend'
Push-Location $backend
Remove-Item 'target\surefire-reports' -Recurse -Force -ErrorAction SilentlyContinue
& .\mvnw.cmd -B test *> (Join-Path $logDir 'backend-test.log')
$mvnExit = $LASTEXITCODE
Pop-Location
$tong = 0; $loi = 0
foreach ($f in Get-ChildItem (Join-Path $backend 'target\surefire-reports') -Filter 'TEST-*.xml' -ErrorAction SilentlyContinue) {
    $suite = ([xml](Get-Content $f.FullName -Raw)).testsuite
    $tong += [int]$suite.tests
    $loi += [int]$suite.failures + [int]$suite.errors
}
Ghi-KetQua 'Backend: test' ($mvnExit -eq 0 -and $tong -gt 0 -and $loi -eq 0) "$($tong - $loi)/$tong test dat (log: .kiem-tra\backend-test.log)"

# ---------------------------------------------------------------- 3. Frontend
Write-Host "`n== 3. Frontend ==" -ForegroundColor Cyan
$frontend = Join-Path $root 'frontend'
Push-Location $frontend
npx oxlint --deny-warnings *> (Join-Path $logDir 'frontend-lint.log')
$lintExit = $LASTEXITCODE
npm run build *> (Join-Path $logDir 'frontend-build.log')
$buildExit = $LASTEXITCODE
Pop-Location
Ghi-KetQua 'Frontend: lint' ($lintExit -eq 0) "oxlint (log: .kiem-tra\frontend-lint.log)"
Ghi-KetQua 'Frontend: build' ($buildExit -eq 0) "vite build (log: .kiem-tra\frontend-build.log)"

# ---------------------------------------------------------------- 4. Smoke test
if (-not $BoQuaSmoke) {
    Write-Host "`n== 4. Smoke test (backend that, cong 18080) ==" -ForegroundColor Cyan
    Push-Location $backend
    & .\mvnw.cmd -B -q -DskipTests package *> (Join-Path $logDir 'backend-package.log')
    $pkgExit = $LASTEXITCODE
    Pop-Location
    $jar = Get-ChildItem (Join-Path $backend 'target') -Filter '*.jar' -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike '*.original' } | Select-Object -First 1

    if ($pkgExit -ne 0 -or -not $jar) {
        Ghi-KetQua 'Smoke: dong goi jar' $false 'mvnw package loi (log: .kiem-tra\backend-package.log)'
    } else {
        $port = 18080
        $proc = Start-Process java -PassThru -WindowStyle Hidden `
            -ArgumentList "-jar `"$($jar.FullName)`" --server.port=$port" `
            -RedirectStandardOutput (Join-Path $logDir 'smoke-app.log') -RedirectStandardError (Join-Path $logDir 'smoke-app.err.log')
        try {
            $base = "http://localhost:$port"
            $len = $false
            for ($i = 0; $i -lt 45 -and -not $len; $i++) {
                Start-Sleep -Seconds 2
                $code = curl.exe -s -o NUL -w '%{http_code}' "$base/api/public/khoi-lop"
                $len = ($code -eq '200')
                if ($proc.HasExited) { break }
            }
            Ghi-KetQua 'Smoke: khoi dong' $len "backend len o cong $port (log: .kiem-tra\smoke-app.log)"

            if ($len) {
                # Danh sach kiem tra: cap nhat moi khi them API (VD ngay 2: /api/admin/* phai tra 401 khi chua dang nhap)
                $kiemTra = @(
                    @{ Ten = 'Danh sach khoi lop';           Url = '/api/public/khoi-lop';            Ma = '200'; Chua = '"maKhoi":4' },
                    @{ Ten = 'Tin tuc trang chu';            Url = '/api/public/tin-tuc?soLuong=3';   Ma = '200'; Chua = '"success":true' },
                    @{ Ten = 'Validate tham so';             Url = '/api/public/tin-tuc?soLuong=999'; Ma = '400'; Chua = '"success":false' },
                    @{ Ten = 'Chan API khi chua dang nhap';  Url = '/api/admin/tai-khoan';            Ma = '403'; Chua = $null },
                    @{ Ten = 'Duong dan khong ton tai';      Url = '/api/public/khong-co';            Ma = '404'; Chua = '"success":false' }
                )
                $tmp = Join-Path $logDir 'smoke-body.json'
                foreach ($k in $kiemTra) {
                    $code = curl.exe -s -o $tmp -w '%{http_code}' "$base$($k.Url)"
                    $body = if (Test-Path $tmp) { Get-Content $tmp -Raw -Encoding UTF8 } else { '' }
                    $ok = ($code -eq $k.Ma) -and (-not $k.Chua -or ($body -and $body.Contains($k.Chua)))
                    Ghi-KetQua "Smoke: $($k.Ten)" $ok "GET $($k.Url) -> $code (mong doi $($k.Ma))"
                }
            }
        } finally {
            if (-not $proc.HasExited) { Stop-Process -Id $proc.Id -Force }
        }
    }
}

# ---------------------------------------------------------------- Tong ket
$soLoi = @($ketQua | Where-Object { $_.KetQua -eq 'FAIL' }).Count
Write-Host "`n== TONG KET ==" -ForegroundColor Cyan
$ketQua | Format-Table -AutoSize | Out-String -Width 200 | Write-Host
if ($soLoi -eq 0) {
    Write-Host "TAT CA $($ketQua.Count) MUC DEU DAT" -ForegroundColor Green
    exit 0
} else {
    Write-Host "CO $soLoi/$($ketQua.Count) MUC LOI - xem log trong thu muc .kiem-tra\" -ForegroundColor Red
    exit 1
}
