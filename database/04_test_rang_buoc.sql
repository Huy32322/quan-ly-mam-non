-- ============================================================================
-- Kiểm thử các ràng buộc của bản sửa thiết kế (chạy xong ROLLBACK, không để lại dữ liệu)
--   sqlcmd -S localhost -E -f 65001 -i 04_test_rang_buoc.sql
-- Mỗi dòng kết quả có dạng: PASS:/FAIL: <mô tả>
-- ============================================================================
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
GO
USE QuanLyTruongMamNonWeb;
GO
SET NOCOUNT ON;
BEGIN TRAN;

DECLARE @admin INT = (SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'admin');
DECLARE @tre INT = (SELECT MaTre FROM TreEm WHERE MaHocSinh = 'HS2026001');
DECLARE @lop INT = (SELECT MaLopHienTai FROM TreEm WHERE MaTre = @tre);
DECLARE @hd INT;

-- Năm 2099: không trùng hóa đơn demo (02 đã seed tháng 9-11/2026 cho mọi trẻ)
INSERT INTO HoaDonHocPhi (MaTre, MaLop, Thang, Nam, SoNgayAnThucTe, TongTien, HanThanhToan)
VALUES (@tre, @lop, 11, 2099, 20, 2600000, '2099-12-15');
SET @hd = SCOPE_IDENTITY();

-- PH gửi minh chứng chuyển khoản
INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien, AnhMinhChung)
VALUES (@hd, 'ChuyenKhoan', 2600000, 'https://res.cloudinary.com/demo/bienlai1.jpg');

-- T1: gửi minh chứng thứ 2 khi cái đầu còn chờ duyệt -> phải bị chặn
BEGIN TRY
    INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien, AnhMinhChung)
    VALUES (@hd, 'ChuyenKhoan', 2600000, 'https://res.cloudinary.com/demo/bienlai2.jpg');
    PRINT N'FAIL: Cho phép 2 minh chứng cùng chờ duyệt';
END TRY BEGIN CATCH PRINT N'PASS: Chặn minh chứng chờ duyệt thứ 2: ' + ERROR_MESSAGE(); END CATCH

-- T2: duyệt mà không lưu vết người duyệt -> phải bị chặn
BEGIN TRY
    UPDATE GiaoDichThanhToan SET TrangThaiGiaoDich = N'Đã xác nhận' WHERE MaHoaDon = @hd;
    PRINT N'FAIL: Duyệt được khi thiếu NguoiXacNhan';
END TRY BEGIN CATCH PRINT N'PASS: Bắt buộc lưu vết người duyệt'; END CATCH

-- Duyệt hợp lệ
UPDATE GiaoDichThanhToan SET TrangThaiGiaoDich = N'Đã xác nhận', NguoiXacNhan = @admin, ThoiGianXacNhan = SYSDATETIME()
WHERE MaHoaDon = @hd AND TrangThaiGiaoDich = N'Chờ xác nhận';

-- T3: thêm một giao dịch tiền mặt rồi cố duyệt lần 2 -> phải bị chặn bởi UX_GiaoDich_HoaDon_DaXacNhan
INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien) VALUES (@hd, 'TienMat', 2600000);
BEGIN TRY
    UPDATE GiaoDichThanhToan SET TrangThaiGiaoDich = N'Đã xác nhận', NguoiXacNhan = @admin, ThoiGianXacNhan = SYSDATETIME()
    WHERE MaHoaDon = @hd AND PhuongThuc = 'TienMat';
    PRINT N'FAIL: Một hóa đơn có 2 giao dịch Đã xác nhận';
END TRY BEGIN CATCH PRINT N'PASS: Chặn gạch nợ lần 2 cho cùng hóa đơn'; END CATCH

-- T4: hóa đơn "Đã thanh toán" mà thiếu NgayThanhToan -> phải bị chặn
BEGIN TRY
    UPDATE HoaDonHocPhi SET TrangThaiThanhToan = N'Đã thanh toán' WHERE MaHoaDon = @hd;
    PRINT N'FAIL: Đã thanh toán nhưng thiếu NgayThanhToan';
END TRY BEGIN CATCH PRINT N'PASS: Đã thanh toán bắt buộc có NgayThanhToan'; END CATCH

-- T5: chuyển khoản không có ảnh biên lai -> phải bị chặn
BEGIN TRY
    INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien, TrangThaiGiaoDich, NguoiXacNhan, ThoiGianXacNhan)
    VALUES (@hd, 'ChuyenKhoan', 100000, N'Từ chối', @admin, SYSDATETIME());
    PRINT N'FAIL: Chuyển khoản không có minh chứng';
END TRY BEGIN CATCH PRINT N'PASS: Chuyển khoản bắt buộc có ảnh minh chứng'; END CATCH

-- T6 [SỬA 1]: thông báo nội bộ không có người nhận -> phải bị chặn
BEGIN TRY
    INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaLop) VALUES (N'x', N'x', 'NoiBo', @lop);
    PRINT N'FAIL: Thông báo nội bộ không có người nhận';
END TRY BEGIN CATCH PRINT N'PASS: Thông báo nội bộ bắt buộc có MaNguoiNhan'; END CATCH

-- T7 [SỬA 1]: một phụ huynh đọc thông báo lớp không làm thay đổi trạng thái đọc của người khác
-- Chọn đợt gửi có >= 2 người nhận và chưa ai đọc (dữ liệu demo có cả đợt gửi 1 người / đã đọc)
DECLARE @dot UNIQUEIDENTIFIER = (SELECT TOP 1 MaDotGui FROM ThongBao WHERE MaDotGui IS NOT NULL
                                 GROUP BY MaDotGui HAVING COUNT(*) >= 2 AND MAX(CAST(DaDoc AS INT)) = 0);
DECLARE @nguoi1 INT = (SELECT MIN(MaNguoiNhan) FROM ThongBao WHERE MaDotGui = @dot);
UPDATE ThongBao SET DaDoc = 1 WHERE MaDotGui = @dot AND MaNguoiNhan = @nguoi1;
DECLARE @daDoc INT = (SELECT COUNT(*) FROM ThongBao WHERE MaDotGui = @dot AND DaDoc = 1);
DECLARE @chuaDoc INT = (SELECT COUNT(*) FROM ThongBao WHERE MaDotGui = @dot AND DaDoc = 0);
IF @daDoc = 1 AND @chuaDoc > 0
    PRINT N'PASS: Trạng thái đọc độc lập theo từng phụ huynh (' + CAST(@chuaDoc AS NVARCHAR) + N' người còn chưa đọc)';
ELSE PRINT N'FAIL: Trạng thái đọc bị dùng chung';

-- T8 [SỬA 3]: trùng số điện thoại -> phải bị chặn
BEGIN TRY
    INSERT INTO TaiKhoan (TenDangNhap, MatKhauHash, SoDienThoai, MaVaiTro) VALUES ('trung_sdt', 'x', '0912000001', 3);
    PRINT N'FAIL: Cho phép trùng số điện thoại';
END TRY BEGIN CATCH PRINT N'PASS: Số điện thoại là duy nhất'; END CATCH

ROLLBACK;
GO
