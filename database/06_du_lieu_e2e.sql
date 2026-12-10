-- ============================================================================
-- Dữ liệu riêng cho test giao diện (Playwright), tạo sau khi 05_don_du_lieu_e2e.sql đã dọn sạch.
-- Test ghi (điểm danh...) chỉ đụng tới dữ liệu này, không đụng lớp / trẻ demo.
--   e2egvdd / 123456 : giáo viên chủ nhiệm lớp "E2E Lá Điểm Danh" (năm học hiện hành)
--   e2eph01 / 123456 : phụ huynh của 3 trẻ E2E
--   "E2E Lê Bình" có đơn nghỉ đã xác nhận cho hôm nay; "E2E Trần An" có 2 lần đo sức khỏe (1 và 2 tháng trước)
--   Điểm danh 3 ngày thường đầu tiên của THÁNG TRƯỚC (chốt sổ học phí): An có mặt cả 3 ngày,
--   Bình có mặt 2 ngày + vắng có phép 1 ngày, Chi không có ngày nào (=> không lập hóa đơn)
-- 05_don_du_lieu_e2e.sql xóa toàn bộ (tiền tố e2e / E2E).
-- ============================================================================
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
SET NOCOUNT ON;
USE QuanLyTruongMamNonWeb;

BEGIN TRANSACTION;

-- Cùng mật khẩu 123456 với tài khoản demo
DECLARE @hash VARCHAR(255) = (SELECT MatKhauHash FROM TaiKhoan WHERE TenDangNhap = 'admin');
DECLARE @namHoc INT = (SELECT MaNamHoc FROM NamHoc WHERE DangHienHanh = 1);
DECLARE @homNay DATE = CAST(SYSDATETIMEOFFSET() AT TIME ZONE 'SE Asia Standard Time' AS DATE);

INSERT INTO TaiKhoan (TenDangNhap, MatKhauHash, SoDienThoai, MaVaiTro)
VALUES ('e2egvdd', @hash, '0987999950', (SELECT MaVaiTro FROM VaiTro WHERE TenVaiTro = N'GiaoVien')),
       ('e2eph01', @hash, '0987999951', (SELECT MaVaiTro FROM VaiTro WHERE TenVaiTro = N'PhuHuynh'));

INSERT INTO GiaoVien (MaTaiKhoan, HoTen, NgaySinh, GioiTinh, ChuyenMon, NgayVaoLam)
SELECT MaTaiKhoan, N'E2E Cô Điểm Danh', '1995-05-05', N'Nữ', N'Giáo dục mầm non', '2024-08-01'
FROM TaiKhoan WHERE TenDangNhap = 'e2egvdd';

INSERT INTO PhuHuynh (MaTaiKhoan, HoTen, QuanHeVoiTre, DiaChi)
SELECT MaTaiKhoan, N'E2E Phụ Huynh', N'Mẹ', N'1 Đường Kiểm Thử, TP.HCM'
FROM TaiKhoan WHERE TenDangNhap = 'e2eph01';

INSERT INTO LopHoc (TenLop, MaKhoi, MaNamHoc, SiSoToiDa, PhongHoc)
VALUES (N'E2E Lá Điểm Danh', 4, @namHoc, 10, N'P.E2E');
DECLARE @lop INT = SCOPE_IDENTITY();

INSERT INTO PhanCongGiangDay (MaLop, MaGiaoVien, VaiTroLop)
SELECT @lop, g.MaGiaoVien, N'Giáo viên chủ nhiệm'
FROM GiaoVien g JOIN TaiKhoan t ON t.MaTaiKhoan = g.MaTaiKhoan WHERE t.TenDangNhap = 'e2egvdd';

DECLARE @ph INT = (SELECT p.MaPhuHuynh FROM PhuHuynh p JOIN TaiKhoan t ON t.MaTaiKhoan = p.MaTaiKhoan
                   WHERE t.TenDangNhap = 'e2eph01');
INSERT INTO TreEm (MaHocSinh, HoTen, BiDanh, NgaySinh, GioiTinh, TienSuDiUng, NguoiDuaDonChoPhep, MaPhuHuynh, MaLopHienTai)
VALUES ('E2E0001', N'E2E Trần An', N'Su', '2021-03-03', N'Nữ', N'E2E dị ứng tôm', N'Bà ngoại E2E', @ph, @lop),
       ('E2E0002', N'E2E Lê Bình', N'Bin', '2021-04-04', N'Nam', NULL, NULL, @ph, @lop),
       ('E2E0003', N'E2E Phạm Chi', NULL, '2021-05-05', N'Nữ', NULL, NULL, @ph, @lop);

INSERT INTO DonXinNghi (MaTre, MaPhuHuynh, TuNgay, DenNgay, LyDo, TrangThaiDuyet)
SELECT MaTre, @ph, @homNay, @homNay, N'E2E bé bị sốt', N'Đã xác nhận' FROM TreEm WHERE MaHocSinh = 'E2E0002';


-- 2 lần đo trước của An (biểu đồ tăng trưởng có sẵn điểm), giáo viên e2egvdd
INSERT INTO SucKhoeDinhKy (MaTre, NgayDo, ChieuCaoCm, CanNangKg, ChiSoBMI, DanhGiaTheChat, MaGiaoVien)
SELECT t.MaTre, v.Ngay, v.Cao, v.Nang, ROUND(v.Nang / POWER(v.Cao / 100.0, 2), 2), N'Bình thường', g.MaGiaoVien
FROM TreEm t
CROSS JOIN (VALUES (DATEADD(MONTH, -2, @homNay), 111.0, 18.6), (DATEADD(MONTH, -1, @homNay), 111.8, 18.9)) v(Ngay, Cao, Nang)
JOIN TaiKhoan tk ON tk.TenDangNhap = 'e2egvdd'
JOIN GiaoVien g ON g.MaTaiKhoan = tk.MaTaiKhoan
WHERE t.MaHocSinh = 'E2E0001';

DECLARE @dauThangTruoc DATE = DATEADD(MONTH, -1, DATEFROMPARTS(YEAR(@homNay), MONTH(@homNay), 1));
WITH ngay AS (
    -- 1900-01-01 là thứ 2: DATEDIFF % 7 < 5 <=> thứ 2 - thứ 6
    SELECT TOP (3) DATEADD(DAY, v.k, @dauThangTruoc) AS Ngay,
           ROW_NUMBER() OVER (ORDER BY v.k) AS Stt
    FROM (VALUES (0), (1), (2), (3), (4), (5), (6)) v(k)
    WHERE DATEDIFF(DAY, '19000101', DATEADD(DAY, v.k, @dauThangTruoc)) % 7 < 5
    ORDER BY v.k)
INSERT INTO DiemDanh (MaTre, MaLop, NgayDiemDanh, TrangThai, GioDen, GioVe, NguoiDon, CoAnBanTru, NguoiCapNhat)
SELECT t.MaTre, @lop, n.Ngay, x.TrangThai,
       CASE WHEN x.TrangThai = N'Có mặt' THEN '07:30' END,
       CASE WHEN x.TrangThai = N'Có mặt' THEN '16:45' END,
       CASE WHEN x.TrangThai = N'Có mặt' THEN N'E2E Phụ Huynh' END,
       CASE WHEN x.TrangThai = N'Có mặt' THEN 1 ELSE 0 END,
       g.MaGiaoVien
FROM TreEm t
CROSS JOIN ngay n
CROSS APPLY (SELECT CASE WHEN t.MaHocSinh = 'E2E0002' AND n.Stt = 3 THEN N'Vắng có phép' ELSE N'Có mặt' END AS TrangThai) x
JOIN TaiKhoan tk ON tk.TenDangNhap = 'e2egvdd'
JOIN GiaoVien g ON g.MaTaiKhoan = tk.MaTaiKhoan
WHERE t.MaHocSinh IN ('E2E0001', 'E2E0002');
COMMIT;
PRINT 'Da tao du lieu E2E';
