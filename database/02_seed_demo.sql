-- ============================================================================
-- DỮ LIỆU DEMO (chạy SAU 01_schema.sql)
--   sqlcmd -S localhost -E -f 65001 -i 02_seed_demo.sql
-- Mật khẩu mọi tài khoản demo: 123456  (BCrypt cost 10)
--   admin              -> Admin
--   gv01 .. gv04       -> Giáo viên
--   ph01 .. ph26       -> Phụ huynh (ph01..ph04 có 2 con ở 2 lớp khác nhau)
-- Mốc "hôm nay" của kịch bản demo: 10/12/2026. Có sẵn: điểm danh 07/09 - 09/12, học phí tháng 9-11 đã chốt
-- (đủ các trạng thái, 1 biên lai chờ duyệt), đơn nghỉ / đơn thuốc đang chờ ở lớp Lá 1, thực đơn 07/12 - 18/12.
-- ============================================================================
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
GO
USE QuanLyTruongMamNonWeb;
GO
SET NOCOUNT ON;
SET XACT_ABORT ON;
BEGIN TRAN;

DECLARE @hash VARCHAR(255) = '$2b$10$UKFpJ/FjihQdmpDdiw9M5OPWeG4TCDLuUpl67fslE5rOyBcHtbYa.';
DECLARE @namHoc INT = (SELECT MaNamHoc FROM NamHoc WHERE DangHienHanh = 1);

-- ---------------------------------------------------------------- Tài khoản Admin
INSERT INTO TaiKhoan (TenDangNhap, MatKhauHash, Email, SoDienThoai, MaVaiTro)
VALUES ('admin', @hash, 'admin@mamnon.test', '0900000000', 1);

-- ---------------------------------------------------------------- Giáo viên
DECLARE @gv TABLE (i INT, HoTen NVARCHAR(100), NgaySinh DATE, GioiTinh NVARCHAR(10), ChuyenMon NVARCHAR(100), NgayVaoLam DATE);
INSERT INTO @gv VALUES
(1, N'Nguyễn Thị Lan Anh',   '1990-03-12', N'Nữ', N'Cử nhân Giáo dục Mầm non',     '2015-08-15'),
(2, N'Trần Thị Thu Hà',      '1992-07-20', N'Nữ', N'Cử nhân Giáo dục Mầm non',     '2017-08-15'),
(3, N'Lê Thị Minh Phương',   '1995-11-02', N'Nữ', N'Cao đẳng Sư phạm Mầm non',     '2019-08-15'),
(4, N'Phạm Thị Bích Ngọc',   '1998-05-25', N'Nữ', N'Cao đẳng Sư phạm Mầm non',     '2021-08-15');

INSERT INTO TaiKhoan (TenDangNhap, MatKhauHash, Email, SoDienThoai, MaVaiTro)
SELECT 'gv' + FORMAT(i, '00'), @hash, 'gv' + FORMAT(i, '00') + '@mamnon.test', '09870000' + FORMAT(i, '00'), 2 FROM @gv;

INSERT INTO GiaoVien (MaTaiKhoan, HoTen, NgaySinh, GioiTinh, ChuyenMon, NgayVaoLam)
SELECT tk.MaTaiKhoan, g.HoTen, g.NgaySinh, g.GioiTinh, g.ChuyenMon, g.NgayVaoLam
FROM @gv g JOIN TaiKhoan tk ON tk.TenDangNhap = 'gv' + FORMAT(g.i, '00');

-- ---------------------------------------------------------------- Phụ huynh
DECLARE @ph TABLE (i INT, HoTen NVARCHAR(100), QuanHe NVARCHAR(30), NgheNghiep NVARCHAR(100), DiaChi NVARCHAR(255));
INSERT INTO @ph VALUES
( 1, N'Nguyễn Văn Hùng',  N'Bố', N'Kỹ sư phần mềm',   N'12 Lê Lợi, P. Bến Nghé, Q.1, TP.HCM'),
( 2, N'Trần Thị Mai',     N'Mẹ', N'Giáo viên',        N'45 Nguyễn Huệ, P. Bến Nghé, Q.1, TP.HCM'),
( 3, N'Phạm Quốc Tuấn',   N'Bố', N'Bác sĩ',           N'78 Hai Bà Trưng, P. Tân Định, Q.1, TP.HCM'),
( 4, N'Lê Thị Hồng',      N'Mẹ', N'Kế toán',          N'23 Pasteur, P.6, Q.3, TP.HCM'),
( 5, N'Hoàng Văn Long',   N'Bố', N'Kinh doanh',       N'9 Võ Văn Tần, P.6, Q.3, TP.HCM'),
( 6, N'Đặng Thị Thu',     N'Mẹ', N'Nhân viên ngân hàng', N'102 Cách Mạng Tháng 8, P.7, Q.3, TP.HCM'),
( 7, N'Vũ Đình Khoa',     N'Bố', N'Kiến trúc sư',     N'56 Điện Biên Phủ, P.15, Q. Bình Thạnh, TP.HCM'),
( 8, N'Ngô Thị Lan',      N'Mẹ', N'Dược sĩ',          N'34 Xô Viết Nghệ Tĩnh, P.21, Q. Bình Thạnh, TP.HCM'),
( 9, N'Bùi Văn Thắng',    N'Bố', N'Công an',          N'7 Phan Đăng Lưu, P.3, Q. Phú Nhuận, TP.HCM'),
(10, N'Đỗ Thị Hạnh',      N'Mẹ', N'Nội trợ',          N'88 Hoàng Văn Thụ, P.9, Q. Phú Nhuận, TP.HCM'),
(11, N'Huỳnh Văn Phát',   N'Bố', N'Tài xế',           N'15 Lê Văn Sỹ, P.13, Q.3, TP.HCM'),
(12, N'Phan Thị Yến',     N'Mẹ', N'Thiết kế đồ họa',  N'61 Trần Quang Khải, P. Tân Định, Q.1, TP.HCM'),
(13, N'Trịnh Văn Dũng',   N'Bố', N'Kỹ sư xây dựng',   N'20 Nguyễn Đình Chiểu, P. Đa Kao, Q.1, TP.HCM'),
(14, N'Mai Thị Thanh',    N'Bà', N'Hưu trí',          N'5 Đinh Tiên Hoàng, P. Đa Kao, Q.1, TP.HCM'),
(15, N'Lý Văn Tài',       N'Bố', N'Kinh doanh',       N'70 Nam Kỳ Khởi Nghĩa, P.7, Q.3, TP.HCM'),
(16, N'Đinh Thị Ngọc',    N'Mẹ', N'Nhân viên văn phòng', N'18 Lý Chính Thắng, P.8, Q.3, TP.HCM'),
(17, N'Cao Văn Bình',     N'Bố', N'Giảng viên',       N'27 Trần Huy Liệu, P.12, Q. Phú Nhuận, TP.HCM'),
(18, N'Tạ Thị Hương',     N'Mẹ', N'Y tá',             N'40 Nguyễn Văn Trỗi, P.15, Q. Phú Nhuận, TP.HCM'),
(19, N'Dương Văn Lâm',    N'Bố', N'Lập trình viên',   N'11 Phan Xích Long, P.2, Q. Phú Nhuận, TP.HCM'),
(20, N'Hồ Thị Trang',     N'Mẹ', N'Kinh doanh online', N'92 Bạch Đằng, P.24, Q. Bình Thạnh, TP.HCM'),
(21, N'Lâm Văn Đức',      N'Bố', N'Kỹ thuật viên',    N'3 Ung Văn Khiêm, P.25, Q. Bình Thạnh, TP.HCM'),
(22, N'Châu Thị Diễm',    N'Mẹ', N'Giáo viên',        N'66 Nguyễn Thị Minh Khai, P.6, Q.3, TP.HCM'),
(23, N'Tô Văn Hải',       N'Ông', N'Hưu trí',         N'29 Tú Xương, P.7, Q.3, TP.HCM'),
(24, N'Kiều Thị Nhung',   N'Mẹ', N'Nhân viên ngân hàng', N'50 Bà Huyện Thanh Quan, P.9, Q.3, TP.HCM'),
(25, N'Hà Văn Sơn',       N'Bố', N'Kỹ sư điện',       N'8 Hồ Xuân Hương, P.6, Q.3, TP.HCM'),
(26, N'Từ Thị Kim',       N'Mẹ', N'Kế toán',          N'37 Trương Định, P.6, Q.3, TP.HCM');

INSERT INTO TaiKhoan (TenDangNhap, MatKhauHash, Email, SoDienThoai, MaVaiTro)
SELECT 'ph' + FORMAT(i, '00'), @hash, NULL, '09120000' + FORMAT(i, '00'), 3 FROM @ph;

INSERT INTO PhuHuynh (MaTaiKhoan, HoTen, QuanHeVoiTre, NgheNghiep, DiaChi)
SELECT tk.MaTaiKhoan, p.HoTen, p.QuanHe, p.NgheNghiep, p.DiaChi
FROM @ph p JOIN TaiKhoan tk ON tk.TenDangNhap = 'ph' + FORMAT(p.i, '00');

-- ---------------------------------------------------------------- Lớp học năm 2026-2027
INSERT INTO LopHoc (TenLop, MaKhoi, MaNamHoc, SiSoToiDa, PhongHoc) VALUES
(N'Nhà trẻ 1', 1, @namHoc, 15, N'P.101'),
(N'Mầm 1',     2, @namHoc, 20, N'P.102'),
(N'Chồi 1',    3, @namHoc, 25, N'P.201'),
(N'Lá 1',      4, @namHoc, 25, N'P.202');

-- ---------------------------------------------------------------- Phân công giảng dạy
-- gv01 chủ nhiệm Lá 1 và dạy phụ Chồi 1 (để kiểm thử giáo viên phụ trách 2 lớp)
INSERT INTO PhanCongGiangDay (MaLop, MaGiaoVien, VaiTroLop)
SELECT l.MaLop, g.MaGiaoVien, x.VaiTro
FROM (VALUES (N'Lá 1', 'gv01', N'Giáo viên chủ nhiệm'),
             (N'Chồi 1', 'gv02', N'Giáo viên chủ nhiệm'),
             (N'Mầm 1', 'gv03', N'Giáo viên chủ nhiệm'),
             (N'Nhà trẻ 1', 'gv04', N'Giáo viên chủ nhiệm'),
             (N'Chồi 1', 'gv01', N'Giáo viên phụ')) x(TenLop, TenDangNhap, VaiTro)
JOIN LopHoc l ON l.TenLop = x.TenLop AND l.MaNamHoc = @namHoc
JOIN TaiKhoan tk ON tk.TenDangNhap = x.TenDangNhap
JOIN GiaoVien g ON g.MaTaiKhoan = tk.MaTaiKhoan;

-- ---------------------------------------------------------------- Trẻ em
DECLARE @tre TABLE (i INT, HoTen NVARCHAR(100), BiDanh NVARCHAR(50), NgaySinh DATE, GioiTinh NVARCHAR(10),
                    DiUng NVARCHAR(500), PhIdx INT, TenLop NVARCHAR(50));
INSERT INTO @tre VALUES
-- Lá 1 (5-6 tuổi)
( 1, N'Nguyễn Minh Khang',  N'Bin',    '2021-02-14', N'Nam', N'Dị ứng tôm, cua', 1, N'Lá 1'),
( 2, N'Lê Gia Bảo',         N'Bơ',     '2021-04-03', N'Nam', NULL, 2, N'Lá 1'),
( 3, N'Phạm Minh Anh',      N'Su',     '2021-06-21', N'Nữ',  NULL, 3, N'Lá 1'),
( 4, N'Võ Hoàng Nam',       N'Tôm',    '2021-01-09', N'Nam', NULL, 4, N'Lá 1'),
( 5, N'Hoàng Gia Hưng',     N'Cún',    '2021-08-30', N'Nam', NULL, 5, N'Lá 1'),
( 6, N'Bùi Thảo Vy',        N'Mèo',    '2021-03-17', N'Nữ',  N'Dị ứng sữa bò (dùng sữa đậu nành thay thế)', 6, N'Lá 1'),
( 7, N'Vũ Anh Thư',         N'Na',     '2021-10-05', N'Nữ',  NULL, 7, N'Lá 1'),
( 8, N'Đỗ Quang Minh',      N'Bắp',    '2021-12-11', N'Nam', NULL, 8, N'Lá 1'),
-- Chồi 1 (4-5 tuổi)
( 9, N'Nguyễn Ngọc Hân',    N'Bông',   '2022-05-19', N'Nữ',  NULL, 1, N'Chồi 1'),
(10, N'Lê Bảo Ngọc',        N'Sữa',    '2022-03-08', N'Nữ',  NULL, 2, N'Chồi 1'),
(11, N'Bùi Tuệ Nhi',        N'Mít',    '2022-07-27', N'Nữ',  NULL, 9, N'Chồi 1'),
(12, N'Trịnh Phúc An',      N'Gạo',    '2022-01-30', N'Nam', NULL, 10, N'Chồi 1'),
(13, N'Huỳnh Thiên Ân',     N'Kem',    '2022-09-14', N'Nam', NULL, 11, N'Chồi 1'),
(14, N'Lý Bảo Châu',        N'Dâu',    '2022-11-02', N'Nữ',  N'Dị ứng đậu phộng', 12, N'Chồi 1'),
(15, N'Trịnh Gia Huy',      N'Tin',    '2022-02-23', N'Nam', NULL, 13, N'Chồi 1'),
(16, N'Đinh Minh Châu',     N'Chíp',   '2022-06-16', N'Nữ',  NULL, 14, N'Chồi 1'),
-- Mầm 1 (3-4 tuổi)
(17, N'Phạm Đức Huy',       N'Bi',     '2023-03-04', N'Nam', N'Dị ứng kháng sinh Penicillin', 3, N'Mầm 1'),
(18, N'Võ Khánh Linh',      N'Xu',     '2023-05-12', N'Nữ',  NULL, 4, N'Mầm 1'),
(19, N'Lý Hoàng Phúc',      N'Sóc',    '2023-01-25', N'Nam', NULL, 15, N'Mầm 1'),
(20, N'Cao Khánh Vy',       N'Thỏ',    '2023-08-08', N'Nữ',  NULL, 16, N'Mầm 1'),
(21, N'Cao Đăng Khoa',      N'Ken',    '2023-02-18', N'Nam', NULL, 17, N'Mầm 1'),
(22, N'Dương Bảo Anh',      N'Mi',     '2023-10-29', N'Nữ',  NULL, 18, N'Mầm 1'),
(23, N'Dương Nhật Minh',    N'Bom',    '2023-04-07', N'Nam', NULL, 19, N'Mầm 1'),
(24, N'Lâm Gia Hân',        N'Cherry', '2023-07-15', N'Nữ',  NULL, 20, N'Mầm 1'),
-- Nhà trẻ 1 (1-3 tuổi)
(25, N'Lâm Minh Quân',      N'Đậu',    '2024-02-10', N'Nam', N'Dị ứng trứng', 21, N'Nhà trẻ 1'),
(26, N'Tô Ngọc Diệp',       N'Nấm',    '2024-06-01', N'Nữ',  NULL, 22, N'Nhà trẻ 1'),
(27, N'Tô Gia Khiêm',       N'Khoai',  '2024-04-22', N'Nam', NULL, 23, N'Nhà trẻ 1'),
(28, N'Hà Tuệ Lâm',         N'Bé Na',  '2024-09-09', N'Nữ',  NULL, 24, N'Nhà trẻ 1'),
(29, N'Hà Bảo Long',        N'Rồng',   '2024-01-17', N'Nam', NULL, 25, N'Nhà trẻ 1'),
(30, N'Quách An Nhiên',     N'Mây',    '2024-11-28', N'Nữ',  NULL, 26, N'Nhà trẻ 1');

INSERT INTO TreEm (MaHocSinh, HoTen, BiDanh, NgaySinh, GioiTinh, TienSuDiUng, NguoiDuaDonChoPhep, MaPhuHuynh, MaLopHienTai)
SELECT 'HS2026' + FORMAT(t.i, '000'), t.HoTen, t.BiDanh, t.NgaySinh, t.GioiTinh, t.DiUng,
       ph.HoTen + N' (' + ph.QuanHeVoiTre + N') - ' + tk.SoDienThoai,
       ph.MaPhuHuynh, l.MaLop
FROM @tre t
JOIN TaiKhoan tk ON tk.TenDangNhap = 'ph' + FORMAT(t.PhIdx, '00')
JOIN PhuHuynh ph ON ph.MaTaiKhoan = tk.MaTaiKhoan
JOIN LopHoc l ON l.TenLop = t.TenLop AND l.MaNamHoc = @namHoc;

-- ---------------------------------------------------------------- Thực đơn 2 tuần 07/12 - 18/12/2026
DECLARE @td TABLE (Ngay DATE, BuaSang NVARCHAR(255), BuaTrua NVARCHAR(255), BuaXe NVARCHAR(255), Calo INT);
INSERT INTO @td VALUES
('2026-12-07', N'Phở bò, sữa tươi',            N'Cơm, cá basa sốt cà, canh bí đỏ thịt bằm, chuối', N'Bánh flan, sữa chua', 1150),
('2026-12-08', N'Cháo gà hạt sen',             N'Cơm, thịt kho trứng cút, canh cải ngọt, đu đủ',    N'Bánh bông lan, sữa',  1180),
('2026-12-09', N'Bún riêu cua, sữa đậu nành',  N'Cơm, gà xào nấm, canh rau ngót, dưa hấu',         N'Chè đậu xanh',        1120),
('2026-12-10', N'Mì nui bò rau củ',            N'Cơm, tôm rim, canh mồng tơi mướp, cam',           N'Bánh quy, sữa tươi',  1160),
('2026-12-11', N'Bánh mì trứng ốp la, sữa',    N'Cơm, bò xào bông cải, canh chua cá, thanh long',  N'Sữa chua uống, chuối', 1200),
('2026-12-14', N'Bún bò, sữa tươi',            N'Cơm, cá thu sốt cà, canh khoai mỡ, chuối',        N'Bánh chuối hấp',       1170),
('2026-12-15', N'Cháo thịt bằm rau củ',        N'Cơm, gà kho gừng, canh bầu tôm khô, xoài',        N'Sữa chua, bánh quy',   1150),
('2026-12-16', N'Hủ tiếu thịt, sữa đậu nành',  N'Cơm, đậu hũ sốt thịt, canh cải xanh, dưa hấu',    N'Chè bắp',              1130),
('2026-12-17', N'Bánh canh gà',                N'Cơm, thịt heo rim, canh rau dền, cam',            N'Bánh flan, sữa tươi',  1180),
('2026-12-18', N'Xôi gà, sữa tươi',            N'Cơm, cá lóc kho tộ, canh chua bông súng, đu đủ',  N'Bánh bông lan, sữa chua', 1210);

INSERT INTO ThucDon (NgayApDung, MaKhoi, BuaSang, BuaTrua, BuaXe, TongCalo, GhiChu)
SELECT td.Ngay, k.MaKhoi,
       CASE WHEN k.MaKhoi = 1 THEN N'(Xay nhuyễn) ' + td.BuaSang ELSE td.BuaSang END,
       CASE WHEN k.MaKhoi = 1 THEN N'Cháo/cơm nát: ' + td.BuaTrua ELSE td.BuaTrua END,
       td.BuaXe,
       CASE WHEN k.MaKhoi = 1 THEN td.Calo - 250 ELSE td.Calo END,
       CASE WHEN k.MaKhoi = 1 THEN N'Thức ăn chế biến mềm cho trẻ nhà trẻ' ELSE NULL END
FROM @td td CROSS JOIN KhoiLop k;

-- ---------------------------------------------------------------- Thông báo
-- Tin công khai trên trang chủ (ChungTruong: không có người nhận)
INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, NgayTao) VALUES
(N'Thông báo tuyển sinh năm học 2027-2028',
 N'Nhà trường thông báo tuyển sinh các lớp Nhà trẻ, Mầm, Chồi, Lá năm học 2027-2028. Phụ huynh liên hệ văn phòng để được tư vấn.',
 'ChungTruong', '2026-12-01T08:00:00'),
(N'Lễ hội Giáng sinh 2026',
 N'Chương trình Giáng sinh "Mùa đông yêu thương" sẽ diễn ra lúc 15h00 ngày 24/12/2026 tại sân trường.',
 'ChungTruong', '2026-12-05T09:00:00'),
(N'Lịch nghỉ Tết Dương lịch 2027',
 N'Học sinh toàn trường nghỉ Tết Dương lịch ngày 01/01/2027 và đi học lại bình thường từ ngày 02/01/2027.',
 'ChungTruong', '2026-12-08T10:00:00');

-- [SỬA 1] Minh họa gửi nội bộ theo lớp: fan-out mỗi phụ huynh của lớp Lá 1 nhận 1 dòng riêng,
--         cùng MaDotGui; MaLop/MaKhoi lưu vết phạm vi gửi.
DECLARE @dot UNIQUEIDENTIFIER = NEWID();
INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaNguoiNhan, MaKhoi, MaLop, NgayTao, MaDotGui)
SELECT DISTINCT N'Lớp Lá 1: Chuẩn bị trang phục Giáng sinh',
       N'Phụ huynh vui lòng chuẩn bị cho bé trang phục màu đỏ/trắng vào ngày 24/12/2026.',
       'NoiBo', ph.MaTaiKhoan, l.MaKhoi, l.MaLop, '2026-12-09T16:00:00', @dot
FROM LopHoc l
JOIN TreEm t ON t.MaLopHienTai = l.MaLop AND t.TrangThaiHoc = N'Đang học'
JOIN PhuHuynh ph ON ph.MaPhuHuynh = t.MaPhuHuynh
WHERE l.TenLop = N'Lá 1' AND l.MaNamHoc = @namHoc;

-- ---------------------------------------------------------------- Điểm danh các ngày học 07/09 - 09/12/2026
-- Thứ 2 - thứ 6 từ tuần học đầu tiên (đủ tháng 9, 10, 11 để có hóa đơn đã chốt sổ). Phần lớn có mặt; vài trẻ vắng
-- (theo công thức cố định để lần nào chạy cũng ra cùng dữ liệu).
-- Giáo viên chủ nhiệm là người cập nhật. Vắng thì không ăn bán trú (căn cứ tính tiền ăn khi chốt sổ).
INSERT INTO DiemDanh (MaTre, MaLop, NgayDiemDanh, TrangThai, GioDen, GioVe, NguoiDon, CoAnBanTru, NguoiCapNhat)
SELECT t.MaTre, t.MaLopHienTai, n.Ngay, x.TrangThai,
       CASE WHEN x.TrangThai = N'Có mặt' THEN DATEADD(MINUTE, (t.MaTre * 7 + DAY(n.Ngay) * 3) % 55, CAST('07:00' AS TIME)) END,
       CASE WHEN x.TrangThai = N'Có mặt' THEN DATEADD(MINUTE, (t.MaTre * 11 + DAY(n.Ngay) * 5) % 70, CAST('16:20' AS TIME)) END,
       CASE WHEN x.TrangThai = N'Có mặt' THEN ph.HoTen + N' (' + ph.QuanHeVoiTre + N')' END,
       CASE WHEN x.TrangThai = N'Có mặt' THEN 1 ELSE 0 END,
       pc.MaGiaoVien
FROM TreEm t
JOIN PhuHuynh ph ON ph.MaPhuHuynh = t.MaPhuHuynh
JOIN PhanCongGiangDay pc ON pc.MaLop = t.MaLopHienTai AND pc.VaiTroLop = N'Giáo viên chủ nhiệm'
CROSS JOIN (SELECT TOP (94) DATEADD(DAY, ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) - 1, CAST('2026-09-07' AS DATE)) AS Ngay
            FROM sys.all_objects) n
-- 1900-01-01 là thứ 2: DATEDIFF(...) % 7 < 5 <=> thứ 2 - thứ 6 (không phụ thuộc SET DATEFIRST)
CROSS APPLY (SELECT CASE
                 WHEN (t.MaTre * 3 + DAY(n.Ngay)) % 19 = 0 THEN N'Vắng có phép'
                 WHEN (t.MaTre * 5 + DAY(n.Ngay)) % 23 = 0 THEN N'Vắng không phép'
                 ELSE N'Có mặt' END AS TrangThai) x
WHERE t.TrangThaiHoc = N'Đang học' AND DATEDIFF(DAY, '19000101', n.Ngay) % 7 < 5;

-- Sổ liên lạc 07-09/12/2026 cho các trẻ có mặt (ngày 7). Album để trống: ảnh do giáo viên tải lên khi chạy thử.
INSERT INTO SoLienLacNgay (MaTre, NgayGhiNhan, TinhTrangAn, TinhTrangNgu, TinhTrangVeSinh, NhanXetGiaoVien, PhanHoiPhuHuynh, MaGiaoVien)
SELECT d.MaTre, d.NgayDiemDanh,
       CHOOSE(1 + (d.MaTre + DAY(d.NgayDiemDanh)) % 4, N'Ăn hết suất', N'Ăn hết suất', N'Ăn được một nửa', N'Ăn ít, cô động viên thêm'),
       CHOOSE(1 + (d.MaTre * 2 + DAY(d.NgayDiemDanh)) % 3, N'Ngủ ngon', N'Ngủ ngon', N'Ngủ ít'),
       CHOOSE(1 + (d.MaTre * 3 + DAY(d.NgayDiemDanh)) % 5, N'Bình thường', N'Bình thường', N'Bình thường', N'Bình thường', N'Đi vệ sinh 2 lần'),
       CHOOSE(1 + (d.MaTre + DAY(d.NgayDiemDanh) * 2) % 5,
              N'Hôm nay bé tham gia hoạt động vẽ tranh rất hào hứng.',
              N'Bé chơi ngoan với các bạn, biết chia sẻ đồ chơi.',
              N'Bé hát được bài hát mới của lớp, mạnh dạn phát biểu.',
              N'Bé hơi mệt buổi chiều, phụ huynh để ý giúp cô nhé.',
              N'Bé tự xúc cơm và cất dọn đồ dùng gọn gàng.'),
       CASE WHEN (d.MaTre + DAY(d.NgayDiemDanh)) % 6 = 0 THEN N'Cảm ơn cô, tối nay gia đình sẽ cho bé ngủ sớm.' END,
       d.NguoiCapNhat
FROM DiemDanh d
WHERE d.TrangThai = N'Có mặt' AND d.NgayDiemDanh BETWEEN '2026-12-07' AND '2026-12-09';


-- ---------------------------------------------------------------- Sức khỏe định kỳ: 3 đợt đo (tháng 9, 10, 11/2026)
-- Chiều cao theo tháng tuổi (gần đúng), cân nặng suy từ BMI mục tiêu 14,3 - 16,3 (bình thường);
-- bé Hưng (i=5) thừa cân, bé Khánh Vy (i=20) gầy để minh họa đánh giá. Ngưỡng đánh giá khớp DanhGiaBmi.java.
DECLARE @dotDo TABLE (k INT, Ngay DATE);
INSERT INTO @dotDo VALUES (1, '2026-09-14'), (2, '2026-10-12'), (3, '2026-11-16');

WITH x AS (
    SELECT te.MaTre, d.Ngay, d.k, t.i, pc.MaGiaoVien,
           DATEDIFF(MONTH, te.NgaySinh, d.Ngay) - CASE WHEN DAY(te.NgaySinh) > DAY(d.Ngay) THEN 1 ELSE 0 END AS Thang
    FROM @tre t
    JOIN TreEm te ON te.MaHocSinh = 'HS2026' + FORMAT(t.i, '000')
    JOIN PhanCongGiangDay pc ON pc.MaLop = te.MaLopHienTai AND pc.VaiTroLop = N'Giáo viên chủ nhiệm'
    CROSS JOIN @dotDo d
), y AS (
    SELECT *, CAST(ROUND(CASE WHEN Thang < 24 THEN 75 + 1.0 * (Thang - 12) ELSE 87 + 0.62 * (Thang - 24) END
                         + ((i % 5) - 2) * 1.5, 1) AS DECIMAL(5,1)) AS Cao,
           CASE i WHEN 5 THEN 18.2 WHEN 20 THEN 12.8 ELSE 15.3 + ((i % 5) - 2) * 0.5 END + (k - 2) * 0.1 AS BmiMucTieu
    FROM x
), z AS (
    SELECT *, CAST(ROUND(BmiMucTieu * POWER(Cao / 100.0, 2), 1) AS DECIMAL(5,1)) AS Nang FROM y
), w AS (
    SELECT *, CAST(ROUND(Nang / POWER(Cao / 100.0, 2), 2) AS DECIMAL(4,2)) AS Bmi FROM z
)
INSERT INTO SucKhoeDinhKy (MaTre, NgayDo, ChieuCaoCm, CanNangKg, ChiSoBMI, DanhGiaTheChat, MaGiaoVien)
SELECT MaTre, Ngay, Cao, Nang, Bmi,
       CASE WHEN Thang < 24 THEN NULL
            WHEN Bmi < 13 THEN N'Gầy (BMI thấp)'
            WHEN Bmi < 17.5 THEN N'Bình thường'
            WHEN Bmi < 19 THEN N'Thừa cân'
            ELSE N'Béo phì' END,
       MaGiaoVien
FROM w;

-- ---------------------------------------------------------------- Học phí tháng 9, 10, 11/2026 (đã chốt sổ)
-- Tính giống HocPhiService.chotSo: mỗi (trẻ, lớp) có điểm danh trong tháng -> 1 hóa đơn; tiền ăn = số ngày
-- CoAnBanTru x đơn giá; mỗi khoản cố định tính 1 lần; hạn nộp ngày 10 tháng sau. Bấm "chốt sổ" lại các tháng này
-- trong app ra cùng số tiền. Tháng 12 để dành chốt sổ trực tiếp khi demo.
-- Trạng thái minh họa: tháng 9 thu đủ; tháng 10 còn 2 hóa đơn quá hạn; tháng 11 thu khoảng 1/3,
-- bé Phạm Minh Anh (HS2026003) có biên lai chuyển khoản đang chờ admin xác nhận.
-- Ảnh biên lai demo là file tĩnh của frontend: frontend/public/demo/bien-lai-mau.svg.
DECLARE @admin INT = (SELECT MaTaiKhoan FROM TaiKhoan WHERE TenDangNhap = 'admin');
DECLARE @tienAn DECIMAL(18,2) = (SELECT SUM(DonGia) FROM DanhMucKhoanThu WHERE DangApDung = 1 AND LoaiTinhPhi = 'TheoNgayAn');
DECLARE @coDinh DECIMAL(18,2) = (SELECT SUM(DonGia) FROM DanhMucKhoanThu WHERE DangApDung = 1 AND LoaiTinhPhi = 'CoDinhThang');
DECLARE @anhDemo NVARCHAR(500) = N'/demo/bien-lai-mau.svg';

INSERT INTO HoaDonHocPhi (MaTre, MaLop, Thang, Nam, SoNgayAnThucTe, TongTien, HanThanhToan)
SELECT MaTre, MaLop, Thang, Nam, SoNgayAn, SoNgayAn * @tienAn + @coDinh,
       DATEADD(DAY, 9, DATEADD(MONTH, 1, DATEFROMPARTS(Nam, Thang, 1)))
FROM (SELECT MaTre, MaLop, YEAR(NgayDiemDanh) AS Nam, MONTH(NgayDiemDanh) AS Thang,
             SUM(CAST(CoAnBanTru AS INT)) AS SoNgayAn
      FROM DiemDanh WHERE NgayDiemDanh BETWEEN '2026-09-01' AND '2026-11-30'
      GROUP BY MaTre, MaLop, YEAR(NgayDiemDanh), MONTH(NgayDiemDanh)) x;

INSERT INTO ChiTietHoaDon (MaHoaDon, MaKhoanThu, SoLuong, DonGiaApDung, ThanhTien)
SELECT h.MaHoaDon, k.MaKhoanThu, s.SoLuong, k.DonGia, s.SoLuong * k.DonGia
FROM HoaDonHocPhi h
CROSS JOIN DanhMucKhoanThu k
CROSS APPLY (SELECT CASE WHEN k.LoaiTinhPhi = 'TheoNgayAn' THEN h.SoNgayAnThucTe ELSE 1 END AS SoLuong) s
WHERE k.DangApDung = 1 AND h.Nam = 2026 AND h.Thang BETWEEN 9 AND 11;

-- Đã thanh toán: ngày trả rải trong 10 ngày đầu tháng sau (tháng 11: 01-08/12, trước "hôm nay" của demo)
UPDATE h SET TrangThaiThanhToan = N'Đã thanh toán',
             NgayThanhToan = DATEADD(MINUTE, 8 * 60 + (h.MaTre * 37) % 540,
                                     CAST(DATEADD(DAY, h.MaTre % CASE WHEN h.Thang = 11 THEN 8 ELSE 9 END,
                                                  DATEADD(MONTH, 1, DATEFROMPARTS(h.Nam, h.Thang, 1))) AS DATETIME2))
FROM HoaDonHocPhi h JOIN TreEm t ON t.MaTre = h.MaTre
WHERE h.Nam = 2026 AND (h.Thang = 9
   OR (h.Thang = 10 AND t.MaHocSinh NOT IN ('HS2026012', 'HS2026026'))
   OR (h.Thang = 11 AND h.MaTre % 3 = 0 AND t.MaHocSinh <> 'HS2026003'));

-- Mỗi hóa đơn đã trả có đúng 1 giao dịch "Đã xác nhận": chuyển khoản (có ảnh) hoặc tiền mặt
INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien, AnhMinhChung, TrangThaiGiaoDich, ThoiGianTao,
                               NguoiXacNhan, ThoiGianXacNhan)
SELECT h.MaHoaDon, p.PhuongThuc, h.TongTien, CASE WHEN p.PhuongThuc = 'ChuyenKhoan' THEN @anhDemo END,
       N'Đã xác nhận', CASE WHEN p.PhuongThuc = 'ChuyenKhoan' THEN DATEADD(HOUR, -3, h.NgayThanhToan) ELSE h.NgayThanhToan END,
       @admin, h.NgayThanhToan
FROM HoaDonHocPhi h
CROSS APPLY (SELECT CASE WHEN h.MaTre % 4 = 0 THEN 'TienMat' ELSE 'ChuyenKhoan' END AS PhuongThuc) p
WHERE h.TrangThaiThanhToan = N'Đã thanh toán' AND h.Nam = 2026;

-- Biên lai đang chờ xác nhận (admin demo bấm duyệt / từ chối)
UPDATE h SET TrangThaiThanhToan = N'Chờ xác nhận'
FROM HoaDonHocPhi h JOIN TreEm t ON t.MaTre = h.MaTre
WHERE t.MaHocSinh = 'HS2026003' AND h.Thang = 11 AND h.Nam = 2026;

INSERT INTO GiaoDichThanhToan (MaHoaDon, PhuongThuc, SoTien, AnhMinhChung, GhiChu, ThoiGianTao)
SELECT h.MaHoaDon, 'ChuyenKhoan', h.TongTien, @anhDemo, N'Đã chuyển khoản qua ứng dụng ngân hàng', '2026-12-09T20:15:00'
FROM HoaDonHocPhi h JOIN TreEm t ON t.MaTre = h.MaTre
WHERE t.MaHocSinh = 'HS2026003' AND h.Thang = 11 AND h.Nam = 2026;

-- Thông báo học phí tháng 11 (giống nội dung app gửi khi chốt sổ / xác nhận); 1 đợt gửi mỗi lớp
DECLARE @dotLop TABLE (MaLop INT, Dot UNIQUEIDENTIFIER);
INSERT INTO @dotLop SELECT MaLop, NEWID() FROM LopHoc WHERE MaNamHoc = @namHoc;

INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaNguoiNhan, MaKhoi, MaLop, DaDoc, NgayTao, MaDotGui)
SELECT N'Học phí tháng 11/2026 của bé ' + t.HoTen,
       N'Lớp ' + l.TenLop + N': ' + FORMAT(h.TongTien, '#,##0', 'de-DE') + N' đ (' + CAST(h.SoNgayAnThucTe AS NVARCHAR(5))
         + N' ngày ăn), hạn nộp ' + FORMAT(h.HanThanhToan, 'dd/MM/yyyy') + N'. Xem chi tiết trong mục Học phí.',
       'HocPhi', ph.MaTaiKhoan, l.MaKhoi, l.MaLop,
       CASE WHEN h.TrangThaiThanhToan = N'Chưa thanh toán' THEN 0 ELSE 1 END, '2026-12-01T08:00:00', dl.Dot
FROM HoaDonHocPhi h
JOIN TreEm t ON t.MaTre = h.MaTre
JOIN PhuHuynh ph ON ph.MaPhuHuynh = t.MaPhuHuynh
JOIN LopHoc l ON l.MaLop = h.MaLop
JOIN @dotLop dl ON dl.MaLop = l.MaLop
WHERE h.Thang = 11 AND h.Nam = 2026;

INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaNguoiNhan, MaKhoi, MaLop, DaDoc, NgayTao, MaDotGui)
SELECT N'Đã nhận học phí tháng 11/2026 của bé ' + t.HoTen,
       N'Nhà trường đã xác nhận ' + FORMAT(h.TongTien, '#,##0', 'de-DE') + N' đ ('
         + CASE g.PhuongThuc WHEN 'TienMat' THEN N'tiền mặt' ELSE N'chuyển khoản' END
         + N'). Tải biên lai điện tử trong mục Học phí.',
       'HocPhi', ph.MaTaiKhoan, l.MaKhoi, l.MaLop, 0, h.NgayThanhToan, NEWID()
FROM HoaDonHocPhi h
JOIN GiaoDichThanhToan g ON g.MaHoaDon = h.MaHoaDon AND g.TrangThaiGiaoDich = N'Đã xác nhận'
JOIN TreEm t ON t.MaTre = h.MaTre
JOIN PhuHuynh ph ON ph.MaPhuHuynh = t.MaPhuHuynh
JOIN LopHoc l ON l.MaLop = h.MaLop
WHERE h.Thang = 11 AND h.Nam = 2026;

INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaNguoiNhan, MaKhoi, MaLop, NgayTao, MaDotGui)
SELECT N'Biên lai học phí chờ xác nhận: ' + t.HoTen,
       N'Lớp ' + l.TenLop + N', tháng 11/2026: ' + FORMAT(h.TongTien, '#,##0', 'de-DE') + N' đ. Phụ huynh ' + ph.HoTen
         + N' đã gửi ảnh chuyển khoản, vui lòng đối chiếu trong mục Học phí.',
       'HocPhi', @admin, l.MaKhoi, l.MaLop, '2026-12-09T20:15:00', NEWID()
FROM HoaDonHocPhi h
JOIN TreEm t ON t.MaTre = h.MaTre
JOIN PhuHuynh ph ON ph.MaPhuHuynh = t.MaPhuHuynh
JOIN LopHoc l ON l.MaLop = h.MaLop
WHERE t.MaHocSinh = 'HS2026003' AND h.Thang = 11 AND h.Nam = 2026;

-- ---------------------------------------------------------------- Đơn từ đang chờ (để demo duyệt / cho uống)
-- Lá 1 (gv01): 1 đơn xin nghỉ tuần sau chờ duyệt, 1 đơn dặn thuốc ngày 10/12 chưa cho uống.
INSERT INTO DonXinNghi (MaTre, MaPhuHuynh, TuNgay, DenNgay, LyDo, NgayGui)
SELECT MaTre, MaPhuHuynh, '2026-12-14', '2026-12-15', N'Gia đình về quê dự đám cưới, bé đi cùng bố mẹ.',
       '2026-12-09T20:30:00'
FROM TreEm WHERE MaHocSinh = 'HS2026002';

INSERT INTO DonDanThuoc (MaTre, MaPhuHuynh, NgayApDung, ChiTietThuoc)
SELECT MaTre, MaPhuHuynh, '2026-12-10', N'Siro ho Prospan 5 ml sau bữa trưa, lắc đều trước khi uống. Bé đang ho nhẹ.'
FROM TreEm WHERE MaHocSinh = 'HS2026006';

INSERT INTO ThongBao (TieuDe, NoiDung, LoaiThongBao, MaNguoiNhan, MaKhoi, MaLop, NgayTao, MaDotGui)
SELECT x.TieuDe, x.NoiDung, x.Loai, tk.MaTaiKhoan, l.MaKhoi, l.MaLop, x.NgayTao, NEWID()
FROM (VALUES
      (N'Đơn xin nghỉ: Lê Gia Bảo', N'Phụ huynh xin cho bé Lê Gia Bảo nghỉ từ 14/12 đến 15/12/2026. Lý do: Gia đình về quê dự đám cưới, bé đi cùng bố mẹ.',
       'NoiBo', CAST('2026-12-09T20:30:00' AS DATETIME2)),
      (N'Dặn thuốc: Bùi Thảo Vy', N'Ngày 10/12/2026: Siro ho Prospan 5 ml sau bữa trưa, lắc đều trước khi uống. Bé đang ho nhẹ.',
       'DanThuoc', CAST('2026-12-10T06:45:00' AS DATETIME2))) x(TieuDe, NoiDung, Loai, NgayTao)
JOIN LopHoc l ON l.TenLop = N'Lá 1' AND l.MaNamHoc = @namHoc
JOIN PhanCongGiangDay pc ON pc.MaLop = l.MaLop
JOIN GiaoVien g ON g.MaGiaoVien = pc.MaGiaoVien
JOIN TaiKhoan tk ON tk.MaTaiKhoan = g.MaTaiKhoan;

COMMIT;
GO

SELECT 'TaiKhoan' AS Bang, COUNT(*) AS SoDong FROM TaiKhoan
UNION ALL SELECT 'GiaoVien', COUNT(*) FROM GiaoVien
UNION ALL SELECT 'PhuHuynh', COUNT(*) FROM PhuHuynh
UNION ALL SELECT 'LopHoc', COUNT(*) FROM LopHoc
UNION ALL SELECT 'PhanCongGiangDay', COUNT(*) FROM PhanCongGiangDay
UNION ALL SELECT 'TreEm', COUNT(*) FROM TreEm
UNION ALL SELECT 'ThucDon', COUNT(*) FROM ThucDon
UNION ALL SELECT 'ThongBao', COUNT(*) FROM ThongBao
UNION ALL SELECT 'DiemDanh', COUNT(*) FROM DiemDanh
UNION ALL SELECT 'SoLienLacNgay', COUNT(*) FROM SoLienLacNgay
UNION ALL SELECT 'SucKhoeDinhKy', COUNT(*) FROM SucKhoeDinhKy
UNION ALL SELECT 'HoaDonHocPhi', COUNT(*) FROM HoaDonHocPhi
UNION ALL SELECT 'GiaoDichThanhToan', COUNT(*) FROM GiaoDichThanhToan
UNION ALL SELECT 'DonXinNghi', COUNT(*) FROM DonXinNghi;
GO
