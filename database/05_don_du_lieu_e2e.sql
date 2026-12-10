-- ============================================================================
-- Dọn dữ liệu do test giao diện (Playwright) tạo ra trên CSDL demo.
-- Quy ước: tài khoản test có TenDangNhap bắt đầu bằng 'e2e', lớp test có TenLop bắt đầu bằng 'E2E',
-- năm học test là 2099-2100. Chạy trước và sau mỗi lần `npm run e2e` (frontend/e2e/don-du-lieu.js).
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
-- (Ngày sau có điểm danh / sổ liên lạc... cho trẻ test thì xóa các bảng con đó trước dòng này.)
DELETE FROM TreEm
WHERE HoTen LIKE N'E2E%'
   OR MaLopHienTai IN (SELECT MaLop FROM @lop)
   OR MaPhuHuynh IN (SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN @tk t ON t.MaTaiKhoan = p.MaTaiKhoan);

DELETE FROM PhanCongGiangDay
WHERE MaLop IN (SELECT MaLop FROM @lop)
   OR MaGiaoVien IN (SELECT g.MaGiaoVien FROM GiaoVien g JOIN @tk t ON t.MaTaiKhoan = g.MaTaiKhoan);
DELETE FROM LopHoc WHERE MaLop IN (SELECT MaLop FROM @lop);

DELETE FROM ThongBao WHERE MaNguoiNhan IN (SELECT MaTaiKhoan FROM @tk);
DELETE FROM GiaoVien WHERE MaTaiKhoan IN (SELECT MaTaiKhoan FROM @tk);
DELETE FROM PhuHuynh WHERE MaTaiKhoan IN (SELECT MaTaiKhoan FROM @tk);
DELETE FROM TaiKhoan WHERE MaTaiKhoan IN (SELECT MaTaiKhoan FROM @tk);

DELETE FROM NamHoc WHERE TenNamHoc = N'2099-2100' AND DangHienHanh = 0
  AND NOT EXISTS (SELECT 1 FROM LopHoc l WHERE l.MaNamHoc = NamHoc.MaNamHoc);

COMMIT;
PRINT 'Da don du lieu E2E';
