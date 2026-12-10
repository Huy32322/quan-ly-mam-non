package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.admin.KhoiLopRequest;
import com.mamnon.dto.admin.LopHocDto;
import com.mamnon.dto.admin.LopHocRequest;
import com.mamnon.dto.admin.NamHocDto;
import com.mamnon.dto.admin.NamHocRequest;
import com.mamnon.dto.admin.PhanCongDto;
import com.mamnon.dto.admin.PhanCongRequest;
import com.mamnon.dto.publicsite.KhoiLopDto;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.KhoiLop;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.NamHoc;
import com.mamnon.entity.PhanCongGiangDay;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.KhoiLopRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.NamHocRepository;
import com.mamnon.repository.PhanCongGiangDayRepository;
import com.mamnon.repository.TreEmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Admin quản lý năm học, khối lớp, lớp học và phân công giáo viên vào lớp. */
@Service
@RequiredArgsConstructor
public class LopHocService {

    /** Chủ nhiệm đứng trước, sau đó theo tên giáo viên. */
    private static final Comparator<PhanCongDto> THU_TU_PHAN_CONG = Comparator
            .comparing((PhanCongDto p) -> !HangSo.VaiTroLop.CHU_NHIEM.equals(p.vaiTroLop()))
            .thenComparing(PhanCongDto::hoTenGiaoVien);

    private final NamHocRepository namHocRepository;
    private final KhoiLopRepository khoiLopRepository;
    private final LopHocRepository lopHocRepository;
    private final PhanCongGiangDayRepository phanCongRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final TreEmRepository treEmRepository;

    // ================================================================== Năm học

    @Transactional(readOnly = true)
    public List<NamHocDto> danhSachNamHoc() {
        Map<Integer, Long> soLop = new HashMap<>();
        for (Object[] r : lopHocRepository.demLopTheoNamHoc()) {
            soLop.put((Integer) r[0], (Long) r[1]);
        }
        return namHocRepository.findAllByOrderByNgayBatDauDesc().stream()
                .map(n -> NamHocDto.from(n, soLop.getOrDefault(n.getMaNamHoc(), 0L))).toList();
    }

    @Transactional
    public NamHocDto taoNamHoc(NamHocRequest req) {
        kiemTraNamHoc(req, null);
        NamHoc n = new NamHoc();
        ganThongTin(n, req);
        n.setDangHienHanh(false);
        return NamHocDto.from(namHocRepository.save(n), 0);
    }

    @Transactional
    public NamHocDto suaNamHoc(Integer maNamHoc, NamHocRequest req) {
        NamHoc n = timNamHoc(maNamHoc);
        kiemTraNamHoc(req, maNamHoc);
        ganThongTin(n, req);
        return NamHocDto.from(n, demLop(maNamHoc));
    }

    /**
     * Đặt năm hiện hành: bỏ cờ các năm khác rồi mới bật năm này, trong cùng transaction.
     * Hai admin bấm cùng lúc: câu UPDATE thứ hai chờ khóa dòng của câu thứ nhất, kết quả cuối vẫn chỉ 01 năm;
     * nếu có xung đột thì index lọc UX_NamHoc_HienHanh chặn lại (=> 409), không bao giờ ra 2 năm hiện hành.
     */
    @Transactional
    public NamHocDto datHienHanh(Integer maNamHoc) {
        timNamHoc(maNamHoc);
        namHocRepository.boHienHanhNamKhac(maNamHoc);
        namHocRepository.datHienHanh(maNamHoc);
        return NamHocDto.from(timNamHoc(maNamHoc), demLop(maNamHoc));
    }

    @Transactional
    public void xoaNamHoc(Integer maNamHoc) {
        NamHoc n = timNamHoc(maNamHoc);
        if (Boolean.TRUE.equals(n.getDangHienHanh())) {
            throw AppException.conflict("Không thể xóa năm học đang hiện hành");
        }
        if (lopHocRepository.existsByNamHoc_MaNamHoc(maNamHoc)) {
            throw AppException.conflict("Năm học " + n.getTenNamHoc() + " đã có lớp, không thể xóa");
        }
        namHocRepository.delete(n);
    }

    private void kiemTraNamHoc(NamHocRequest req, Integer maNamHoc) {
        if (!req.ngayKetThuc().isAfter(req.ngayBatDau())) {
            throw AppException.badRequest("Ngày kết thúc phải sau ngày bắt đầu");
        }
        String[] nam = req.tenNamHoc().split("-");
        if (Integer.parseInt(nam[1]) != Integer.parseInt(nam[0]) + 1) {
            throw AppException.badRequest("Tên năm học phải là 2 năm liên tiếp, VD 2026-2027");
        }
        boolean trungTen = maNamHoc == null ? namHocRepository.existsByTenNamHoc(req.tenNamHoc())
                : namHocRepository.existsByTenNamHocAndMaNamHocNot(req.tenNamHoc(), maNamHoc);
        if (trungTen) {
            throw AppException.conflict("Năm học " + req.tenNamHoc() + " đã tồn tại");
        }
        if (namHocRepository.coChongLan(req.ngayBatDau(), req.ngayKetThuc(), maNamHoc)) {
            throw AppException.conflict("Khoảng thời gian bị chồng lấn với một năm học khác");
        }
    }

    private static void ganThongTin(NamHoc n, NamHocRequest req) {
        n.setTenNamHoc(req.tenNamHoc());
        n.setNgayBatDau(req.ngayBatDau());
        n.setNgayKetThuc(req.ngayKetThuc());
    }

    private NamHoc timNamHoc(Integer maNamHoc) {
        return namHocRepository.findById(maNamHoc).orElseThrow(() -> AppException.notFound("Không tìm thấy năm học"));
    }

    private long demLop(Integer maNamHoc) {
        return lopHocRepository.findByNamHoc_MaNamHocOrderByKhoi_DoTuoiTuAscTenLopAsc(maNamHoc).size();
    }

    // ================================================================== Khối lớp

    @Transactional(readOnly = true)
    public List<KhoiLopDto> danhSachKhoi() {
        return khoiLopRepository.findAllByOrderByDoTuoiTuAsc().stream().map(KhoiLopDto::from).toList();
    }

    @Transactional
    public KhoiLopDto taoKhoi(KhoiLopRequest req) {
        kiemTraKhoi(req, null);
        KhoiLop k = new KhoiLop();
        ganThongTin(k, req);
        return KhoiLopDto.from(khoiLopRepository.save(k));
    }

    @Transactional
    public KhoiLopDto suaKhoi(Integer maKhoi, KhoiLopRequest req) {
        KhoiLop k = timKhoi(maKhoi);
        kiemTraKhoi(req, maKhoi);
        ganThongTin(k, req);
        return KhoiLopDto.from(k);
    }

    @Transactional
    public void xoaKhoi(Integer maKhoi) {
        KhoiLop k = timKhoi(maKhoi);
        if (lopHocRepository.existsByKhoi_MaKhoi(maKhoi)) {
            throw AppException.conflict(k.getTenKhoi() + " đã có lớp, không thể xóa");
        }
        khoiLopRepository.delete(k);
        // Thực đơn / thông báo theo khối cũng tham chiếu tới khối: flush ngay để lỗi FK thành 409 tại đây
        khoiLopRepository.flush();
    }

    private void kiemTraKhoi(KhoiLopRequest req, Integer maKhoi) {
        if (req.doTuoiDen() < req.doTuoiTu()) {
            throw AppException.badRequest("Độ tuổi đến phải lớn hơn hoặc bằng độ tuổi từ");
        }
        String ten = req.tenKhoi().trim();
        boolean trung = maKhoi == null ? khoiLopRepository.existsByTenKhoi(ten)
                : khoiLopRepository.existsByTenKhoiAndMaKhoiNot(ten, maKhoi);
        if (trung) {
            throw AppException.conflict("Khối '" + ten + "' đã tồn tại");
        }
    }

    private static void ganThongTin(KhoiLop k, KhoiLopRequest req) {
        k.setTenKhoi(req.tenKhoi().trim());
        k.setDoTuoiTu(req.doTuoiTu());
        k.setDoTuoiDen(req.doTuoiDen());
    }

    private KhoiLop timKhoi(Integer maKhoi) {
        return khoiLopRepository.findById(maKhoi).orElseThrow(() -> AppException.notFound("Không tìm thấy khối lớp"));
    }

    // ================================================================== Lớp học

    /** maNamHoc null => năm hiện hành. */
    @Transactional(readOnly = true)
    public List<LopHocDto> danhSachLop(Integer maNamHoc) {
        Integer ma = maNamHoc != null ? maNamHoc : namHocRepository.findByDangHienHanhTrue()
                .map(NamHoc::getMaNamHoc).orElse(null);
        if (ma == null) {
            return List.of();
        }
        Map<Integer, Long> siSo = new HashMap<>();
        for (Object[] r : treEmRepository.demTheoLop(ma, HangSo.TrangThaiHoc.DANG_HOC)) {
            siSo.put((Integer) r[0], (Long) r[1]);
        }
        Map<Integer, List<PhanCongDto>> phanCong = phanCongRepository.findByLopHoc_NamHoc_MaNamHoc(ma).stream()
                .map(PhanCongDto::from)
                .collect(Collectors.groupingBy(PhanCongDto::maLop));
        return lopHocRepository.findByNamHoc_MaNamHocOrderByKhoi_DoTuoiTuAscTenLopAsc(ma).stream()
                .map(l -> LopHocDto.from(l, siSo.getOrDefault(l.getMaLop(), 0L),
                        phanCong.getOrDefault(l.getMaLop(), List.of()).stream().sorted(THU_TU_PHAN_CONG).toList()))
                .toList();
    }

    @Transactional
    public LopHocDto taoLop(LopHocRequest req) {
        if (req.maNamHoc() == null) {
            throw AppException.badRequest("Vui lòng chọn năm học");
        }
        String ten = req.tenLop().trim();
        if (lopHocRepository.existsByTenLopAndNamHoc_MaNamHoc(ten, req.maNamHoc())) {
            throw AppException.conflict("Lớp '" + ten + "' đã có trong năm học này");
        }
        LopHoc l = new LopHoc();
        l.setNamHoc(timNamHoc(req.maNamHoc()));
        ganThongTin(l, req);
        return LopHocDto.from(lopHocRepository.save(l), 0, List.of());
    }

    @Transactional
    public LopHocDto suaLop(Integer maLop, LopHocRequest req) {
        LopHoc l = timLop(maLop);
        String ten = req.tenLop().trim();
        if (lopHocRepository.existsByTenLopAndNamHoc_MaNamHocAndMaLopNot(ten, l.getNamHoc().getMaNamHoc(), maLop)) {
            throw AppException.conflict("Lớp '" + ten + "' đã có trong năm học này");
        }
        long siSo = treEmRepository.countByLopHienTai_MaLopAndTrangThaiHoc(maLop, HangSo.TrangThaiHoc.DANG_HOC);
        if (req.siSoToiDa() < siSo) {
            throw AppException.badRequest("Lớp đang có " + siSo + " trẻ, sĩ số tối đa không được nhỏ hơn");
        }
        ganThongTin(l, req);
        return LopHocDto.from(l, siSo, phanCongCuaLop(maLop));
    }

    @Transactional
    public void xoaLop(Integer maLop) {
        LopHoc l = timLop(maLop);
        long soTre = treEmRepository.countByLopHienTai_MaLop(maLop);
        if (soTre > 0) {
            throw AppException.conflict("Lớp " + l.getTenLop() + " đang có " + soTre + " hồ sơ trẻ, không thể xóa");
        }
        // Xóa qua entity (không dùng câu DELETE hàng loạt): phân công đã nạp trong persistence context
        // sẽ không còn trỏ tới lớp vừa xóa (nếu không Hibernate báo lỗi TransientPropertyValueException)
        phanCongRepository.deleteAll(phanCongRepository.findByLopHoc_MaLop(maLop));
        lopHocRepository.delete(l);
        // Điểm danh / hóa đơn / thông báo cũ cũng tham chiếu tới lớp: flush ngay để lỗi FK thành 409 tại đây
        lopHocRepository.flush();
    }

    private void ganThongTin(LopHoc l, LopHocRequest req) {
        l.setTenLop(req.tenLop().trim());
        l.setKhoi(timKhoi(req.maKhoi()));
        l.setSiSoToiDa(req.siSoToiDa());
        l.setPhongHoc(req.phongHoc() == null || req.phongHoc().isBlank() ? null : req.phongHoc().trim());
    }

    private LopHoc timLop(Integer maLop) {
        return lopHocRepository.findWithKhoiByMaLop(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp học"));
    }

    // ================================================================== Phân công giảng dạy

    @Transactional(readOnly = true)
    public List<PhanCongDto> phanCongCuaLop(Integer maLop) {
        timLop(maLop);
        return phanCongRepository.findByLopHoc_MaLop(maLop).stream().map(PhanCongDto::from)
                .sorted(THU_TU_PHAN_CONG).toList();
    }

    /**
     * Quy tắc: mỗi lớp 01 chủ nhiệm (có index lọc trong CSDL), không phân công trùng giáo viên vào cùng lớp,
     * một giáo viên chủ nhiệm tối đa 01 lớp trong một năm học, không phân công tài khoản đang bị khóa.
     */
    @Transactional
    public PhanCongDto phanCong(Integer maLop, PhanCongRequest req) {
        LopHoc lop = timLop(maLop);
        GiaoVien gv = giaoVienRepository.findWithTaiKhoanByMaGiaoVien(req.maGiaoVien())
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giáo viên"));
        if (!Boolean.TRUE.equals(gv.getTaiKhoan().getTrangThai())) {
            throw AppException.badRequest("Tài khoản của giáo viên " + gv.getHoTen() + " đang bị khóa");
        }
        if (phanCongRepository.existsByLopHoc_MaLopAndGiaoVien_MaGiaoVien(maLop, gv.getMaGiaoVien())) {
            throw AppException.conflict("Giáo viên " + gv.getHoTen() + " đã được phân công vào lớp " + lop.getTenLop());
        }
        if (HangSo.VaiTroLop.CHU_NHIEM.equals(req.vaiTroLop())) {
            phanCongRepository.findByLopHoc_MaLopAndVaiTroLop(maLop, HangSo.VaiTroLop.CHU_NHIEM).ifPresent(p -> {
                throw AppException.conflict("Lớp " + lop.getTenLop() + " đã có giáo viên chủ nhiệm: "
                        + p.getGiaoVien().getHoTen());
            });
            List<PhanCongGiangDay> chuNhiemKhac = phanCongRepository
                    .findByGiaoVien_MaGiaoVienAndVaiTroLopAndLopHoc_NamHoc_MaNamHoc(
                            gv.getMaGiaoVien(), HangSo.VaiTroLop.CHU_NHIEM, lop.getNamHoc().getMaNamHoc());
            if (!chuNhiemKhac.isEmpty()) {
                throw AppException.conflict("Giáo viên " + gv.getHoTen() + " đã chủ nhiệm lớp "
                        + chuNhiemKhac.getFirst().getLopHoc().getTenLop() + " trong năm học này");
            }
        }
        PhanCongGiangDay p = new PhanCongGiangDay();
        p.setLopHoc(lop);
        p.setGiaoVien(gv);
        p.setVaiTroLop(req.vaiTroLop());
        return PhanCongDto.from(phanCongRepository.save(p));
    }

    @Transactional
    public void huyPhanCong(Integer maPhanCong) {
        PhanCongGiangDay p = phanCongRepository.findById(maPhanCong)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy phân công"));
        phanCongRepository.delete(p);
    }
}
