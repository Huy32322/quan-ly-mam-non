package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.suckhoe.DongSucKhoeDto;
import com.mamnon.dto.suckhoe.LuuSucKhoeRequest;
import com.mamnon.dto.suckhoe.SoDoDto;
import com.mamnon.dto.suckhoe.SucKhoeLopDto;
import com.mamnon.dto.suckhoe.TangTruongDto;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.SucKhoeDinhKy;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.SucKhoeDinhKyRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sức khỏe định kỳ: giáo viên nhập chiều cao / cân nặng cả lớp theo ngày đo (quy tắc 7 ngày như điểm danh),
 * BMI và đánh giá tham khảo tính ở máy chủ (DanhGiaBmi). Phụ huynh xem lịch sử + biểu đồ tăng trưởng của con.
 */
@Service
@RequiredArgsConstructor
public class SucKhoeService {

    /** Chiều cao giảm quá mức này so với lần đo trước => nghi nhập nhầm. */
    static final BigDecimal GIAM_CAO_TOI_DA = new BigDecimal("3");
    private static final DecimalFormat SO = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.of("vi", "VN")));

    private final OwnershipService ownership;
    private final NgayLamViec ngayLamViec;
    private final LopHocRepository lopHocRepository;
    private final TreEmRepository treEmRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final SucKhoeDinhKyRepository sucKhoeRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final ThongBaoService thongBaoService;

    // ================================================================== Giáo viên

    @Transactional(readOnly = true)
    public SucKhoeLopDto bangNgay(NguoiDungHienTai nd, Integer maLop, LocalDate ngay) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = lopHocRepository.findById(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        return taoBang(lop, ngay == null ? ngayLamViec.homNay() : ngay);
    }

    @Transactional
    public SucKhoeLopDto luu(NguoiDungHienTai nd, Integer maLop, LuuSucKhoeRequest req) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LocalDate ngay = req.ngay();
        LopHoc lop = khoaLop(maLop, ngay);
        Map<Integer, TreEm> treLop = treLop(maLop);
        Set<Integer> dsMa = new HashSet<>();
        for (LuuSucKhoeRequest.Muc m : req.ds()) {
            if (!dsMa.add(m.maTre())) {
                throw AppException.badRequest("Trẻ mã " + m.maTre() + " bị gửi 2 lần");
            }
        }
        kiemTraTre(lop, treLop, dsMa, ngay);
        Map<Integer, SucKhoeDinhKy> cu = sucKhoeRepository.findByTreEm_MaTreInAndNgayDo(dsMa, ngay).stream()
                .collect(Collectors.toMap(s -> s.getTreEm().getMaTre(), Function.identity()));
        Map<Integer, SucKhoeDinhKy> truoc = lanDoTruoc(dsMa, ngay);

        GiaoVien gv = giaoVienRepository.getReferenceById(nd.maGiaoVien());
        List<SucKhoeDinhKy> luu = new ArrayList<>();
        List<ThongBaoService.ThuRieng> dsThu = new ArrayList<>();
        for (LuuSucKhoeRequest.Muc m : req.ds()) {
            TreEm tre = treLop.get(m.maTre());
            SucKhoeDinhKy t = truoc.get(m.maTre());
            if (t != null && t.getChieuCaoCm().subtract(m.chieuCaoCm()).compareTo(GIAM_CAO_TOI_DA) > 0) {
                throw AppException.badRequest("Chiều cao của " + tre.getHoTen() + " (" + so(m.chieuCaoCm())
                        + " cm) thấp hơn lần đo ngày " + t.getNgayDo().format(NgayLamViec.NGAY_VN) + " ("
                        + so(t.getChieuCaoCm()) + " cm), vui lòng kiểm tra lại");
            }
            SucKhoeDinhKy s = cu.get(m.maTre());
            boolean moi = s == null;
            if (moi) {
                s = new SucKhoeDinhKy();
                s.setTreEm(tre);
                s.setNgayDo(ngay);
            }
            BigDecimal bmi = DanhGiaBmi.bmi(m.chieuCaoCm(), m.canNangKg());
            int tuoiThang = (int) ChronoUnit.MONTHS.between(tre.getNgaySinh(), ngay);
            s.setChieuCaoCm(m.chieuCaoCm());
            s.setCanNangKg(m.canNangKg());
            s.setChiSoBMI(bmi);
            s.setDanhGiaTheChat(m.danhGiaTheChat() == null || m.danhGiaTheChat().isBlank()
                    ? DanhGiaBmi.danhGia(bmi, tuoiThang) : m.danhGiaTheChat().trim());
            s.setGiaoVien(gv);
            luu.add(s);
            if (moi) {
                dsThu.add(new ThongBaoService.ThuRieng(tre.getPhuHuynh().getTaiKhoan().getMaTaiKhoan(),
                        "Kết quả đo sức khỏe của " + tre.getHoTen(), "Ngày " + ngay.format(NgayLamViec.NGAY_VN)
                        + ": cao " + so(m.chieuCaoCm()) + " cm, nặng " + so(m.canNangKg()) + " kg, BMI " + so(bmi)
                        + (s.getDanhGiaTheChat() == null ? "" : " (" + s.getDanhGiaTheChat() + ")")
                        + ". Xem biểu đồ trong mục Tăng trưởng."));
            }
        }
        sucKhoeRepository.saveAll(luu);
        sucKhoeRepository.flush();
        thongBaoService.guiRieng(HangSo.LoaiThongBao.NOI_BO, dsThu, lop);
        return taoBang(lop, ngay);
    }

    /** Xóa số đo nhập nhầm của 1 trẻ trong ngày (cùng quy tắc ngày như khi nhập). */
    @Transactional
    public SucKhoeLopDto xoa(NguoiDungHienTai nd, Integer maLop, Integer maTre, LocalDate ngay) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        if (ngay == null) {
            throw AppException.badRequest("Vui lòng chọn ngày đo");
        }
        LopHoc lop = khoaLop(maLop, ngay);
        kiemTraTre(lop, treLop(maLop), Set.of(maTre), null);
        SucKhoeDinhKy s = sucKhoeRepository.findByTreEm_MaTreInAndNgayDo(Set.of(maTre), ngay).stream().findFirst()
                .orElseThrow(() -> AppException.notFound("Trẻ chưa có số đo ngày " + ngay.format(NgayLamViec.NGAY_VN)));
        sucKhoeRepository.delete(s);
        sucKhoeRepository.flush();
        return taoBang(lop, ngay);
    }

    // ================================================================== Phụ huynh

    @Transactional(readOnly = true)
    public TangTruongDto tangTruong(NguoiDungHienTai nd, Integer maTre) {
        ownership.phuHuynhCuaTre(nd, maTre);
        TreEm tre = treEmRepository.findById(maTre).orElseThrow(() -> AppException.notFound("Không tìm thấy trẻ"));
        List<SoDoDto> ds = sucKhoeRepository.findByTreEm_MaTreOrderByNgayDoAsc(maTre).stream()
                .map(s -> SoDoDto.from(s, tre.getNgaySinh())).toList();
        return new TangTruongDto(tre.getMaTre(), tre.getHoTen(), tre.getGioiTinh(), tre.getNgaySinh(), ds);
    }

    // ================================================================== Nội bộ

    private LopHoc khoaLop(Integer maLop, LocalDate ngay) {
        LopHoc lop = lopHocRepository.khoaDeXepTre(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        ngayLamViec.loiNgaySua(lop, ngay, NgayLamViec.SUC_KHOE).ifPresent(loi -> {
            throw AppException.badRequest(loi);
        });
        return lop;
    }

    private Map<Integer, TreEm> treLop(Integer maLop) {
        return treEmRepository.findWithPhuHuynhByLopHienTai_MaLopAndTrangThaiHoc(maLop, HangSo.TrangThaiHoc.DANG_HOC)
                .stream().collect(Collectors.toMap(TreEm::getMaTre, Function.identity()));
    }

    /** Trẻ phải đang học lớp; ngay != null: trẻ vắng ngày đó thì không có số đo. */
    private void kiemTraTre(LopHoc lop, Map<Integer, TreEm> treLop, Set<Integer> dsMaTre, LocalDate ngay) {
        for (Integer maTre : dsMaTre) {
            if (!treLop.containsKey(maTre)) {
                throw AppException.badRequest("Trẻ mã " + maTre + " không đang học lớp " + lop.getTenLop());
            }
        }
        if (ngay == null) {
            return;
        }
        diemDanhRepository.findByTreEm_MaTreInAndNgayDiemDanh(dsMaTre, ngay).stream()
                .filter(d -> !HangSo.TrangThaiDiemDanh.CO_MAT.equals(d.getTrangThai()))
                .findFirst()
                .ifPresent(d -> {
                    throw AppException.badRequest(treLop.get(d.getTreEm().getMaTre()).getHoTen() + " vắng ngày "
                            + ngay.format(NgayLamViec.NGAY_VN) + ", không nhập số đo được");
                });
    }

    /** Lần đo gần nhất trước ngày truyền vào của từng trẻ. */
    private Map<Integer, SucKhoeDinhKy> lanDoTruoc(Set<Integer> dsMaTre, LocalDate ngay) {
        Map<Integer, SucKhoeDinhKy> kq = new HashMap<>();
        if (dsMaTre.isEmpty()) {
            return kq;
        }
        for (SucKhoeDinhKy s : sucKhoeRepository.findByTreEm_MaTreInAndNgayDoLessThanOrderByNgayDoDesc(dsMaTre, ngay)) {
            kq.putIfAbsent(s.getTreEm().getMaTre(), s);
        }
        return kq;
    }

    private SucKhoeLopDto taoBang(LopHoc lop, LocalDate ngay) {
        List<TreEm> dsTre = treLop(lop.getMaLop()).values().stream().sorted(DiemDanhService.THU_TU_TEN).toList();
        Set<Integer> ids = dsTre.stream().map(TreEm::getMaTre).collect(Collectors.toSet());
        Map<Integer, SucKhoeDinhKy> homNay = ids.isEmpty() ? Map.of()
                : sucKhoeRepository.findByTreEm_MaTreInAndNgayDo(ids, ngay).stream()
                .collect(Collectors.toMap(s -> s.getTreEm().getMaTre(), Function.identity()));
        Map<Integer, SucKhoeDinhKy> truoc = lanDoTruoc(ids, ngay);
        List<DongSucKhoeDto> ds = dsTre.stream().map(t -> {
            SucKhoeDinhKy a = truoc.get(t.getMaTre());
            SucKhoeDinhKy b = homNay.get(t.getMaTre());
            return new DongSucKhoeDto(t.getMaTre(), t.getHoTen(), t.getGioiTinh(), t.getNgaySinh(), t.getAnhDaiDien(),
                    ChronoUnit.MONTHS.between(t.getNgaySinh(), ngay),
                    a == null ? null : SoDoDto.from(a, t.getNgaySinh()), b == null ? null : SoDoDto.from(b, t.getNgaySinh()));
        }).toList();
        var loi = ngayLamViec.loiNgaySua(lop, ngay, NgayLamViec.SUC_KHOE);
        return new SucKhoeLopDto(lop.getMaLop(), lop.getTenLop(), ngay, loi.isEmpty(), loi.orElse(null), homNay.size(), ds);
    }

    private static synchronized String so(BigDecimal x) {
        return SO.format(x);
    }
}
