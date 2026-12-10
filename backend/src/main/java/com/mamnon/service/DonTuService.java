package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.dontu.DonNghiDto;
import com.mamnon.dto.dontu.DonThuocDto;
import com.mamnon.dto.dontu.TaoDonNghiRequest;
import com.mamnon.dto.dontu.XuLyDonNghiRequest;
import com.mamnon.entity.DiemDanh;
import com.mamnon.entity.DonDanThuoc;
import com.mamnon.entity.DonXinNghi;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.NamHoc;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.DonDanThuocRepository;
import com.mamnon.repository.DonXinNghiRepository;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.PhanCongGiangDayRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.storage.AnhHopLe;
import com.mamnon.storage.LuuTruAnh;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Đơn từ phụ huynh gửi giáo viên:
 * <ul>
 *   <li>Đơn xin nghỉ: phụ huynh gửi / hủy khi còn chờ; giáo viên lớp xác nhận hoặc từ chối (cập nhật có điều kiện,
 *       chỉ 1 người xử lý được). Xác nhận => các ngày học (thứ 2-6) trong khoảng nghỉ thành "Vắng có phép",
 *       không ăn bán trú (học phí bán trú tính từ điểm danh); ngày trẻ thực tế đã "Có mặt" giữ nguyên.</li>
 *   <li>Đơn dặn thuốc: phụ huynh gửi (kèm ảnh đơn thuốc nếu có); giáo viên xác nhận "Đã cho uống" trong ngày.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class DonTuService {

    public static final int SO_NGAY_NGHI_TOI_DA = 30;
    public static final int XIN_TRUOC_TOI_DA = 60;
    public static final int XIN_BU_TOI_DA = NgayLamViec.SO_NGAY_DUOC_SUA;
    public static final int DAN_THUOC_TRUOC_TOI_DA = 14;
    private static final DateTimeFormatter NGAY = NgayLamViec.NGAY_VN;
    private static final DateTimeFormatter NGAY_NGAN = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<String> DON_CON_HIEU_LUC =
            List.of(HangSo.TrangThaiDonNghi.CHO_DUYET, HangSo.TrangThaiDonNghi.DA_XAC_NHAN);

    private final OwnershipService ownership;
    private final NgayLamViec ngayLamViec;
    private final Clock clock;
    private final TreEmRepository treEmRepository;
    private final LopHocRepository lopHocRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final PhanCongGiangDayRepository phanCongRepository;
    private final DonXinNghiRepository donNghiRepository;
    private final DonDanThuocRepository donThuocRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final ThongBaoService thongBaoService;
    private final LuuTruAnh luuTruAnh;

    // ================================================================== Đơn xin nghỉ - phụ huynh

    @Transactional(readOnly = true)
    public List<DonNghiDto> donNghiCuaCon(NguoiDungHienTai nd, Integer maTre) {
        ownership.phuHuynhCuaTre(nd, maTre);
        return donNghiRepository.findByTreEm_MaTreOrderByNgayGuiDesc(maTre).stream().map(this::sangDto).toList();
    }

    @Transactional
    public DonNghiDto taoDonNghi(NguoiDungHienTai nd, Integer maTre, TaoDonNghiRequest req) {
        ownership.phuHuynhCuaTre(nd, maTre);
        TreEm tre = treDangHoc(maTre);
        LocalDate homNay = ngayLamViec.homNay();
        LocalDate tu = req.tuNgay();
        LocalDate den = req.denNgay();
        if (den.isBefore(tu)) {
            throw AppException.badRequest("Ngày kết thúc phải từ ngày bắt đầu trở đi");
        }
        if (tu.isBefore(homNay.minusDays(XIN_BU_TOI_DA))) {
            throw AppException.badRequest("Chỉ xin nghỉ bù cho tối đa " + XIN_BU_TOI_DA + " ngày trước");
        }
        if (den.isAfter(homNay.plusDays(XIN_TRUOC_TOI_DA))) {
            throw AppException.badRequest("Chỉ xin nghỉ trước tối đa " + XIN_TRUOC_TOI_DA + " ngày");
        }
        if (ChronoUnit.DAYS.between(tu, den) + 1 > SO_NGAY_NGHI_TOI_DA) {
            throw AppException.badRequest("Mỗi đơn nghỉ tối đa " + SO_NGAY_NGHI_TOI_DA + " ngày, nghỉ dài hơn vui lòng liên hệ nhà trường");
        }
        NamHoc nam = tre.getLopHienTai().getNamHoc();
        if (tu.isBefore(nam.getNgayBatDau()) || den.isAfter(nam.getNgayKetThuc())) {
            throw AppException.badRequest("Ngày nghỉ phải nằm trong năm học " + nam.getTenNamHoc());
        }
        if (soNgayHoc(tu, den) == 0) {
            throw AppException.badRequest("Khoảng ngày đã chọn không có ngày học nào (thứ 2 - thứ 6)");
        }
        if (donNghiRepository.existsByTreEm_MaTreAndTrangThaiDuyetInAndTuNgayLessThanEqualAndDenNgayGreaterThanEqual(
                maTre, DON_CON_HIEU_LUC, den, tu)) {
            throw AppException.conflict("Đã có đơn nghỉ (đang chờ hoặc đã xác nhận) trùng ngày với đơn này");
        }

        DonXinNghi d = new DonXinNghi();
        d.setTreEm(tre);
        d.setPhuHuynh(tre.getPhuHuynh());
        d.setTuNgay(tu);
        d.setDenNgay(den);
        d.setLyDo(req.lyDo().trim());
        donNghiRepository.saveAndFlush(d);

        baoGiaoVien(tre, HangSo.LoaiThongBao.NOI_BO, "Đơn xin nghỉ: " + tre.getHoTen(),
                "Phụ huynh xin cho bé " + tre.getHoTen() + " nghỉ " + khoang(tu, den) + ". Lý do: "
                        + catNgan(d.getLyDo(), 150));
        return sangDto(d);
    }

    @Transactional
    public void huyDonNghi(NguoiDungHienTai nd, Integer maTre, Integer maDonNghi) {
        ownership.phuHuynhCuaTre(nd, maTre);
        donNghiRepository.findById(maDonNghi).filter(d -> d.getTreEm().getMaTre().equals(maTre))
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn nghỉ"));
        if (donNghiRepository.xoaNeuChoDuyet(maDonNghi, HangSo.TrangThaiDonNghi.CHO_DUYET) == 0) {
            throw AppException.conflict("Đơn đã được cô xử lý, không hủy được");
        }
    }

    // ================================================================== Đơn xin nghỉ - giáo viên

    @Transactional(readOnly = true)
    public List<DonNghiDto> donNghiCuaLop(NguoiDungHienTai nd, Integer maLop, String trangThai) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        String tt = trangThai == null || trangThai.isBlank() ? null : trangThai;
        return donNghiRepository.cuaLop(maLop, tt).stream().map(this::sangDto).toList();
    }

    @Transactional(readOnly = true)
    public long demDonNghiCho(NguoiDungHienTai nd, Integer maLop) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        return donNghiRepository.countByTreEm_LopHienTai_MaLopAndTrangThaiDuyet(maLop, HangSo.TrangThaiDonNghi.CHO_DUYET);
    }

    /**
     * Xác nhận / từ chối. Khóa dòng lớp trước (cùng khóa với lưu điểm danh) vì xác nhận sẽ ghi điểm danh.
     */
    @Transactional
    public DonNghiDto xuLyDonNghi(NguoiDungHienTai nd, Integer maLop, Integer maDonNghi, XuLyDonNghiRequest req) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        lopHocRepository.khoaDeXepTre(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        donNghiRepository.findChiTietByMaDonNghi(maDonNghi)
                .filter(d -> maLop.equals(d.getTreEm().getLopHienTai().getMaLop()))
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn nghỉ"));
        if (donNghiRepository.xuLy(maDonNghi, req.trangThai(), HangSo.TrangThaiDonNghi.CHO_DUYET) == 0) {
            throw AppException.conflict("Đơn đã được xử lý trước đó");
        }
        // xuLy() đã clear persistence context => đọc lại
        DonXinNghi d = donNghiRepository.findChiTietByMaDonNghi(maDonNghi).orElseThrow();
        TreEm tre = d.getTreEm();
        boolean xacNhan = HangSo.TrangThaiDonNghi.DA_XAC_NHAN.equals(req.trangThai());
        String ghiChu = req.ghiChu() == null || req.ghiChu().isBlank() ? "" : " Cô nhắn: " + req.ghiChu().trim();
        if (xacNhan) {
            int soNgay = ghiVangCoPhep(d, giaoVienRepository.getReferenceById(nd.maGiaoVien()));
            thongBaoService.guiRieng(HangSo.LoaiThongBao.DIEM_DANH, List.of(new ThongBaoService.ThuRieng(
                    taiKhoanPhuHuynh(tre), "Đơn nghỉ của " + tre.getHoTen() + " đã được xác nhận",
                    "Cô đã xác nhận cho bé " + tre.getHoTen() + " nghỉ " + khoang(d.getTuNgay(), d.getDenNgay())
                            + " (" + soNgay + " ngày học, không tính tiền ăn)." + ghiChu)), tre.getLopHienTai());
        } else {
            thongBaoService.guiRieng(HangSo.LoaiThongBao.DIEM_DANH, List.of(new ThongBaoService.ThuRieng(
                    taiKhoanPhuHuynh(tre), "Đơn nghỉ của " + tre.getHoTen() + " chưa được chấp nhận",
                    "Đơn xin nghỉ " + khoang(d.getTuNgay(), d.getDenNgay()) + " của bé " + tre.getHoTen()
                            + " bị từ chối." + ghiChu)), tre.getLopHienTai());
        }
        return sangDto(d);
    }

    /** Ghi "Vắng có phép" (không ăn) cho các ngày học trong khoảng nghỉ, trong năm học; giữ ngày đã "Có mặt". */
    private int ghiVangCoPhep(DonXinNghi d, GiaoVien gv) {
        TreEm tre = d.getTreEm();
        LopHoc lop = tre.getLopHienTai();
        NamHoc nam = lop.getNamHoc();
        LocalDate tu = d.getTuNgay().isBefore(nam.getNgayBatDau()) ? nam.getNgayBatDau() : d.getTuNgay();
        LocalDate den = d.getDenNgay().isAfter(nam.getNgayKetThuc()) ? nam.getNgayKetThuc() : d.getDenNgay();
        Map<LocalDate, DiemDanh> cu = diemDanhRepository
                .findByTreEm_MaTreAndNgayDiemDanhBetweenOrderByNgayDiemDanhAsc(tre.getMaTre(), tu, den).stream()
                .collect(Collectors.toMap(DiemDanh::getNgayDiemDanh, Function.identity()));
        List<DiemDanh> luu = new ArrayList<>();
        for (LocalDate ngay = tu; !ngay.isAfter(den); ngay = ngay.plusDays(1)) {
            if (!laNgayHoc(ngay)) {
                continue;
            }
            DiemDanh dd = cu.get(ngay);
            if (dd != null && HangSo.TrangThaiDiemDanh.CO_MAT.equals(dd.getTrangThai())) {
                continue; // bé thực tế đã đến lớp
            }
            if (dd == null) {
                dd = new DiemDanh();
                dd.setTreEm(tre);
                dd.setNgayDiemDanh(ngay);
            }
            dd.setLopHoc(lop);
            dd.setTrangThai(HangSo.TrangThaiDiemDanh.VANG_CO_PHEP);
            dd.setGioDen(null);
            dd.setGioVe(null);
            dd.setNguoiDon(null);
            dd.setCoAnBanTru(false);
            dd.setNguoiCapNhat(gv);
            luu.add(dd);
        }
        diemDanhRepository.saveAll(luu);
        diemDanhRepository.flush();
        return luu.size();
    }

    // ================================================================== Đơn dặn thuốc - phụ huynh

    @Transactional(readOnly = true)
    public List<DonThuocDto> donThuocCuaCon(NguoiDungHienTai nd, Integer maTre) {
        ownership.phuHuynhCuaTre(nd, maTre);
        return donThuocRepository.findByTreEm_MaTreOrderByNgayApDungDescMaDonThuocDesc(maTre).stream()
                .map(DonThuocDto::from).toList();
    }

    @Transactional
    public DonThuocDto taoDonThuoc(NguoiDungHienTai nd, Integer maTre, LocalDate ngayApDung, String chiTietThuoc,
                                   MultipartFile anh) {
        ownership.phuHuynhCuaTre(nd, maTre);
        TreEm tre = treDangHoc(maTre);
        LocalDate homNay = ngayLamViec.homNay();
        if (ngayApDung == null) {
            throw AppException.badRequest("Vui lòng chọn ngày uống thuốc");
        }
        if (ngayApDung.isBefore(homNay)) {
            throw AppException.badRequest("Không dặn thuốc cho ngày đã qua");
        }
        if (ngayApDung.isAfter(homNay.plusDays(DAN_THUOC_TRUOC_TOI_DA))) {
            throw AppException.badRequest("Chỉ dặn thuốc trước tối đa " + DAN_THUOC_TRUOC_TOI_DA + " ngày");
        }
        if (chiTietThuoc == null || chiTietThuoc.isBlank()) {
            throw AppException.badRequest("Vui lòng ghi tên thuốc, liều lượng và giờ uống");
        }
        if (chiTietThuoc.trim().length() > 1000) {
            throw AppException.badRequest("Nội dung dặn thuốc tối đa 1000 ký tự");
        }
        String url = anh == null || anh.isEmpty() ? null : luuTruAnh.luu(AnhHopLe.kiemTra(anh), "don-thuoc");

        DonDanThuoc d = new DonDanThuoc();
        d.setTreEm(tre);
        d.setPhuHuynh(tre.getPhuHuynh());
        d.setNgayApDung(ngayApDung);
        d.setChiTietThuoc(chiTietThuoc.trim());
        d.setAnhDonThuoc(url);
        donThuocRepository.saveAndFlush(d);

        baoGiaoVien(tre, HangSo.LoaiThongBao.DAN_THUOC, "Dặn thuốc: " + tre.getHoTen(),
                "Ngày " + ngayApDung.format(NGAY) + ": " + catNgan(d.getChiTietThuoc(), 150));
        return DonThuocDto.from(d);
    }

    @Transactional
    public void huyDonThuoc(NguoiDungHienTai nd, Integer maTre, Integer maDonThuoc) {
        ownership.phuHuynhCuaTre(nd, maTre);
        donThuocRepository.findById(maDonThuoc).filter(d -> d.getTreEm().getMaTre().equals(maTre))
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn thuốc"));
        if (donThuocRepository.xoaNeuChuaUong(maDonThuoc, HangSo.TrangThaiUong.CHUA_UONG) == 0) {
            throw AppException.conflict("Cô đã cho bé uống thuốc, không hủy được đơn");
        }
    }

    // ================================================================== Đơn dặn thuốc - giáo viên

    @Transactional(readOnly = true)
    public List<DonThuocDto> donThuocCuaLop(NguoiDungHienTai nd, Integer maLop, LocalDate ngay) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        return donThuocRepository.findByTreEm_LopHienTai_MaLopAndNgayApDungOrderByMaDonThuocAsc(
                maLop, ngay == null ? ngayLamViec.homNay() : ngay).stream().map(DonThuocDto::from).toList();
    }

    @Transactional
    public DonThuocDto choUong(NguoiDungHienTai nd, Integer maLop, Integer maDonThuoc) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        DonDanThuoc d = donThuocRepository.findChiTietByMaDonThuoc(maDonThuoc)
                .filter(x -> maLop.equals(x.getTreEm().getLopHienTai().getMaLop()))
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đơn thuốc"));
        LocalDate homNay = ngayLamViec.homNay();
        if (!d.getNgayApDung().equals(homNay)) {
            throw AppException.badRequest("Chỉ xác nhận cho uống thuốc trong ngày " + d.getNgayApDung().format(NGAY));
        }
        TreEm tre = d.getTreEm();
        diemDanhRepository.findByTreEm_MaTreAndNgayDiemDanh(tre.getMaTre(), homNay)
                .filter(x -> !HangSo.TrangThaiDiemDanh.CO_MAT.equals(x.getTrangThai()))
                .ifPresent(x -> {
                    throw AppException.badRequest(tre.getHoTen() + " vắng hôm nay, không cho uống thuốc được");
                });
        LocalDateTime luc = LocalDateTime.now(clock).truncatedTo(ChronoUnit.MINUTES);
        GiaoVien gv = giaoVienRepository.getReferenceById(nd.maGiaoVien());
        if (donThuocRepository.xacNhanChoUong(maDonThuoc, HangSo.TrangThaiUong.DA_CHO_UONG,
                HangSo.TrangThaiUong.CHUA_UONG, luc, gv) == 0) {
            throw AppException.conflict("Đơn thuốc này đã được xác nhận cho uống trước đó");
        }
        DonDanThuoc moi = donThuocRepository.findChiTietByMaDonThuoc(maDonThuoc).orElseThrow();
        TreEm treMoi = moi.getTreEm();
        thongBaoService.guiRieng(HangSo.LoaiThongBao.DAN_THUOC, List.of(new ThongBaoService.ThuRieng(
                taiKhoanPhuHuynh(treMoi), treMoi.getHoTen() + " đã được cho uống thuốc",
                "Cô " + moi.getGiaoVienXacNhan().getHoTen() + " đã cho bé " + treMoi.getHoTen() + " uống thuốc lúc "
                        + luc.format(GIO) + " theo đơn dặn ngày " + moi.getNgayApDung().format(NGAY_NGAN) + ".")),
                treMoi.getLopHienTai());
        return DonThuocDto.from(moi);
    }

    // ================================================================== Nội bộ

    private TreEm treDangHoc(Integer maTre) {
        TreEm tre = treEmRepository.findChiTietByMaTre(maTre)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy trẻ"));
        if (!HangSo.TrangThaiHoc.DANG_HOC.equals(tre.getTrangThaiHoc()) || tre.getLopHienTai() == null) {
            throw AppException.badRequest("Bé " + tre.getHoTen() + " hiện không đang học, không gửi đơn được");
        }
        return tre;
    }

    /** Báo cho các giáo viên phụ trách lớp hiện tại của trẻ. */
    private void baoGiaoVien(TreEm tre, String loai, String tieuDe, String noiDung) {
        LopHoc lop = tre.getLopHienTai();
        List<ThongBaoService.ThuRieng> ds = phanCongRepository.taiKhoanGiaoVienCuaLop(lop.getMaLop()).stream()
                .distinct().map(tk -> new ThongBaoService.ThuRieng(tk, tieuDe, noiDung)).toList();
        thongBaoService.guiRieng(loai, ds, lop);
    }

    private DonNghiDto sangDto(DonXinNghi d) {
        return DonNghiDto.from(d, soNgayHoc(d.getTuNgay(), d.getDenNgay()));
    }

    static boolean laNgayHoc(LocalDate ngay) {
        DayOfWeek t = ngay.getDayOfWeek();
        return t != DayOfWeek.SATURDAY && t != DayOfWeek.SUNDAY;
    }

    static long soNgayHoc(LocalDate tu, LocalDate den) {
        return tu.datesUntil(den.plusDays(1)).filter(DonTuService::laNgayHoc).count();
    }

    private static String khoang(LocalDate tu, LocalDate den) {
        return tu.equals(den) ? "ngày " + tu.format(NGAY) : "từ " + tu.format(NGAY_NGAN) + " đến " + den.format(NGAY);
    }

    private static Integer taiKhoanPhuHuynh(TreEm tre) {
        return tre.getPhuHuynh().getTaiKhoan().getMaTaiKhoan();
    }

    private static String catNgan(String s, int toiDa) {
        return s.length() <= toiDa ? s : s.substring(0, toiDa - 1) + "…";
    }
}
