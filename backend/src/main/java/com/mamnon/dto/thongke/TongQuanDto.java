package com.mamnon.dto.thongke;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Dashboard admin: số liệu của năm học hiện hành tại ngày hôm nay.
 * laNgayHoc = thứ 2 - thứ 6 (cuối tuần không điểm danh nên không báo "chưa điểm danh").
 */
public record TongQuanDto(LocalDate homNay, boolean laNgayHoc, Integer maNamHoc, String tenNamHoc,
                          SoLieu soLieu, DiemDanhHomNay diemDanh, ViecCanLam viec,
                          List<ChuyenCanNgay> chuyenCan, List<HocPhiThang> hocPhi, TheChat theChat) {

    /** Trẻ đang học, lớp của năm hiện hành, tài khoản giáo viên / phụ huynh đang hoạt động. */
    public record SoLieu(long treDangHoc, int soLop, long soGiaoVien, long soPhuHuynh, List<TheoKhoi> theoKhoi) {
    }

    public record TheoKhoi(String tenKhoi, int soLop, long soTre) {
    }

    public record DiemDanhHomNay(long siSo, long coMat, long vangCoPhep, long vangKhongPhep, long chuaDiemDanh,
                                 long coAn, List<LopHomNay> dsLop) {
    }

    public record LopHomNay(Integer maLop, String tenLop, String tenKhoi, long siSo, long coMat, long vangCoPhep,
                            long vangKhongPhep, long chuaDiemDanh, long coAn) {
    }

    /** Việc đang chờ: biên lai chờ xác nhận, đơn nghỉ chờ cô duyệt, đơn thuốc hôm nay chưa uống, hóa đơn quá hạn. */
    public record ViecCanLam(long bienLaiChoDuyet, long donNghiChoDuyet, long donThuocChuaUong, long hoaDonQuaHan,
                             BigDecimal tienQuaHan) {
    }

    /** Ngày đã qua (không tính hôm nay). tiLe = có mặt / số trẻ đã được điểm danh trong ngày (0..100, 1 chữ số thập phân). */
    public record ChuyenCanNgay(LocalDate ngay, long coMat, long soDiemDanh, double tiLe) {
    }

    /** soHoaDon = 0: tháng chưa chốt sổ. */
    public record HocPhiThang(int thang, int nam, BigDecimal phaiThu, BigDecimal daThu, BigDecimal conLai,
                              long soHoaDon) {
    }

    /** Phân loại BMI theo lần đo gần nhất của trẻ đang học; soTreChuaDo: trẻ chưa có số đo nào. */
    public record TheChat(List<MucTheChat> ds, long soTreChuaDo) {
    }

    public record MucTheChat(String danhGia, long soTre) {
    }
}
