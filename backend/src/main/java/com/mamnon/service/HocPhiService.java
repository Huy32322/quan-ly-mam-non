package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.hocphi.*;
import com.mamnon.entity.ChiTietHoaDon;
import com.mamnon.entity.DanhMucKhoanThu;
import com.mamnon.entity.HoaDonHocPhi;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.*;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Học phí (ngày 10): danh mục khoản thu + chốt sổ hóa đơn tháng từ dữ liệu điểm danh, tách theo lớp.
 * <ul>
 *   <li>Hóa đơn lập cho từng cặp (trẻ, lớp) có ít nhất 1 ngày điểm danh ở lớp đó trong tháng
 *       (UQ MaTre + MaLop + Thang + Nam). Trẻ chuyển lớp giữa tháng có 2 hóa đơn.</li>
 *   <li>Tiền ăn (TheoNgayAn) = số ngày CoAnBanTru của trẻ ở đúng lớp đó (lớp lưu trên từng dòng điểm danh).</li>
 *   <li>Phí cố định (CoDinhThang) tính 1 lần, vào lớp trẻ có nhiều ngày điểm danh nhất trong tháng
 *       (bằng nhau thì lớp học sau cùng).</li>
 *   <li>Chốt lại được nhiều lần: hóa đơn "Chưa thanh toán" và chưa có giao dịch được tính lại theo đơn giá hiện hành;
 *       hóa đơn đã thu / đang chờ xác nhận / đã có giao dịch giữ nguyên.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HocPhiService {

    /** Hạn mặc định: ngày 10 tháng sau, nhưng không sớm hơn 7 ngày kể từ hôm chốt. */
    static final int NGAY_HAN = 10;
    static final int HAN_TOI_THIEU_NGAY = 7;

    private final DanhMucKhoanThuRepository khoanThuRepository;
    private final ChiTietHoaDonRepository chiTietRepository;
    private final HoaDonHocPhiRepository hoaDonRepository;
    private final GiaoDichThanhToanRepository giaoDichRepository;
    private final LopHocRepository lopHocRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final TreEmRepository treEmRepository;
    private final OwnershipService ownership;
    private final NgayLamViec ngayLamViec;
    private final ThongBaoService thongBaoService;

    // ------------------------------------------------------------------ Danh mục khoản thu

    @Transactional(readOnly = true)
    public List<KhoanThuDto> dsKhoanThu() {
        Set<Integer> daDung = chiTietRepository.khoanThuDaDung();
        return khoanThuRepository.findAllByOrderByDangApDungDescLoaiTinhPhiAscMaKhoanThuAsc().stream()
                .map(k -> KhoanThuDto.from(k, daDung.contains(k.getMaKhoanThu()))).toList();
    }

    @Transactional
    public KhoanThuDto themKhoanThu(LuuKhoanThuRequest req) {
        String ten = chuanTen(req.tenKhoanThu());
        if (khoanThuRepository.existsByTenKhoanThu(ten)) {
            throw AppException.conflict("Khoản thu '" + ten + "' đã có");
        }
        DanhMucKhoanThu k = new DanhMucKhoanThu();
        ganKhoanThu(k, ten, req);
        return KhoanThuDto.from(khoanThuRepository.save(k), false);
    }

    /** Đổi đơn giá không ảnh hưởng hóa đơn đã lập (ChiTietHoaDon lưu cứng DonGiaApDung). */
    @Transactional
    public KhoanThuDto suaKhoanThu(Integer maKhoanThu, LuuKhoanThuRequest req) {
        DanhMucKhoanThu k = timKhoanThu(maKhoanThu);
        String ten = chuanTen(req.tenKhoanThu());
        if (khoanThuRepository.existsByTenKhoanThuAndMaKhoanThuNot(ten, maKhoanThu)) {
            throw AppException.conflict("Khoản thu '" + ten + "' đã có");
        }
        boolean daDung = chiTietRepository.existsByKhoanThu_MaKhoanThu(maKhoanThu);
        if (daDung && !k.getLoaiTinhPhi().equals(req.loaiTinhPhi())) {
            throw AppException.badRequest("Khoản thu đã nằm trong hóa đơn, không đổi được cách tính. "
                    + "Hãy ngừng áp dụng khoản này và tạo khoản thu mới");
        }
        ganKhoanThu(k, ten, req);
        return KhoanThuDto.from(k, daDung);
    }

    @Transactional
    public void xoaKhoanThu(Integer maKhoanThu) {
        DanhMucKhoanThu k = timKhoanThu(maKhoanThu);
        if (chiTietRepository.existsByKhoanThu_MaKhoanThu(maKhoanThu)) {
            throw AppException.conflict("Khoản thu '" + k.getTenKhoanThu()
                    + "' đã nằm trong hóa đơn, không xóa được. Hãy chuyển sang ngừng áp dụng");
        }
        khoanThuRepository.delete(k);
    }

    private DanhMucKhoanThu timKhoanThu(Integer maKhoanThu) {
        return khoanThuRepository.findById(maKhoanThu)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy khoản thu"));
    }

    private static String chuanTen(String ten) {
        return ten.trim().replaceAll("\\s+", " ");
    }

    private static void ganKhoanThu(DanhMucKhoanThu k, String ten, LuuKhoanThuRequest req) {
        k.setTenKhoanThu(ten);
        k.setLoaiTinhPhi(req.loaiTinhPhi());
        k.setDonGia(req.donGia().setScale(2));
        k.setDangApDung(req.dangApDung() == null || req.dangApDung());
    }

    // ------------------------------------------------------------------ Hóa đơn tháng (Admin)

    @Transactional(readOnly = true)
    public BangHoaDonThangDto bangThang(int thang, int nam, Integer maLop) {
        YearMonth ym = thangHopLe(thang, nam);
        LocalDate homNay = ngayLamViec.homNay();
        List<LopHoc> dsLop = lopTrongThang(ym);
        if (maLop != null && dsLop.stream().noneMatch(l -> l.getMaLop().equals(maLop))) {
            throw lopNgoaiThang(maLop, ym);
        }
        List<Integer> maCacLop = dsLop.stream().map(LopHoc::getMaLop).toList();
        List<HoaDonHocPhi> hoaDon = maCacLop.isEmpty() ? List.of()
                : hoaDonRepository.findByThangAndNamAndLopHoc_MaLopIn(thang, nam, maCacLop);
        Map<Integer, Long> siSo = maCacLop.isEmpty() ? Map.of()
                : treEmRepository.maTreTheoLop(maCacLop, HangSo.TrangThaiHoc.DANG_HOC).stream()
                .collect(Collectors.groupingBy(r -> (Integer) r[0], Collectors.counting()));
        Map<Integer, List<HoaDonHocPhi>> theoLop = hoaDon.stream()
                .collect(Collectors.groupingBy(h -> h.getLopHoc().getMaLop()));

        List<TongHopLopDto> tongHop = dsLop.stream().map(l -> tongHop(l, siSo.getOrDefault(l.getMaLop(), 0L),
                theoLop.getOrDefault(l.getMaLop(), List.of()))).toList();
        List<HoaDonDto> ds = hoaDon.stream()
                .filter(h -> maLop == null || h.getLopHoc().getMaLop().equals(maLop))
                .sorted(Comparator.comparing((HoaDonHocPhi h) -> maCacLop.indexOf(h.getLopHoc().getMaLop()))
                        .thenComparing(h -> h.getTreEm().getHoTen()))
                .map(h -> HoaDonDto.from(h, homNay)).toList();

        String lyDo = lyDoKhongChot(ym, homNay, dsLop);
        return new BangHoaDonThangDto(thang, nam, maLop, lyDo == null, lyDo, YearMonth.from(homNay).equals(ym),
                hanMacDinh(ym, homNay), tongHop, ds);
    }

    private static TongHopLopDto tongHop(LopHoc l, long siSo, List<HoaDonHocPhi> ds) {
        BigDecimal tong = BigDecimal.ZERO;
        BigDecimal daThu = BigDecimal.ZERO;
        int chua = 0, cho = 0, da = 0;
        for (HoaDonHocPhi h : ds) {
            tong = tong.add(h.getTongTien());
            switch (h.getTrangThaiThanhToan()) {
                case HangSo.TrangThaiHoaDon.DA_THANH_TOAN -> {
                    da++;
                    daThu = daThu.add(h.getTongTien());
                }
                case HangSo.TrangThaiHoaDon.CHO_XAC_NHAN -> cho++;
                default -> chua++;
            }
        }
        return new TongHopLopDto(l.getMaLop(), l.getTenLop(), l.getKhoi().getTenKhoi(), siSo, ds.size(),
                tong, daThu, tong.subtract(daThu), chua, cho, da);
    }

    /** null nếu chốt sổ được. */
    private static String lyDoKhongChot(YearMonth ym, LocalDate homNay, List<LopHoc> dsLop) {
        if (ym.atDay(1).isAfter(homNay)) {
            return "Chưa đến tháng " + thangVN(ym) + ", chưa chốt sổ được";
        }
        if (dsLop.isEmpty()) {
            return "Tháng " + thangVN(ym) + " không thuộc năm học nào";
        }
        return null;
    }

    static LocalDate hanMacDinh(YearMonth ym, LocalDate homNay) {
        LocalDate han = ym.plusMonths(1).atDay(NGAY_HAN);
        LocalDate toiThieu = homNay.plusDays(HAN_TOI_THIEU_NGAY);
        return han.isBefore(toiThieu) ? toiThieu : han;
    }

    // ------------------------------------------------------------------ Chốt sổ

    /** Giá trị tính được cho 1 hóa đơn (trẻ, lớp). */
    private record TinhToan(int soNgayAn, boolean coPhiCoDinh) {
    }

    /** 1 dòng thống kê điểm danh của trẻ ở 1 lớp trong tháng. */
    private record DongDiemDanh(int maTre, int maLop, long soNgay, long soNgayAn, LocalDate ngayCuoi) {
    }

    private record Khoa(int maTre, int maLop) {
    }

    @Transactional
    public KetQuaChotSoDto chotSo(ChotSoRequest req) {
        YearMonth ym = thangHopLe(req.thang(), req.nam());
        LocalDate homNay = ngayLamViec.homNay();
        LocalDate tu = ym.atDay(1);
        LocalDate den = ym.atEndOfMonth();

        List<LopHoc> dsLop = lopTrongThang(ym);
        if (req.maLop() != null) {
            if (dsLop.stream().noneMatch(l -> l.getMaLop().equals(req.maLop()))) {
                throw lopNgoaiThang(req.maLop(), ym);
            }
            dsLop = dsLop.stream().filter(l -> l.getMaLop().equals(req.maLop())).toList();
        }
        String lyDo = lyDoKhongChot(ym, homNay, dsLop);
        if (lyDo != null) {
            throw AppException.badRequest(lyDo);
        }
        if (req.hanThanhToan() != null && req.hanThanhToan().isBefore(homNay)) {
            throw AppException.badRequest("Hạn thanh toán không được trước hôm nay");
        }
        LocalDate hanMoi = req.hanThanhToan() != null ? req.hanThanhToan() : hanMacDinh(ym, homNay);
        List<DanhMucKhoanThu> khoanThu = khoanThuRepository.findByDangApDungTrue().stream()
                .sorted(Comparator.comparing(DanhMucKhoanThu::getMaKhoanThu)).toList();
        if (khoanThu.isEmpty()) {
            throw AppException.badRequest("Chưa có khoản thu nào đang áp dụng");
        }

        // Khóa các dòng lớp theo thứ tự mã (tránh deadlock): điểm danh / duyệt đơn nghỉ cũng khóa dòng lớp
        // nên số ngày ăn không đổi giữa chừng lúc đang chốt.
        Map<Integer, LopHoc> lopTheoMa = new LinkedHashMap<>();
        dsLop.stream().map(LopHoc::getMaLop).sorted().forEach(ma -> lopHocRepository.khoaDeXepTre(ma));
        dsLop.forEach(l -> lopTheoMa.put(l.getMaLop(), l));
        Set<Integer> maCacLop = lopTheoMa.keySet();

        List<DongDiemDanh> thongKe = diemDanhRepository.thongKeThang(maCacLop, tu, den).stream()
                .map(r -> new DongDiemDanh((Integer) r[0], (Integer) r[1], ((Number) r[2]).longValue(),
                        r[3] == null ? 0 : ((Number) r[3]).longValue(), (LocalDate) r[4]))
                .toList();
        Map<Khoa, TinhToan> canLap = tinhCanLap(thongKe, maCacLop);

        List<HoaDonHocPhi> daCo = hoaDonRepository.findByThangAndNamAndLopHoc_MaLopIn(ym.getMonthValue(), ym.getYear(), maCacLop);
        Set<Integer> coGiaoDich = daCo.isEmpty() ? Set.of()
                : giaoDichRepository.hoaDonCoGiaoDich(daCo.stream().map(HoaDonHocPhi::getMaHoaDon).toList());
        Map<Khoa, HoaDonHocPhi> cu = daCo.stream().collect(Collectors.toMap(
                h -> new Khoa(h.getTreEm().getMaTre(), h.getLopHoc().getMaLop()), Function.identity()));

        Map<Integer, TreEm> tre = canLap.isEmpty() ? Map.of()
                : treEmRepository.findChiTietByMaTreIn(canLap.keySet().stream().map(Khoa::maTre).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(TreEm::getMaTre, Function.identity()));

        int taoMoi = 0, capNhat = 0, khongDoi = 0, giuNguyen = 0, huy = 0;
        Map<Integer, List<ThongBaoService.ThuRieng>> thuTheoLop = new HashMap<>();
        for (Map.Entry<Khoa, TinhToan> e : canLap.entrySet()) {
            Khoa khoa = e.getKey();
            HoaDonHocPhi h = cu.remove(khoa);
            if (h != null && !suaDuoc(h, coGiaoDich)) {
                giuNguyen++;
                continue;
            }
            boolean moi = h == null;
            if (moi) {
                h = new HoaDonHocPhi();
                h.setTreEm(tre.get(khoa.maTre()));
                h.setLopHoc(lopTheoMa.get(khoa.maLop()));
                h.setThang(ym.getMonthValue());
                h.setNam(ym.getYear());
                h.setHanThanhToan(hanMoi);
            }
            BigDecimal tongCu = h.getTongTien();
            boolean doi = ganChiTiet(h, khoanThu, e.getValue());
            if (!moi && req.hanThanhToan() != null && !req.hanThanhToan().equals(h.getHanThanhToan())) {
                h.setHanThanhToan(req.hanThanhToan());
                doi = true;
            }
            if (moi) {
                hoaDonRepository.save(h);
                taoMoi++;
            } else if (doi) {
                capNhat++;
            } else {
                khongDoi++;
            }
            if (moi || tongCu.compareTo(h.getTongTien()) != 0) {
                TreEm t = tre.get(khoa.maTre());
                thuTheoLop.computeIfAbsent(khoa.maLop(), k -> new ArrayList<>()).add(new ThongBaoService.ThuRieng(
                        t.getPhuHuynh().getTaiKhoan().getMaTaiKhoan(),
                        (moi ? "" : "Cập nhật ") + "Học phí tháng " + thangVN(ym) + " của bé " + t.getHoTen(),
                        "Lớp " + h.getLopHoc().getTenLop() + ": " + tien(h.getTongTien()) + " ("
                                + h.getSoNgayAnThucTe() + " ngày ăn), hạn nộp "
                                + h.getHanThanhToan().format(NgayLamViec.NGAY_VN) + ". Xem chi tiết trong mục Học phí."));
            }
        }
        // Hóa đơn cũ không còn dữ liệu điểm danh (VD điểm danh nhầm lớp đã sửa): xóa nếu còn sửa được
        for (HoaDonHocPhi h : cu.values()) {
            if (suaDuoc(h, coGiaoDich)) {
                hoaDonRepository.delete(h);
                huy++;
            } else {
                giuNguyen++;
            }
        }
        hoaDonRepository.flush();

        Set<Khoa> coDiemDanh = thongKe.stream().map(d -> new Khoa(d.maTre(), d.maLop())).collect(Collectors.toSet());
        int chuaDiemDanh = (int) treEmRepository.maTreTheoLop(maCacLop, HangSo.TrangThaiHoc.DANG_HOC).stream()
                .filter(r -> !coDiemDanh.contains(new Khoa((Integer) r[1], (Integer) r[0])))
                .count();
        thuTheoLop.forEach((maLop, dsThu) ->
                thongBaoService.guiRieng(HangSo.LoaiThongBao.HOC_PHI, dsThu, lopTheoMa.get(maLop)));

        log.info("Chốt sổ học phí {}: {} lớp, mới {}, tính lại {}, giữ nguyên {}, hủy {}",
                thangVN(ym), maCacLop.size(), taoMoi, capNhat, giuNguyen, huy);
        return new KetQuaChotSoDto(ym.getMonthValue(), ym.getYear(), maCacLop.size(), taoMoi, capNhat, khongDoi,
                giuNguyen, huy, chuaDiemDanh);
    }

    /**
     * (trẻ, lớp) cần có hóa đơn + số ngày ăn + có tính phí cố định không.
     * Bỏ qua cặp không có phí cố định và 0 ngày ăn (hóa đơn 0 đồng).
     */
    private static Map<Khoa, TinhToan> tinhCanLap(List<DongDiemDanh> thongKe, Set<Integer> maCacLop) {
        Map<Integer, List<DongDiemDanh>> theoTre = thongKe.stream().collect(Collectors.groupingBy(DongDiemDanh::maTre));
        Map<Khoa, TinhToan> kq = new TreeMap<>(Comparator.comparing(Khoa::maLop).thenComparing(Khoa::maTre));
        theoTre.forEach((maTre, dong) -> {
            int lopCoDinh = dong.stream()
                    .max(Comparator.comparingLong(DongDiemDanh::soNgay)
                            .thenComparing(DongDiemDanh::ngayCuoi)
                            .thenComparingInt(DongDiemDanh::maLop))
                    .orElseThrow().maLop();
            for (DongDiemDanh d : dong) {
                if (!maCacLop.contains(d.maLop())) {
                    continue;
                }
                boolean coDinh = d.maLop() == lopCoDinh;
                if (coDinh || d.soNgayAn() > 0) {
                    kq.put(new Khoa(maTre, d.maLop()), new TinhToan((int) d.soNgayAn(), coDinh));
                }
            }
        });
        return kq;
    }

    private static boolean suaDuoc(HoaDonHocPhi h, Set<Integer> coGiaoDich) {
        return HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN.equals(h.getTrangThaiThanhToan())
                && !coGiaoDich.contains(h.getMaHoaDon());
    }

    /**
     * Ghi chi tiết theo đơn giá hiện hành: cập nhật tại chỗ theo khoản thu (UQ MaHoaDon + MaKhoanThu, Hibernate
     * chèn trước khi xóa nên không xóa hết rồi thêm lại). Trả true nếu có thay đổi.
     */
    private static boolean ganChiTiet(HoaDonHocPhi h, List<DanhMucKhoanThu> khoanThu, TinhToan t) {
        Map<Integer, ChiTietHoaDon> cu = h.getChiTiet().stream()
                .collect(Collectors.toMap(c -> c.getKhoanThu().getMaKhoanThu(), Function.identity()));
        boolean doi = h.getSoNgayAnThucTe() == null || h.getSoNgayAnThucTe() != t.soNgayAn();
        BigDecimal tong = BigDecimal.ZERO;
        Set<Integer> giu = new HashSet<>();
        for (DanhMucKhoanThu k : khoanThu) {
            boolean theoNgay = HangSo.LoaiTinhPhi.THEO_NGAY_AN.equals(k.getLoaiTinhPhi());
            if (!theoNgay && !t.coPhiCoDinh()) {
                continue;
            }
            int soLuong = theoNgay ? t.soNgayAn() : 1;
            BigDecimal thanhTien = k.getDonGia().multiply(BigDecimal.valueOf(soLuong));
            ChiTietHoaDon c = cu.get(k.getMaKhoanThu());
            if (c == null) {
                c = new ChiTietHoaDon();
                c.setKhoanThu(k);
                h.themChiTiet(c);
                doi = true;
            } else if (c.getSoLuong() != soLuong || c.getDonGiaApDung().compareTo(k.getDonGia()) != 0) {
                doi = true;
            }
            c.setSoLuong(soLuong);
            c.setDonGiaApDung(k.getDonGia());
            c.setThanhTien(thanhTien);
            giu.add(k.getMaKhoanThu());
            tong = tong.add(thanhTien);
        }
        doi |= h.getChiTiet().removeIf(c -> !giu.contains(c.getKhoanThu().getMaKhoanThu()));
        h.setSoNgayAnThucTe(t.soNgayAn());
        h.setTongTien(tong);
        return doi;
    }

    // ------------------------------------------------------------------ Phụ huynh

    @Transactional(readOnly = true)
    public HocPhiCuaConDto cuaCon(NguoiDungHienTai nd, Integer maTre) {
        ownership.phuHuynhCuaTre(nd, maTre);
        TreEm t = treEmRepository.findById(maTre).orElseThrow(() -> AppException.notFound("Không tìm thấy trẻ"));
        LocalDate homNay = ngayLamViec.homNay();
        List<HoaDonDto> ds = hoaDonRepository.findByTreEm_MaTreOrderByNamDescThangDesc(maTre).stream()
                .map(h -> HoaDonDto.from(h, homNay)).toList();
        BigDecimal conNo = ds.stream()
                .filter(h -> !HangSo.TrangThaiHoaDon.DA_THANH_TOAN.equals(h.trangThaiThanhToan()))
                .map(HoaDonDto::tongTien).reduce(BigDecimal.ZERO, BigDecimal::add);
        int quaHan = (int) ds.stream().filter(HoaDonDto::quaHan).count();
        return new HocPhiCuaConDto(maTre, t.getHoTen(), conNo, quaHan, ds);
    }

    // ------------------------------------------------------------------ Tiện ích

    private static YearMonth thangHopLe(Integer thang, Integer nam) {
        if (thang == null || nam == null || thang < 1 || thang > 12 || nam < 2020 || nam > 2100) {
            throw AppException.badRequest("Tháng / năm không hợp lệ");
        }
        return YearMonth.of(nam, thang);
    }

    private List<LopHoc> lopTrongThang(YearMonth ym) {
        return lopHocRepository.findByNamHoc_NgayBatDauLessThanEqualAndNamHoc_NgayKetThucGreaterThanEqualOrderByKhoi_DoTuoiTuAscTenLopAsc(
                ym.atEndOfMonth(), ym.atDay(1));
    }

    private AppException lopNgoaiThang(Integer maLop, YearMonth ym) {
        LopHoc l = lopHocRepository.findWithKhoiByMaLop(maLop)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        return AppException.badRequest("Lớp " + l.getTenLop() + " thuộc năm học " + l.getNamHoc().getTenNamHoc()
                + ", không có tháng " + thangVN(ym));
    }

    static String thangVN(YearMonth ym) {
        return ym.getMonthValue() + "/" + ym.getYear();
    }

    private static final DecimalFormatSymbols KY_HIEU = new DecimalFormatSymbols(Locale.ROOT);

    static {
        KY_HIEU.setGroupingSeparator('.');
    }

    /** 1835000 -> "1.835.000 đ" */
    static String tien(BigDecimal so) {
        return new DecimalFormat("#,##0", KY_HIEU).format(so) + " đ";
    }
}
