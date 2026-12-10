package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.Tien;
import com.mamnon.common.exception.AppException;
import com.mamnon.config.ThanhToanProperties;
import com.mamnon.dto.hocphi.HoaDonDto;
import com.mamnon.dto.thanhtoan.GiaoDichChoDuyetDto;
import com.mamnon.dto.thanhtoan.GiaoDichDto;
import com.mamnon.dto.thanhtoan.ThanhToanHoaDonDto;
import com.mamnon.dto.thanhtoan.ThongTinChuyenKhoan;
import com.mamnon.entity.GiaoDichThanhToan;
import com.mamnon.entity.HoaDonHocPhi;
import com.mamnon.pdf.BienLaiPdf;
import com.mamnon.repository.GiaoDichThanhToanRepository;
import com.mamnon.repository.HoaDonHocPhiRepository;
import com.mamnon.repository.TaiKhoanRepository;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.storage.AnhHopLe;
import com.mamnon.storage.LuuTruAnh;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Thanh toán học phí (ngày 11): VietQR + gửi ảnh biên lai, Admin duyệt / từ chối, thu tiền mặt, biên lai PDF.
 * <p>
 * [Sửa thiết kế 2] Duyệt chống trùng, 3 lớp bảo vệ:
 * <ol>
 *   <li>Cập nhật có điều kiện giao dịch: chỉ dòng "Chờ xác nhận" mới được duyệt (khóa dòng của SQL Server
 *       làm request thứ hai nhận 0 dòng).</li>
 *   <li>Gạch nợ có điều kiện hóa đơn: chỉ khi chưa "Đã thanh toán"; nếu 0 dòng => ném lỗi => rollback cả bước 1.</li>
 *   <li>Chốt chặn CSDL: filtered UNIQUE index UX_GiaoDich_HoaDon_DaXacNhan (mỗi hóa đơn tối đa 01 giao dịch được duyệt)
 *       và UX_GiaoDich_HoaDon_ChoXacNhan (tối đa 01 biên lai đang chờ).</li>
 * </ol>
 * Thứ tự khóa luôn là GiaoDich -> HoaDon (ghi giao dịch trước, rồi đổi trạng thái hóa đơn) để tránh deadlock.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThanhToanService {

    private final GiaoDichThanhToanRepository giaoDichRepository;
    private final HoaDonHocPhiRepository hoaDonRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final OwnershipService ownership;
    private final NgayLamViec ngayLamViec;
    private final LuuTruAnh luuTruAnh;
    private final ThongBaoService thongBaoService;
    private final ThanhToanProperties taiKhoanNhan;
    private final BienLaiPdf bienLaiPdf;
    private final Clock clock;

    /** File PDF trả về trình duyệt. */
    public record FilePdf(String tenFile, byte[] noiDung) {
    }

    // ------------------------------------------------------------------ Phụ huynh

    @Transactional(readOnly = true)
    public ThanhToanHoaDonDto thongTin(NguoiDungHienTai nd, Integer maTre, Integer maHoaDon) {
        return taoDto(hoaDonCuaCon(nd, maTre, maHoaDon));
    }

    /** Phụ huynh gửi ảnh biên lai chuyển khoản: tạo giao dịch "Chờ xác nhận", hóa đơn sang "Chờ xác nhận", báo Admin. */
    @Transactional
    public ThanhToanHoaDonDto guiBienLai(NguoiDungHienTai nd, Integer maTre, Integer maHoaDon, MultipartFile anh,
                                         String ghiChu) {
        HoaDonHocPhi h = hoaDonCuaCon(nd, maTre, maHoaDon);
        if (HangSo.TrangThaiHoaDon.DA_THANH_TOAN.equals(h.getTrangThaiThanhToan())) {
            throw AppException.conflict("Hóa đơn này đã thanh toán");
        }
        if (HangSo.TrangThaiHoaDon.CHO_XAC_NHAN.equals(h.getTrangThaiThanhToan())) {
            throw AppException.conflict("Biên lai đã gửi đang chờ nhà trường xác nhận");
        }
        if (h.getTongTien().signum() <= 0) {
            throw AppException.badRequest("Hóa đơn 0 đồng không cần thanh toán");
        }
        if (anh == null || anh.isEmpty()) {
            String loi = "Vui lòng chọn ảnh biên lai chuyển khoản";
            throw new AppException(HttpStatus.BAD_REQUEST, loi, Map.of("anh", loi));
        }
        String ghi = ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim();
        if (ghi != null && ghi.length() > 255) {
            String loi = "Ghi chú tối đa 255 ký tự";
            throw new AppException(HttpStatus.BAD_REQUEST, loi, Map.of("ghiChu", loi));
        }
        String url = luuTruAnh.luu(AnhHopLe.kiemTra(anh), "bien-lai");

        GiaoDichThanhToan gd = new GiaoDichThanhToan();
        gd.setHoaDon(h);
        gd.setPhuongThuc(HangSo.PhuongThucThanhToan.CHUYEN_KHOAN);
        gd.setSoTien(h.getTongTien());
        gd.setAnhMinhChung(url);
        gd.setGhiChu(ghi);
        gd.setThoiGianTao(LocalDateTime.now(clock));
        try {
            giaoDichRepository.saveAndFlush(gd);
        } catch (DataIntegrityViolationException ex) {
            // UX_GiaoDich_HoaDon_ChoXacNhan: bấm gửi 2 lần cùng lúc
            throw AppException.conflict("Biên lai đã gửi đang chờ nhà trường xác nhận");
        }
        if (hoaDonRepository.chuyenTrangThai(maHoaDon, HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN,
                HangSo.TrangThaiHoaDon.CHO_XAC_NHAN) == 0) {
            throw AppException.conflict("Hóa đơn đã thanh toán hoặc đang chờ xác nhận");
        }
        HoaDonHocPhi moi = taiHoaDon(maHoaDon);
        List<ThongBaoService.ThuRieng> dsThu = taiKhoanRepository.maTaiKhoanTheoVaiTro(HangSo.TenVaiTro.ADMIN).stream()
                .map(ma -> new ThongBaoService.ThuRieng(ma, "Biên lai học phí chờ xác nhận: " + moi.getTreEm().getHoTen(),
                        "Lớp " + moi.getLopHoc().getTenLop() + ", tháng " + thang(moi) + ": " + Tien.vn(moi.getTongTien())
                                + ". Phụ huynh " + moi.getTreEm().getPhuHuynh().getHoTen()
                                + " đã gửi ảnh chuyển khoản, vui lòng đối chiếu trong mục Học phí."))
                .toList();
        thongBaoService.guiRieng(HangSo.LoaiThongBao.HOC_PHI, dsThu, moi.getLopHoc());
        log.info("Phụ huynh gửi biên lai giao dịch #{} cho hóa đơn #{}", gd.getMaGiaoDich(), maHoaDon);
        return taoDto(moi);
    }

    @Transactional(readOnly = true)
    public FilePdf bienLaiCuaCon(NguoiDungHienTai nd, Integer maTre, Integer maHoaDon) {
        return bienLai(hoaDonCuaCon(nd, maTre, maHoaDon));
    }

    /** Hóa đơn phải thuộc đúng trẻ trên URL (chống IDOR: hóa đơn của trẻ khác => 404). */
    private HoaDonHocPhi hoaDonCuaCon(NguoiDungHienTai nd, Integer maTre, Integer maHoaDon) {
        ownership.phuHuynhCuaTre(nd, maTre);
        return hoaDonRepository.findChiTietByMaHoaDon(maHoaDon)
                .filter(h -> h.getTreEm().getMaTre().equals(maTre))
                .orElseThrow(() -> AppException.notFound("Không tìm thấy hóa đơn"));
    }

    private ThanhToanHoaDonDto taoDto(HoaDonHocPhi h) {
        boolean daThu = HangSo.TrangThaiHoaDon.DA_THANH_TOAN.equals(h.getTrangThaiThanhToan());
        List<GiaoDichDto> ds = giaoDichRepository.findByHoaDon_MaHoaDonOrderByThoiGianTaoDesc(h.getMaHoaDon()).stream()
                .map(GiaoDichDto::from).toList();
        return new ThanhToanHoaDonDto(HoaDonDto.from(h, ngayLamViec.homNay()), daThu ? null : chuyenKhoan(h),
                HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN.equals(h.getTrangThaiThanhToan()), ds);
    }

    /** Mã VietQR qua img.vietqr.io (không cần khóa API): ảnh PNG đã điền sẵn số tiền và nội dung chuyển khoản. */
    ThongTinChuyenKhoan chuyenKhoan(HoaDonHocPhi h) {
        String noiDung = noiDungChuyenKhoan(h);
        String anhQr = "https://img.vietqr.io/image/" + ma(taiKhoanNhan.nganHang()) + "-" + ma(taiKhoanNhan.soTaiKhoan())
                + "-" + ma(taiKhoanNhan.mauQr()) + ".png?amount=" + h.getTongTien().toBigInteger()
                + "&addInfo=" + ma(noiDung) + "&accountName=" + ma(taiKhoanNhan.chuTaiKhoan());
        return new ThongTinChuyenKhoan(taiKhoanNhan.tenNganHang(), taiKhoanNhan.soTaiKhoan(), taiKhoanNhan.chuTaiKhoan(),
                h.getTongTien(), noiDung, anhQr);
    }

    /** VD "HP93 HS0001 T11 2026": không dấu, chữ hoa (ngân hàng bỏ dấu), đủ để kế toán đối soát theo mã hóa đơn. */
    static String noiDungChuyenKhoan(HoaDonHocPhi h) {
        String maHs = Normalizer.normalize(h.getTreEm().getMaHocSinh(), Normalizer.Form.NFD)
                .replaceAll("[^A-Za-z0-9]", "").toUpperCase();
        return "HP" + h.getMaHoaDon() + " " + maHs + " T" + h.getThang() + " " + h.getNam();
    }

    private static String ma(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }

    // ------------------------------------------------------------------ Admin

    /** Hàng đợi biên lai chuyển khoản chờ duyệt, cũ trước. */
    @Transactional(readOnly = true)
    public List<GiaoDichChoDuyetDto> choDuyet() {
        var homNay = ngayLamViec.homNay();
        return giaoDichRepository.findByTrangThaiGiaoDichOrderByThoiGianTaoAsc(HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN)
                .stream()
                .map(g -> new GiaoDichChoDuyetDto(GiaoDichDto.from(g), HoaDonDto.from(g.getHoaDon(), homNay),
                        noiDungChuyenKhoan(g.getHoaDon()), g.getHoaDon().getTreEm().getPhuHuynh().getHoTen(),
                        g.getHoaDon().getTreEm().getPhuHuynh().getTaiKhoan().getSoDienThoai()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long demChoDuyet() {
        return giaoDichRepository.countByTrangThaiGiaoDich(HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN);
    }

    @Transactional(readOnly = true)
    public List<GiaoDichDto> lichSu(Integer maHoaDon) {
        if (!hoaDonRepository.existsById(maHoaDon)) {
            throw AppException.notFound("Không tìm thấy hóa đơn");
        }
        return giaoDichRepository.findByHoaDon_MaHoaDonOrderByThoiGianTaoDesc(maHoaDon).stream()
                .map(GiaoDichDto::from).toList();
    }

    @Transactional
    public void xacNhanGiaoDich(Integer maGiaoDich, Integer maTaiKhoanAdmin) {
        GiaoDichThanhToan gd = giaoDichRepository.findById(maGiaoDich)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch #" + maGiaoDich));
        Integer maHoaDon = gd.getHoaDon().getMaHoaDon();
        LocalDateTime now = LocalDateTime.now(clock);

        // Thứ tự khóa luôn là: GiaoDich -> HoaDon (giống tuChoiGiaoDich, thuTienMat) để tránh deadlock
        int soDongGiaoDich;
        try {
            soDongGiaoDich = giaoDichRepository.xuLy(maGiaoDich,
                    HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN, HangSo.TrangThaiGiaoDich.DA_XAC_NHAN,
                    taiKhoanRepository.getReferenceById(maTaiKhoanAdmin), now);
        } catch (DataIntegrityViolationException ex) {
            // Chốt chặn CSDL UX_GiaoDich_HoaDon_DaXacNhan: hóa đơn đã có giao dịch khác được duyệt
            throw AppException.conflict("Hóa đơn #" + maHoaDon + " đã có giao dịch khác được xác nhận");
        }
        if (soDongGiaoDich == 0) {
            throw AppException.conflict("Giao dịch #" + maGiaoDich + " đã được xử lý trước đó");
        }

        int soDongHoaDon = hoaDonRepository.gachNo(maHoaDon, now, HangSo.TrangThaiHoaDon.DA_THANH_TOAN);
        if (soDongHoaDon == 0) {
            // Ném lỗi => @Transactional rollback luôn bước duyệt giao dịch ở trên
            throw AppException.conflict("Hóa đơn #" + maHoaDon + " đã được gạch nợ trước đó");
        }
        baoDaThu(taiHoaDon(maHoaDon), "chuyển khoản");
        log.info("Admin #{} xác nhận giao dịch #{} - gạch nợ hóa đơn #{}", maTaiKhoanAdmin, maGiaoDich, maHoaDon);
    }

    @Transactional
    public void tuChoiGiaoDich(Integer maGiaoDich, Integer maTaiKhoanAdmin, String lyDo) {
        GiaoDichThanhToan gd = giaoDichRepository.findById(maGiaoDich)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch #" + maGiaoDich));
        Integer maHoaDon = gd.getHoaDon().getMaHoaDon();
        String ghiChuCu = gd.getGhiChu();

        int soDong = giaoDichRepository.xuLy(maGiaoDich,
                HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN, HangSo.TrangThaiGiaoDich.TU_CHOI,
                taiKhoanRepository.getReferenceById(maTaiKhoanAdmin), LocalDateTime.now(clock));
        if (soDong == 0) {
            throw AppException.conflict("Giao dịch #" + maGiaoDich + " đã được xử lý trước đó");
        }
        String lyDoGon = lyDo == null || lyDo.isBlank() ? "Biên lai chưa hợp lệ" : lyDo.trim();
        String ghiChu = (ghiChuCu == null ? "" : ghiChuCu + " | ") + "Từ chối: " + lyDoGon;
        giaoDichRepository.ghiChu(maGiaoDich, ghiChu.length() > 255 ? ghiChu.substring(0, 255) : ghiChu);
        // Trả hóa đơn về "Chưa thanh toán" để phụ huynh gửi lại minh chứng
        hoaDonRepository.chuyenTrangThai(maHoaDon,
                HangSo.TrangThaiHoaDon.CHO_XAC_NHAN, HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN);

        HoaDonHocPhi h = taiHoaDon(maHoaDon);
        thongBaoService.guiRieng(HangSo.LoaiThongBao.HOC_PHI, List.of(new ThongBaoService.ThuRieng(
                h.getTreEm().getPhuHuynh().getTaiKhoan().getMaTaiKhoan(),
                "Biên lai học phí tháng " + thang(h) + " của bé " + h.getTreEm().getHoTen() + " chưa được xác nhận",
                "Lý do: " + lyDoGon + ". Vui lòng kiểm tra và gửi lại ảnh biên lai trong mục Học phí.")), h.getLopHoc());
        log.info("Admin #{} từ chối giao dịch #{} (hóa đơn #{})", maTaiKhoanAdmin, maGiaoDich, maHoaDon);
    }

    /**
     * Thu tiền mặt tại văn phòng: ghi giao dịch "Đã xác nhận" rồi gạch nợ, chỉ khi hóa đơn đang "Chưa thanh toán"
     * (đang có biên lai chờ duyệt thì phải xử lý biên lai trước).
     */
    @Transactional
    public void thuTienMat(Integer maHoaDon, Integer maTaiKhoanAdmin, String ghiChu) {
        HoaDonHocPhi h = hoaDonRepository.findById(maHoaDon)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy hóa đơn"));
        switch (h.getTrangThaiThanhToan()) {
            case HangSo.TrangThaiHoaDon.DA_THANH_TOAN -> throw AppException.conflict("Hóa đơn này đã thanh toán");
            case HangSo.TrangThaiHoaDon.CHO_XAC_NHAN -> throw AppException.conflict(
                    "Hóa đơn đang có biên lai chuyển khoản chờ xác nhận, hãy xác nhận hoặc từ chối biên lai trước");
            default -> {
            }
        }
        if (h.getTongTien().signum() <= 0) {
            throw AppException.badRequest("Hóa đơn 0 đồng không cần thu tiền");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        GiaoDichThanhToan gd = new GiaoDichThanhToan();
        gd.setHoaDon(h);
        gd.setPhuongThuc(HangSo.PhuongThucThanhToan.TIEN_MAT);
        gd.setSoTien(h.getTongTien());
        gd.setGhiChu(ghiChu == null || ghiChu.isBlank() ? null : ghiChu.trim());
        gd.setTrangThaiGiaoDich(HangSo.TrangThaiGiaoDich.DA_XAC_NHAN);
        gd.setNguoiXacNhan(taiKhoanRepository.getReferenceById(maTaiKhoanAdmin));
        gd.setThoiGianTao(now);
        gd.setThoiGianXacNhan(now);
        try {
            giaoDichRepository.saveAndFlush(gd);
        } catch (DataIntegrityViolationException ex) {
            throw AppException.conflict("Hóa đơn #" + maHoaDon + " đã có giao dịch khác được xác nhận");
        }
        if (hoaDonRepository.gachNoNeu(maHoaDon, now, HangSo.TrangThaiHoaDon.DA_THANH_TOAN,
                HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN) == 0) {
            throw AppException.conflict("Hóa đơn #" + maHoaDon + " vừa được thanh toán hoặc có biên lai mới, vui lòng tải lại");
        }
        baoDaThu(taiHoaDon(maHoaDon), "tiền mặt");
        log.info("Admin #{} thu tiền mặt hóa đơn #{} (giao dịch #{})", maTaiKhoanAdmin, maHoaDon, gd.getMaGiaoDich());
    }

    @Transactional(readOnly = true)
    public FilePdf bienLaiAdmin(Integer maHoaDon) {
        return bienLai(taiHoaDon(maHoaDon));
    }

    private FilePdf bienLai(HoaDonHocPhi h) {
        if (!HangSo.TrangThaiHoaDon.DA_THANH_TOAN.equals(h.getTrangThaiThanhToan())) {
            throw AppException.badRequest("Hóa đơn chưa thanh toán nên chưa có biên lai");
        }
        GiaoDichThanhToan gd = giaoDichRepository.findFirstByHoaDon_MaHoaDonAndTrangThaiGiaoDich(h.getMaHoaDon(),
                        HangSo.TrangThaiGiaoDich.DA_XAC_NHAN)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giao dịch đã xác nhận của hóa đơn"));
        return new FilePdf("bien-lai-" + BienLaiPdf.soBienLai(gd) + ".pdf", bienLaiPdf.tao(h, gd));
    }

    // ------------------------------------------------------------------ Tiện ích

    private HoaDonHocPhi taiHoaDon(Integer maHoaDon) {
        return hoaDonRepository.findChiTietByMaHoaDon(maHoaDon)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy hóa đơn"));
    }

    private void baoDaThu(HoaDonHocPhi h, String hinhThuc) {
        thongBaoService.guiRieng(HangSo.LoaiThongBao.HOC_PHI, List.of(new ThongBaoService.ThuRieng(
                h.getTreEm().getPhuHuynh().getTaiKhoan().getMaTaiKhoan(),
                "Đã nhận học phí tháng " + thang(h) + " của bé " + h.getTreEm().getHoTen(),
                "Nhà trường đã xác nhận " + Tien.vn(h.getTongTien()) + " (" + hinhThuc
                        + "). Tải biên lai điện tử trong mục Học phí.")), h.getLopHoc());
    }

    static String thang(HoaDonHocPhi h) {
        return h.getThang() + "/" + h.getNam();
    }
}
