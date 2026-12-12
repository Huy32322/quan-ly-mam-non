# Hệ thống Quản lý Trường Mầm non (Spring Boot + React + SQL Server)

```
database/   Script T-SQL: 01 schema, 02 dữ liệu demo, 03 login ứng dụng, 04 kiểm thử ràng buộc
backend/    Spring Boot 4.2 (Java 21+), Maven wrapper
frontend/   React 19 + Vite + Ant Design 6
docs/       Tài liệu thiết kế (THAY_DOI_THIET_KE.md), hướng dẫn triển khai (TRIEN_KHAI.md), bao-cao/ (báo cáo Word/PDF, slide, ảnh chụp, sơ đồ)
scripts/    kiem-tra.ps1 (kiểm tra tổng thể), chay-demo.ps1 (bật đồ án để demo), khoi-tao-csdl-azure.ps1 (tạo CSDL trên Azure SQL)
```

**Triển khai** (Vercel + Render + Azure SQL): xem [docs/TRIEN_KHAI.md](docs/TRIEN_KHAI.md).

## Chạy nhanh để demo

Bấm đúp **`chay-demo.cmd`** ở thư mục gốc. Script sẽ:
1. Kiểm tra SQL Server và CSDL (đủ 20 bảng).
2. Mở 2 cửa sổ: backend (8080) và frontend (5173).
3. Chờ cả hai sẵn sàng rồi mở http://localhost:5173.

Thêm tham số khi chạy từ PowerShell / cmd:

| Lệnh | Tác dụng |
|---|---|
| `chay-demo.cmd -LamMoiDuLieu` | Nạp lại dữ liệu demo sạch (chạy 01 + 02 + 03, **xóa** dữ liệu đã nhập) |
| `chay-demo.cmd -HaiCuaSo` | Mở thêm 1 cửa sổ Edge InPrivate để đăng nhập vai trò thứ hai (VD `gv01` + `ph01`) |
| `chay-demo-dien-thoai.cmd` (= `chay-demo.cmd -DienThoai`) | Mở được trên **điện thoại cùng Wi-Fi**: frontend nghe cả mạng, cuối cửa sổ in địa chỉ dạng `http://192.168.x.x:5173` để gõ vào trình duyệt điện thoại. Mọi máy cùng Wi-Fi đều vào được, chỉ dùng khi demo |
| `chay-demo.cmd -Dung` | Tắt backend, frontend và đóng 2 cửa sổ |

Lần đầu trên máy mới vẫn cần làm các bước 1-3 bên dưới (tạo CSDL, JDK 21, `npm install`).

## 1. Cơ sở dữ liệu
```powershell
cd database
sqlcmd -S localhost -E -f 65001 -i 01_schema.sql     # tạo lại CSDL (xóa CSDL cũ nếu có)
sqlcmd -S localhost -E -f 65001 -i 02_seed_demo.sql  # dữ liệu demo
sqlcmd -S localhost -E -f 65001 -i 03_app_login.sql  # login mamnon_app / MamNon@2026
sqlcmd -S localhost -E -f 65001 -i 04_test_rang_buoc.sql  # tùy chọn: kiểm thử ràng buộc
```

Các tài khoản demo đều dùng mật khẩu **123456**:

| Tài khoản | Vai trò | Ghi chú |
|---|---|---|
| `admin` | Admin | |
| `gv01` | Giáo viên | Chủ nhiệm Lá 1, dạy phụ Chồi 1 |
| `gv02`, `gv03`, `gv04` | Giáo viên | Chủ nhiệm Chồi 1, Mầm 1, Nhà trẻ 1 |
| `ph01` … `ph26` | Phụ huynh | `ph01`–`ph04` có 2 con |

Có thể đăng nhập bằng số điện thoại thay cho tên đăng nhập, ví dụ `ph01` tương ứng `0912000001`.

Dữ liệu demo (`02_seed_demo.sql`, mốc "hôm nay" của kịch bản là 10/12/2026):

- Điểm danh các ngày học (thứ 2 - thứ 6) từ 07/09 đến 09/12/2026 của cả 30 trẻ; sổ liên lạc 07-09/12; 3 đợt đo sức khỏe (14/09, 12/10, 16/11); thực đơn 2 tuần 07/12 - 18/12.
- Học phí tháng 9, 10, 11/2026 đã chốt sổ (tính đúng như nút "Chốt sổ" trong app, test `DuLieuDemoTest` canh điều này): tháng 9 thu đủ; tháng 10 còn 2 hóa đơn quá hạn; tháng 11 thu khoảng 1/3, bé Phạm Minh Anh (`ph03`) có biên lai chuyển khoản đang chờ Admin duyệt. Tháng 12 để dành chốt sổ trực tiếp khi demo. Ảnh biên lai minh họa: `frontend/public/demo/bien-lai-mau.svg` (không phải chứng từ thật).
- Lớp Lá 1 (`gv01`): 1 đơn xin nghỉ 14-15/12 chờ duyệt (bé Lê Gia Bảo), 1 đơn dặn thuốc ngày 10/12 chưa cho uống (bé Bùi Thảo Vy).

Danh mục khoản thu mẫu nằm trong `01_schema.sql`: học phí 1.500.000 đ + cơ sở vật chất 200.000 đ mỗi tháng, tiền ăn 45.000 đ mỗi ngày.

## 2. Backend (cổng 8080)
Cần JDK 21 trở lên và biến `JAVA_HOME`.
```powershell
cd backend
.\mvnw.cmd spring-boot:run      # chạy
.\mvnw.cmd test                 # 145 test tích hợp (cần CSDL đã chạy bước 1; tự rollback, không để lại dữ liệu)
```
Có thể đổi cấu hình CSDL qua biến môi trường: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`.

## 3. Frontend (cổng 5173)
```powershell
cd frontend
npm install
npm run dev
```
Khi chạy dev, Vite tự chuyển tiếp `/api`, `/ws` (WebSocket) và `/uploads` sang `http://localhost:8080` (đổi bằng biến `VITE_PROXY_TARGET`).

Test giao diện tự động (Playwright; lần đầu cần `npx playwright install chromium`):
```powershell
npm run e2e                                              # cần backend đang chạy ở 8080; Playwright tự bật Vite riêng ở cổng 5180
$env:E2E_BACKEND='http://localhost:18080'; npm run e2e   # trỏ tới backend khác
npx playwright show-report                               # báo cáo HTML (có trace khi test lỗi)
```
Test giao diện ghi thật vào CSDL demo nên dữ liệu test được đặt tên theo quy ước (tài khoản `e2e…`, lớp `E2E…`, trẻ `E2E…`, năm học `2099-2100`) và được `database/05_don_du_lieu_e2e.sql` xóa trước và sau mỗi lần chạy (cần `sqlcmd`). Trước khi chạy, `06_du_lieu_e2e.sql` tạo sẵn lớp `E2E Lá Điểm Danh` (giáo viên `e2egvdd`, phụ huynh `e2eph01`, 3 trẻ) để test ghi dữ liệu không đụng vào lớp demo.

## 4. Kiểm tra tổng thể (chạy cuối mỗi ngày)
```powershell
powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1            # đầy đủ (~2 phút)
powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1 -BoQuaSmoke  # bỏ bước chạy backend thật (kèm test giao diện)
powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1 -BoQuaUI     # chỉ bỏ test giao diện
```
Script lần lượt kiểm tra:
1. CSDL đủ 20 bảng và các ràng buộc vẫn hoạt động.
2. Toàn bộ test backend.
3. Lint và build frontend.
4. Smoke test: chạy backend thật ở cổng 18080 rồi gọi các API mẫu.
5. Giao diện E2E: Playwright mở Chromium thật, bấm qua các màn hình (dùng backend 18080 của bước 4). Test tự báo lỗi nếu trang có lỗi JavaScript hoặc `console.error`. Ảnh chụp lưu ở `frontend/test-results/anh/`.

Thoát với mã `0` nếu tất cả đều đạt, `1` nếu có mục lỗi. Log chi tiết nằm trong `.kiem-tra/`.

## API hiện có
| Method | Đường dẫn | Quyền |
|---|---|---|
| GET | `/api/public/khoi-lop` | Công khai |
| GET | `/api/public/tin-tuc?soLuong=6`, `/api/public/tin-tuc/{maThongBao}` | Công khai: tin mới nhất trên trang chủ, chi tiết 1 tin |
| POST | `/api/auth/login` `{dinhDanh, matKhau}` | Công khai: trả access token, đặt cookie refresh HttpOnly |
| POST | `/api/auth/refresh` | Cookie refresh: cấp token mới (xoay vòng) |
| POST | `/api/auth/logout` | Cookie refresh: thu hồi phiên |
| GET | `/api/auth/me` | Đã đăng nhập |
| POST | `/api/auth/doi-mat-khau` `{matKhauCu, matKhauMoi}` | Đã đăng nhập: đổi mật khẩu (6-72 ký tự, khác mật khẩu cũ); cấp phiên mới nên thiết bị khác bị đăng xuất |
| POST | `/api/auth/quen-mat-khau` `{dinhDanh}` | Công khai: gửi mã 6 số tới email của tài khoản (tên đăng nhập / SĐT / email). Luôn trả cùng một câu trả lời, không lộ tài khoản có tồn tại hay không; gửi lại sau 60 giây |
| POST | `/api/auth/dat-lai-mat-khau` `{dinhDanh, maOtp, matKhauMoi}` | Công khai: đặt lại mật khẩu bằng mã (hiệu lực 10 phút, dùng 1 lần, sai 5 lần thì hủy mã); đăng xuất mọi phiên cũ |
| GET / PUT | `/api/tai-khoan/toi` `{email, diaChi?, ngheNghiep?}` | Đã đăng nhập: hồ sơ cá nhân; tự sửa email (dùng nhận mã quên mật khẩu, không trùng), phụ huynh sửa thêm địa chỉ, nghề nghiệp. Họ tên / SĐT do nhà trường quản lý |
| POST (multipart `anh`) | `/api/tai-khoan/toi/anh-dai-dien` | Đã đăng nhập: đổi ảnh đại diện của mình |
| GET / POST / PUT | `/api/admin/giao-vien`, `/api/admin/phu-huynh` (`?tuKhoa&hoatDong&trang&kichThuoc`) | Admin: danh sách có phân trang, tạo tài khoản + hồ sơ (không nhập mật khẩu thì trả mật khẩu tạm 1 lần), sửa |
| PATCH | `/api/admin/tai-khoan/{id}/trang-thai` `{hoatDong}` | Admin: khóa (thu hồi luôn phiên) / mở khóa |
| POST | `/api/admin/tai-khoan/{id}/dat-lai-mat-khau` | Admin: sinh mật khẩu tạm mới, đăng xuất người dùng |
| GET / POST / PUT / DELETE | `/api/admin/nam-hoc`, `PUT /api/admin/nam-hoc/{id}/hien-hanh` | Admin: năm học (không chồng lấn ngày, luôn chỉ 1 năm hiện hành) |
| GET / POST / PUT / DELETE | `/api/admin/khoi-lop` | Admin: khối lớp (không xóa khối đã có lớp) |
| GET / POST / PUT / DELETE | `/api/admin/lop-hoc?maNamHoc=` | Admin: lớp học kèm sĩ số và giáo viên (không xóa lớp đã có trẻ) |
| GET / POST | `/api/admin/lop-hoc/{id}/phan-cong`, `DELETE /api/admin/phan-cong/{id}` | Admin: phân công (1 chủ nhiệm/lớp, 1 giáo viên chủ nhiệm tối đa 1 lớp/năm học) |
| GET / POST / PUT | `/api/admin/tre-em?maNamHoc=&maLop=&trangThai=&tuKhoa=` | Admin: hồ sơ trẻ (mã học sinh tự sinh `HS{năm}{stt}`, kiểm tra sĩ số; lệch độ tuổi của khối trả 409 `errors.canhBao=LECH_TUOI`, gửi lại với `boQuaCanhBaoTuoi:true` để xác nhận) |
| POST | `/api/admin/tre-em/chuyen-lop`, `PATCH /api/admin/tre-em/trang-thai` | Admin: chuyển lớp / lên lớp nhiều trẻ (giữ mã học sinh), đổi trạng thái Đang học / Bảo lưu / Đã tốt nghiệp |
| POST (multipart `file`) | `/api/admin/tre-em/{id}/anh-dai-dien` | Admin: ảnh đại diện (JPG/PNG/WEBP kiểm tra theo nội dung file, tối đa 5MB) |
| GET | `/api/giao-vien/lop`, `/api/giao-vien/lop/{id}/tre` | Giáo viên: lớp được phân công năm hiện hành (kèm tình hình điểm danh hôm nay), danh sách trẻ |
| GET / PUT | `/api/giao-vien/lop/{id}/diem-danh?ngay=` | Giáo viên: bảng điểm danh 1 ngày; lưu điểm danh đến nhiều trẻ (vắng thì không tính bữa ăn). Chỉ sửa được trong 7 ngày gần nhất, không điểm danh trước |
| PUT | `/api/giao-vien/lop/{id}/diem-danh/{maTre}/tra-tre` | Giáo viên: trả trẻ (giờ về + người đón) |
| GET | `/api/giao-vien/lop/{id}/diem-danh/thang?thang=2026-12` | Giáo viên: bảng điểm danh tháng (giữ cả trẻ đã chuyển lớp) |
| GET | `/api/phu-huynh/con`, `/api/phu-huynh/con/{maTre}/diem-danh?thang=` | Phụ huynh: con của mình (kèm điểm danh hôm nay) và điểm danh theo tháng |
| GET / PUT | `/api/giao-vien/lop/{id}/so-lien-lac?ngay=` | Giáo viên: sổ liên lạc cả lớp 1 ngày (ăn / ngủ / vệ sinh / nhận xét, kèm điểm danh và phản hồi phụ huynh); lưu nhiều trẻ một lần. Trẻ vắng ngày đó không ghi được; quy tắc 7 ngày như điểm danh |
| POST (multipart `files`, `ngay`, `dsMaTre`) | `/api/giao-vien/lop/{id}/so-lien-lac/anh` | Giáo viên: đăng tối đa 10 ảnh hoạt động, gắn cho các trẻ có trong ảnh (tối đa 20 ảnh / trẻ / ngày). `DELETE .../so-lien-lac/{maTre}/anh?ngay=&url=` gỡ ảnh khỏi album 1 trẻ |
| GET | `/api/phu-huynh/con/{maTre}/so-lien-lac?thang=`, `/api/phu-huynh/con/{maTre}/album` | Phụ huynh: sổ liên lạc theo tháng, album ảnh của con (chỉ ảnh có gắn con mình) |
| PUT | `/api/phu-huynh/con/{maTre}/so-lien-lac/{maNhatKy}/phan-hoi` `{phanHoi}` | Phụ huynh: phản hồi cô (trong 7 ngày); các giáo viên của lớp nhận thông báo |
| GET / POST | `/api/phu-huynh/con/{maTre}/don-nghi` `{tuNgay, denNgay, lyDo}` | Phụ huynh: lịch sử / gửi đơn xin nghỉ (nghỉ bù tối đa 7 ngày trước, xin trước tối đa 60 ngày, mỗi đơn ≤ 30 ngày, phải có ngày học thứ 2-6, không trùng đơn đang chờ / đã xác nhận). `DELETE .../don-nghi/{id}` hủy khi cô chưa xử lý |
| GET / POST (multipart `ngayApDung`, `chiTietThuoc`, `anh` tùy chọn) | `/api/phu-huynh/con/{maTre}/don-thuoc` | Phụ huynh: lịch sử / gửi đơn dặn thuốc (hôm nay đến 14 ngày tới). `DELETE .../don-thuoc/{id}` hủy khi cô chưa cho uống |
| GET | `/api/giao-vien/lop/{id}/don-nghi?trangThai=`, `.../don-nghi/cho-duyet` | Giáo viên: đơn xin nghỉ của lớp, số đơn chờ duyệt |
| PATCH | `/api/giao-vien/lop/{id}/don-nghi/{maDon}` `{trangThai: "Đã xác nhận" \| "Từ chối", ghiChu}` | Giáo viên: xử lý đơn (chỉ 1 lần). Xác nhận => các ngày học trong đơn thành "Vắng có phép", không ăn bán trú (ngày bé đã có mặt giữ nguyên); phụ huynh nhận thông báo |
| GET / PATCH | `/api/giao-vien/lop/{id}/don-thuoc?ngay=`, `.../don-thuoc/{maDon}/da-cho-uong` | Giáo viên: đơn dặn thuốc theo ngày (kèm dị ứng của trẻ); xác nhận đã cho uống (chỉ trong ngày, trẻ không vắng, chỉ 1 lần), phụ huynh nhận thông báo |
| GET | `/api/admin/thuc-don?tuan=` | Admin: thực đơn thứ 2 - thứ 6 của mọi khối trong tuần chứa ngày `tuan` (kèm danh sách khối, `suaDuoc`) |
| PUT / DELETE | `/api/admin/thuc-don` `{maKhoi, ngayApDung, buaSang, buaTrua, buaXe, tongCalo, ghiChu}`, `/api/admin/thuc-don/{id}` | Admin: tạo hoặc sửa thực đơn của (ngày, khối); chỉ ngày học, ngày đã qua không sửa / xóa được |
| POST | `/api/admin/thuc-don/sao-chep` `{tuTuan, denTuan}` | Admin: sao chép thực đơn mọi khối sang tuần khác (chỉ điền ngày còn trống, chưa qua) |
| GET | `/api/phu-huynh/con/{maTre}/thuc-don?tuan=` | Phụ huynh: thực đơn tuần theo khối lớp của con; `canhBaoDiUng` = từ khóa dị ứng của bé có trong món |
| GET / PUT | `/api/giao-vien/lop/{id}/suc-khoe?ngay=` `{ngay, ds:[{maTre, chieuCaoCm, canNangKg, danhGiaTheChat?}]}` | Giáo viên: số đo cả lớp 1 ngày (kèm lần đo trước); lưu nhiều trẻ, BMI + đánh giá tham khảo tự tính. Quy tắc 7 ngày như điểm danh, trẻ vắng không nhập được, chiều cao giảm > 3 cm so với lần trước bị chặn. Phụ huynh được báo khi có số đo mới. `DELETE .../suc-khoe/{maTre}?ngay=` xóa số đo nhập nhầm |
| GET | `/api/phu-huynh/con/{maTre}/suc-khoe` | Phụ huynh: lịch sử đo của con (cũ trước, kèm tháng tuổi) để vẽ biểu đồ tăng trưởng |
| GET / POST / PUT / DELETE | `/api/admin/hoc-phi/khoan-thu`, `/api/admin/hoc-phi/khoan-thu/{id}` `{tenKhoanThu, loaiTinhPhi, donGia, dangApDung}` | Admin: danh mục khoản thu (`CoDinhThang` / `TheoNgayAn`). Khoản đã nằm trong hóa đơn không xóa, không đổi cách tính được (chỉ ngừng áp dụng); đổi giá không ảnh hưởng hóa đơn đã lập |
| GET | `/api/admin/hoc-phi/hoa-don?thang&nam&maLop` | Admin: hóa đơn 1 tháng kèm chi tiết, tổng hợp theo lớp (phải thu / đã thu / còn lại), `chotDuoc`, hạn mặc định |
| POST | `/api/admin/hoc-phi/chot-so` `{thang, nam, maLop?, hanThanhToan?}` | Admin: chốt sổ từ điểm danh. Mỗi (trẻ, lớp) có điểm danh trong tháng 1 hóa đơn; tiền ăn = số ngày ăn ở đúng lớp đó × đơn giá; phí cố định tính 1 lần vào lớp trẻ học nhiều ngày nhất. Chốt lại được: hóa đơn chưa thu tính lại, đã thu / chờ xác nhận / có giao dịch giữ nguyên. Không chốt tháng tương lai; phụ huynh được báo (loại `HocPhi`) |
| GET | `/api/phu-huynh/con/{maTre}/hoc-phi` | Phụ huynh: hóa đơn của con (mới nhất trước, kèm chi tiết, `quaHan`) và tổng còn phải đóng |
| GET | `/api/phu-huynh/con/{maTre}/hoa-don/{maHoaDon}/thanh-toan` | Phụ huynh: thông tin chuyển khoản (ảnh VietQR `img.vietqr.io` đã điền số tiền + nội dung `HP{maHoaDon} {MAHS} T{thang} {nam}`), có gửi biên lai được không, lịch sử giao dịch |
| POST (multipart) | `/api/phu-huynh/con/{maTre}/hoa-don/{maHoaDon}/bien-lai` `anh`, `ghiChu?` | Phụ huynh: gửi ảnh biên lai chuyển khoản (đủ số tiền). Hóa đơn chuyển "Chờ xác nhận", admin được báo. Đã thanh toán / đang chờ -> 409 |
| GET | `/api/phu-huynh/con/{maTre}/hoa-don/{maHoaDon}/bien-lai.pdf`, `/api/admin/hoc-phi/hoa-don/{maHoaDon}/bien-lai.pdf` | Biên lai PDF (A5, có số tiền bằng chữ) của hóa đơn đã thanh toán; chưa thanh toán -> 400 |
| GET | `/api/admin/hoc-phi/giao-dich/cho-duyet`, `.../cho-duyet/dem`, `/api/admin/hoc-phi/hoa-don/{maHoaDon}/giao-dich` | Admin: hàng đợi biên lai chờ xác nhận (kèm nội dung chuyển khoản đúng để đối chiếu sao kê), số đang chờ, lịch sử giao dịch 1 hóa đơn |
| POST | `/api/admin/hoc-phi/giao-dich/{id}/xac-nhan`, `/api/admin/hoc-phi/giao-dich/{id}/tu-choi` `{lyDo}` | Admin: xác nhận (hóa đơn -> Đã thanh toán) hoặc từ chối có lý do (hóa đơn về Chưa thanh toán, phụ huynh gửi lại được). Đổi trạng thái bằng câu lệnh có điều kiện: 2 người cùng xử lý -> người sau nhận 409 |
| POST | `/api/admin/hoc-phi/hoa-don/{maHoaDon}/tien-mat` `{ghiChu?}` | Admin: thu tiền mặt tại văn phòng (giao dịch đã xác nhận ngay). Không thu khi đang có biên lai chờ xác nhận |
| POST | `/api/admin/hoc-phi/nhac-han` | Admin: gửi nhắc hạn ngay (cũng tự chạy lúc 8 giờ mỗi ngày): hóa đơn chưa thanh toán còn 3 ngày đến hạn hoặc vừa quá hạn 1 ngày; không gửi trùng trong ngày |
| GET | `/api/admin/thong-ke/tong-quan` | Admin: dashboard năm học hiện hành - số trẻ / lớp / tài khoản, điểm danh hôm nay theo lớp, việc cần xử lý (biên lai chờ, hóa đơn quá hạn, đơn nghỉ chờ duyệt, đơn thuốc chưa uống), tỉ lệ có mặt 20 ngày học gần nhất, học phí 6 tháng, phân loại BMI lần đo gần nhất |
| GET | `/api/admin/bao-cao/diem-danh.xlsx?maLop&thang=2026-12`, `/api/giao-vien/lop/{id}/diem-danh/thang.xlsx?thang=` | Excel bảng điểm danh tháng (ký hiệu x / o / P / K, cột tổng, cố định đầu bảng, in A4 ngang). Giáo viên chỉ lớp mình phụ trách |
| GET | `/api/admin/bao-cao/hoa-don.xlsx?thang&nam&maLop?` | Admin: Excel hóa đơn học phí 1 tháng (mỗi khoản thu 1 cột, trạng thái, quá hạn tô đỏ, dòng tổng) + trang tổng hợp theo lớp |
| GET | `/api/admin/bao-cao/tre-em.xlsx?maNamHoc&maLop&trangThai&tuKhoa` | Admin: Excel danh sách trẻ theo đúng bộ lọc màn hình Hồ sơ trẻ (kèm phụ huynh, SĐT, dị ứng, người đưa đón, có bộ lọc cột) |
| GET | `/api/thong-bao/cua-toi?trang&kichThuoc`, `/api/thong-bao/chua-doc` | Đã đăng nhập: hộp thư thông báo của chính mình, số chưa đọc |
| PATCH | `/api/thong-bao/{id}/da-doc`, `/api/thong-bao/da-doc-tat-ca` | Đã đăng nhập: đánh dấu đã đọc (thông báo của người khác trả 404) |
| GET / POST / PUT / DELETE | `/api/admin/tin-tuc`, `/api/admin/tin-tuc/{id}` `{tieuDe, noiDung}` | Admin: quản lý tin trang chủ (thông báo loại `ChungTruong`, không có người nhận) |
| POST | `/api/admin/thong-bao` `{tieuDe, noiDung, phamVi: TOAN_TRUONG\|KHOI\|LOP, maKhoi?, maLop?, doiTuong: PHU_HUYNH\|GIAO_VIEN\|TAT_CA}` | Admin: gửi thông báo nội bộ theo phạm vi (năm học hiện hành, trẻ đang học / giáo viên được phân công), mỗi người nhận 1 bản, đẩy realtime |
| GET | `/api/admin/thong-bao/so-nguoi-nhan?phamVi&maKhoi&maLop&doiTuong`, `/api/admin/thong-bao/dot-gui?loai&trang&kichThuoc` | Admin: đếm trước số người nhận; lịch sử các đợt gửi (gộp theo `MaDotGui`: phạm vi, số phụ huynh / giáo viên, số đã đọc) |
| WebSocket STOMP | `/ws`, nghe `/user/queue/thong-bao` | Gửi access token trong frame CONNECT (`Authorization: Bearer ...`). Máy chủ đẩy thông báo mới ngay sau khi lưu xong; chỉ được nghe hàng đợi riêng của mình |

Phân quyền theo URL: `/api/admin/**` chỉ Admin, `/api/giao-vien/**` chỉ Giáo viên, `/api/phu-huynh/**` chỉ Phụ huynh. Khi chưa đăng nhập API trả 401, khi sai vai trò trả 403. Bên trong, giáo viên chỉ truy cập được lớp mình được phân công và phụ huynh chỉ xem được con mình (`OwnershipService`), kể cả khi tự sửa mã lớp / mã trẻ trên URL.

Khi deploy (profile `prod`, xem [docs/TRIEN_KHAI.md](docs/TRIEN_KHAI.md)) bắt buộc đặt `JWT_SECRET` (Base64, tối thiểu 32 byte), `COOKIE_SECURE=true` và `CORS_ORIGINS` là domain `https://` của frontend (dùng chung cho WebSocket); thiếu thì backend từ chối khởi động (`KiemTraCauHinhTrienKhai`). Cách deploy khuyến nghị: Vercel rewrite `/api` sang backend (cùng domain, cookie `SameSite=Lax` là đủ) và chỉ đặt `VITE_WS_URL` (VD `wss://api.../ws`). Nếu frontend gọi thẳng backend khác domain (`VITE_API_URL`) thì cần thêm `COOKIE_SAME_SITE=None`, và trình duyệt chặn cookie bên thứ ba sẽ làm mất phiên khi tải lại trang. Khác: `DB_TRUST_CERT=false` cho Azure SQL, `DB_POOL_SIZE` (mặc định 10, prod 5).

Thanh toán học phí: mặc định mã VietQR trỏ tới tài khoản **Vietcombank 1039814097** (BIN `970436`). Muốn đổi tài khoản thì đặt `VIETQR_BANK` (mã BIN, VD `970422`), `VIETQR_BANK_NAME`, `VIETQR_ACCOUNT_NO`, `VIETQR_ACCOUNT_NAME` (tùy chọn `VIETQR_TEMPLATE`, mặc định `compact2`). Thông tin in trên biên lai PDF: `TRUONG_TEN`, `TRUONG_DIA_CHI`, `TRUONG_SDT`. Giờ nhắc hạn: `HOC_PHI_CRON` (cron Spring, mặc định `0 0 8 * * *`, giờ Việt Nam).

Email (mã quên mật khẩu): đặt `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT` (VD `587`), `SPRING_MAIL_USERNAME`, `SPRING_MAIL_PASSWORD` (Gmail: mật khẩu ứng dụng) và `MAIL_FROM` thì gửi thật qua SMTP (STARTTLS). Không đặt `SPRING_MAIL_HOST` thì email được **ghi ra file** `.txt` trong thư mục `hop-thu-dev/` (đổi bằng `EMAIL_HOP_THU`) - chỉ dùng khi dev, E2E đọc mã ở đây. Mã OTP giữ trong bộ nhớ (chỉ lưu SHA-256, không thêm bảng): khởi động lại backend thì mã đang chờ mất, và chỉ đúng khi chạy 1 instance backend.

Lưu ảnh: nếu đặt đủ `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, `CLOUDINARY_API_SECRET` (tùy chọn `CLOUDINARY_FOLDER`, mặc định `mamnon`) thì ảnh được tải lên Cloudinary (gọi REST có ký SHA-1, không cần SDK). Không đặt thì ảnh lưu ở thư mục `uploads/` cạnh backend (đổi bằng `UPLOAD_DIR`) và được phục vụ tại `/uploads/**` - đủ cho chạy thử, nhưng khi deploy lên Render ổ đĩa bị xóa mỗi lần khởi động lại nên cần Cloudinary.
