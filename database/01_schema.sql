-- ============================================================================
-- HỆ THỐNG QUẢN LÝ TRƯỜNG MẦM NON TRÊN NỀN TẢNG WEB (PHIÊN BẢN v5.1)
-- Backend: Spring Boot | Frontend: React | Database: Microsoft SQL Server (T-SQL)
-- Số lượng bảng: 20 bảng chuẩn hóa 3NF
--
-- Thay đổi so với v5 (xem docs/THAY_DOI_THIET_KE.md):
--   [SỬA 1] ThongBao: phát tán (fan-out) mỗi người nhận 1 dòng -> DaDoc đúng theo từng người.
--           + cột MaDotGui gom các dòng của cùng 1 lần gửi, + CHECK phạm vi người nhận.
--   [SỬA 2] Chống duyệt trùng học phí ở mức CSDL: filtered UNIQUE index trên
--           GiaoDichThanhToan + CHECK nhất quán trạng thái/ngày thanh toán,
--           + cột ThoiGianXacNhan để lưu vết người duyệt đầy đủ.
--   [SỬA 3] TaiKhoan.SoDienThoai UNIQUE (vì hệ thống cho đăng nhập bằng SĐT).
--
-- Chạy:  sqlcmd -S localhost -E -f 65001 -i 01_schema.sql
-- (Script xóa và tạo lại CSDL QuanLyTruongMamNonWeb.)
-- ============================================================================
-- Filtered index bắt buộc QUOTED_IDENTIFIER/ANSI_NULLS = ON (sqlcmd mặc định OFF)
SET QUOTED_IDENTIFIER ON;
SET ANSI_NULLS ON;
GO
USE master;
GO
IF DB_ID(N'QuanLyTruongMamNonWeb') IS NOT NULL
BEGIN
    ALTER DATABASE QuanLyTruongMamNonWeb SET SINGLE_USER WITH ROLLBACK IMMEDIATE;
    DROP DATABASE QuanLyTruongMamNonWeb;
END
GO
CREATE DATABASE QuanLyTruongMamNonWeb COLLATE Vietnamese_CI_AS;
GO
USE QuanLyTruongMamNonWeb;
GO

-- ============================================================================
-- NHÓM 1: TÀI KHOẢN & PHÂN QUYỀN (AUTH & RBAC)
-- ============================================================================
CREATE TABLE VaiTro (
    MaVaiTro INT IDENTITY(1,1) PRIMARY KEY,
    TenVaiTro NVARCHAR(50) NOT NULL UNIQUE,
    MoTa NVARCHAR(255) NULL
);
GO

CREATE TABLE TaiKhoan (
    MaTaiKhoan INT IDENTITY(1,1) PRIMARY KEY,
    TenDangNhap VARCHAR(50) NOT NULL UNIQUE,
    MatKhauHash VARCHAR(255) NOT NULL,
    Email VARCHAR(100) NULL,
    SoDienThoai VARCHAR(15) NOT NULL,
    AnhDaiDien NVARCHAR(500) NULL,
    MaVaiTro INT NOT NULL,
    RefreshToken VARCHAR(500) NULL,
    TrangThai BIT NOT NULL DEFAULT 1,
    NgayTao DATETIME2 NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_TaiKhoan_VaiTro FOREIGN KEY (MaVaiTro) REFERENCES VaiTro(MaVaiTro),
    -- [SỬA 3] Đăng nhập bằng SĐT => SĐT phải duy nhất, nếu không sẽ không xác định được tài khoản
    CONSTRAINT UQ_TaiKhoan_SoDienThoai UNIQUE (SoDienThoai)
);
GO
CREATE UNIQUE INDEX UX_TaiKhoan_Email ON TaiKhoan(Email) WHERE Email IS NOT NULL;
GO

-- ============================================================================
-- NHÓM 2: NHÂN SỰ, LỚP HỌC & HỒ SƠ TRẺ
-- ============================================================================
CREATE TABLE GiaoVien (
    MaGiaoVien INT IDENTITY(1,1) PRIMARY KEY,
    MaTaiKhoan INT NOT NULL UNIQUE,
    HoTen NVARCHAR(100) NOT NULL,
    NgaySinh DATE NOT NULL,
    GioiTinh NVARCHAR(10) NOT NULL CHECK (GioiTinh IN (N'Nam', N'Nữ')),
    ChuyenMon NVARCHAR(100) NULL,
    NgayVaoLam DATE NOT NULL,
    CONSTRAINT FK_GiaoVien_TaiKhoan FOREIGN KEY (MaTaiKhoan) REFERENCES TaiKhoan(MaTaiKhoan)
);
GO

CREATE TABLE PhuHuynh (
    MaPhuHuynh INT IDENTITY(1,1) PRIMARY KEY,
    MaTaiKhoan INT NOT NULL UNIQUE,
    HoTen NVARCHAR(100) NOT NULL,
    QuanHeVoiTre NVARCHAR(30) NOT NULL,
    NgheNghiep NVARCHAR(100) NULL,
    DiaChi NVARCHAR(255) NOT NULL,
    CONSTRAINT FK_PhuHuynh_TaiKhoan FOREIGN KEY (MaTaiKhoan) REFERENCES TaiKhoan(MaTaiKhoan)
);
GO

CREATE TABLE NamHoc (
    MaNamHoc INT IDENTITY(1,1) PRIMARY KEY,
    TenNamHoc NVARCHAR(20) NOT NULL UNIQUE,
    NgayBatDau DATE NOT NULL,
    NgayKetThuc DATE NOT NULL,
    DangHienHanh BIT NOT NULL DEFAULT 0,
    CONSTRAINT CK_NamHoc_Ngay CHECK (NgayKetThuc > NgayBatDau)
);
GO
-- Chỉ được có tối đa 01 năm học đang hiện hành
CREATE UNIQUE INDEX UX_NamHoc_HienHanh ON NamHoc(DangHienHanh) WHERE DangHienHanh = 1;
GO

CREATE TABLE KhoiLop (
    MaKhoi INT IDENTITY(1,1) PRIMARY KEY,
    TenKhoi NVARCHAR(50) NOT NULL UNIQUE,
    DoTuoiTu INT NOT NULL CHECK (DoTuoiTu >= 3),
    DoTuoiDen INT NOT NULL CHECK (DoTuoiDen <= 72),
    CONSTRAINT CK_KhoiLop_DoTuoi CHECK (DoTuoiDen >= DoTuoiTu)
);
GO

CREATE TABLE LopHoc (
    MaLop INT IDENTITY(1,1) PRIMARY KEY,
    TenLop NVARCHAR(50) NOT NULL,
    MaKhoi INT NOT NULL,
    MaNamHoc INT NOT NULL,
    SiSoToiDa INT NOT NULL CHECK (SiSoToiDa > 0),
    PhongHoc NVARCHAR(50) NULL,
    CONSTRAINT FK_LopHoc_KhoiLop FOREIGN KEY (MaKhoi) REFERENCES KhoiLop(MaKhoi),
    CONSTRAINT FK_LopHoc_NamHoc FOREIGN KEY (MaNamHoc) REFERENCES NamHoc(MaNamHoc),
    CONSTRAINT UQ_LopHoc_Ten_NamHoc UNIQUE (TenLop, MaNamHoc)
);
GO

CREATE TABLE PhanCongGiangDay (
    MaPhanCong INT IDENTITY(1,1) PRIMARY KEY,
    MaLop INT NOT NULL,
    MaGiaoVien INT NOT NULL,
    VaiTroLop NVARCHAR(50) NOT NULL
        CHECK (VaiTroLop IN (N'Giáo viên chủ nhiệm', N'Giáo viên phụ')),
    CONSTRAINT FK_PhanCong_LopHoc FOREIGN KEY (MaLop) REFERENCES LopHoc(MaLop),
    CONSTRAINT FK_PhanCong_GiaoVien FOREIGN KEY (MaGiaoVien) REFERENCES GiaoVien(MaGiaoVien),
    CONSTRAINT UQ_PhanCong_Lop_GV UNIQUE (MaLop, MaGiaoVien)
);
GO
-- Mỗi lớp chỉ có 01 giáo viên chủ nhiệm
CREATE UNIQUE INDEX UX_PhanCong_ChuNhiem ON PhanCongGiangDay(MaLop) WHERE VaiTroLop = N'Giáo viên chủ nhiệm';
GO
CREATE INDEX IX_PhanCong_GiaoVien ON PhanCongGiangDay(MaGiaoVien, MaLop);
GO

CREATE TABLE TreEm (
    MaTre INT IDENTITY(1,1) PRIMARY KEY,
    MaHocSinh VARCHAR(20) NOT NULL UNIQUE,
    HoTen NVARCHAR(100) NOT NULL,
    BiDanh NVARCHAR(50) NULL,
    NgaySinh DATE NOT NULL,
    GioiTinh NVARCHAR(10) NOT NULL CHECK (GioiTinh IN (N'Nam', N'Nữ')),
    AnhDaiDien NVARCHAR(500) NULL,
    TienSuDiUng NVARCHAR(500) NULL,
    NguoiDuaDonChoPhep NVARCHAR(500) NULL,
    MaPhuHuynh INT NOT NULL,
    MaLopHienTai INT NOT NULL,
    TrangThaiHoc NVARCHAR(30) NOT NULL DEFAULT N'Đang học'
        CHECK (TrangThaiHoc IN (N'Đang học', N'Bảo lưu', N'Đã tốt nghiệp')),
    CONSTRAINT FK_TreEm_PhuHuynh FOREIGN KEY (MaPhuHuynh) REFERENCES PhuHuynh(MaPhuHuynh),
    CONSTRAINT FK_TreEm_LopHoc FOREIGN KEY (MaLopHienTai) REFERENCES LopHoc(MaLop)
);
GO
CREATE INDEX IX_TreEm_PhuHuynh ON TreEm(MaPhuHuynh);
CREATE INDEX IX_TreEm_Lop ON TreEm(MaLopHienTai, TrangThaiHoc);
GO

-- ============================================================================
-- NHÓM 3: ĐIỂM DANH, SỔ LIÊN LẠC & ĐƠN TỪ
-- ============================================================================
CREATE TABLE DiemDanh (
    MaDiemDanh INT IDENTITY(1,1) PRIMARY KEY,
    MaTre INT NOT NULL,
    MaLop INT NOT NULL,
    NgayDiemDanh DATE NOT NULL,
    TrangThai NVARCHAR(30) NOT NULL
        CHECK (TrangThai IN (N'Có mặt', N'Vắng có phép', N'Vắng không phép')),
    GioDen TIME NULL,
    GioVe TIME NULL,
    NguoiDon NVARCHAR(100) NULL,
    CoAnBanTru BIT NOT NULL DEFAULT 1,
    NguoiCapNhat INT NOT NULL,
    CONSTRAINT FK_DiemDanh_TreEm FOREIGN KEY (MaTre) REFERENCES TreEm(MaTre),
    CONSTRAINT FK_DiemDanh_LopHoc FOREIGN KEY (MaLop) REFERENCES LopHoc(MaLop),
    CONSTRAINT FK_DiemDanh_GiaoVien FOREIGN KEY (NguoiCapNhat) REFERENCES GiaoVien(MaGiaoVien),
    CONSTRAINT UQ_DiemDanh_Tre_Ngay UNIQUE (MaTre, NgayDiemDanh)
);
GO
CREATE INDEX IX_DiemDanh_Lop_Ngay ON DiemDanh(MaLop, NgayDiemDanh);
GO

CREATE TABLE SoLienLacNgay (
    MaNhatKy INT IDENTITY(1,1) PRIMARY KEY,
    MaTre INT NOT NULL,
    NgayGhiNhan DATE NOT NULL,
    TinhTrangAn NVARCHAR(100) NULL,
    TinhTrangNgu NVARCHAR(100) NULL,
    TinhTrangVeSinh NVARCHAR(100) NULL,
    NhanXetGiaoVien NVARCHAR(1000) NULL,
    PhanHoiPhuHuynh NVARCHAR(500) NULL,
    AlbumAnhJson NVARCHAR(MAX) NULL,
    MaGiaoVien INT NOT NULL,
    CONSTRAINT FK_SoLienLac_TreEm FOREIGN KEY (MaTre) REFERENCES TreEm(MaTre),
    CONSTRAINT FK_SoLienLac_GiaoVien FOREIGN KEY (MaGiaoVien) REFERENCES GiaoVien(MaGiaoVien),
    CONSTRAINT UQ_SoLienLac_Tre_Ngay UNIQUE (MaTre, NgayGhiNhan),
    CONSTRAINT CK_SoLienLac_AlbumJson CHECK (AlbumAnhJson IS NULL OR ISJSON(AlbumAnhJson) = 1)
);
GO

CREATE TABLE DonXinNghi (
    MaDonNghi INT IDENTITY(1,1) PRIMARY KEY,
    MaTre INT NOT NULL,
    MaPhuHuynh INT NOT NULL,
    TuNgay DATE NOT NULL,
    DenNgay DATE NOT NULL,
    LyDo NVARCHAR(500) NOT NULL,
    TrangThaiDuyet NVARCHAR(30) NOT NULL DEFAULT N'Chờ duyệt'
        CHECK (TrangThaiDuyet IN (N'Chờ duyệt', N'Đã xác nhận', N'Từ chối')),
    NgayGui DATETIME2 NOT NULL DEFAULT GETDATE(),
    CONSTRAINT FK_DonXinNghi_TreEm FOREIGN KEY (MaTre) REFERENCES TreEm(MaTre),
    CONSTRAINT FK_DonXinNghi_PhuHuynh FOREIGN KEY (MaPhuHuynh) REFERENCES PhuHuynh(MaPhuHuynh),
    CONSTRAINT CK_DonXinNghi_Ngay CHECK (DenNgay >= TuNgay)
);
GO

CREATE TABLE DonDanThuoc (
    MaDonThuoc INT IDENTITY(1,1) PRIMARY KEY,
    MaTre INT NOT NULL,
    MaPhuHuynh INT NOT NULL,
    NgayApDung DATE NOT NULL,
    ChiTietThuoc NVARCHAR(1000) NOT NULL,
    AnhDonThuoc NVARCHAR(500) NULL,
    TrangThaiUong NVARCHAR(30) NOT NULL DEFAULT N'Chưa uống'
        CHECK (TrangThaiUong IN (N'Chưa uống', N'Đã cho uống')),
    ThoiGianChoUong DATETIME2 NULL,
    MaGiaoVienXacNhan INT NULL,
    CONSTRAINT FK_DonDanThuoc_TreEm FOREIGN KEY (MaTre) REFERENCES TreEm(MaTre),
    CONSTRAINT FK_DonDanThuoc_PhuHuynh FOREIGN KEY (MaPhuHuynh) REFERENCES PhuHuynh(MaPhuHuynh),
    CONSTRAINT FK_DonDanThuoc_GiaoVien FOREIGN KEY (MaGiaoVienXacNhan) REFERENCES GiaoVien(MaGiaoVien),
    -- Đã cho uống thì bắt buộc có thời điểm + giáo viên xác nhận
    CONSTRAINT CK_DonDanThuoc_XacNhan CHECK (
        (TrangThaiUong = N'Chưa uống'   AND ThoiGianChoUong IS NULL     AND MaGiaoVienXacNhan IS NULL) OR
        (TrangThaiUong = N'Đã cho uống' AND ThoiGianChoUong IS NOT NULL AND MaGiaoVienXacNhan IS NOT NULL))
);
GO

-- ============================================================================
-- NHÓM 4: DINH DƯỠNG & SỨC KHỎE ĐỊNH KỲ
-- ============================================================================
CREATE TABLE ThucDon (
    MaThucDon INT IDENTITY(1,1) PRIMARY KEY,
    NgayApDung DATE NOT NULL,
    MaKhoi INT NOT NULL,
    BuaSang NVARCHAR(255) NOT NULL,
    BuaTrua NVARCHAR(255) NOT NULL,
    BuaXe NVARCHAR(255) NOT NULL,
    TongCalo INT NULL CHECK (TongCalo IS NULL OR TongCalo > 0),
    GhiChu NVARCHAR(255) NULL,
    CONSTRAINT FK_ThucDon_KhoiLop FOREIGN KEY (MaKhoi) REFERENCES KhoiLop(MaKhoi),
    CONSTRAINT UQ_ThucDon_Ngay_Khoi UNIQUE (NgayApDung, MaKhoi)
);
GO

CREATE TABLE SucKhoeDinhKy (
    MaSucKhoe INT IDENTITY(1,1) PRIMARY KEY,
    MaTre INT NOT NULL,
    NgayDo DATE NOT NULL,
    ChieuCaoCm DECIMAL(5,2) NOT NULL CHECK (ChieuCaoCm > 0),
    CanNangKg DECIMAL(5,2) NOT NULL CHECK (CanNangKg > 0),
    ChiSoBMI DECIMAL(4,2) NULL,
    DanhGiaTheChat NVARCHAR(100) NULL,
    MaGiaoVien INT NOT NULL,
    CONSTRAINT FK_SucKhoe_TreEm FOREIGN KEY (MaTre) REFERENCES TreEm(MaTre),
    CONSTRAINT FK_SucKhoe_GiaoVien FOREIGN KEY (MaGiaoVien) REFERENCES GiaoVien(MaGiaoVien),
    CONSTRAINT UQ_SucKhoe_Tre_Ngay UNIQUE (MaTre, NgayDo)
);
GO

-- ============================================================================
-- NHÓM 5: HỌC PHÍ, THANH TOÁN ĐƠN GIẢN & THÔNG BÁO
-- ============================================================================
CREATE TABLE DanhMucKhoanThu (
    MaKhoanThu INT IDENTITY(1,1) PRIMARY KEY,
    TenKhoanThu NVARCHAR(100) NOT NULL,
    LoaiTinhPhi NVARCHAR(30) NOT NULL CHECK (LoaiTinhPhi IN ('CoDinhThang', 'TheoNgayAn')),
    DonGia DECIMAL(18,2) NOT NULL CHECK (DonGia >= 0),
    DangApDung BIT NOT NULL DEFAULT 1
);
GO

CREATE TABLE HoaDonHocPhi (
    MaHoaDon INT IDENTITY(1,1) PRIMARY KEY,
    MaTre INT NOT NULL,
    MaLop INT NOT NULL,
    Thang INT NOT NULL CHECK (Thang BETWEEN 1 AND 12),
    Nam INT NOT NULL CHECK (Nam >= 2020),
    SoNgayAnThucTe INT NOT NULL DEFAULT 0 CHECK (SoNgayAnThucTe >= 0),
    TongTien DECIMAL(18,2) NOT NULL CHECK (TongTien >= 0),
    TrangThaiThanhToan NVARCHAR(30) NOT NULL DEFAULT N'Chưa thanh toán'
        CHECK (TrangThaiThanhToan IN (N'Chưa thanh toán', N'Chờ xác nhận', N'Đã thanh toán')),
    HanThanhToan DATE NOT NULL,
    NgayThanhToan DATETIME2 NULL,
    CONSTRAINT FK_HoaDon_TreEm FOREIGN KEY (MaTre) REFERENCES TreEm(MaTre),
    CONSTRAINT FK_HoaDon_LopHoc FOREIGN KEY (MaLop) REFERENCES LopHoc(MaLop),
    CONSTRAINT UQ_HoaDon_Tre_Lop_Thang_Nam UNIQUE (MaTre, MaLop, Thang, Nam),
    -- [SỬA 2] "Đã thanh toán" <=> có NgayThanhToan (không thể gạch nợ nửa vời)
    CONSTRAINT CK_HoaDon_NgayThanhToan CHECK (
        (TrangThaiThanhToan = N'Đã thanh toán'  AND NgayThanhToan IS NOT NULL) OR
        (TrangThaiThanhToan <> N'Đã thanh toán' AND NgayThanhToan IS NULL))
);
GO
CREATE INDEX IX_HoaDon_TrangThai_HanThanhToan ON HoaDonHocPhi(TrangThaiThanhToan, HanThanhToan);
GO

CREATE TABLE ChiTietHoaDon (
    MaChiTiet INT IDENTITY(1,1) PRIMARY KEY,
    MaHoaDon INT NOT NULL,
    MaKhoanThu INT NOT NULL,
    SoLuong INT NOT NULL CHECK (SoLuong >= 0),
    DonGiaApDung DECIMAL(18,2) NOT NULL CHECK (DonGiaApDung >= 0),
    ThanhTien DECIMAL(18,2) NOT NULL CHECK (ThanhTien >= 0),
    CONSTRAINT FK_ChiTietHD_HoaDon FOREIGN KEY (MaHoaDon) REFERENCES HoaDonHocPhi(MaHoaDon) ON DELETE CASCADE,
    CONSTRAINT FK_ChiTietHD_KhoanThu FOREIGN KEY (MaKhoanThu) REFERENCES DanhMucKhoanThu(MaKhoanThu),
    CONSTRAINT UQ_ChiTietHD_HoaDon_KhoanThu UNIQUE (MaHoaDon, MaKhoanThu),
    CONSTRAINT CK_ChiTietHD_ThanhTien CHECK (ThanhTien = SoLuong * DonGiaApDung)
);
GO

CREATE TABLE GiaoDichThanhToan (
    MaGiaoDich INT IDENTITY(1,1) PRIMARY KEY,
    MaHoaDon INT NOT NULL,
    PhuongThuc NVARCHAR(30) NOT NULL CHECK (PhuongThuc IN ('ChuyenKhoan', 'TienMat')),
    SoTien DECIMAL(18,2) NOT NULL CHECK (SoTien > 0),
    AnhMinhChung NVARCHAR(500) NULL,
    GhiChu NVARCHAR(255) NULL,
    TrangThaiGiaoDich NVARCHAR(30) NOT NULL DEFAULT N'Chờ xác nhận'
        CHECK (TrangThaiGiaoDich IN (N'Chờ xác nhận', N'Đã xác nhận', N'Từ chối')),
    ThoiGianTao DATETIME2 NOT NULL DEFAULT GETDATE(),
    NguoiXacNhan INT NULL,
    ThoiGianXacNhan DATETIME2 NULL,            -- [SỬA 2] thời điểm Admin duyệt / từ chối
    CONSTRAINT FK_GiaoDich_HoaDon FOREIGN KEY (MaHoaDon) REFERENCES HoaDonHocPhi(MaHoaDon),
    CONSTRAINT FK_GiaoDich_NguoiXacNhan FOREIGN KEY (NguoiXacNhan) REFERENCES TaiKhoan(MaTaiKhoan),
    -- [SỬA 2] Đã xử lý (duyệt / từ chối) thì bắt buộc lưu vết người duyệt + thời điểm
    CONSTRAINT CK_GiaoDich_LuuVet CHECK (
        (TrangThaiGiaoDich = N'Chờ xác nhận'  AND NguoiXacNhan IS NULL     AND ThoiGianXacNhan IS NULL) OR
        (TrangThaiGiaoDich <> N'Chờ xác nhận' AND NguoiXacNhan IS NOT NULL AND ThoiGianXacNhan IS NOT NULL)),
    -- Chuyển khoản bắt buộc có ảnh biên lai
    CONSTRAINT CK_GiaoDich_MinhChung CHECK (PhuongThuc = 'TienMat' OR AnhMinhChung IS NOT NULL)
);
GO
-- [SỬA 2] Chốt chặn cuối cùng ở CSDL: mỗi hóa đơn chỉ có tối đa 01 giao dịch "Đã xác nhận"
--         (dù 2 Admin bấm duyệt cùng lúc, lệnh thứ hai sẽ vi phạm index này và bị rollback).
CREATE UNIQUE INDEX UX_GiaoDich_HoaDon_DaXacNhan
    ON GiaoDichThanhToan(MaHoaDon) WHERE TrangThaiGiaoDich = N'Đã xác nhận';
-- Mỗi hóa đơn chỉ có tối đa 01 minh chứng đang chờ duyệt (PH không gửi trùng nhiều lần)
CREATE UNIQUE INDEX UX_GiaoDich_HoaDon_ChoXacNhan
    ON GiaoDichThanhToan(MaHoaDon) WHERE TrangThaiGiaoDich = N'Chờ xác nhận';
GO

CREATE TABLE ThongBao (
    MaThongBao INT IDENTITY(1,1) PRIMARY KEY,
    TieuDe NVARCHAR(200) NOT NULL,
    NoiDung NVARCHAR(MAX) NOT NULL,
    LoaiThongBao NVARCHAR(30) NOT NULL
        CHECK (LoaiThongBao IN ('ChungTruong', 'NoiBo', 'DiemDanh', 'HocPhi', 'DanThuoc')),
    MaNguoiNhan INT NULL,
    MaKhoi INT NULL,
    MaLop INT NULL,
    DaDoc BIT NOT NULL DEFAULT 0,
    NgayTao DATETIME2 NOT NULL DEFAULT GETDATE(),
    MaDotGui UNIQUEIDENTIFIER NULL,           -- [SỬA 1] gom các dòng của cùng 01 lần gửi
    CONSTRAINT FK_ThongBao_TaiKhoan FOREIGN KEY (MaNguoiNhan) REFERENCES TaiKhoan(MaTaiKhoan),
    CONSTRAINT FK_ThongBao_KhoiLop FOREIGN KEY (MaKhoi) REFERENCES KhoiLop(MaKhoi),
    CONSTRAINT FK_ThongBao_LopHoc FOREIGN KEY (MaLop) REFERENCES LopHoc(MaLop),
    -- [SỬA 1] Tin công khai (ChungTruong) không có người nhận; mọi loại khác BẮT BUỘC
    --         phải trỏ tới 01 tài khoản cụ thể => DaDoc là trạng thái đọc của đúng người đó.
    --         MaKhoi/MaLop chỉ còn vai trò lưu vết phạm vi gửi.
    CONSTRAINT CK_ThongBao_NguoiNhan CHECK (
        (LoaiThongBao = 'ChungTruong'  AND MaNguoiNhan IS NULL) OR
        (LoaiThongBao <> 'ChungTruong' AND MaNguoiNhan IS NOT NULL))
);
GO
CREATE INDEX IX_ThongBao_NguoiNhan_DaDoc ON ThongBao(MaNguoiNhan, DaDoc, NgayTao DESC);
CREATE INDEX IX_ThongBao_Loai_NgayTao ON ThongBao(LoaiThongBao, NgayTao DESC);
CREATE INDEX IX_ThongBao_DotGui ON ThongBao(MaDotGui) WHERE MaDotGui IS NOT NULL;
GO

-- ============================================================================
-- DỮ LIỆU DANH MỤC KHỞI TẠO (SEED DATA)
-- ============================================================================
INSERT INTO VaiTro (TenVaiTro, MoTa) VALUES
(N'Admin', N'Ban Giám hiệu / Quản trị viên toàn hệ thống'),
(N'GiaoVien', N'Giáo viên phụ trách lớp học'),
(N'PhuHuynh', N'Phụ huynh học sinh');

INSERT INTO KhoiLop (TenKhoi, DoTuoiTu, DoTuoiDen) VALUES
(N'Nhà trẻ', 12, 35),
(N'Khối Mầm', 36, 47),
(N'Khối Chồi', 48, 59),
(N'Khối Lá', 60, 72);

INSERT INTO NamHoc (TenNamHoc, NgayBatDau, NgayKetThuc, DangHienHanh) VALUES
(N'2026-2027', '2026-09-05', '2027-05-31', 1);

INSERT INTO DanhMucKhoanThu (TenKhoanThu, LoaiTinhPhi, DonGia, DangApDung) VALUES
(N'Học phí bán trú cố định', 'CoDinhThang', 1500000, 1),
(N'Tiền ăn bán trú (Sáng, Trưa, Xế)', 'TheoNgayAn', 45000, 1),
(N'Phí phục vụ & Cơ sở vật chất', 'CoDinhThang', 200000, 1);
GO
