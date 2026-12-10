package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.giaovien.TreTrongLopDto;
import com.mamnon.dto.solienlac.AnhAlbumDto;
import com.mamnon.dto.solienlac.DongSoLienLacDto;
import com.mamnon.dto.solienlac.LuuSoLienLacRequest;
import com.mamnon.dto.solienlac.PhanHoiRequest;
import com.mamnon.dto.solienlac.SoLienLacDto;
import com.mamnon.dto.solienlac.SoLienLacLopDto;
import com.mamnon.entity.DiemDanh;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.SoLienLacNgay;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.PhanCongGiangDayRepository;
import com.mamnon.repository.SoLienLacNgayRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.storage.AnhHopLe;
import com.mamnon.storage.LuuTruAnh;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sổ liên lạc điện tử 2 chiều + album ảnh (bảng SoLienLacNgay, ảnh lưu dạng mảng JSON URL trong AlbumAnhJson).
 * <ul>
 *   <li>Giáo viên ghi ăn / ngủ / vệ sinh / nhận xét cho cả lớp, đăng ảnh hoạt động và gắn cho các trẻ có trong ảnh
 *       (phụ huynh chỉ thấy ảnh gắn với con mình).</li>
 *   <li>Phụ huynh xem theo tháng, xem album, phản hồi lại cô (báo cho các giáo viên của lớp).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class SoLienLacService {

    public static final int SO_ANH_MOI_LAN = 10;
    public static final int SO_ANH_MOI_NGAY = 20;
    private static final String THU_MUC_ANH = "album";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final OwnershipService ownership;
    private final NgayLamViec ngayLamViec;
    private final LopHocRepository lopHocRepository;
    private final TreEmRepository treEmRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final SoLienLacNgayRepository soLienLacRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final PhanCongGiangDayRepository phanCongRepository;
    private final ThongBaoService thongBaoService;
    private final LuuTruAnh luuTruAnh;

    // ================================================================== Giáo viên

    @Transactional(readOnly = true)
    public SoLienLacLopDto bangNgay(NguoiDungHienTai nd, Integer maLop, LocalDate ngay) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = lopHocRepository.findById(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        return taoBang(lop, ngay == null ? ngayLamViec.homNay() : ngay);
    }

    @Transactional
    public SoLienLacLopDto luu(NguoiDungHienTai nd, Integer maLop, LuuSoLienLacRequest req) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = khoaLop(maLop, req.ngay());
        LocalDate ngay = req.ngay();
        Map<Integer, TreEm> treLop = treLop(maLop);
        Set<Integer> daGap = new HashSet<>();
        for (LuuSoLienLacRequest.Muc m : req.ds()) {
            if (!daGap.add(m.maTre())) {
                throw AppException.badRequest("Trẻ mã " + m.maTre() + " bị gửi 2 lần");
            }
        }
        kiemTraTre(lop, treLop, daGap, ngay);

        Map<Integer, SoLienLacNgay> cu = soLienLacCua(daGap, ngay);
        GiaoVien gv = giaoVienRepository.getReferenceById(nd.maGiaoVien());
        String tenGv = giaoVienRepository.findById(nd.maGiaoVien()).map(GiaoVien::getHoTen).orElse("");
        List<ThongBaoService.ThuRieng> dsThu = new ArrayList<>();
        List<SoLienLacNgay> luu = new ArrayList<>();
        for (LuuSoLienLacRequest.Muc m : req.ds()) {
            TreEm tre = treLop.get(m.maTre());
            SoLienLacNgay s = cu.get(m.maTre());
            boolean coNoiDungMoi = !trong(m.tinhTrangAn()) || !trong(m.tinhTrangNgu())
                    || !trong(m.tinhTrangVeSinh()) || !trong(m.nhanXetGiaoVien());
            if (s == null) {
                if (!coNoiDungMoi) {
                    continue; // không tạo dòng rỗng
                }
                s = new SoLienLacNgay();
                s.setTreEm(tre);
                s.setNgayGhiNhan(ngay);
            }
            boolean truocDoChuaGhi = !coNoiDungGiaoVien(s);
            s.setTinhTrangAn(chuan(m.tinhTrangAn()));
            s.setTinhTrangNgu(chuan(m.tinhTrangNgu()));
            s.setTinhTrangVeSinh(chuan(m.tinhTrangVeSinh()));
            s.setNhanXetGiaoVien(chuan(m.nhanXetGiaoVien()));
            s.setGiaoVien(gv);
            luu.add(s);
            // Chỉ báo lần đầu cô ghi sổ của ngày (sửa lại sau đó không làm phiền phụ huynh)
            if (truocDoChuaGhi && coNoiDungGiaoVien(s)) {
                dsThu.add(new ThongBaoService.ThuRieng(maTaiKhoanPhuHuynh(tre), "Sổ liên lạc của " + tre.getHoTen(),
                        "Cô " + tenGv + " đã ghi sổ liên lạc ngày " + ngay.format(NgayLamViec.NGAY_VN)
                                + " của bé " + tre.getHoTen() + ". " + tomTat(s)));
            }
        }
        soLienLacRepository.saveAll(luu);
        soLienLacRepository.flush();
        thongBaoService.guiRieng(HangSo.LoaiThongBao.NOI_BO, dsThu, lop);
        return taoBang(lop, ngay);
    }

    /**
     * Đăng ảnh hoạt động: mỗi file lưu 01 lần rồi gắn URL vào album của từng trẻ được chọn.
     * Kiểm tra hết các file trước khi lưu file nào (1 file sai => không lưu gì).
     */
    @Transactional
    public SoLienLacLopDto dangAnh(NguoiDungHienTai nd, Integer maLop, LocalDate ngay, List<Integer> dsMaTre,
                                   List<MultipartFile> files) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        if (ngay == null) {
            throw AppException.badRequest("Vui lòng chọn ngày");
        }
        LopHoc lop = khoaLop(maLop, ngay);
        Set<Integer> chon = dsMaTre == null ? Set.of() : new LinkedHashSet<>(dsMaTre);
        if (chon.isEmpty()) {
            throw AppException.badRequest("Vui lòng chọn ít nhất 1 trẻ có trong ảnh");
        }
        List<MultipartFile> dsFile = files == null ? List.of() : files.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (dsFile.isEmpty()) {
            throw AppException.badRequest("Vui lòng chọn ảnh");
        }
        if (dsFile.size() > SO_ANH_MOI_LAN) {
            throw AppException.badRequest("Mỗi lần đăng tối đa " + SO_ANH_MOI_LAN + " ảnh");
        }
        Map<Integer, TreEm> treLop = treLop(maLop);
        kiemTraTre(lop, treLop, chon, ngay);
        Map<Integer, SoLienLacNgay> cu = soLienLacCua(chon, ngay);
        for (Integer maTre : chon) {
            SoLienLacNgay s = cu.get(maTre);
            int daCo = s == null ? 0 : docAlbum(s.getAlbumAnhJson()).size();
            if (daCo + dsFile.size() > SO_ANH_MOI_NGAY) {
                throw AppException.badRequest("Album ngày này của " + treLop.get(maTre).getHoTen() + " đã có " + daCo
                        + " ảnh, tối đa " + SO_ANH_MOI_NGAY + " ảnh mỗi ngày");
            }
        }
        List<AnhHopLe> anh = dsFile.stream().map(AnhHopLe::kiemTra).toList();
        List<String> urls = anh.stream().map(a -> luuTruAnh.luu(a, THU_MUC_ANH)).toList();

        GiaoVien gv = giaoVienRepository.getReferenceById(nd.maGiaoVien());
        List<ThongBaoService.ThuRieng> dsThu = new ArrayList<>();
        for (Integer maTre : chon) {
            TreEm tre = treLop.get(maTre);
            SoLienLacNgay s = cu.get(maTre);
            if (s == null) {
                s = new SoLienLacNgay();
                s.setTreEm(tre);
                s.setNgayGhiNhan(ngay);
                s.setGiaoVien(gv);
            }
            List<String> album = new ArrayList<>(docAlbum(s.getAlbumAnhJson()));
            album.addAll(urls);
            s.setAlbumAnhJson(JSON.writeValueAsString(album));
            soLienLacRepository.save(s);
            dsThu.add(new ThongBaoService.ThuRieng(maTaiKhoanPhuHuynh(tre), "Ảnh mới của " + tre.getHoTen(),
                    "Cô vừa đăng " + urls.size() + " ảnh hoạt động ngày " + ngay.format(NgayLamViec.NGAY_VN)
                            + " có bé " + tre.getHoTen() + ". Xem trong mục Sổ liên lạc > Album."));
        }
        soLienLacRepository.flush();
        thongBaoService.guiRieng(HangSo.LoaiThongBao.NOI_BO, dsThu, lop);
        return taoBang(lop, ngay);
    }

    /** Gỡ 01 ảnh khỏi album của 01 trẻ (ảnh vẫn còn trong album của các trẻ khác cùng ảnh). */
    @Transactional
    public SoLienLacLopDto xoaAnh(NguoiDungHienTai nd, Integer maLop, Integer maTre, LocalDate ngay, String url) {
        ownership.giaoVienPhuTrachLop(nd, maLop);
        LopHoc lop = khoaLop(maLop, ngay);
        kiemTraTre(lop, treLop(maLop), Set.of(maTre), null);
        SoLienLacNgay s = soLienLacRepository.findByTreEm_MaTreAndNgayGhiNhan(maTre, ngay)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy ảnh"));
        List<String> album = new ArrayList<>(docAlbum(s.getAlbumAnhJson()));
        if (!album.remove(url)) {
            throw AppException.notFound("Không tìm thấy ảnh");
        }
        s.setAlbumAnhJson(album.isEmpty() ? null : JSON.writeValueAsString(album));
        soLienLacRepository.flush();
        return taoBang(lop, ngay);
    }

    // ================================================================== Phụ huynh

    @Transactional(readOnly = true)
    public List<SoLienLacDto> thangCuaCon(NguoiDungHienTai nd, Integer maTre, YearMonth thang) {
        ownership.phuHuynhCuaTre(nd, maTre);
        YearMonth t = thang == null ? YearMonth.from(ngayLamViec.homNay()) : thang;
        return soLienLacRepository.findByTreEm_MaTreAndNgayGhiNhanBetweenOrderByNgayGhiNhanDesc(
                maTre, t.atDay(1), t.atEndOfMonth()).stream().map(this::sangDto).toList();
    }

    @Transactional(readOnly = true)
    public List<AnhAlbumDto> albumCuaCon(NguoiDungHienTai nd, Integer maTre) {
        ownership.phuHuynhCuaTre(nd, maTre);
        List<AnhAlbumDto> kq = new ArrayList<>();
        for (SoLienLacNgay s : soLienLacRepository.findByTreEm_MaTreAndAlbumAnhJsonIsNotNullOrderByNgayGhiNhanDesc(maTre)) {
            List<String> album = docAlbum(s.getAlbumAnhJson());
            for (int i = album.size() - 1; i >= 0; i--) { // ảnh đăng sau hiện trước
                kq.add(new AnhAlbumDto(album.get(i), s.getNgayGhiNhan(), s.getMaNhatKy()));
            }
        }
        return kq;
    }

    /** Phụ huynh phản hồi sổ liên lạc (trong 7 ngày gần nhất). Có nội dung mới => báo các giáo viên của lớp. */
    @Transactional
    public SoLienLacDto phanHoi(NguoiDungHienTai nd, Integer maTre, Integer maNhatKy, PhanHoiRequest req) {
        ownership.phuHuynhCuaTre(nd, maTre);
        SoLienLacNgay s = soLienLacRepository.findById(maNhatKy)
                .filter(x -> x.getTreEm().getMaTre().equals(maTre))
                .orElseThrow(() -> AppException.notFound("Không tìm thấy sổ liên lạc"));
        if (s.getNgayGhiNhan().isBefore(ngayLamViec.homNay().minusDays(NgayLamViec.SO_NGAY_DUOC_SUA))) {
            throw AppException.badRequest("Chỉ phản hồi được sổ liên lạc trong " + NgayLamViec.SO_NGAY_DUOC_SUA
                    + " ngày gần nhất");
        }
        String moi = chuan(req.phanHoi());
        boolean doi = !Objects.equals(moi, s.getPhanHoiPhuHuynh());
        s.setPhanHoiPhuHuynh(moi);
        soLienLacRepository.flush();
        if (doi && moi != null) {
            TreEm tre = s.getTreEm();
            LopHoc lop = tre.getLopHienTai();
            String ngay = s.getNgayGhiNhan().format(NgayLamViec.NGAY_VN);
            List<ThongBaoService.ThuRieng> dsThu = phanCongRepository.taiKhoanGiaoVienCuaLop(lop.getMaLop()).stream()
                    .distinct()
                    .map(tk -> new ThongBaoService.ThuRieng(tk, "Phụ huynh " + tre.getHoTen() + " phản hồi",
                            "Sổ liên lạc ngày " + ngay + ": \"" + catNgan(moi, 200) + "\""))
                    .toList();
            thongBaoService.guiRieng(HangSo.LoaiThongBao.NOI_BO, dsThu, lop);
        }
        return sangDto(s);
    }

    // ================================================================== Nội bộ

    /** Khóa dòng lớp (2 giáo viên của lớp cùng lưu không giẫm lên nhau) rồi kiểm tra ngày được ghi. */
    private LopHoc khoaLop(Integer maLop, LocalDate ngay) {
        LopHoc lop = lopHocRepository.khoaDeXepTre(maLop).orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
        ngayLamViec.loiNgaySua(lop, ngay, NgayLamViec.SO_LIEN_LAC).ifPresent(loi -> {
            throw AppException.badRequest(loi);
        });
        return lop;
    }

    private Map<Integer, TreEm> treLop(Integer maLop) {
        return treEmRepository.findWithPhuHuynhByLopHienTai_MaLopAndTrangThaiHoc(maLop, HangSo.TrangThaiHoc.DANG_HOC)
                .stream().collect(Collectors.toMap(TreEm::getMaTre, Function.identity()));
    }

    /** Trẻ phải đang học lớp; ngay != null: trẻ vắng ngày đó thì không ghi sổ / gắn ảnh được. */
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
                            + ngay.format(NgayLamViec.NGAY_VN) + ", không ghi sổ liên lạc được");
                });
    }

    private Map<Integer, SoLienLacNgay> soLienLacCua(Set<Integer> dsMaTre, LocalDate ngay) {
        return soLienLacRepository.findByTreEm_MaTreInAndNgayGhiNhan(dsMaTre, ngay).stream()
                .collect(Collectors.toMap(s -> s.getTreEm().getMaTre(), Function.identity()));
    }

    private SoLienLacLopDto taoBang(LopHoc lop, LocalDate ngay) {
        List<TreEm> dsTre = treLop(lop.getMaLop()).values().stream().sorted(DiemDanhService.THU_TU_TEN).toList();
        Set<Integer> ids = dsTre.stream().map(TreEm::getMaTre).collect(Collectors.toSet());
        Map<Integer, String> diemDanh = ids.isEmpty() ? Map.of()
                : diemDanhRepository.findByTreEm_MaTreInAndNgayDiemDanh(ids, ngay).stream()
                .collect(Collectors.toMap(d -> d.getTreEm().getMaTre(), DiemDanh::getTrangThai));
        Map<Integer, SoLienLacNgay> so = ids.isEmpty() ? Map.of() : soLienLacCua(ids, ngay);
        List<DongSoLienLacDto> ds = dsTre.stream().map(t -> {
            SoLienLacNgay s = so.get(t.getMaTre());
            return new DongSoLienLacDto(TreTrongLopDto.from(t), diemDanh.get(t.getMaTre()), s == null ? null : sangDto(s));
        }).toList();
        long daGhi = so.values().stream().filter(SoLienLacService::coNoiDungGiaoVien).count();
        var loi = ngayLamViec.loiNgaySua(lop, ngay, NgayLamViec.SO_LIEN_LAC);
        return new SoLienLacLopDto(lop.getMaLop(), lop.getTenLop(), ngay, loi.isEmpty(), loi.orElse(null), daGhi, ds);
    }

    private SoLienLacDto sangDto(SoLienLacNgay s) {
        return SoLienLacDto.from(s, docAlbum(s.getAlbumAnhJson()));
    }

    static List<String> docAlbum(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return Arrays.asList(JSON.readValue(json, String[].class));
    }

    private static boolean coNoiDungGiaoVien(SoLienLacNgay s) {
        return s.getTinhTrangAn() != null || s.getTinhTrangNgu() != null || s.getTinhTrangVeSinh() != null
                || s.getNhanXetGiaoVien() != null;
    }

    private static String tomTat(SoLienLacNgay s) {
        List<String> phan = new ArrayList<>();
        if (s.getTinhTrangAn() != null) phan.add("Ăn: " + s.getTinhTrangAn());
        if (s.getTinhTrangNgu() != null) phan.add("Ngủ: " + s.getTinhTrangNgu());
        if (s.getTinhTrangVeSinh() != null) phan.add("Vệ sinh: " + s.getTinhTrangVeSinh());
        String kq = String.join(", ", phan);
        if (s.getNhanXetGiaoVien() != null) {
            kq = (kq.isEmpty() ? "" : kq + ". ") + "Nhận xét: " + catNgan(s.getNhanXetGiaoVien(), 150);
        }
        return kq;
    }

    private static String catNgan(String s, int toiDa) {
        return s.length() <= toiDa ? s : s.substring(0, toiDa - 1) + "…";
    }

    private static boolean trong(String s) {
        return s == null || s.isBlank();
    }

    private static String chuan(String s) {
        return trong(s) ? null : s.trim();
    }

    private static Integer maTaiKhoanPhuHuynh(TreEm tre) {
        return tre.getPhuHuynh().getTaiKhoan().getMaTaiKhoan();
    }
}
