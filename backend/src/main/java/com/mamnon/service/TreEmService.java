package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.admin.ChuyenLopRequest;
import com.mamnon.dto.admin.TreEmDto;
import com.mamnon.dto.admin.TreEmRequest;
import com.mamnon.entity.KhoiLop;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.PhuHuynhRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.storage.AnhHopLe;
import com.mamnon.storage.LuuTruAnh;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Admin quản lý hồ sơ trẻ: tạo/sửa, xếp lớp, chuyển lớp/lên lớp, đổi trạng thái học, ảnh đại diện.
 *
 * <p>Thiết kế chỉ có MaLopHienTai (không có bảng lịch sử lớp): lên lớp là đổi lớp hiện tại; các bản ghi cũ
 * (điểm danh, hóa đơn...) vẫn giữ MaLop của năm trước nên lịch sử không mất.
 */
@Service
@RequiredArgsConstructor
public class TreEmService {

    public static final String CANH_BAO_LECH_TUOI = "LECH_TUOI";
    private static final String THU_MUC_ANH = "tre-em";

    private final TreEmRepository treEmRepository;
    private final LopHocRepository lopHocRepository;
    private final PhuHuynhRepository phuHuynhRepository;
    private final LuuTruAnh luuTruAnh;

    @Transactional(readOnly = true)
    public TrangDto<TreEmDto> danhSach(Integer maNamHoc, Integer maLop, String trangThai, String tuKhoa, Pageable pageable) {
        String tu = tuKhoa == null || tuKhoa.isBlank() ? null : tuKhoa.trim();
        String tt = trangThai == null || trangThai.isBlank() ? null : trangThai;
        return TrangDto.tu(treEmRepository.timKiem(maNamHoc, maLop, tt, tu, pageable), TreEmDto::from);
    }

    @Transactional(readOnly = true)
    public TreEmDto chiTiet(Integer maTre) {
        return TreEmDto.from(timTre(maTre));
    }

    @Transactional
    public TreEmDto tao(TreEmRequest req) {
        PhuHuynh ph = timPhuHuynh(req.maPhuHuynh());
        LopHoc lop = khoaLop(req.maLop());
        kiemTraSiSo(lop, 1, List.of());
        kiemTraTuoi(List.of(new ThongTinTuoi(req.hoTen().trim(), req.ngaySinh())), lop, req.boQuaCanhBaoTuoi());

        TreEm t = new TreEm();
        ganThongTin(t, req);
        t.setPhuHuynh(ph);
        t.setLopHienTai(lop);
        t.setTrangThaiHoc(HangSo.TrangThaiHoc.DANG_HOC);
        t.setMaHocSinh(sinhMaHocSinh(lop));
        return TreEmDto.from(treEmRepository.save(t));
    }

    @Transactional
    public TreEmDto sua(Integer maTre, TreEmRequest req) {
        TreEm t = timTre(maTre);
        boolean doiLop = !t.getLopHienTai().getMaLop().equals(req.maLop());
        boolean doiNgaySinh = !t.getNgaySinh().equals(req.ngaySinh());
        LopHoc lop = doiLop ? khoaLop(req.maLop()) : t.getLopHienTai();
        if (doiLop && HangSo.TrangThaiHoc.DANG_HOC.equals(t.getTrangThaiHoc())) {
            kiemTraSiSo(lop, 1, List.of(maTre));
        }
        if (doiLop || doiNgaySinh) {
            kiemTraTuoi(List.of(new ThongTinTuoi(req.hoTen().trim(), req.ngaySinh())), lop, req.boQuaCanhBaoTuoi());
        }
        if (!t.getPhuHuynh().getMaPhuHuynh().equals(req.maPhuHuynh())) {
            t.setPhuHuynh(timPhuHuynh(req.maPhuHuynh()));
        }
        ganThongTin(t, req);
        t.setLopHienTai(lop);
        return TreEmDto.from(t);
    }

    /**
     * Chuyển lớp trong năm hoặc lên lớp sang năm học mới. Chỉ chuyển trẻ "Đang học";
     * kiểm tra sĩ số lớp đích (đã khóa dòng lớp) và độ tuổi theo khối của lớp đích.
     */
    @Transactional
    public List<TreEmDto> chuyenLop(ChuyenLopRequest req) {
        List<TreEm> ds = timNhieuTre(req.dsMaTre());
        List<String> khongDangHoc = ds.stream()
                .filter(t -> !HangSo.TrangThaiHoc.DANG_HOC.equals(t.getTrangThaiHoc()))
                .map(t -> t.getHoTen() + " (" + t.getTrangThaiHoc() + ")").toList();
        if (!khongDangHoc.isEmpty()) {
            throw AppException.badRequest("Chỉ chuyển được trẻ đang học: " + gon(khongDangHoc));
        }
        LopHoc dich = khoaLop(req.maLopDich());
        List<TreEm> canChuyen = ds.stream().filter(t -> !t.getLopHienTai().getMaLop().equals(dich.getMaLop())).toList();
        if (canChuyen.isEmpty()) {
            throw AppException.badRequest("Các trẻ đã chọn đều đang ở lớp " + dich.getTenLop());
        }
        kiemTraSiSo(dich, canChuyen.size(), List.of());
        kiemTraTuoi(canChuyen.stream().map(t -> new ThongTinTuoi(t.getHoTen(), t.getNgaySinh())).toList(),
                dich, req.boQuaCanhBaoTuoi());
        canChuyen.forEach(t -> t.setLopHienTai(dich));
        return ds.stream().map(TreEmDto::from).toList();
    }

    /** Bảo lưu / tốt nghiệp / đi học lại. Đi học lại thì lớp hiện tại phải còn chỗ. */
    @Transactional
    public List<TreEmDto> doiTrangThai(List<Integer> dsMaTre, String trangThai) {
        List<TreEm> ds = timNhieuTre(dsMaTre);
        if (HangSo.TrangThaiHoc.DANG_HOC.equals(trangThai)) {
            Map<Integer, List<TreEm>> quayLaiTheoLop = ds.stream()
                    .filter(t -> !HangSo.TrangThaiHoc.DANG_HOC.equals(t.getTrangThaiHoc()))
                    .collect(Collectors.groupingBy(t -> t.getLopHienTai().getMaLop(), LinkedHashMap::new, Collectors.toList()));
            for (Map.Entry<Integer, List<TreEm>> e : quayLaiTheoLop.entrySet()) {
                kiemTraSiSo(khoaLop(e.getKey()), e.getValue().size(), List.of());
            }
        }
        ds.forEach(t -> t.setTrangThaiHoc(trangThai));
        return ds.stream().map(TreEmDto::from).toList();
    }

    @Transactional
    public TreEmDto capNhatAnh(Integer maTre, MultipartFile file) {
        TreEm t = timTre(maTre);
        AnhHopLe anh = AnhHopLe.kiemTra(file);
        t.setAnhDaiDien(luuTruAnh.luu(anh, THU_MUC_ANH));
        return TreEmDto.from(t);
    }

    // ================================================================== Quy tắc

    /** Đếm trẻ đang học trong lớp (đã khóa dòng lớp), bỏ qua các trẻ đang được sửa. */
    private void kiemTraSiSo(LopHoc lop, int soThem, Collection<Integer> boQua) {
        long hienTai = treEmRepository.countByLopHienTai_MaLopAndTrangThaiHocAndMaTreNotIn(lop.getMaLop(),
                HangSo.TrangThaiHoc.DANG_HOC, boQua.isEmpty() ? List.of(-1) : boQua);
        if (hienTai + soThem > lop.getSiSoToiDa()) {
            long conTrong = Math.max(0, lop.getSiSoToiDa() - hienTai);
            throw AppException.conflict("Lớp " + lop.getTenLop() + " đã có " + hienTai + "/" + lop.getSiSoToiDa()
                    + " trẻ, chỉ còn " + conTrong + " chỗ trống");
        }
    }

    /**
     * Tuổi tính theo NĂM SINH như cách các trường mầm non xếp lớp: năm bắt đầu năm học - năm sinh
     * (VD năm học 2026-2027: trẻ sinh 2021 là 5 tuổi => Khối Lá 60-72 tháng). Lệch thì cảnh báo,
     * admin xác nhận (boQua = true) vẫn xếp được, vì có trường hợp học sớm / học muộn.
     */
    private void kiemTraTuoi(List<ThongTinTuoi> ds, LopHoc lop, boolean boQua) {
        if (boQua) {
            return;
        }
        KhoiLop khoi = lop.getKhoi();
        int namHoc = lop.getNamHoc().getNgayBatDau().getYear();
        List<String> lech = new ArrayList<>();
        for (ThongTinTuoi t : ds) {
            int thang = tuoiThangTheoNamSinh(t.ngaySinh(), namHoc);
            if (thang < khoi.getDoTuoiTu() || thang > khoi.getDoTuoiDen()) {
                lech.add(t.hoTen() + " (sinh năm " + t.ngaySinh().getYear() + ", " + moTaThang(thang) + ")");
            }
        }
        if (!lech.isEmpty()) {
            throw AppException.canhBao(CANH_BAO_LECH_TUOI, "Không đúng độ tuổi " + khoi.getTenKhoi() + " ("
                    + moTaThang(khoi.getDoTuoiTu()) + " - " + moTaThang(khoi.getDoTuoiDen()) + ") trong năm học "
                    + lop.getNamHoc().getTenNamHoc() + ": " + gon(lech) + ". Bạn vẫn muốn xếp vào lớp " + lop.getTenLop() + "?");
        }
    }

    static int tuoiThangTheoNamSinh(LocalDate ngaySinh, int namBatDauNamHoc) {
        return (namBatDauNamHoc - ngaySinh.getYear()) * 12;
    }

    static String moTaThang(int thang) {
        if (thang < 24) {
            return thang + " tháng";
        }
        return thang % 12 == 0 ? thang / 12 + " tuổi" : thang / 12 + " tuổi " + thang % 12 + " tháng";
    }

    /** Mã học sinh: HS + năm bắt đầu năm học của lớp + số thứ tự 3 chữ số (HS2026031). */
    private String sinhMaHocSinh(LopHoc lop) {
        String tienTo = "HS" + lop.getNamHoc().getNgayBatDau().getYear();
        Integer lonNhat = treEmRepository.soThuTuLonNhat(tienTo);
        return tienTo + String.format("%03d", (lonNhat == null ? 0 : lonNhat) + 1);
    }

    // ================================================================== Hỗ trợ

    private record ThongTinTuoi(String hoTen, LocalDate ngaySinh) {
    }

    private static void ganThongTin(TreEm t, TreEmRequest req) {
        t.setHoTen(req.hoTen().trim());
        t.setBiDanh(chuanHoa(req.biDanh()));
        t.setNgaySinh(req.ngaySinh());
        t.setGioiTinh(req.gioiTinh());
        t.setTienSuDiUng(chuanHoa(req.tienSuDiUng()));
        t.setNguoiDuaDonChoPhep(chuanHoa(req.nguoiDuaDonChoPhep()));
    }

    private TreEm timTre(Integer maTre) {
        return treEmRepository.findChiTietByMaTre(maTre).orElseThrow(() -> AppException.notFound("Không tìm thấy hồ sơ trẻ"));
    }

    private List<TreEm> timNhieuTre(List<Integer> dsMaTre) {
        Set<Integer> ma = new HashSet<>(dsMaTre);
        List<TreEm> ds = treEmRepository.findChiTietByMaTreIn(ma);
        if (ds.size() != ma.size()) {
            throw AppException.notFound("Có hồ sơ trẻ không tồn tại, vui lòng tải lại danh sách");
        }
        return ds;
    }

    private PhuHuynh timPhuHuynh(Integer maPhuHuynh) {
        return phuHuynhRepository.findWithTaiKhoanByMaPhuHuynh(maPhuHuynh)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy phụ huynh"));
    }

    private LopHoc khoaLop(Integer maLop) {
        return lopHocRepository.khoaDeXepTre(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp học"));
    }

    /** Liệt kê tối đa 5 tên, còn lại ghi "và N trẻ khác". */
    private static String gon(List<String> ds) {
        if (ds.size() <= 5) {
            return String.join(", ", ds);
        }
        return String.join(", ", ds.subList(0, 5)) + " và " + (ds.size() - 5) + " trẻ khác";
    }

    private static String chuanHoa(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
