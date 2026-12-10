package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.Tien;
import com.mamnon.entity.HoaDonHocPhi;
import com.mamnon.entity.LopHoc;
import com.mamnon.repository.HoaDonHocPhiRepository;
import com.mamnon.repository.ThongBaoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nhắc hạn học phí (NhacHocPhiJob gọi mỗi sáng, Admin cũng bấm chạy được): hóa đơn "Chưa thanh toán"
 * còn {@value #SO_NGAY_NHAC_TRUOC} ngày đến hạn, hoặc vừa quá hạn 1 ngày. Hóa đơn đang chờ xác nhận không nhắc.
 * Mỗi thư chỉ gửi 1 lần trong ngày (chạy lại không gửi trùng).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NhacHocPhiService {

    public static final int SO_NGAY_NHAC_TRUOC = 3;

    private final HoaDonHocPhiRepository hoaDonRepository;
    private final ThongBaoRepository thongBaoRepository;
    private final ThongBaoService thongBaoService;
    private final NgayLamViec ngayLamViec;

    /** @return số thư nhắc đã gửi */
    @Transactional
    public int nhacHan() {
        LocalDate homNay = ngayLamViec.homNay();
        LocalDate sapDen = homNay.plusDays(SO_NGAY_NHAC_TRUOC);
        LocalDate quaHan = homNay.minusDays(1);
        LocalDateTime dauNgay = homNay.atStartOfDay();

        Map<Integer, List<ThongBaoService.ThuRieng>> theoLop = new LinkedHashMap<>();
        Map<Integer, LopHoc> lop = new LinkedHashMap<>();
        for (HoaDonHocPhi h : hoaDonRepository.findByTrangThaiThanhToanAndHanThanhToanIn(
                HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN, List.of(sapDen, quaHan))) {
            boolean qua = h.getHanThanhToan().equals(quaHan);
            String thang = h.getThang() + "/" + h.getNam();
            String tieuDe = qua
                    ? "Học phí tháng " + thang + " của bé " + h.getTreEm().getHoTen() + " đã quá hạn"
                    : "Nhắc hạn học phí tháng " + thang + " của bé " + h.getTreEm().getHoTen();
            Integer nguoiNhan = h.getTreEm().getPhuHuynh().getTaiKhoan().getMaTaiKhoan();
            if (thongBaoRepository.existsByNguoiNhan_MaTaiKhoanAndTieuDeAndNgayTaoGreaterThanEqual(nguoiNhan, tieuDe, dauNgay)) {
                continue;
            }
            String han = h.getHanThanhToan().format(NgayLamViec.NGAY_VN);
            String noiDung = (qua ? "Hạn nộp " + han + " đã qua. " : "Còn " + SO_NGAY_NHAC_TRUOC + " ngày đến hạn nộp (" + han + "). ")
                    + "Số tiền " + Tien.vn(h.getTongTien())
                    + ". Phụ huynh có thể chuyển khoản bằng mã VietQR trong mục Học phí hoặc nộp tại văn phòng nhà trường.";
            lop.putIfAbsent(h.getLopHoc().getMaLop(), h.getLopHoc());
            theoLop.computeIfAbsent(h.getLopHoc().getMaLop(), k -> new ArrayList<>())
                    .add(new ThongBaoService.ThuRieng(nguoiNhan, tieuDe, noiDung));
        }
        int so = 0;
        for (Map.Entry<Integer, List<ThongBaoService.ThuRieng>> e : theoLop.entrySet()) {
            so += thongBaoService.guiRieng(HangSo.LoaiThongBao.HOC_PHI, e.getValue(), lop.get(e.getKey())).soNguoiNhan();
        }
        log.info("Nhắc hạn học phí ngày {}: {} thư", homNay, so);
        return so;
    }
}
