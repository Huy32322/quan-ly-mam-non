# Triển khai: Vercel + Render + Azure SQL

```
Trình duyệt ──https──> Vercel (React build tĩnh)
   │                     │  rewrite /api/*, /uploads/*  (cùng origin => cookie refresh là cookie first-party)
   │                     └──────────────> Render (Docker, Spring Boot, profile prod) ──TLS──> Azure SQL Database
   └──wss (VITE_WS_URL)──────────────────> Render /ws  (STOMP, token trong frame CONNECT)
                                            └──> Cloudinary (ảnh), SMTP (email OTP, tùy chọn)
```

Vì sao đi qua rewrite của Vercel: trình duyệt chỉ thấy một domain, nên cookie `refresh_token` (HttpOnly, Secure,
SameSite=Lax, path `/api/auth`) vẫn được gửi kể cả khi trình duyệt chặn cookie bên thứ ba. Rewrite của Vercel
không chuyển tiếp WebSocket, nên kênh realtime nối thẳng tới Render. Kênh này không cần cookie: token nằm trong
frame CONNECT, và origin phải có trong `CORS_ORIGINS`.

## File trong repo

| File | Vai trò |
|---|---|
| `backend/Dockerfile`, `backend/.dockerignore` | Build jar (Maven, bỏ test), chạy bằng JRE 21, user thường, `SPRING_PROFILES_ACTIVE=prod` |
| `backend/src/main/resources/application-prod.yml` | Pool kết nối nhỏ, log INFO, `server.request.header.forwarded.strategy` (Render đứng sau proxy), tắt êm (graceful shutdown) |
| `config/KiemTraCauHinhTrienKhai` | Chỉ chạy ở profile `prod`. **Không cho khởi động** khi gặp một trong các lỗi: khóa JWT là khóa dev, cookie không `Secure`, `CORS_ORIGINS` không có địa chỉ `https://`. Ghi **cảnh báo** khi: thiếu Cloudinary, thiếu SMTP, VietQR còn là tài khoản minh họa, CSDL đang tin mọi chứng chỉ |
| `render.yaml` | Render Blueprint (service `mamnon-backend`, Singapore, health check `/api/public/khoi-lop`, `JWT_SECRET` tự sinh) |
| `frontend/vercel.json` | Rewrite `/api` và `/uploads` sang Render, các đường dẫn còn lại trả về `index.html`, cache dài hạn cho `/assets` |
| `scripts/khoi-tao-csdl-azure.ps1` | Tạo 20 bảng + dữ liệu demo trên Azure SQL (bỏ `USE`/`CREATE DATABASE` của 01), tạo contained user cho ứng dụng |

## Bước 1. Azure SQL Database

1. **Tạo server:** Azure Portal > SQL databases > Create.
   - Tạo server mới (Authentication: *SQL authentication*), đặt admin và mật khẩu mạnh.
   - Chọn gói nhỏ nhất (free offer / Basic / Serverless là đủ cho đồ án).
2. **Collation:** Additional settings > **Collation = `Vietnamese_CI_AS`**. Collation này không đổi được sau khi tạo; sai thì script sẽ báo lỗi.
3. **Mở firewall:** Networking > Public endpoint.
   - Thêm IP máy bạn (Add your client IPv4 address).
   - Thêm các dải IP outbound của Render. Xem chúng ở trang service trên Render, mục *Connect > Outbound*; điền sau bước 2 cũng được.
   - Không có IP tĩnh thì chỉ mở tạm `0.0.0.0 - 255.255.255.255` trong lúc demo, và chỉ khi mật khẩu đủ mạnh.
4. **Tạo bảng và dữ liệu** từ máy có `sqlcmd`:
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\khoi-tao-csdl-azure.ps1 `
     -Server <ten-server>.database.windows.net -Database QuanLyTruongMamNonWeb `
     -AdminUser <admin> -AdminPassword '<mat-khau-admin>' -AppUser mamnon_app -AppPassword '<mat-khau-app>'
   ```
   - Script kiểm tra collation trước, rồi tạo 20 bảng, dữ liệu demo và user `mamnon_app` (chỉ đọc/ghi dữ liệu, không sửa được schema).
   - Cuối cùng in số bảng (phải là 20).
   - Chạy lại trên CSDL đã có bảng thì phải thêm `-GhiDe` (xóa và tạo lại).
   - Không muốn dữ liệu demo thì thêm `-KhongDemo`. Khi đó phải tự tạo tài khoản admin (xem `02_seed_demo.sql`).

## Bước 2. Render (backend)

1. **Đẩy repo lên GitHub** (repo private cũng được).
2. **Tạo service từ blueprint:** Render > New > **Blueprint** > chọn repo. Render đọc `render.yaml` và hỏi các biến `sync: false`:

| Biến | Giá trị |
|---|---|
| `DB_HOST` | `<ten-server>.database.windows.net` |
| `DB_NAME` | `QuanLyTruongMamNonWeb` |
| `DB_USERNAME` / `DB_PASSWORD` | `mamnon_app` / mật khẩu đã đặt ở bước 1 |
| `CORS_ORIGINS` | domain Vercel, VD `https://mamnon-hoanang.vercel.app`. Chưa biết thì tạm để `https://example.com`, sửa sau bước 3 |
| `CLOUDINARY_CLOUD_NAME` / `_API_KEY` / `_API_SECRET` | Lấy ở Cloudinary Console > API Keys. Thiếu thì ảnh lưu trên đĩa Render và **mất** khi service khởi động lại |
| `SPRING_MAIL_HOST` / `_USERNAME` / `_PASSWORD` | Tùy chọn, VD `smtp.gmail.com` + mật khẩu ứng dụng Gmail. Thiếu thì chức năng quên mật khẩu không gửi được email |
| `VIETQR_BANK`, `VIETQR_ACCOUNT_NO`, `VIETQR_ACCOUNT_NAME`, `VIETQR_BANK_NAME` | Thêm tay nếu muốn mã QR trỏ vào tài khoản khác; mặc định là Vietcombank 1039814097 |

3. **Kiểm tra lần build đầu.** Build Docker lần đầu mất khoảng 5-10 phút. Log khởi động phải có dòng
   `Cấu hình triển khai: đạt (n cảnh báo)`. Nếu thấy `Cấu hình triển khai chưa an toàn, dừng khởi động`, đọc danh sách lỗi ngay bên dưới dòng đó.
4. **Thử health check:** `https://mamnon-backend.onrender.com/api/public/khoi-lop` phải trả về JSON danh sách khối lớp.
5. **Lưu ý gói free:** service ngủ sau khoảng 15 phút không có request, lần gọi đầu mất khoảng 1 phút. **Trước buổi bảo vệ, mở trang trước 2-3 phút.**
   Rewrite của Vercel có giới hạn thời gian chờ, nên request đầu tiên có thể lỗi khi backend đang thức dậy. Tải lại trang là được.

Nếu đặt tên service khác `mamnon-backend`, URL sẽ khác: sửa 2 dòng `destination` trong `frontend/vercel.json`.

## Bước 3. Vercel (frontend)

1. **Import repo:** Vercel > Add New > Project > import repo, **Root Directory = `frontend`**. Framework Vite được nhận tự động; build và output đã khai báo trong `vercel.json`.
2. **Đặt biến môi trường:** `VITE_WS_URL = wss://mamnon-backend.onrender.com/ws`.
   **Không** đặt `VITE_API_URL`: frontend gọi `/api` cùng domain, Vercel chuyển tiếp sang Render.
3. **Deploy.** Có domain rồi thì quay lại Render, sửa `CORS_ORIGINS` thành đúng domain đó (có `https://`, không có `/` ở cuối).
   - Có cả domain preview: thêm vào, cách nhau bằng dấu phẩy.
   - Lưu biến thì Render tự deploy lại.

## Bước 4. Kiểm tra sau khi deploy

- [ ] Trang chủ hiện tin tức và khối lớp.
- [ ] Đăng nhập được với `admin`, `gv01`, `ph01`; nhấn F5 vẫn giữ phiên (cookie refresh hoạt động qua rewrite).
- [ ] Chuông thông báo có `data-ket-noi="da-ket-noi"`, tức là WebSocket nối được tới Render. Nếu không: kiểm tra `VITE_WS_URL` và `CORS_ORIGINS`.
- [ ] Giáo viên điểm danh, phụ huynh (tab khác) nhận thông báo ngay.
- [ ] Đăng ảnh sổ liên lạc / biên lai: URL ảnh phải là `res.cloudinary.com/...`.
- [ ] Phụ huynh xem học phí: mã VietQR hiện, tải được biên lai PDF.
- [ ] Admin xuất Excel tải được file.

## Dữ liệu demo và ngày thật

Kịch bản demo lấy "hôm nay" là **10/12/2026**: điểm danh đến 09/12, học phí tháng 9-11, thực đơn đến 18/12.
Máy chủ chạy theo ngày thật (`Clock`, Asia/Ho_Chi_Minh). Demo vào ngày khác thì:
- Các màn hình "hôm nay" (điểm danh, sổ liên lạc) trống, giáo viên nhập trực tiếp lúc demo.
- Biểu đồ chuyên cần lấy 20 ngày có dữ liệu gần nhất, nên vẫn có số liệu.

**An toàn:** mọi tài khoản demo có mật khẩu `123456` và danh sách tài khoản nằm trong README.
Sau buổi bảo vệ, khóa các tài khoản (Admin > Tài khoản) hoặc chạy lại script với `-GhiDe -KhongDemo`.

## Đã kiểm tra trên máy (chưa deploy thật)

- `khoi-tao-csdl-azure.ps1` chạy trên một CSDL trống `Vietnamese_CI_AS` ở SQL Server local (Windows auth, `-BoQuaUser`):
  - Lần đầu tạo được 20 bảng, 31 tài khoản, 30 trẻ, 90 hóa đơn.
  - Chạy lại không có `-GhiDe` thì bị chặn.
  - Chạy với `-GhiDe` thì tạo lại đúng.
  - Bước tạo contained user chưa chạy thử: SQL Server local cần bật `contained database authentication`, còn Azure SQL có sẵn.
- Jar chạy với `SPRING_PROFILES_ACTIVE=prod`:
  - Cấu hình dev (khóa JWT dev, cookie không Secure, CORS localhost) bị từ chối khởi động.
  - Cấu hình đúng thì khởi động được và ghi 4 cảnh báo (thiếu Cloudinary, SMTP, VietQR thật, chứng chỉ CSDL).
  - Health check trả 200; origin lạ bị 403.
  - Cookie refresh có `Secure; HttpOnly; SameSite=Lax; Path=/api/auth`.
- Docker image chưa build thử: máy phát triển chưa cài Docker. Render sẽ build từ `backend/Dockerfile`.

## Sự cố thường gặp

| Hiện tượng | Nguyên nhân / cách sửa |
|---|---|
| Render: `Cannot open server ... requested by the login. Client with IP address ... is not allowed` | Thêm IP outbound của Render vào firewall Azure SQL |
| Render: `Schema-validation: missing table` | Chưa chạy `khoi-tao-csdl-azure.ps1`, hoặc `DB_NAME` sai |
| Render: `Cấu hình triển khai chưa an toàn` | Đọc từng dòng lỗi: `JWT_SECRET`, `COOKIE_SECURE=true`, `CORS_ORIGINS` phải là `https://...` |
| Đăng nhập xong, F5 thì bị đăng xuất | Đang gọi thẳng domain Render (`VITE_API_URL`) thay vì qua rewrite: bỏ biến đó |
| Mọi request POST bị 403 `Invalid CORS request` | `CORS_ORIGINS` không khớp chính xác domain Vercel (thừa `/`, sai `http`/`https`) |
| Chuông thông báo không bao giờ "đã kết nối" | `VITE_WS_URL` sai (phải là `wss://.../ws`), hoặc domain Vercel chưa có trong `CORS_ORIGINS` |
| Ảnh đã đăng biến mất sau một thời gian | Chưa cấu hình Cloudinary (đĩa Render không lưu lâu dài) |
