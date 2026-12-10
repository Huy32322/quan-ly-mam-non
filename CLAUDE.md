# Kindergarten management web app (graduation project, "Đồ án 2")

Spring Boot 4.2 (Java 21) + React 19/Vite/Ant Design 6 + SQL Server 2022. UI text and domain names are Vietnamese.
Spec: 20-table DB design v5 -> we run v5.1 (see `docs/THAY_DOI_THIET_KE.md`). Setup/run details: `README.md`.

## Layout
- `database/` 01_schema (drops+recreates DB `QuanLyTruongMamNonWeb`), 02_seed_demo (incl. attendance Mon-Fri 02/11-09/12/2026, daily logs 07-09/12, menus 07-11/12, health 14/09, 12/10, 16/11; fee items live in 01), 03_app_login (`mamnon_app`/`MamNon@2026`), 04_test_rang_buoc, 05_don_du_lieu_e2e (Playwright setup+teardown), 06_du_lieu_e2e (setup: class `E2E Lá Điểm Danh`, `e2egvdd`, `e2eph01`, 3 kids, 1 approved leave today, 2 past measurements for An, attendance on the first 3 weekdays of LAST month: An 3 meals, Bình 2, Chi none)
- `backend/` package `com.mamnon`: `entity` (20), `repository`, `service`, `controller`, `dto`, `common` (ApiResponse, HangSo, exception), `config`, `event`, `realtime` (STOMP)
- `frontend/src/`: `api/` (axiosClient unwraps `data`), `realtime/` (STOMP provider), `components/thong-bao/` (bell, inbox), `layouts/` (Public/Admin/Teacher/Parent), `pages/`, `routes/menus.jsx` (menu items + plan day), `components/`
- `scripts/kiem-tra.ps1` full check

## Commands (Windows PowerShell)
- Backend: `cd backend; .\mvnw.cmd test` / `.\mvnw.cmd spring-boot:run` (port 8080). Needs JAVA_HOME = Temurin 21 (machine env). If a shell has stale PATH, use `[Environment]::GetEnvironmentVariable('JAVA_HOME','Machine')`; git is `C:\Program Files\Git\cmd\git.exe`.
- Frontend: `cd frontend; npm run dev` (5173, proxies `/api` and `/ws` to 8080), `npm run lint` (oxlint), `npm run build`, `npm run e2e` (Playwright; needs a backend on 8080, or set `E2E_BACKEND`; starts its own Vite on 5180)
- SQL: `sqlcmd -S localhost -E -f 65001 -i <file>` (scripts start with `SET QUOTED_IDENTIFIER ON`, required by filtered indexes)
- Demo logins, password `123456`: `admin`; `gv01` (homeroom Lá 1 + assistant Chồi 1), `gv02..gv04`; `ph01..ph26` (`ph01..ph04` have 2 kids). Phone login: `ph01` = `0912000001`.

## Rules
- END OF EVERY DAY: run `powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1`, show the result table, never call a day done with a FAIL. Extend it each day: backend tests, smoke `Kiem` calls, Playwright specs `frontend/e2e/ngayNN-*.spec.js` (step 5 runs them against the smoke backend; `e2e/fixtures.js` fails a test on any JS error/console.error, incl. antd deprecation warnings). Look at `frontend/test-results/anh/*.png` yourself before reporting. E2E writes to the real DB: name test data `e2e*` (accounts) / `E2E*` (classes, children) / year `2099-2100` so `05_don_du_lieu_e2e.sql` removes it; extend that script for new tables (child tables first). Tests that write (attendance...) use the 06 data, never demo classes; don't assert global counts (E2E rows exist during UI tests). After login, use `dangNhapVao` before `page.goto`.
- Commit only when the user asks. Git identity is set (Huy). Work on `main` unless told otherwise.
- Schema is owned by SQL scripts; Hibernate uses `ddl-auto: validate`. Any schema change: edit `01_schema.sql`, update entity, re-run 01+02+03, and record it in `docs/THAY_DOI_THIET_KE.md`. Keep exactly 20 tables.

## Backend conventions
- Columns are PascalCase Vietnamese; Java fields camelCase -> `PascalCaseNamingStrategy`. Strings default to NVARCHAR (`use_nationalized_character_data`); VARCHAR columns need `@JdbcTypeCode(SqlTypes.VARCHAR)`.
- Status/enum strings: always `HangSo.*` constants (they mirror DB CHECK constraints, Vietnamese with diacritics).
- Responses: `ApiResponse.ok(...)`; errors: throw `AppException.notFound/badRequest/conflict/forbidden` (GlobalExceptionHandler maps them, DataIntegrityViolation -> 409). Messages in Vietnamese; never leak Java names.
- Never return entities from controllers (TaiKhoan holds hash and refresh token); use DTO records with `from(entity)`. Associations are LAZY; `open-in-view: false`.
- Ownership/anti-IDOR: call `OwnershipService.giaoVienPhuTrachLop / giaoVienPhuTrachTre / phuHuynhCuaTre` (403, also for ids that don't exist) first in every teacher/parent service method that takes a class/child id.
- Notifications (fix 1): fan-out, one `ThongBao` row per recipient account, grouped by `MaDotGui`; only `ChungTruong` has no recipient. Use `ThongBaoService.gui(...)`; it publishes `ThongBaoDaTaoEvent` (WebSocket listener goes AFTER_COMMIT).
- Realtime: STOMP at `/ws` (no SockJS, simple broker). Auth in the CONNECT frame (`XacThucStompInterceptor`, Principal name = maTaiKhoan); clients may only SUBSCRIBE `/user/queue/**`, SEND is rejected. `ThongBaoRealtimeListener` pushes `ThongBaoDto` to `/user/queue/thong-bao` AFTER_COMMIT. Per-recipient different text: `ThongBaoService.guiRieng(loai, List<ThuRieng>, lop)`. Attendance notifies the parent only for today and only when the status changes; pick-up only the first time. Frontend: `useRealtime()` (soChuaDoc, ketNoi) and `useThongBaoMoi(fn)` from `realtime/realtimeContext.js`; the bell button has `aria-label="Thông báo"` and `data-ket-noi` (E2E waits for `da-ket-noi`).
- Payments (fix 2): status changes only via conditional updates (`GiaoDichThanhToanRepository.xuLy`, `HoaDonHocPhiRepository.gachNo/chuyenTrangThai`), check affected rows, lock order GiaoDich -> HoaDon. See `ThanhToanService`.
- Auth: OAuth2 Resource Server, HS256 (`JwtService`, `app.jwt.*`). Access token 15m in memory (claims: sub=maTaiKhoan, vaiTro, maGiaoVien/maPhuHuynh, loai=access); refresh 7d in HttpOnly cookie `refresh_token` (path `/api/auth`), DB stores SHA-256 only, rotated on each refresh, reuse => revoke. One session per account (single column). Read the caller with `@AuthenticationPrincipal Jwt jwt` -> `NguoiDungHienTai.tu(jwt)`. URL roles: `/api/admin/**` Admin, `/api/giao-vien/**` GiaoVien, `/api/phu-huynh/**` PhuHuynh.
- Accounts (admin, `NhanSuService`): no delete, only lock; lock/reset clears RefreshToken (access token still works <= 15m, accepted). `TenDangNhap` must start with a letter (`TaiKhoanRules`) so it can never equal someone's phone number. Temp passwords are returned once (`KetQuaTaoTaiKhoan.matKhauTam`).
- Children (`TreEmService`): age check by birth year vs grade months -> `AppException.canhBao("LECH_TUOI", msg)` (409, `errors.canhBao`); client confirms and resends `boQuaCanhBaoTuoi:true` (frontend `tre-em/tienIch.guiCoXacNhanTuoi`). Capacity: lock class row (`LopHocRepository.khoaDeXepTre`) then count "Đang học". Promotion = change `MaLopHienTai`. Optional request booleans must be `Boolean` (Jackson 3 rejects a missing primitive).
- Dates: inject `Clock` (`ThoiGianConfig`, Asia/Ho_Chi_Minh); never `LocalDate.now()` without it. Attendance (`DiemDanhService`): editable today back to 7 days, never future, within the school year; absent => no times, `CoAnBanTru=false`; save locks the class row; JSON times `HH:mm`.
- Editable-date rule (today back 7 days, no future, inside the school year) lives in `NgayLamViec.loiNgaySua(lop, ngay, NgayLamViec.DIEM_DANH | SO_LIEN_LAC)`; reuse it for any per-day teacher data.
- Daily log (`SoLienLacService`): photos are URLs in `SoLienLacNgay.AlbumAnhJson` (JSON array, Jackson 3 `tools.jackson`); one upload is stored once and its URL appended to each tagged child (parents only see their child's photos). Removing a photo only edits the JSON (no file delete in `LuuTruAnh`). Notifications use type `NoiBo`: first teacher entry of the day, new photos, parent replies (to all teachers of the class).
- Requests (`DonTuService`, `DonTuController`): leave and medicine status changes only via conditional updates/deletes (`DonXinNghiRepository.xuLy/xoaNeuChoDuyet`, `DonDanThuocRepository.xacNhanChoUong/xoaNeuChuaUong`), 0 rows => 409. Approving a leave locks the class row, then writes "Vắng có phép" + `CoAnBanTru=false` for every Mon-Fri in the range (clamped to the school year), keeping days already "Có mặt" (fees will read attendance). Notification types: new leave -> teachers `NoiBo`; leave decision -> parent `DiemDanh`; medicine both ways `DanThuoc`. "Given" only today and not if the child is absent today. Frontend: `utils/donTu.js`, `ChonNgay soNgaySau` for future days.
- Menus (`ThucDonService`): one row per (day, grade), Mon-Fri only, past days read-only; weeks are addressed by any date (`dauTuan` -> Monday). Allergy hints: `DiUng.tuKhoa/timTrong` (keywords after "dị ứng", whole-word match). Health (`SucKhoeService`): `NgayLamViec.SUC_KHOE` 7-day rule, BMI + reference assessment in `DanhGiaBmi` (mirrored in `frontend/src/utils/bmi.js`, keep in sync; no auto assessment under 24 months); new measurement -> parent `NoiBo` notice. Charts: recharts, one measure per chart (never two y-axes), series color `#257de0`, table view under the charts.
- Fees (`HocPhiService`): close a month ("chốt sổ") from attendance, per (child, class) with any attendance row that month (UQ MaTre+MaLop+Thang+Nam, a mid-month move => 2 invoices). Meals = `CoAnBanTru` rows of that class; fixed items once, on the class with most attendance days. Locks class rows (sorted) first. Re-closing recomputes only "Chưa thanh toán" invoices without transactions (lines updated in place by fee item: UQ MaHoaDon+MaKhoanThu, Hibernate inserts before deletes), others kept; stale unpaid ones deleted. No future months; month must be inside the class's school year. Due date default = 10th of next month, at least today+7. New/changed totals notify parents (`HocPhi`). Used fee items: no delete, no type change. Frontend money: `utils/hocPhi.tienVN`.
- Payments (`ThanhToanService`, `ThanhToanController`): full amount only. Parent uploads a receipt (`bien-lai` folder) -> ChuyenKhoan tx "Chờ xác nhận" + invoice Chưa->Chờ (at most 1 pending: filtered unique index backstop) -> admins notified (`HocPhi`). Reject needs `lyDo` (appended to GhiChu as "Từ chối: ..."), invoice back to Chưa. Cash = tx already confirmed + `gachNoNeu(..., CHUA)`; blocked while a receipt is pending. VietQR URL built server-side from `app.thanh-toan` (DEMO placeholder account; real one via `VIETQR_*` env), transfer note `HP{maHoaDon} {MAHS} T{m} {yyyy}`. PDF receipt: `pdf.BienLaiPdf` (OpenPDF + embedded Liberation Sans, IDENTITY_H; amount in words `common.Tien.bangChu`), only for paid invoices. Reminders: `NhacHocPhiService.nhacHan()` (due in 3 days / overdue 1 day, dedupe by title per recipient per day), `job.NhacHocPhiJob` cron `app.hoc-phi.cron-nhac-han`. Blob downloads: axios `responseType: 'blob'` (axiosClient returns the Blob; error bodies are parsed) + `utils/taiFile`. E2E mocks `img.vietqr.io` with `page.route`; admin E2E "chốt sổ" must assert the single-class scope (closing "all classes" writes demo invoices).
- Images: `storage.LuuTruAnh` (Cloudinary REST if `CLOUDINARY_*` set, else local `uploads/` served at `/uploads/**`); validate with `AnhHopLe.kiemTra(file)` (magic bytes, 5MB).
- A method that writes then throws `AppException` (e.g. revoke) needs `@Transactional(noRollbackFor = AppException.class)`, and its test must run with `Propagation.NOT_SUPPORTED`, since a test transaction hides rollback bugs.
- Tests are integration tests against the real local DB; clean up what they insert (`@Transactional` rollback, or test rows with `Nam = 2099`). MockMvc: `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`; call `entityManager.flush()` before reading with JdbcTemplate. After changing rows with JdbcTemplate mid-test, `entityManager.clear()` (requests share the test transaction, so entities are cached).

## Frontend conventions
- Ant Design 6 (`antd/locale/vi_VN`, theme in `theme.js`); avoid deprecated props (Alert `title`, Modal `mask={{ closable }}`, Spin `description`, Descriptions `items`; no `List`, no `Space direction`). JS, not TS.
- Target widths: Admin 1440px (sider), Teacher 1024px (top menu), Parent mobile-first 390px (bottom tab bar, `.parent-*` CSS).
- Unbuilt screens render `ComingSoon` with the plan day from `routes/menus.jsx`; finished ones are mapped by menu key in `App.jsx` (`ADMIN_PAGES`).
- Data loading: `hooks/useTaiDuLieu(hamTai)` (wrap hamTai in useCallback); API errors: `utils/loiForm.hienLoi(err, { form, message })` puts backend `errors` under form fields. Admin API in `api/adminApi.js`.
- Vite proxy strips `Origin` (same-origin for the browser), so any dev port works without touching backend CORS.
- Auth: `useAuth()` from `auth/authContext.js` (`trangThai`, `nguoiDung`, `dangNhap`, `dangXuat`); routes are wrapped in `<ProtectedRoute vaiTro="...">`. `axiosClient` attaches the token and on 401 does one shared `lamMoiPhien()` then retries. Never call refresh in parallel (it would trip reuse detection).

## 15-day plan (day 1 = 2026-12-10)
1 ✅ setup, DB v5.1, entities, public API, layouts, check script
2 ✅ Auth: JWT access/refresh, login by username or phone, roles, 401 entry point, ProtectedRoute, axios refresh
3 ✅ Admin: accounts (teacher/parent + lock/reset), school year, grades, classes, assignments
4 ✅ Children profiles, class placement/promotion, Cloudinary upload service
5 ✅ OwnershipService, teacher class view, attendance (arrive/leave, meals)
6 ✅ WebSocket/STOMP + notification bell, realtime attendance for parents
7 ✅ Two-way daily log + photo album
8 ✅ Leave requests (approve -> attendance "Vắng có phép", no meal), medicine requests
9 ✅ Menus (admin weekly, parent view), health/BMI + growth chart
10 ✅ Fees: fee items, monthly invoice close from attendance, split by class
11 ✅ VietQR (img.vietqr.io), receipt upload, admin approve/reject, cash, PDF receipt, @Scheduled reminders
12 Public news + scoped notifications, profile, change password, email OTP reset
13 Dashboard stats + Excel export
14 Responsive pass, E2E + IDOR tests, demo data polish
15 Deploy (Vercel / Render / Azure SQL), report, slides
Cut first if late: OTP email, Excel export, PWA.
