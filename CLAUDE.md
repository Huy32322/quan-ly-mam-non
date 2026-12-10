# Kindergarten management web app (graduation project, "Đồ án 2")

Spring Boot 4.2 (Java 21) + React 19/Vite/Ant Design 6 + SQL Server 2022. UI text and domain names are Vietnamese.
Spec: 20-table DB design v5 -> we run v5.1 (see `docs/THAY_DOI_THIET_KE.md`). Setup/run details: `README.md`.

## Layout
- `database/` 01_schema (drops+recreates DB `QuanLyTruongMamNonWeb`), 02_seed_demo, 03_app_login (`mamnon_app`/`MamNon@2026`), 04_test_rang_buoc
- `backend/` package `com.mamnon`: `entity` (20), `repository`, `service`, `controller`, `dto`, `common` (ApiResponse, HangSo, exception), `config`, `event`
- `frontend/src/`: `api/` (axiosClient unwraps `data`), `layouts/` (Public/Admin/Teacher/Parent), `pages/`, `routes/menus.jsx` (menu items + plan day), `components/`
- `scripts/kiem-tra.ps1` full check

## Commands (Windows PowerShell)
- Backend: `cd backend; .\mvnw.cmd test` / `.\mvnw.cmd spring-boot:run` (port 8080). Needs JAVA_HOME = Temurin 21 (machine env). If a shell has stale PATH, use `[Environment]::GetEnvironmentVariable('JAVA_HOME','Machine')`; git is `C:\Program Files\Git\cmd\git.exe`.
- Frontend: `cd frontend; npm run dev` (5173, proxies `/api` and `/ws` to 8080), `npm run lint` (oxlint), `npm run build`
- SQL: `sqlcmd -S localhost -E -f 65001 -i <file>` (scripts start with `SET QUOTED_IDENTIFIER ON`, required by filtered indexes)
- Demo logins, password `123456`: `admin`; `gv01` (homeroom Lá 1 + assistant Chồi 1), `gv02..gv04`; `ph01..ph26` (`ph01..ph04` have 2 kids). Phone login: `ph01` = `0912000001`.

## Rules
- END OF EVERY DAY: run `powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1`, show the result table, never call a day done with a FAIL. Extend it with each day's tests and smoke checks (`$kiemTra` list). It has no UI check; say so.
- Commit only when the user asks. Git identity is set (Huy). Work on `main` unless told otherwise.
- Schema is owned by SQL scripts; Hibernate uses `ddl-auto: validate`. Any schema change: edit `01_schema.sql`, update entity, re-run 01+02+03, and record it in `docs/THAY_DOI_THIET_KE.md`. Keep exactly 20 tables.

## Backend conventions
- Columns are PascalCase Vietnamese; Java fields camelCase -> `PascalCaseNamingStrategy`. Strings default to NVARCHAR (`use_nationalized_character_data`); VARCHAR columns need `@JdbcTypeCode(SqlTypes.VARCHAR)`.
- Status/enum strings: always `HangSo.*` constants (they mirror DB CHECK constraints, Vietnamese with diacritics).
- Responses: `ApiResponse.ok(...)`; errors: throw `AppException.notFound/badRequest/conflict/forbidden` (GlobalExceptionHandler maps them, DataIntegrityViolation -> 409). Messages in Vietnamese; never leak Java names.
- Never return entities from controllers (TaiKhoan holds hash and refresh token); use DTO records with `from(entity)`. Associations are LAZY; `open-in-view: false`.
- Ownership/anti-IDOR: teacher via `PhanCongGiangDayRepository.existsByLopHoc_MaLopAndGiaoVien_MaGiaoVien`, parent via `TreEmRepository.existsByMaTreAndPhuHuynh_MaPhuHuynh`. Every teacher/parent endpoint must check.
- Notifications (fix 1): fan-out, one `ThongBao` row per recipient account, grouped by `MaDotGui`; only `ChungTruong` has no recipient. Use `ThongBaoService.gui(...)`; it publishes `ThongBaoDaTaoEvent` (WebSocket listener goes AFTER_COMMIT).
- Payments (fix 2): status changes only via conditional updates (`GiaoDichThanhToanRepository.xuLy`, `HoaDonHocPhiRepository.gachNo/chuyenTrangThai`), check affected rows, lock order GiaoDich -> HoaDon. See `ThanhToanService`.
- Tests are integration tests against the real local DB; clean up what they insert (`@Transactional` rollback, or test rows with `Nam = 2099`).

## Frontend conventions
- Ant Design 6 (`antd/locale/vi_VN`, theme in `theme.js`); avoid deprecated props (Alert uses `title`). JS, not TS.
- Target widths: Admin 1440px (sider), Teacher 1024px (top menu), Parent mobile-first 390px (bottom tab bar, `.parent-*` CSS).
- Unbuilt screens render `ComingSoon` with the plan day from `routes/menus.jsx`.

## 15-day plan (day 1 = 2026-12-10)
1 ✅ setup, DB v5.1, entities, public API, layouts, check script
2 Auth: JWT access/refresh, login by username or phone, roles, 401 entry point, ProtectedRoute, axios refresh
3 Admin: accounts (teacher/parent + lock/reset), school year, grades, classes, assignments
4 Children profiles, class placement/promotion, Cloudinary upload service
5 OwnershipService, teacher class view, attendance (arrive/leave, meals)
6 WebSocket/STOMP + notification bell, realtime attendance for parents
7 Two-way daily log + photo album
8 Leave requests (approve -> attendance "Vắng có phép", no meal), medicine requests
9 Menus (admin weekly, parent view), health/BMI + growth chart
10 Fees: fee items, monthly invoice close from attendance, split by class
11 VietQR (img.vietqr.io), receipt upload, admin approve/reject, cash, PDF receipt, @Scheduled reminders
12 Public news + scoped notifications, profile, change password, email OTP reset
13 Dashboard stats + Excel export
14 Responsive pass, E2E + IDOR tests, demo data polish
15 Deploy (Vercel / Render / Azure SQL), report, slides
Cut first if late: OTP email, Excel export, PWA.
