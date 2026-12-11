# ============================================================================
# KIEM TRA TONG THE CUOI MOI NGAY
#   powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1
#   (them -BoQuaSmoke de bo qua buoc 4 + 5; -BoQuaUI de chi bo qua buoc 5)
#
# Cac buoc:
#   1. CSDL      : du 20 bang + chay database\04_test_rang_buoc.sql (khong duoc co dong FAIL:)
#   2. Backend   : mvnw test (doc ket qua tu target\surefire-reports)
#   3. Frontend  : oxlint (canh bao cung tinh la loi) + vite build
#   4. Smoke test: dong goi jar, chay that o cong 18080, goi cac API mau va so ma HTTP
#   5. Giao dien : Playwright (Chromium that) bam qua cac man hinh, tro toi backend 18080 o buoc 4;
#                  test tu FAIL neu trang co loi JavaScript / console.error. Anh: frontend\test-results\anh
#   6. Trien khai: vercel.json + render.yaml khop nhau, script Azure SQL tren CSDL tam (20 bang),
#                  jar profile prod: tu choi cau hinh dev, khoi dong duoc voi cau hinh dung (cong 18081)
#
# Log chi tiet: .kiem-tra\*.log   |   Ma thoat: 0 = tat ca PASS, 1 = co loi
# ============================================================================
param([switch]$BoQuaSmoke, [switch]$BoQuaUI)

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

# Don du lieu E2E con sot (lan chay truoc bi ngat giua chung) de test backend thay dung du lieu demo
sqlcmd -S localhost -E -f 65001 -b -i (Join-Path $root 'database\05_don_du_lieu_e2e.sql') *> (Join-Path $logDir 'csdl-don-e2e.log')
Ghi-KetQua 'CSDL: don du lieu E2E cu' ($LASTEXITCODE -eq 0) 'database\05_don_du_lieu_e2e.sql (log: .kiem-tra\csdl-don-e2e.log)'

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
    $jar = $jarApp = Get-ChildItem (Join-Path $backend 'target') -Filter '*.jar' -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike '*.original' } | Select-Object -First 1

    if ($pkgExit -ne 0 -or -not $jar) {
        Ghi-KetQua 'Smoke: dong goi jar' $false 'mvnw package loi (log: .kiem-tra\backend-package.log)'
    } else {
        $port = 18080
        # Hop thu email gia lap (khong co SMTP): E2E doc ma OTP tu day
        $hopThu = Join-Path $logDir 'hop-thu'
        if (Test-Path $hopThu) { Remove-Item -Recurse -Force $hopThu }
        $proc = Start-Process java -PassThru -WindowStyle Hidden `
            -ArgumentList "-jar `"$($jar.FullName)`" --server.port=$port `"--app.email.hop-thu=$hopThu`"" `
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
                $tmp = Join-Path $logDir 'smoke-body.json'
                $reqFile = Join-Path $logDir 'smoke-request.json'
                $utf8 = New-Object System.Text.UTF8Encoding $false

                # Goi API that. $json: body JSON; $token: access token; $jar: file cookie (doc + ghi)
                function Goi-Api([string]$method, [string]$path, [string]$json, [string]$token, [string]$jar) {
                    $a = @('-s', '-o', $tmp, '-w', '%{http_code}', '-X', $method)
                    if ($json) {
                        [IO.File]::WriteAllText($reqFile, $json, $utf8)
                        $a += @('-H', 'Content-Type: application/json', '--data-binary', "@$reqFile")
                    }
                    if ($token) { $a += @('-H', "Authorization: Bearer $token") }
                    if ($jar) { $a += @('-b', $jar, '-c', $jar) }
                    if (Test-Path $tmp) { Remove-Item $tmp }
                    $code = & curl.exe @a "$base$path"
                    $body = if (Test-Path $tmp) { [IO.File]::ReadAllText($tmp, $utf8) } else { '' }
                    return [pscustomobject]@{ Ma = "$code"; Body = $body; Method = $method; Path = $path }
                }
                function Kiem([string]$ten, $r, [string]$maMongDoi, [string]$chua) {
                    $ok = ($r.Ma -eq $maMongDoi) -and (-not $chua -or $r.Body.Contains($chua))
                    Ghi-KetQua "Smoke: $ten" $ok "$($r.Method) $($r.Path) -> $($r.Ma) (mong doi $maMongDoi)"
                    return $ok
                }
                function Lay-Token($r) {
                    try { return ($r.Body | ConvertFrom-Json).data.accessToken } catch { return $null }
                }

                # --- Ngay 1: API cong khai
                Kiem 'Danh sach khoi lop' (Goi-Api GET '/api/public/khoi-lop') '200' '"maKhoi":4' | Out-Null
                Kiem 'Tin tuc trang chu' (Goi-Api GET '/api/public/tin-tuc?soLuong=3') '200' '"success":true' | Out-Null
                Kiem 'Validate tham so' (Goi-Api GET '/api/public/tin-tuc?soLuong=999') '400' '"success":false' | Out-Null
                Kiem 'Duong dan khong ton tai' (Goi-Api GET '/api/public/khong-co') '404' '"success":false' | Out-Null

                # --- Ngay 2: xac thuc JWT + phan quyen
                Kiem 'Chua dang nhap -> 401' (Goi-Api GET '/api/admin/giao-vien') '401' '"success":false' | Out-Null
                Kiem 'Sai mat khau -> 401' (Goi-Api POST '/api/auth/login' '{"dinhDanh":"admin","matKhau":"sai"}') '401' '"success":false' | Out-Null
                $rAdmin = Goi-Api POST '/api/auth/login' '{"dinhDanh":"admin","matKhau":"123456"}'
                Kiem 'Dang nhap admin' $rAdmin '200' '"accessToken"' | Out-Null
                $tkAdmin = Lay-Token $rAdmin
                Kiem 'Thong tin /me bang token' (Goi-Api GET '/api/auth/me' $null $tkAdmin) '200' '"vaiTro":"Admin"' | Out-Null

                # --- Ngay 3: admin quan ly tai khoan, nam hoc, lop hoc (chi goi doc + goi bi tu choi: khong ghi vao CSDL)
                Kiem 'Admin: tim giao vien' (Goi-Api GET '/api/admin/giao-vien?tuKhoa=gv01' $null $tkAdmin) '200' '"tenDangNhap":"gv01"' | Out-Null
                Kiem 'Admin: danh sach phu huynh' (Goi-Api GET '/api/admin/phu-huynh?kichThuoc=5' $null $tkAdmin) '200' '"tongSo"' | Out-Null
                Kiem 'Admin: nam hoc' (Goi-Api GET '/api/admin/nam-hoc' $null $tkAdmin) '200' '"dangHienHanh":true' | Out-Null
                Kiem 'Admin: lop hoc nam hien hanh' (Goi-Api GET '/api/admin/lop-hoc' $null $tkAdmin) '200' '"siSoToiDa"' | Out-Null
                Kiem 'Admin: tao GV trung SDT -> 409' (Goi-Api POST '/api/admin/giao-vien' '{"tenDangNhap":"smoketest","hoTen":"Smoke","ngaySinh":"1995-01-01","gioiTinh":"Nam","ngayVaoLam":"2024-01-01","soDienThoai":"0912000001"}' $tkAdmin) '409' '"success":false' | Out-Null
                Kiem 'Admin: du lieu sai -> 400' (Goi-Api POST '/api/admin/nam-hoc' '{"tenNamHoc":"abc"}' $tkAdmin) '400' '"errors"' | Out-Null

                # --- Ngay 4: ho so tre (chi doc + goi bi tu choi truoc khi ghi)
                Kiem 'Admin: tim tre theo SDT phu huynh' (Goi-Api GET '/api/admin/tre-em?tuKhoa=0912000001' $null $tkAdmin) '200' '"tongSo":2' | Out-Null
                Kiem 'Admin: xep tre lech tuoi -> 409 canh bao' (Goi-Api POST '/api/admin/tre-em' '{"hoTen":"Smoke","ngaySinh":"2025-01-01","gioiTinh":"Nam","maPhuHuynh":5,"maLop":4}' $tkAdmin) '409' '"canhBao":"LECH_TUOI"' | Out-Null
                Kiem 'Admin: ho so tre thieu lop -> 400' (Goi-Api POST '/api/admin/tre-em' '{"hoTen":"Smoke","ngaySinh":"2021-01-01","gioiTinh":"Nam","maPhuHuynh":5}' $tkAdmin) '400' '"maLop"' | Out-Null
                Kiem 'Anh khong ton tai -> 404' (Goi-Api GET '/uploads/tre-em/khong-co.png') '404' '' | Out-Null
                # --- Ngay 9: thuc don (admin) - chi doc / loi, khong ghi du lieu demo
                Kiem 'Admin: thuc don tuan 07/12' (Goi-Api GET '/api/admin/thuc-don?tuan=2026-12-09' $null $tkAdmin) '200' '"tuNgay":"2026-12-07"' | Out-Null
                Kiem 'Admin: sua thuc don ngay da qua -> 400' (Goi-Api PUT '/api/admin/thuc-don' '{"maKhoi":4,"ngayApDung":"2026-12-07","buaSang":"a","buaTrua":"b","buaXe":"c"}' $tkAdmin) '400' '"success":false' | Out-Null
                Kiem 'Admin: thuc don thieu bua -> 400' (Goi-Api PUT '/api/admin/thuc-don' '{"maKhoi":4,"ngayApDung":"2099-06-01"}' $tkAdmin) '400' '"buaSang"' | Out-Null
                Kiem 'Admin: sao chep cung tuan -> 400' (Goi-Api POST '/api/admin/thuc-don/sao-chep' '{"tuTuan":"2099-06-01","denTuan":"2099-06-03"}' $tkAdmin) '400' '"success":false' | Out-Null
                Kiem 'Admin: danh muc khoan thu' (Goi-Api GET '/api/admin/hoc-phi/khoan-thu' $null $tkAdmin) '200' '"loaiTinhPhi":"TheoNgayAn"' | Out-Null
                Kiem 'Admin: khoan thu sai -> 400' (Goi-Api POST '/api/admin/hoc-phi/khoan-thu' '{"tenKhoanThu":"","loaiTinhPhi":"X","donGia":-1}' $tkAdmin) '400' '"tenKhoanThu"' | Out-Null
                Kiem 'Admin: hoa don thang 11/2026' (Goi-Api GET '/api/admin/hoc-phi/hoa-don?thang=11&nam=2026' $null $tkAdmin) '200' '"chotDuoc":true' | Out-Null
                Kiem 'Admin: chot so thang tuong lai -> 400' (Goi-Api POST '/api/admin/hoc-phi/chot-so' '{"thang":1,"nam":2099}' $tkAdmin) '400' '"success":false' | Out-Null
                Kiem 'Admin: chot so thang 13 -> 400' (Goi-Api POST '/api/admin/hoc-phi/chot-so' '{"thang":13,"nam":2026}' $tkAdmin) '400' '"thang"' | Out-Null
                Kiem 'Admin: bien lai cho xac nhan' (Goi-Api GET '/api/admin/hoc-phi/giao-dich/cho-duyet' $null $tkAdmin) '200' '"success":true' | Out-Null
                Kiem 'Admin: dem bien lai cho xac nhan' (Goi-Api GET '/api/admin/hoc-phi/giao-dich/cho-duyet/dem' $null $tkAdmin) '200' '"soLuong"' | Out-Null
                Kiem 'Admin: tu choi khong co ly do -> 400' (Goi-Api POST '/api/admin/hoc-phi/giao-dich/999999/tu-choi' '{"lyDo":""}' $tkAdmin) '400' '"lyDo"' | Out-Null
                Kiem 'Admin: xac nhan giao dich khong ton tai -> 404' (Goi-Api POST '/api/admin/hoc-phi/giao-dich/999999/xac-nhan' $null $tkAdmin) '404' '"success":false' | Out-Null
                Kiem 'Admin: thu tien mat hoa don khong ton tai -> 404' (Goi-Api POST '/api/admin/hoc-phi/hoa-don/999999/tien-mat' '{}' $tkAdmin) '404' '"success":false' | Out-Null
                Kiem 'Admin: bien lai PDF hoa don khong ton tai -> 404' (Goi-Api GET '/api/admin/hoc-phi/hoa-don/999999/bien-lai.pdf' $null $tkAdmin) '404' '"success":false' | Out-Null

                # --- Ngay 5: giao vien diem danh (gv01 = chu nhiem La 1 (MaLop 4) + day phu Choi 1; Mam 1 = MaLop 2)
                $tkGv = Lay-Token (Goi-Api POST '/api/auth/login' '{"dinhDanh":"gv01","matKhau":"123456"}')
                Kiem 'GV: lop cua toi' (Goi-Api GET '/api/giao-vien/lop' $null $tkGv) '200' "`"tenLop`":`"L$([char]0xE1) 1`"" | Out-Null
                Kiem 'GV: diem danh lop khong phu trach -> 403' (Goi-Api GET '/api/giao-vien/lop/2/diem-danh' $null $tkGv) '403' '"success":false' | Out-Null
                $mai = (Get-Date).AddDays(1).ToString('yyyy-MM-dd')
                Kiem 'GV: diem danh ngay mai -> 400' (Goi-Api PUT '/api/giao-vien/lop/4/diem-danh' ("{`"ngay`":`"$mai`",`"ds`":[{`"maTre`":1,`"trangThai`":`"C\u00f3 m\u1eb7t`"}]}") $tkGv) '400' '"success":false' | Out-Null
                Kiem 'GV: bang diem danh thang 12/2026' (Goi-Api GET '/api/giao-vien/lop/4/diem-danh/thang?thang=2026-12' $null $tkGv) '200' '"soNgay":31' | Out-Null
                Kiem 'Admin goi API giao vien -> 403' (Goi-Api GET '/api/giao-vien/lop' $null $tkAdmin) '403' '"success":false' | Out-Null
                # --- Ngay 7: so lien lac + album (gv01: La 1 = MaLop 4; Mam 1 = MaLop 2)
                Kiem 'GV: so lien lac La 1 ngay 08/12' (Goi-Api GET '/api/giao-vien/lop/4/so-lien-lac?ngay=2026-12-08' $null $tkGv) '200' '"tinhTrangAn"' | Out-Null
                Kiem 'GV: so lien lac lop khong phu trach -> 403' (Goi-Api GET '/api/giao-vien/lop/2/so-lien-lac' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV: dang anh khong gui multipart -> 415' (Goi-Api POST '/api/giao-vien/lop/4/so-lien-lac/anh?ngay=2026-12-08&dsMaTre=1' $null $tkGv) '415' '"success":false' | Out-Null
                Kiem 'Sai phuong thuc HTTP -> 405' (Goi-Api DELETE '/api/giao-vien/lop' $null $tkGv) '405' '"success":false' | Out-Null
                # --- Ngay 8: don xin nghi + dan thuoc (chi doc / loi, khong ghi du lieu demo)
                Kiem 'GV: don xin nghi La 1' (Goi-Api GET '/api/giao-vien/lop/4/don-nghi' $null $tkGv) '200' '"success":true' | Out-Null
                Kiem 'GV: dem don nghi cho duyet' (Goi-Api GET '/api/giao-vien/lop/4/don-nghi/cho-duyet' $null $tkGv) '200' '"soLuong"' | Out-Null
                Kiem 'GV: don thuoc lop khong phu trach -> 403' (Goi-Api GET '/api/giao-vien/lop/2/don-thuoc' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV: xu ly don nghi khong ton tai -> 404' (Goi-Api PATCH '/api/giao-vien/lop/4/don-nghi/999999' '{"trangThai":"T\u1eeb ch\u1ed1i"}' $tkGv) '404' '"success":false' | Out-Null
                Kiem 'GV: xu ly don sai trang thai -> 400' (Goi-Api PATCH '/api/giao-vien/lop/4/don-nghi/999999' '{"trangThai":"abc"}' $tkGv) '400' '"trangThai"' | Out-Null
                Kiem 'GV: cho uong don thuoc khong ton tai -> 404' (Goi-Api PATCH '/api/giao-vien/lop/4/don-thuoc/999999/da-cho-uong' $null $tkGv) '404' '"success":false' | Out-Null
                # --- Ngay 9: suc khoe dinh ky
                Kiem 'GV: suc khoe La 1' (Goi-Api GET '/api/giao-vien/lop/4/suc-khoe' $null $tkGv) '200' '"lanTruoc"' | Out-Null
                Kiem 'GV: suc khoe lop khong phu trach -> 403' (Goi-Api GET '/api/giao-vien/lop/2/suc-khoe' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV: chieu cao vuot gioi han -> 400' (Goi-Api PUT '/api/giao-vien/lop/4/suc-khoe' '{"ngay":"2026-12-08","ds":[{"maTre":1,"chieuCaoCm":300,"canNangKg":19}]}' $tkGv) '400' '"errors"' | Out-Null
                Kiem 'GV goi API thuc don admin -> 403' (Goi-Api GET '/api/admin/thuc-don' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV goi API hoc phi admin -> 403' (Goi-Api GET '/api/admin/hoc-phi/khoan-thu' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV gui nhac han hoc phi -> 403' (Goi-Api POST '/api/admin/hoc-phi/nhac-han' $null $tkGv) '403' '"success":false' | Out-Null
                # --- Ngay 12: tin tuc, thong bao theo pham vi, ho so ca nhan, doi / quen mat khau
                Kiem 'GV xem lich su gui thong bao (admin) -> 403' (Goi-Api GET '/api/admin/thong-bao/dot-gui' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV: ho so ca nhan' (Goi-Api GET '/api/tai-khoan/toi' $null $tkGv) '200' '"tenDangNhap":"gv01"' | Out-Null
                Kiem 'Admin: ho so ca nhan' (Goi-Api GET '/api/tai-khoan/toi' $null $tkAdmin) '200' '"vaiTro":"Admin"' | Out-Null
                Kiem 'Admin: email sai dinh dang -> 400' (Goi-Api PUT '/api/tai-khoan/toi' '{"email":"khong-phai-email"}' $tkAdmin) '400' '"email"' | Out-Null
                Kiem 'Admin: quan ly tin trang chu' (Goi-Api GET '/api/admin/tin-tuc?kichThuoc=5' $null $tkAdmin) '200' '"success":true' | Out-Null
                Kiem 'Admin: dang tin thieu tieu de -> 400' (Goi-Api POST '/api/admin/tin-tuc' '{"tieuDe":"","noiDung":"x"}' $tkAdmin) '400' '"tieuDe"' | Out-Null
                Kiem 'Admin: lich su gui thong bao' (Goi-Api GET '/api/admin/thong-bao/dot-gui?loai=NoiBo' $null $tkAdmin) '200' '"success":true' | Out-Null
                Kiem 'Admin: dem nguoi nhan lop 4' (Goi-Api GET '/api/admin/thong-bao/so-nguoi-nhan?phamVi=LOP&maLop=4&doiTuong=PHU_HUYNH' $null $tkAdmin) '200' '"soNguoiNhan"' | Out-Null
                Kiem 'Admin: gui theo lop thieu maLop -> 400' (Goi-Api GET '/api/admin/thong-bao/so-nguoi-nhan?phamVi=LOP&doiTuong=PHU_HUYNH' $null $tkAdmin) '400' '"maLop"' | Out-Null
                Kiem 'Tin chi tiet khong ton tai -> 404' (Goi-Api GET '/api/public/tin-tuc/999999999') '404' '"success":false' | Out-Null
                Kiem 'Doi mat khau chua dang nhap -> 401' (Goi-Api POST '/api/auth/doi-mat-khau' '{"matKhauCu":"123456","matKhauMoi":"1234567"}') '401' '"success":false' | Out-Null
                Kiem 'Doi mat khau sai mat khau cu -> 400' (Goi-Api POST '/api/auth/doi-mat-khau' '{"matKhauCu":"sai-mat-khau","matKhauMoi":"1234567"}' $tkGv) '400' '"matKhauCu"' | Out-Null
                Kiem 'Quen mat khau: tai khoan khong co -> 200 chung' (Goi-Api POST '/api/auth/quen-mat-khau' '{"dinhDanh":"khongcotaikhoannay"}') '200' '"success":true' | Out-Null
                Kiem 'Dat lai mat khau ma sai -> 400' (Goi-Api POST '/api/auth/dat-lai-mat-khau' '{"dinhDanh":"khongcotaikhoannay","maOtp":"000000","matKhauMoi":"1234567"}') '400' '"maOtp"' | Out-Null
                # --- Ngay 13: dashboard admin + bao cao Excel (.xlsx bat dau bang chu ky zip "PK")
                Kiem 'Admin: tong quan dashboard' (Goi-Api GET '/api/admin/thong-ke/tong-quan' $null $tkAdmin) '200' '"chuyenCan"' | Out-Null
                Kiem 'GV xem tong quan admin -> 403' (Goi-Api GET '/api/admin/thong-ke/tong-quan' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'Admin: Excel diem danh La 1 thang 11' (Goi-Api GET '/api/admin/bao-cao/diem-danh.xlsx?maLop=4&thang=2026-11' $null $tkAdmin) '200' 'PK' | Out-Null
                Kiem 'Admin: Excel diem danh lop khong ton tai -> 404' (Goi-Api GET '/api/admin/bao-cao/diem-danh.xlsx?maLop=999999&thang=2026-11' $null $tkAdmin) '404' '"success":false' | Out-Null
                Kiem 'Admin: Excel diem danh thieu thang -> 400' (Goi-Api GET '/api/admin/bao-cao/diem-danh.xlsx?maLop=4' $null $tkAdmin) '400' '"success":false' | Out-Null
                Kiem 'Admin: Excel hoa don thang 11/2026' (Goi-Api GET '/api/admin/bao-cao/hoa-don.xlsx?thang=11&nam=2026' $null $tkAdmin) '200' 'PK' | Out-Null
                Kiem 'Admin: Excel hoa don thang 13 -> 400' (Goi-Api GET '/api/admin/bao-cao/hoa-don.xlsx?thang=13&nam=2026' $null $tkAdmin) '400' '"success":false' | Out-Null
                Kiem 'Admin: Excel danh sach tre' (Goi-Api GET '/api/admin/bao-cao/tre-em.xlsx?maLop=4' $null $tkAdmin) '200' 'PK' | Out-Null
                Kiem 'Admin: Excel tre sai trang thai -> 400' (Goi-Api GET '/api/admin/bao-cao/tre-em.xlsx?trangThai=abc' $null $tkAdmin) '400' '"success":false' | Out-Null
                Kiem 'GV: Excel diem danh lop minh' (Goi-Api GET '/api/giao-vien/lop/4/diem-danh/thang.xlsx?thang=2026-11' $null $tkGv) '200' 'PK' | Out-Null
                Kiem 'GV: Excel diem danh lop khac -> 403' (Goi-Api GET '/api/giao-vien/lop/2/diem-danh/thang.xlsx?thang=2026-11' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV goi Excel admin -> 403' (Goi-Api GET '/api/admin/bao-cao/tre-em.xlsx' $null $tkGv) '403' '"success":false' | Out-Null

                $jar = Join-Path $logDir 'smoke-cookies.txt'
                if (Test-Path $jar) { Remove-Item $jar }
                $rPh = Goi-Api POST '/api/auth/login' '{"dinhDanh":"0912000001","matKhau":"123456"}' $null $jar
                Kiem 'Dang nhap bang SDT (phu huynh)' $rPh '200' '"vaiTro":"PhuHuynh"' | Out-Null
                $tkPh = Lay-Token $rPh
                Kiem 'Phu huynh goi API Admin -> 403' (Goi-Api GET '/api/admin/giao-vien' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh xem ho so tre (Admin) -> 403' (Goi-Api GET '/api/admin/tre-em' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: danh sach con' (Goi-Api GET '/api/phu-huynh/con' $null $tkPh) '200' '"maTre":1,' | Out-Null
                Kiem 'Phu huynh xem diem danh con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/diem-danh' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: so lien lac thang 12' (Goi-Api GET '/api/phu-huynh/con/1/so-lien-lac?thang=2026-12' $null $tkPh) '200' '"nhanXetGiaoVien"' | Out-Null
                Kiem 'Phu huynh xem album con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/album' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: don xin nghi cua con' (Goi-Api GET '/api/phu-huynh/con/1/don-nghi' $null $tkPh) '200' '"success":true' | Out-Null
                Kiem 'Phu huynh xem don thuoc con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/don-thuoc' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: don nghi thieu ngay -> 400' (Goi-Api POST '/api/phu-huynh/con/1/don-nghi' '{"lyDo":"x"}' $tkPh) '400' '"tuNgay"' | Out-Null
                Kiem 'Phu huynh: huy don nghi khong ton tai -> 404' (Goi-Api DELETE '/api/phu-huynh/con/1/don-nghi/999999' $null $tkPh) '404' '"success":false' | Out-Null
                Kiem 'Phu huynh: dan thuoc khong gui multipart -> 415' (Goi-Api POST '/api/phu-huynh/con/1/don-thuoc' '{}' $tkPh) '415' '"success":false' | Out-Null
                Kiem 'Phu huynh: thuc don tuan, nhac di ung' (Goi-Api GET '/api/phu-huynh/con/1/thuc-don?tuan=2026-12-07' $null $tkPh) '200' '"canhBaoDiUng":["cua"]' | Out-Null
                Kiem 'Phu huynh: tang truong cua con' (Goi-Api GET '/api/phu-huynh/con/1/suc-khoe' $null $tkPh) '200' '"chiSoBMI"' | Out-Null
                Kiem 'Phu huynh xem tang truong con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/suc-khoe' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: hoc phi cua con' (Goi-Api GET '/api/phu-huynh/con/1/hoc-phi' $null $tkPh) '200' '"tongConNo"' | Out-Null
                Kiem 'Phu huynh xem hoc phi con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/hoc-phi' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: thanh toan hoa don con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/hoa-don/1/thanh-toan' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'Phu huynh: thanh toan hoa don khong ton tai -> 404' (Goi-Api GET '/api/phu-huynh/con/1/hoa-don/999999/thanh-toan' $null $tkPh) '404' '"success":false' | Out-Null
                # --- Ngay 14: du lieu demo (hoa don thang 9-11/2026) + IDOR qua HTTP that (ghi du lieu cua nguoi khac)
                Kiem 'Demo: hoa don thang 10/2026 da chot' (Goi-Api GET '/api/admin/hoc-phi/hoa-don?thang=10&nam=2026' $null $tkAdmin) '200' '"maHoaDon"' | Out-Null
                Kiem 'Demo: phu huynh xem hoa don cua con' (Goi-Api GET '/api/phu-huynh/con/1/hoc-phi' $null $tkPh) '200' '"thang":9' | Out-Null
                Kiem 'PH tai bien lai PDF con nguoi khac -> 403' (Goi-Api GET '/api/phu-huynh/con/3/hoa-don/1/bien-lai.pdf' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'PH huy don nghi con nguoi khac -> 403' (Goi-Api DELETE '/api/phu-huynh/con/2/don-nghi/1' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'PH goi API admin -> 403' (Goi-Api GET '/api/admin/tre-em' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'PH goi API giao vien -> 403' (Goi-Api GET '/api/giao-vien/lop' $null $tkPh) '403' '"success":false' | Out-Null
                Kiem 'GV luu diem danh lop khac -> 403' (Goi-Api PUT '/api/giao-vien/lop/2/diem-danh' '{"ngay":"2026-12-10","ds":[{"maTre":17,"trangThai":"C\u00f3 m\u1eb7t"}]}' $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV cho uong thuoc lop khac -> 403' (Goi-Api PATCH '/api/giao-vien/lop/2/don-thuoc/1/da-cho-uong' $null $tkGv) '403' '"success":false' | Out-Null
                Kiem 'GV goi API phu huynh -> 403' (Goi-Api GET '/api/phu-huynh/con' $null $tkGv) '403' '"success":false' | Out-Null

                # --- Ngay 6: hop thu thong bao + WebSocket /ws (xac thuc o frame STOMP CONNECT)
                Kiem 'Thong bao: dem chua doc' (Goi-Api GET '/api/thong-bao/chua-doc' $null $tkPh) '200' '"soLuong"' | Out-Null
                Kiem 'Thong bao: hop thu cua toi' (Goi-Api GET '/api/thong-bao/cua-toi?kichThuoc=5' $null $tkPh) '200' '"items"' | Out-Null
                Kiem 'Thong bao khong phai cua minh -> 404' (Goi-Api PATCH '/api/thong-bao/999999999/da-doc' $null $tkPh) '404' '"success":false' | Out-Null
                Kiem 'Thong bao: chua dang nhap -> 401' (Goi-Api GET '/api/thong-bao/chua-doc') '401' '"success":false' | Out-Null
                Kiem 'WebSocket /ws khong bi chan 401 (GET thuong -> 400)' (Goi-Api GET '/ws') '400' '' | Out-Null
                $maWs = & curl.exe -s -o NUL -w '%{http_code}' --max-time 5 -H 'Origin: http://evil.example' -H 'Connection: Upgrade' -H 'Upgrade: websocket' -H 'Sec-WebSocket-Version: 13' -H 'Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==' "$base/ws"
                Ghi-KetQua 'Smoke: WebSocket tu origin la -> 403' ($maWs -eq '403') "GET /ws (Origin evil.example) -> $maWs (mong doi 403)"
                Kiem 'Lam moi phien bang cookie' (Goi-Api POST '/api/auth/refresh' $null $null $jar) '200' '"accessToken"' | Out-Null
                $jarCu = Join-Path $logDir 'smoke-cookies-cu.txt'
                Copy-Item $jar $jarCu -Force
                Kiem 'Dang xuat' (Goi-Api POST '/api/auth/logout' $null $null $jar) '200' '"success":true' | Out-Null
                Kiem 'Cookie cu sau dang xuat -> 401' (Goi-Api POST '/api/auth/refresh' $null $null $jarCu) '401' '"success":false' | Out-Null

                # ------------------------------------------------ 5. Giao dien E2E (Playwright, dung backend 18080 dang chay)
                if (-not $BoQuaUI) {
                    Write-Host "`n== 5. Giao dien E2E (Playwright + Chromium) ==" -ForegroundColor Cyan
                    $e2eJson = Join-Path $logDir 'e2e.json'
                    if (Test-Path $e2eJson) { Remove-Item $e2eJson }
                    $env:E2E_BACKEND = $base
                    $env:E2E_HOP_THU = $hopThu
                    $env:PLAYWRIGHT_JSON_OUTPUT_NAME = $e2eJson
                    Push-Location $frontend
                    npx playwright test --reporter=list,json *> (Join-Path $logDir 'e2e.log')
                    $e2eExit = $LASTEXITCODE
                    Pop-Location
                    Remove-Item Env:E2E_BACKEND, Env:E2E_HOP_THU, Env:PLAYWRIGHT_JSON_OUTPUT_NAME

                    $bao = $null
                    try { $bao = [IO.File]::ReadAllText($e2eJson, $utf8) | ConvertFrom-Json } catch { }
                    if (-not $bao) {
                        Ghi-KetQua 'UI: Playwright' $false 'khong chay duoc (log: .kiem-tra\e2e.log)'
                    } else {
                        $dat = [int]$bao.stats.expected
                        $tongUi = $dat + [int]$bao.stats.unexpected + [int]$bao.stats.flaky
                        Ghi-KetQua 'UI: Playwright' ($e2eExit -eq 0 -and $tongUi -gt 0) "$dat/$tongUi test giao dien dat, anh: frontend\test-results\anh (log: .kiem-tra\e2e.log)"
                        # Liet ke tung test loi de biet ngay hong o dau
                        $hangDoi = New-Object System.Collections.Queue
                        foreach ($s in $bao.suites) { $hangDoi.Enqueue($s) }
                        while ($hangDoi.Count -gt 0) {
                            $s = $hangDoi.Dequeue()
                            foreach ($con in @($s.suites)) { if ($con) { $hangDoi.Enqueue($con) } }
                            foreach ($sp in @($s.specs)) {
                                if ($sp -and -not $sp.ok) { Ghi-KetQua 'UI: test loi' $false "$($sp.file):$($sp.line)" }
                            }
                        }
                    }
                }
            }
        } finally {
            if (-not $proc.HasExited) { Stop-Process -Id $proc.Id -Force }
        }

        # ------------------------------------------------------------ 6. Trien khai (ngay 15)
        Write-Host "`n== 6. Cau hinh trien khai (profile prod) ==" -ForegroundColor Cyan
        $renderYaml = Get-Content (Join-Path $root 'render.yaml') -Raw -Encoding UTF8
        $tenSvc = if ($renderYaml -match '(?m)^\s+name:\s*(\S+)') { $Matches[1] } else { '' }
        $okVercel = $false
        try {
            $vj = Get-Content (Join-Path $root 'frontend\vercel.json') -Raw -Encoding UTF8 | ConvertFrom-Json
            $api = @($vj.rewrites | Where-Object { $_.source -eq '/api/:path*' })[0]
            $spa = @($vj.rewrites)[-1]
            $okVercel = $api -and $api.destination -eq "https://$tenSvc.onrender.com/api/:path*" -and $spa.destination -eq '/index.html'
        } catch { }
        Ghi-KetQua 'Trien khai: vercel.json' $okVercel "rewrite /api -> https://$tenSvc.onrender.com (ten service trong render.yaml), SPA -> index.html"
        $canCo = @('SPRING_PROFILES_ACTIVE', 'JWT_SECRET', 'COOKIE_SECURE', 'CORS_ORIGINS', 'DB_HOST', 'DB_NAME', 'DB_USERNAME', 'DB_PASSWORD', 'DB_TRUST_CERT', 'CLOUDINARY_CLOUD_NAME')
        $thieu = @($canCo | Where-Object { $renderYaml -notmatch "key:\s*$_\b" })
        $okRender = $thieu.Count -eq 0 -and $renderYaml -match 'JWT_SECRET\s+generateValue:\s*true' -and
            $renderYaml -match 'COOKIE_SECURE\s+value:\s*"true"' -and $renderYaml -match 'DB_TRUST_CERT\s+value:\s*"false"' -and
            $renderYaml -match 'rootDir:\s*backend' -and (Test-Path (Join-Path $backend 'Dockerfile'))
        Ghi-KetQua 'Trien khai: render.yaml + Dockerfile' $okRender "bien moi truong bat buoc, JWT tu sinh, cookie Secure$(if ($thieu.Count) { '; thieu: ' + ($thieu -join ',') })"

        # Script Azure: tao CSDL tam (collation Vietnamese_CI_AS), chay 01+02 khong USE, phai ra 20 bang roi xoa
        $dbThu = 'KiemTraAzureMamNon'
        $azLog = Join-Path $logDir 'azure-script.log'
        sqlcmd -S localhost -E -I -b -Q "IF DB_ID('$dbThu') IS NOT NULL BEGIN ALTER DATABASE [$dbThu] SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE [$dbThu]; END; CREATE DATABASE [$dbThu] COLLATE Vietnamese_CI_AS;" *> $azLog
        & powershell -NoProfile -ExecutionPolicy Bypass -File (Join-Path $root 'scripts\khoi-tao-csdl-azure.ps1') -Server localhost -Database $dbThu -WindowsAuth -BoQuaUser *>> $azLog
        $azExit = $LASTEXITCODE
        $azBang = (sqlcmd -S localhost -E -I -h -1 -d $dbThu -Q "SET NOCOUNT ON; SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped = 0" | Out-String).Trim()
        sqlcmd -S localhost -E -I -Q "ALTER DATABASE [$dbThu] SET SINGLE_USER WITH ROLLBACK IMMEDIATE; DROP DATABASE [$dbThu];" *>> $azLog
        Ghi-KetQua 'Trien khai: script Azure SQL' ($azExit -eq 0 -and $azBang -eq '20') "khoi-tao-csdl-azure.ps1 tren CSDL tam -> $azBang bang (log: .kiem-tra\azure-script.log)"

        # Jar voi profile prod: cau hinh dev phai bi tu choi; cau hinh dung phai len, cookie Secure
        $bienProd = @{ SPRING_PROFILES_ACTIVE = 'prod'; PORT = '18081'; JWT_SECRET = $null; COOKIE_SECURE = $null; CORS_ORIGINS = $null; EMAIL_HOP_THU = (Join-Path $logDir 'hop-thu-prod') }
        $cu = @{}; foreach ($k in $bienProd.Keys) { $cu[$k] = [Environment]::GetEnvironmentVariable($k, 'Process') }
        try {
            foreach ($k in $bienProd.Keys) { [Environment]::SetEnvironmentVariable($k, $bienProd[$k], 'Process') }
            $logA = Join-Path $logDir 'prod-sai.log'
            $pA = Start-Process java -PassThru -WindowStyle Hidden -ArgumentList "-jar `"$($jarApp.FullName)`"" -RedirectStandardOutput $logA -RedirectStandardError (Join-Path $logDir 'prod-sai.err.log')
            $thoat = $pA.WaitForExit(90000)
            if (-not $thoat) { Stop-Process -Id $pA.Id -Force }
            $tuChoi = $thoat -and (Select-String -Path $logA -Pattern 'KiemTraCauHinhTrienKhai' -Quiet) -and (Select-String -Path $logA -Pattern 'IllegalStateException' -Quiet)
            Ghi-KetQua 'Trien khai: prod tu choi cau hinh dev' $tuChoi 'khoa JWT dev + cookie khong Secure + CORS localhost -> dung khoi dong (log: .kiem-tra\prod-sai.log)'

            $bytes = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
            $env:JWT_SECRET = [Convert]::ToBase64String($bytes); $env:COOKIE_SECURE = 'true'; $env:CORS_ORIGINS = 'https://kiem-tra.vercel.app'
            $logB = Join-Path $logDir 'prod-dung.log'
            $pB = Start-Process java -PassThru -WindowStyle Hidden -ArgumentList "-jar `"$($jarApp.FullName)`"" -RedirectStandardOutput $logB -RedirectStandardError (Join-Path $logDir 'prod-dung.err.log')
            try {
                $lenB = $false
                for ($i = 0; $i -lt 45 -and -not $lenB; $i++) {
                    Start-Sleep -Seconds 2
                    $lenB = ((curl.exe -s -o NUL -w '%{http_code}' 'http://localhost:18081/api/public/khoi-lop') -eq '200')
                    if ($pB.HasExited) { break }
                }
                $cookie = ''
                if ($lenB) {
                    $hdr = curl.exe -s -D - -o NUL -X POST -H 'Content-Type: application/json' -H 'Origin: https://kiem-tra.vercel.app' `
                        --data-raw '{\"dinhDanh\":\"gv02\",\"matKhau\":\"123456\"}' 'http://localhost:18081/api/auth/login'
                    $cookie = (@($hdr) | Where-Object { $_ -match '^Set-Cookie:\s*refresh_token=' } | Select-Object -First 1)
                }
                $okCookie = $cookie -match 'Secure' -and $cookie -match 'HttpOnly' -and $cookie -match 'SameSite=Lax'
                Ghi-KetQua 'Trien khai: prod khoi dong voi cau hinh dung' ($lenB -and $okCookie) "cong 18081, health 200, cookie refresh Secure+HttpOnly+Lax (log: .kiem-tra\prod-dung.log)"
            } finally {
                if (-not $pB.HasExited) { Stop-Process -Id $pB.Id -Force }
            }
        } finally {
            foreach ($k in $cu.Keys) { [Environment]::SetEnvironmentVariable($k, $cu[$k], 'Process') }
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
