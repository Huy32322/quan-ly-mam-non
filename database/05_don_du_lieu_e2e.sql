-- ============================================================================
-- Dọn dữ liệu do test giao diện (Playwright) tạo ra trên CSDL demo.
-- Quy ước: tài khoản test có TenDangNhap bắt đầu bằng 'e2e', lớp test có TenLop bắt đầu bằng 'E2E',
-- trẻ test có HoTen bắt đầu bằng 'E2E' (06_du_lieu_e2e.sql tạo sẵn 1 lớp + 3 trẻ + 1 giáo viên + 1 phụ huynh),
-- năm học test là 2099-2100, khoản thu / tin trang chủ test có tên / tiêu đề bắt đầu bằng 'E2E'. Chạy trước và sau mỗi lần `npm run e2e` (frontend/e2e/don-du-lieu.js).
-- ============================================================================
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
SET NOCOUNT ON;
USE QuanLyTruongMamNonWeb;

BEGIN TRANSACTION;

DECLARE @tk TABLE (MaTaiKhoan INT PRIMARY KEY);
INSERT INTO @tk SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap LIKE 'e2e%';

DECLARE @lop TABLE (MaLop INT PRIMARY KEY);
INSERT INTO @lop SELECT MaLop FROM LopHoc WHERE TenLop LIKE N'E2E%';

-- Trẻ test: tên bắt đầu bằng 'E2E', hoặc nằm trong lớp test, hoặc là con của phụ huynh test.
-- Các bảng con của trẻ (điểm danh, đơn nghỉ...) xóa trước. Ngày sau thêm bảng con mới thì thêm vào đây.
DECLARE @tre TABLE (MaTre INT PRIMARY KEY);
INSERT INTO @tre SELECT MaTre FROM TreEm
WHERE HoTen LIKE N'E2E%'
   OR MaLopHienTai IN (SELECT MaLop FROM @lop)
   OR MaPhuHuynh IN (SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN @tk t ON t.MaTaiKhoan = p.MaTaiKhoan);

DELETE FROM DiemDanh
WHERE MaTre IN (SELECT MaTre FROM @tre)
   OR MaLop IN (SELECT MaLop FROM @lop)
   OR NguoiCapNhat IN (SELECT g.MaGiaoVien FROM GiaoVien g JOIN @tk t ON t.MaTaiKhoan = g.MaTaiKhoan);
DELETE FROM SoLienLacNgay
WHERE MaTre IN (SELECT MaTre FROM @tre)
   OR MaGiaoVien IN (SELECT g.MaGiaoVien FROM GiaoVien g JOIN @tk t ON t.MaTaiKhoan = g.MaTaiKhoan);
DELETE FROM DonXinNghi
WHERE MaTre IN (SELECT MaTre FROM @tre)
   OR MaPhuHuynh IN (SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN @tk t ON t.MaTaiKhoan = p.MaTaiKhoan);
DELETE FROM DonDanThuoc
WHERE MaTre IN (SELECT MaTre FROM @tre)
   OR MaPhuHuynh IN (SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN @tk t ON t.MaTaiKhoan = p.MaTaiKhoan)
   OR MaGiaoVienXacNhan IN (SELECT g.MaGiaoVien FROM GiaoVien g JOIN @tk t ON t.MaTaiKhoan = g.MaTaiKhoan);
DELETE FROM SucKhoeDinhKy
WHERE MaTre IN (SELECT MaTre FROM @tre)
   OR MaGiaoVien IN (SELECT g.MaGiaoVien FROM GiaoVien g JOIN @tk t ON t.MaTaiKhoan = g.MaTaiKhoan);
-- Hóa đơn của trẻ / lớp test: giao dịch -> chi tiết -> hóa đơn
DECLARE @hd TABLE (MaHoaDon INT PRIMARY KEY);
INSERT INTO @hd SELECT MaHoaDon FROM HoaDonHocPhi
WHERE MaTre IN (SELECT MaTre FROM @tre) OR MaLop IN (SELECT MaLop FROM @lop);
DELETE FROM GiaoDichThanhToan WHERE MaHoaDon IN (SELECT MaHoaDon FROM @hd);
DELETE FROM ChiTietHoaDon WHERE MaHoaDon IN (SELECT MaHoaDon FROM @hd);
DELETE FROM HoaDonHocPhi WHERE MaHoaDon IN (SELECT MaHoaDon FROM @hd);
-- Khoản thu test: tên bắt đầu bằng 'E2E'
DELETE FROM ChiTietHoaDon WHERE MaKhoanThu IN (SELECT MaKhoanThu FROM DanhMucKhoanThu WHERE TenKhoanThu LIKE N'E2E%');
DELETE FROM DanhMucKhoanThu WHERE TenKhoanThu LIKE N'E2E%';

DELETE FROM TreEm WHERE MaTre IN (SELECT MaTre FROM @tre);

-- Thực đơn test: soạn ở các tuần năm 2099 trở đi
DELETE FROM ThucDon WHERE NgayApDung >= '2099-01-01';

-- Thông báo của tài khoản test, hoặc gắn với lớp test (FK MaLop) => xóa trước LopHoc
DELETE FROM ThongBao
WHERE MaNguoiNhan IN (SELECT MaTaiKhoan FROM @tk)
   OR MaLop IN (SELECT MaLop FROM @lop);
-- Tin trang chủ do test đăng (tiêu đề bắt đầu bằng 'E2E')
DELETE FROM ThongBao WHERE LoaiThongBao = N'ChungTruong' AND TieuDe LIKE N'E2E%';

DELETE FROM PhanCongGiangDay
WHERE MaLop IN (SELECT MaLop FROM @lop)
   OR MaGiaoVien IN (SELECT g.MaGiaoVien FROM GiaoVien g JOIN @tk t ON t.MaTaiKhoan = g.MaTaiKhoan);
DELETE FROM LopHoc WHERE MaLop IN (SELECT MaLop FROM @lop);

DELETE FROM GiaoVien WHERE MaTaiKhoan IN (SELECT MaTaiKhoan FROM @tk);
DELETE FROM PhuHuynh WHERE MaTaiKhoan IN (SELECT MaTaiKhoan FROM @tk);
DELETE FROM TaiKhoan WHERE MaTaiKhoan IN (SELECT MaTaiKhoan FROM @tk);

DELETE FROM NamHoc WHERE TenNamHoc = N'2099-2100' AND DangHienHanh = 0
  AND NOT EXISTS (SELECT 1 FROM LopHoc l WHERE l.MaNamHoc = NamHoc.MaNamHoc);

COMMIT;
PRINT 'Da don du lieu E2E';
