package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.giaovien.BangDiemDanhThangDto;
import com.mamnon.dto.giaovien.DiemDanhNgayDto;
import com.mamnon.dto.giaovien.DongDiemDanhDto;
import com.mamnon.dto.giaovien.LopCuaToiDto;
import com.mamnon.dto.giaovien.LuuDiemDanhRequest;
import com.mamnon.dto.giaovien.TraTreRequest;
import com.mamnon.dto.giaovien.TreTrongLopDto;
import com.mamnon.entity.DiemDanh;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.NamHoc;
import com.mamnon.entity.PhanCongGiangDay;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.DonXinNghiRepository;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.PhanCongGiangDayRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Giáo viên: lớp của tôi, danh sách trẻ, điểm danh đến / về, ăn bán trú, bảng điểm danh tháng.
 * Mọi hàm kiểm tra giáo viên được phân công vào lớp (OwnershipService) trước khi đọc / ghi.
 */
@Service
@RequiredArgsConstructor
public class DiemDanhService {

    /** Giáo viên chỉ sửa điểm danh trong 7 ngày gần nhất (học phí tháng chốt từ điểm danh). */
    public static final int SO_NGAY_DUOC_SUA = 7;
    private static final DateTimeFormatter NGAY_VN = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");

    private final OwnershipService ownership;
    private final PhanCongGiangDayRepository phanCongRepository;
    private final LopHocRepository lopHocRepository;
    private final TreEmRepository treEmRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final DonXinNghiRepository donXinNghiRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final ThongBaoService thongBaoService;
    private final Clock clock;

    // ================================================================== Lớp của tôi

    @Transactional(readOnly = true)
    public List<LopCuaToiDto> lopCuaToi(NguoiDungHienTai nd) {
        if (nd.maGiaoVien() == null) {
            throw AppException.forbidden("Tài khoản không phải giáo viên");
        }
        List<PhanCongGiangDay> dsPhanCong = phanCongRepository.lopCuaGiaoVienNamHienHanh(nd.maGiaoVien());
        List<Integer> dsLop = dsPhanCong.stream().map(p -> p.getLopHoc().getMaLop()).toList();
        Map<Integer, Map<String, Long>> thongKe = new HashMap<>();
        if (!dsLop.isEmpty()) {
            for (Object[] r : diemDanhRepository.demTheoLopVaTrangThai(dsLop, homNay())) {
                thongKe.computeIfAbsent((Integer) r[0], k -> new HashMap<>()).put((String) r[1], (Long) r[2]);
            }
        }
        return dsPhanCong.stream().map(p -> {
            LopHoc l = p.getLopHoc();
            long siSo = treEmRepository.countByLopHienTai_MaLopAndTrangThaiHoc(l.getMaLop(), HangSo.TrangThaiHoc.DANG_HOC);
            Map<String, Long> tk = thongKe.getOrDefault(l.getMaLop(), Map.of());
            long coMat = tk.getOrDefault(HangSo.TrangThaiDiemDanh.CO_MAT, 0L);
            long vang = tk.getOrDefault(HangSo.TrangThaiDiemDanh.VANG_CO_PHEP, 0L)
                    + tk.getOrDefault(HangSo.TrangThaiDiemDanh.VANG_KHONG_PHEP, 0L);
            return new LopCuaToiDto(l.getMaLop(), l.getTenLop(), l.getKhoi().getTenKhoi(), l.getNamHoc().getTenNamHoc(),
                    l.getPhongHoc(), p.getVaiTroLop(), siSo, l.getSiSoToiDa(), coMat, vang,
                    Math.max(siSo - coMat - vang, 0));
        }).toList();
    }

    @Transactional(readOnly = true)
    public List<TreTrongLopDto> dsTre(NguoiDungHienTai nd, Integer maLop) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        return treDangHoc(maLop).stream().map(TreTrongLopDto::from).toList();
    }

    // ================================================================== Điểm danh 1 ngày

    @Transactional(readOnly = true)
    public DiemDanhNgayDto bangNgay(NguoiDungHienTai nd, Integer maLop, LocalDate ngay) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = lopHocRepository.findById(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        return taoBangNgay(lop, ngay == null ? homNay() : ngay);
    }

    /**
     * Điểm danh đến cho nhiều trẻ. Khóa dòng lớp để chủ nhiệm và giáo viên phụ cùng bấm lưu
     * không giẫm lên nhau (UNIQUE MaTre + Ngay là chốt chặn cuối, trả 409).
     */
    @Transactional
    public DiemDanhNgayDto luu(NguoiDungHienTai nd, Integer maLop, LuuDiemDanhRequest req) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = lopHocRepository.khoaDeXepTre(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        LocalDate ngay = req.ngay();
        loiNgay(lop, ngay).ifPresent(loi -> {
            throw AppException.badRequest(loi);
        });

        Map<Integer, TreEm> treLop = treDangHoc(maLop).stream()
                .collect(Collectors.toMap(TreEm::getMaTre, Function.identity()));
        Set<Integer> daGap = new HashSet<>();
        for (LuuDiemDanhRequest.Muc m : req.ds()) {
            if (!treLop.containsKey(m.maTre())) {
                throw AppException.badRequest("Trẻ mã " + m.maTre() + " không đang học lớp " + lop.getTenLop());
            }
            if (!daGap.add(m.maTre())) {
                throw AppException.badRequest("Trẻ " + treLop.get(m.maTre()).getHoTen() + " bị gửi 2 lần");
            }
        }

        Map<Integer, DiemDanh> cu = diemDanhRepository.findByTreEm_MaTreInAndNgayDiemDanh(daGap, ngay).stream()
                .collect(Collectors.toMap(d -> d.getTreEm().getMaTre(), Function.identity()));
        GiaoVien gv = giaoVienRepository.getReferenceById(nd.maGiaoVien());
        LocalTime bayGio = ngay.equals(homNay()) ? LocalTime.now(clock).truncatedTo(ChronoUnit.MINUTES) : null;

        List<DiemDanh> luu = new ArrayList<>();
        List<ThongBaoService.ThuRieng> dsThu = new ArrayList<>();
        boolean homNay = ngay.equals(homNay());
        for (LuuDiemDanhRequest.Muc m : req.ds()) {
            TreEm tre = treLop.get(m.maTre());
            DiemDanh d = cu.get(m.maTre());
            String trangThaiCu = d == null ? null : d.getTrangThai();
            if (d == null) {
                d = new DiemDanh();
                d.setTreEm(tre);
                d.setNgayDiemDanh(ngay);
            }
            d.setLopHoc(lop);
            d.setTrangThai(m.trangThai());
            if (HangSo.TrangThaiDiemDanh.CO_MAT.equals(m.trangThai())) {
                LocalTime gioDen = m.gioDen() != null ? m.gioDen().truncatedTo(ChronoUnit.MINUTES)
                        : d.getGioDen() != null ? d.getGioDen() : bayGio;
                if (gioDen != null && d.getGioVe() != null && d.getGioVe().isBefore(gioDen)) {
                    throw AppException.badRequest("Giờ đến của " + tre.getHoTen() + " sau giờ về " + d.getGioVe());
                }
                d.setGioDen(gioDen);
                d.setCoAnBanTru(m.coAnBanTru() == null || m.coAnBanTru());
            } else {
                // Vắng: không có giờ đến / về, không tính bữa ăn bán trú
                d.setGioDen(null);
                d.setGioVe(null);
                d.setNguoiDon(null);
                d.setCoAnBanTru(false);
            }
            d.setNguoiCapNhat(gv);
            luu.add(d);
            if (homNay && !m.trangThai().equals(trangThaiCu)) {
                dsThu.add(thuDiemDanh(tre, lop, d));
            }
        }
        diemDanhRepository.saveAll(luu);
        diemDanhRepository.flush();
        thongBaoService.guiRieng(HangSo.LoaiThongBao.DIEM_DANH, dsThu, lop);
        return taoBangNgay(lop, ngay);
    }

    /** Trả trẻ: ghi giờ về + người đón. Trẻ phải đã được điểm danh "Có mặt" trong ngày. */
    @Transactional
    public DongDiemDanhDto traTre(NguoiDungHienTai nd, Integer maLop, Integer maTre, TraTreRequest req) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = lopHocRepository.findById(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        loiNgay(lop, req.ngay()).ifPresent(loi -> {
            throw AppException.badRequest(loi);
        });
        TreEm tre = treEmRepository.findChiTietByMaTre(maTre)
                .filter(t -> maLop.equals(t.getLopHienTai().getMaLop())
                        && HangSo.TrangThaiHoc.DANG_HOC.equals(t.getTrangThaiHoc()))
                .orElseThrow(() -> AppException.badRequest("Trẻ không đang học lớp " + lop.getTenLop()));
        DiemDanh d = diemDanhRepository.findByTreEm_MaTreAndNgayDiemDanh(maTre, req.ngay())
                .filter(x -> HangSo.TrangThaiDiemDanh.CO_MAT.equals(x.getTrangThai()))
                .orElseThrow(() -> AppException.badRequest(tre.getHoTen() + " chưa được điểm danh có mặt ngày "
                        + req.ngay().format(NGAY_VN)));

        LocalTime gioVe = req.gioVe() != null ? req.gioVe().truncatedTo(ChronoUnit.MINUTES)
                : req.ngay().equals(homNay()) ? LocalTime.now(clock).truncatedTo(ChronoUnit.MINUTES) : null;
        if (gioVe == null) {
            throw AppException.badRequest("Vui lòng nhập giờ về");
        }
        if (d.getGioDen() != null && gioVe.isBefore(d.getGioDen())) {
            throw AppException.badRequest("Giờ về phải sau giờ đến (" + d.getGioDen() + ")");
        }
        boolean lanDau = d.getGioVe() == null;
        d.setGioVe(gioVe);
        d.setNguoiDon(req.nguoiDon().trim());
        d.setNguoiCapNhat(giaoVienRepository.getReferenceById(nd.maGiaoVien()));
        diemDanhRepository.flush();
        if (lanDau && req.ngay().equals(homNay())) {
            // Chỉ báo lần trả đầu tiên trong ngày; sửa lại giờ / người đón thì không làm phiền phụ huynh nữa
            thongBaoService.guiRieng(HangSo.LoaiThongBao.DIEM_DANH, List.of(new ThongBaoService.ThuRieng(
                    maTaiKhoanPhuHuynh(tre), tre.getHoTen() + " đã được đón về",
                    "Bé " + tre.getHoTen() + " đã được " + d.getNguoiDon() + " đón lúc " + d.getGioVe().format(GIO)
                            + " ngày " + req.ngay().format(NGAY_VN) + ".")), lop);
        }

        boolean coDonNghi = !donXinNghiRepository.treCoDonNghi(List.of(maTre),
                HangSo.TrangThaiDonNghi.DA_XAC_NHAN, req.ngay()).isEmpty();
        return DongDiemDanhDto.from(TreTrongLopDto.from(tre), coDonNghi, d);
    }

    // ================================================================== Bảng tháng

    @Transactional(readOnly = true)
    public BangDiemDanhThangDto bangThang(NguoiDungHienTai nd, Integer maLop, YearMonth thang) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = lopHocRepository.findById(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        YearMonth t = thang == null ? YearMonth.now(clock) : thang;

        List<DiemDanh> dsDiemDanh = diemDanhRepository.findByLopHoc_MaLopAndNgayDiemDanhBetween(
                maLop, t.atDay(1), t.atEndOfMonth());
        // Hàng: trẻ đang học lớp + trẻ đã chuyển đi nhưng có điểm danh ở lớp này trong tháng
        Map<Integer, TreEm> tre = new LinkedHashMap<>();
        treDangHoc(maLop).forEach(x -> tre.put(x.getMaTre(), x));
        Set<Integer> conTrongLop = new HashSet<>(tre.keySet());
        List<TreEm> daChuyen = dsDiemDanh.stream().map(DiemDanh::getTreEm)
                .filter(x -> !tre.containsKey(x.getMaTre())).distinct().sorted(THU_TU_TEN).toList();
        daChuyen.forEach(x -> tre.put(x.getMaTre(), x));

        Map<Integer, List<DiemDanh>> theoTre = dsDiemDanh.stream()
                .collect(Collectors.groupingBy(d -> d.getTreEm().getMaTre()));
        List<BangDiemDanhThangDto.Hang> hang = tre.values().stream().map(x -> {
            List<DiemDanh> ds = theoTre.getOrDefault(x.getMaTre(), List.of()).stream()
                    .sorted(Comparator.comparing(DiemDanh::getNgayDiemDanh)).toList();
            return new BangDiemDanhThangDto.Hang(x.getMaTre(), x.getMaHocSinh(), x.getHoTen(),
                    conTrongLop.contains(x.getMaTre()),
                    ds.stream().map(d -> new BangDiemDanhThangDto.O(d.getNgayDiemDanh().getDayOfMonth(),
                            d.getTrangThai(), Boolean.TRUE.equals(d.getCoAnBanTru()))).toList(),
                    dem(ds, HangSo.TrangThaiDiemDanh.CO_MAT),
                    dem(ds, HangSo.TrangThaiDiemDanh.VANG_CO_PHEP),
                    dem(ds, HangSo.TrangThaiDiemDanh.VANG_KHONG_PHEP),
                    ds.stream().filter(d -> HangSo.TrangThaiDiemDanh.CO_MAT.equals(d.getTrangThai())
                            && Boolean.TRUE.equals(d.getCoAnBanTru())).count());
        }).toList();
        return new BangDiemDanhThangDto(lop.getMaLop(), lop.getTenLop(), t.toString(), t.lengthOfMonth(), hang);
    }

    // ================================================================== Nội bộ

    /** Sắp theo tên (từ cuối của họ tên) rồi họ tên đầy đủ, theo bảng chữ cái tiếng Việt - như sổ điểm danh giấy. */
    private static final Collator VI = Collator.getInstance(Locale.forLanguageTag("vi"));
    static final Comparator<TreEm> THU_TU_TEN = Comparator
            .comparing((TreEm t) -> ten(t.getHoTen()), VI)
            .thenComparing(TreEm::getHoTen, VI)
            .thenComparing(TreEm::getMaTre);

    private static String ten(String hoTen) {
        String s = hoTen.trim();
        return s.substring(s.lastIndexOf(' ') + 1);
    }

    /**
     * Thư báo phụ huynh khi trạng thái điểm danh HÔM NAY của con thay đổi (sửa ngày cũ thì không báo).
     */
    private ThongBaoService.ThuRieng thuDiemDanh(TreEm tre, LopHoc lop, DiemDanh d) {
        String be = "Bé " + tre.getHoTen();
        String ngay = d.getNgayDiemDanh().format(NGAY_VN);
        String tieuDe;
        String noiDung;
        switch (d.getTrangThai()) {
            case HangSo.TrangThaiDiemDanh.CO_MAT -> {
                tieuDe = tre.getHoTen() + " đã đến lớp";
                noiDung = be + " đã đến lớp " + lop.getTenLop()
                        + (d.getGioDen() != null ? " lúc " + d.getGioDen().format(GIO) : "") + " ngày " + ngay + "."
                        + (Boolean.TRUE.equals(d.getCoAnBanTru()) ? "" : " Hôm nay bé không ăn bán trú tại trường.");
            }
            case HangSo.TrangThaiDiemDanh.VANG_CO_PHEP -> {
                tieuDe = tre.getHoTen() + " nghỉ có phép hôm nay";
                noiDung = be + " được ghi nhận vắng có phép ngày " + ngay + " (lớp " + lop.getTenLop() + ").";
            }
            default -> {
                tieuDe = tre.getHoTen() + " vắng mặt hôm nay";
                noiDung = be + " chưa đến lớp " + lop.getTenLop() + " ngày " + ngay
                        + " và chưa có đơn xin nghỉ. Phụ huynh vui lòng liên hệ giáo viên chủ nhiệm.";
            }
        }
        return new ThongBaoService.ThuRieng(maTaiKhoanPhuHuynh(tre), tieuDe, noiDung);
    }

    private static Integer maTaiKhoanPhuHuynh(TreEm tre) {
        return tre.getPhuHuynh().getTaiKhoan().getMaTaiKhoan();
    }

    private static long dem(List<DiemDanh> ds, String trangThai) {
        return ds.stream().filter(d -> trangThai.equals(d.getTrangThai())).count();
    }

    private LocalDate homNay() {
        return LocalDate.now(clock);
    }

    private List<TreEm> treDangHoc(Integer maLop) {
        return treEmRepository.findWithPhuHuynhByLopHienTai_MaLopAndTrangThaiHoc(maLop, HangSo.TrangThaiHoc.DANG_HOC)
                .stream().sorted(THU_TU_TEN).toList();
    }

    /** Lý do không được điểm danh ngày này (rỗng = được). */
    private Optional<String> loiNgay(LopHoc lop, LocalDate ngay) {
        LocalDate homNay = homNay();
        NamHoc nam = lop.getNamHoc();
        if (ngay.isAfter(homNay)) {
            return Optional.of("Chưa đến ngày " + ngay.format(NGAY_VN) + ", không điểm danh trước được");
        }
        if (ngay.isBefore(nam.getNgayBatDau()) || ngay.isAfter(nam.getNgayKetThuc())) {
            return Optional.of("Ngày " + ngay.format(NGAY_VN) + " nằm ngoài năm học " + nam.getTenNamHoc());
        }
        if (ngay.isBefore(homNay.minusDays(SO_NGAY_DUOC_SUA))) {
            return Optional.of("Chỉ sửa được điểm danh trong " + SO_NGAY_DUOC_SUA
                    + " ngày gần nhất. Cần sửa ngày cũ hơn, vui lòng báo quản trị");
        }
        return Optional.empty();
    }

    private DiemDanhNgayDto taoBangNgay(LopHoc lop, LocalDate ngay) {
        List<TreEm> dsTre = treDangHoc(lop.getMaLop());
        List<Integer> ids = dsTre.stream().map(TreEm::getMaTre).toList();
        Map<Integer, DiemDanh> diemDanh = ids.isEmpty() ? Map.of()
                : diemDanhRepository.findByTreEm_MaTreInAndNgayDiemDanh(ids, ngay).stream()
                .collect(Collectors.toMap(d -> d.getTreEm().getMaTre(), Function.identity()));
        Set<Integer> coDon = ids.isEmpty() ? Set.of()
                : new HashSet<>(donXinNghiRepository.treCoDonNghi(ids, HangSo.TrangThaiDonNghi.DA_XAC_NHAN, ngay));

        List<DongDiemDanhDto> ds = dsTre.stream()
                .map(t -> DongDiemDanhDto.from(TreTrongLopDto.from(t), coDon.contains(t.getMaTre()), diemDanh.get(t.getMaTre())))
                .toList();
        long coMat = ds.stream().filter(d -> HangSo.TrangThaiDiemDanh.CO_MAT.equals(d.trangThai())).count();
        long coPhep = ds.stream().filter(d -> HangSo.TrangThaiDiemDanh.VANG_CO_PHEP.equals(d.trangThai())).count();
        long khongPhep = ds.stream().filter(d -> HangSo.TrangThaiDiemDanh.VANG_KHONG_PHEP.equals(d.trangThai())).count();
        Optional<String> loi = loiNgay(lop, ngay);
        return new DiemDanhNgayDto(lop.getMaLop(), lop.getTenLop(), ngay, loi.isEmpty(), loi.orElse(null),
                coMat, coPhep, khongPhep, ds.size() - coMat - coPhep - khongPhep, ds);
    }
}
