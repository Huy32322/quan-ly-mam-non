package com.mamnon.dto.hocphi;

import com.mamnon.common.HangSo;
import com.mamnon.entity.ChiTietHoaDon;
import com.mamnon.entity.HoaDonHocPhi;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** quaHan: chưa thanh toán xong mà đã qua hạn (so với hôm nay). Chi tiết: phí cố định trước, tiền ăn sau. */
public record HoaDonDto(Integer maHoaDon, Integer maTre, String maHocSinh, String hoTen, Integer maLop, String tenLop,
                        int thang, int nam, int soNgayAnThucTe, BigDecimal tongTien, String trangThaiThanhToan,
                        LocalDate hanThanhToan, LocalDateTime ngayThanhToan, boolean quaHan,
                        List<ChiTietHoaDonDto> chiTiet) {

    public static HoaDonDto from(HoaDonHocPhi h, LocalDate homNay) {
        boolean quaHan = !HangSo.TrangThaiHoaDon.DA_THANH_TOAN.equals(h.getTrangThaiThanhToan())
                && h.getHanThanhToan().isBefore(homNay);
        List<ChiTietHoaDonDto> ct = h.getChiTiet().stream()
                .sorted(Comparator.comparing((ChiTietHoaDon c) ->
                                HangSo.LoaiTinhPhi.THEO_NGAY_AN.equals(c.getKhoanThu().getLoaiTinhPhi()))
                        .thenComparing(c -> c.getKhoanThu().getMaKhoanThu()))
                .map(ChiTietHoaDonDto::from).toList();
        return new HoaDonDto(h.getMaHoaDon(), h.getTreEm().getMaTre(), h.getTreEm().getMaHocSinh(),
                h.getTreEm().getHoTen(), h.getLopHoc().getMaLop(), h.getLopHoc().getTenLop(), h.getThang(), h.getNam(),
                h.getSoNgayAnThucTe(), h.getTongTien(), h.getTrangThaiThanhToan(), h.getHanThanhToan(),
                h.getNgayThanhToan(), quaHan, ct);
    }
}
