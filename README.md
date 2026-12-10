# Hệ thống Quản lý Trường Mầm non (Spring Boot + React + SQL Server)

```
database/   Script T-SQL: 01 schema, 02 dữ liệu demo, 03 login ứng dụng, 04 kiểm thử ràng buộc
backend/    Spring Boot 4.2 (Java 21+), Maven wrapper
frontend/   React 19 + Vite + Ant Design 6
docs/       Tài liệu thiết kế (THAY_DOI_THIET_KE.md)
```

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

## 2. Backend (cổng 8080)
Cần JDK 21 trở lên và biến `JAVA_HOME`.
```powershell
cd backend
.\mvnw.cmd spring-boot:run      # chạy
.\mvnw.cmd test                 # 9 test (cần CSDL đã chạy bước 1)
```
Có thể đổi cấu hình CSDL qua biến môi trường: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`.

## 3. Frontend (cổng 5173)
```powershell
cd frontend
npm install
npm run dev
```
Khi chạy dev, Vite tự chuyển tiếp `/api` sang `http://localhost:8080`.

## 4. Kiểm tra tổng thể (chạy cuối mỗi ngày)
```powershell
powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1            # đầy đủ (~2 phút)
powershell -ExecutionPolicy Bypass -File scripts\kiem-tra.ps1 -BoQuaSmoke  # bỏ bước chạy backend thật
```
Script lần lượt kiểm tra:
1. CSDL đủ 20 bảng và các ràng buộc vẫn hoạt động.
2. Toàn bộ test backend.
3. Lint và build frontend.
4. Smoke test: chạy backend thật ở cổng 18080 rồi gọi các API mẫu.

Thoát với mã `0` nếu tất cả đều đạt, `1` nếu có mục lỗi. Log chi tiết nằm trong `.kiem-tra/`.

## API hiện có
| Method | Đường dẫn | Quyền |
|---|---|---|
| GET | `/api/public/khoi-lop` | Công khai |
| GET | `/api/public/tin-tuc?soLuong=6` | Công khai |
