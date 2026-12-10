package com.mamnon.common;

/**
 * Các giá trị trạng thái/phân loại khớp 1-1 với ràng buộc CHECK trong CSDL.
 * Luôn dùng hằng số ở đây, không gõ chuỗi trực tiếp trong code.
 */
public final class HangSo {

    private HangSo() {
    }

    public static final class TenVaiTro {
        public static final String ADMIN = "Admin";
        public static final String GIAO_VIEN = "GiaoVien";
        public static final String PHU_HUYNH = "PhuHuynh";

        private TenVaiTro() {
        }
    }

    public static final class GioiTinh {
        public static final String NAM = "Nam";
        public static final String NU = "Nữ";

        private GioiTinh() {
        }
    }

    public static final class VaiTroLop {
        public static final String CHU_NHIEM = "Giáo viên chủ nhiệm";
        public static final String GIAO_VIEN_PHU = "Giáo viên phụ";

        private VaiTroLop() {
        }
    }

    public static final class TrangThaiHoc {
        public static final String DANG_HOC = "Đang học";
        public static final String BAO_LUU = "Bảo lưu";
        public static final String DA_TOT_NGHIEP = "Đã tốt nghiệp";

        private TrangThaiHoc() {
        }
    }

    public static final class TrangThaiDiemDanh {
        public static final String CO_MAT = "Có mặt";
        public static final String VANG_CO_PHEP = "Vắng có phép";
        public static final String VANG_KHONG_PHEP = "Vắng không phép";

        private TrangThaiDiemDanh() {
        }
    }

    public static final class TrangThaiDonNghi {
        public static final String CHO_DUYET = "Chờ duyệt";
        public static final String DA_XAC_NHAN = "Đã xác nhận";
        public static final String TU_CHOI = "Từ chối";

        private TrangThaiDonNghi() {
        }
    }

    public static final class TrangThaiUong {
        public static final String CHUA_UONG = "Chưa uống";
        public static final String DA_CHO_UONG = "Đã cho uống";

        private TrangThaiUong() {
        }
    }

    public static final class LoaiTinhPhi {
        public static final String CO_DINH_THANG = "CoDinhThang";
        public static final String THEO_NGAY_AN = "TheoNgayAn";

        private LoaiTinhPhi() {
        }
    }

    public static final class TrangThaiHoaDon {
        public static final String CHUA_THANH_TOAN = "Chưa thanh toán";
        public static final String CHO_XAC_NHAN = "Chờ xác nhận";
        public static final String DA_THANH_TOAN = "Đã thanh toán";

        private TrangThaiHoaDon() {
        }
    }

    public static final class TrangThaiGiaoDich {
        public static final String CHO_XAC_NHAN = "Chờ xác nhận";
        public static final String DA_XAC_NHAN = "Đã xác nhận";
        public static final String TU_CHOI = "Từ chối";

        private TrangThaiGiaoDich() {
        }
    }

    public static final class PhuongThucThanhToan {
        public static final String CHUYEN_KHOAN = "ChuyenKhoan";
        public static final String TIEN_MAT = "TienMat";

        private PhuongThucThanhToan() {
        }
    }

    public static final class LoaiThongBao {
        public static final String CHUNG_TRUONG = "ChungTruong";
        public static final String NOI_BO = "NoiBo";
        public static final String DIEM_DANH = "DiemDanh";
        public static final String HOC_PHI = "HocPhi";
        public static final String DAN_THUOC = "DanThuoc";

        private LoaiThongBao() {
        }
    }
}
