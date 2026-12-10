# Thay đổi thiết kế CSDL: v5 → v5.1

Vẫn giữ **20 bảng**, chuẩn 3NF. Các thay đổi dưới đây chỉ bổ sung cột, ràng buộc và index. Không thêm bảng mới.

---

## Sửa 1: Thông báo theo khối/lớp và trạng thái đã đọc (bảng `ThongBao`)

### Vấn đề ở v5
Khi gửi thông báo cho cả một lớp, v5 tạo **01 dòng** với `MaLop = X` và `MaNguoiNhan = NULL`. Cả lớp dùng chung một cờ `DaDoc`, nên chỉ cần 1 phụ huynh mở xem là cả lớp bị tính là đã đọc. Hệ thống cũng không biết được ai đã đọc và ai chưa.

### Cách sửa (fan-out on write)
- Khi gửi theo lớp, khối hoặc toàn trường, hệ thống tạo **mỗi người nhận một dòng riêng**, có `MaNguoiNhan` cụ thể. Nhờ đó `DaDoc` là trạng thái đọc của đúng người đó.
- `MaKhoi` và `MaLop` vẫn được giữ, nhưng chỉ còn dùng để **lưu vết phạm vi gửi**.
- Thêm cột **`MaDotGui UNIQUEIDENTIFIER`** để gom các dòng thuộc cùng một lần gửi. Admin dựa vào cột này để xem thống kê, ví dụ "đã gửi 8 người, 5 người đã đọc".
- Thêm ràng buộc `CK_ThongBao_NguoiNhan`:
  - Tin `ChungTruong` (công khai trên trang chủ) **không có** người nhận.
  - Mọi loại thông báo khác **bắt buộc** có `MaNguoiNhan`.
- Phụ huynh có 2 con trong cùng phạm vi gửi chỉ nhận **01** thông báo, nhờ truy vấn dùng `DISTINCT`.
- Index `IX_ThongBao_NguoiNhan_DaDoc (MaNguoiNhan, DaDoc, NgayTao DESC)` phục vụ việc đếm thông báo chưa đọc và hiển thị hộp thư.

**Code:** `ThongBaoService.gui(...)`, `TreEmRepository.timTaiKhoanPhuHuynhTheo*`.

**Ưu điểm khi bảo vệ:**
- Đọc nhanh: hộp thư chỉ cần lọc theo 1 index.
- WebSocket đẩy đúng từng người.
- Không cần thêm bảng trung gian, vẫn giữ đúng 20 bảng.

---

## Sửa 2: Chống duyệt trùng học phí (bảng `GiaoDichThanhToan` và `HoaDonHocPhi`)

### Vấn đề ở v5
Chỉ dùng `@Transactional` là **không đủ**. Nếu 2 Admin cùng bấm "Duyệt", cả hai cùng đọc thấy trạng thái "Chờ xác nhận", cùng cập nhật, và hóa đơn bị gạch nợ 2 lần.

### Cách sửa: 3 lớp bảo vệ

| Lớp | Cơ chế | Vị trí |
|---|---|---|
| 1 | **Cập nhật có điều kiện** `UPDATE ... WHERE MaGiaoDich=? AND TrangThaiGiaoDich=N'Chờ xác nhận'`, rồi kiểm tra số dòng bị ảnh hưởng. SQL Server khóa dòng, nên lệnh thứ hai phải chờ, sau đó đọc lại trạng thái mới và nhận **0 dòng**. Khi đó hệ thống trả HTTP 409. | `GiaoDichThanhToanRepository.xuLy` |
| 2 | **Gạch nợ có điều kiện** `... WHERE TrangThaiThanhToan <> N'Đã thanh toán'`. Nếu nhận 0 dòng thì ném lỗi, và `@Transactional` **rollback** luôn bước 1. | `HoaDonHocPhiRepository.gachNo` |
| 3 | **Chốt chặn ở CSDL:** filtered unique index `UX_GiaoDich_HoaDon_DaXacNhan`, bảo đảm mỗi hóa đơn có tối đa 01 giao dịch "Đã xác nhận", kể cả khi code có lỗi. | `01_schema.sql` |

Bổ sung thêm:
- Cột **`ThoiGianXacNhan`** và ràng buộc `CK_GiaoDich_LuuVet`: giao dịch đã duyệt hoặc từ chối thì bắt buộc lưu người duyệt và thời điểm.
- `UX_GiaoDich_HoaDon_ChoXacNhan`: mỗi hóa đơn chỉ có 01 minh chứng đang chờ duyệt.
- `CK_GiaoDich_MinhChung`: chuyển khoản bắt buộc có ảnh biên lai.
- `CK_HoaDon_NgayThanhToan`: hóa đơn ở trạng thái "Đã thanh toán" thì bắt buộc có `NgayThanhToan`, và ngược lại.
- Thứ tự khóa giống nhau ở cả duyệt và từ chối (GiaoDich trước, HoaDon sau) để tránh **deadlock**.

**Code:** `ThanhToanService.xacNhanGiaoDich / tuChoiGiaoDich`.
**Kiểm thử:** `ThanhToanServiceTest.haiAdminBamDuyetCungLuc_ChiMotNguoiThanhCong` cho 2 luồng duyệt cùng lúc và xác nhận chỉ 1 luồng thành công.

---

## Sửa thêm phát hiện khi triển khai

| Thay đổi | Lý do |
|---|---|
| `TaiKhoan.SoDienThoai` **UNIQUE** | Hệ thống cho đăng nhập bằng SĐT. Nếu 2 tài khoản trùng SĐT thì không xác định được ai đăng nhập. |
| `UX_NamHoc_HienHanh` | Chỉ được có tối đa 01 năm học hiện hành. |
| `UX_PhanCong_ChuNhiem` và CHECK `VaiTroLop` | Mỗi lớp chỉ có 01 giáo viên chủ nhiệm. |
| `CK_DonDanThuoc_XacNhan` | Trạng thái "Đã cho uống" bắt buộc có thời điểm và giáo viên xác nhận. |
| `UQ_SucKhoe_Tre_Ngay`, `UQ_ChiTietHD_HoaDon_KhoanThu`, `CK_ChiTietHD_ThanhTien` | Chống nhập trùng và bảo đảm `ThanhTien = SoLuong × DonGiaApDung`. |
| `CK_SoLienLac_AlbumJson` (`ISJSON`) | `AlbumAnhJson` luôn là JSON hợp lệ. |
| `COLLATE Vietnamese_CI_AS` | Sắp xếp và tìm kiếm tên tiếng Việt đúng. |
| `SET QUOTED_IDENTIFIER ON` ở đầu script | Filtered index bắt buộc option này, trong khi sqlcmd mặc định tắt. Script v5 gốc sẽ lỗi ở index Email nếu chạy bằng sqlcmd. |

## Quyết định không thêm bảng (giữ đúng 20 bảng)

| Chức năng | Cách làm | Giới hạn chấp nhận |
|---|---|---|
| Mã OTP quên mật khẩu (ngày 12) | Giữ trong bộ nhớ backend (`QuenMatKhauService`): chỉ lưu SHA-256 của mã, hết hạn 10 phút, sai 5 lần thì hủy, gửi lại sau 60 giây, dùng 1 lần. Khóa tài khoản / admin đặt lại mật khẩu thì hủy mã đang chờ. | Khởi động lại backend thì mã đang chờ mất (người dùng bấm gửi lại); chỉ đúng khi chạy 1 instance backend (đủ cho quy mô 1 trường). |
| Tin tức trang chủ (ngày 12) | Dùng lại bảng `ThongBao` với `LoaiThongBao = 'ChungTruong'`, không có người nhận. | Tin chỉ có tiêu đề + nội dung văn bản. |
