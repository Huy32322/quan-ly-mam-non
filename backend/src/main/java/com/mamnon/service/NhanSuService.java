package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.admin.GiaoVienDto;
import com.mamnon.dto.admin.GiaoVienRequest;
import com.mamnon.dto.admin.KetQuaTaoTaiKhoan;
import com.mamnon.dto.admin.PhuHuynhDto;
import com.mamnon.dto.admin.PhuHuynhRequest;
import com.mamnon.entity.GiaoVien;
import com.mamnon.entity.PhanCongGiangDay;
import com.mamnon.entity.PhuHuynh;
import com.mamnon.entity.TaiKhoan;
import com.mamnon.repository.GiaoVienRepository;
import com.mamnon.repository.PhanCongGiangDayRepository;
import com.mamnon.repository.PhuHuynhRepository;
import com.mamnon.repository.TaiKhoanRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.repository.VaiTroRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Admin quản lý tài khoản giáo viên / phụ huynh: tạo (tài khoản + hồ sơ trong 01 transaction), sửa,
 * khóa / mở khóa, đặt lại mật khẩu. Không xóa tài khoản: dữ liệu lịch sử (điểm danh, hóa đơn...) tham chiếu tới nó.
 */
@Service
@RequiredArgsConstructor
public class NhanSuService {

    /** Bỏ các ký tự dễ nhầm (0/O, 1/l/I) để đọc mật khẩu tạm qua điện thoại không sai. */
    private static final String KY_TU_MAT_KHAU = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int DO_DAI_MAT_KHAU_TAM = 10;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final TaiKhoanRepository taiKhoanRepository;
    private final VaiTroRepository vaiTroRepository;
    private final GiaoVienRepository giaoVienRepository;
    private final PhuHuynhRepository phuHuynhRepository;
    private final PhanCongGiangDayRepository phanCongRepository;
    private final TreEmRepository treEmRepository;
    private final PasswordEncoder passwordEncoder;
    private final QuenMatKhauService quenMatKhauService;

    // ================================================================== Giáo viên

    @Transactional(readOnly = true)
    public TrangDto<GiaoVienDto> danhSachGiaoVien(String tuKhoa, Boolean hoatDong, Pageable pageable) {
        Page<GiaoVien> page = giaoVienRepository.timKiem(chuanHoa(tuKhoa), hoatDong, pageable);
        List<Integer> ids = page.getContent().stream().map(GiaoVien::getMaGiaoVien).toList();
        Map<Integer, List<String>> lop = ids.isEmpty() ? Map.of()
                : phanCongRepository.timTrongNamHienHanh(ids).stream().sorted(THU_TU_PHAN_CONG).collect(Collectors.groupingBy(
                        p -> p.getGiaoVien().getMaGiaoVien(),
                        Collectors.mapping(NhanSuService::moTaPhanCong, Collectors.toList())));
        return TrangDto.tu(page, page.getContent().stream()
                .map(g -> GiaoVienDto.from(g, lop.getOrDefault(g.getMaGiaoVien(), List.of()))).toList());
    }

    @Transactional
    public KetQuaTaoTaiKhoan<GiaoVienDto> taoGiaoVien(GiaoVienRequest req) {
        String matKhau = matKhauHoacSinh(req.matKhau());
        TaiKhoan tk = taoTaiKhoan(req.tenDangNhap(), matKhau, req.email(), req.soDienThoai(), HangSo.TenVaiTro.GIAO_VIEN);
        GiaoVien gv = new GiaoVien();
        gv.setTaiKhoan(tk);
        ganThongTin(gv, req);
        giaoVienRepository.save(gv);
        return new KetQuaTaoTaiKhoan<>(GiaoVienDto.from(gv, List.of()), tk.getTenDangNhap(),
                coChu(req.matKhau()) ? null : matKhau);
    }

    @Transactional
    public GiaoVienDto suaGiaoVien(Integer maGiaoVien, GiaoVienRequest req) {
        GiaoVien gv = giaoVienRepository.findWithTaiKhoanByMaGiaoVien(maGiaoVien)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy giáo viên"));
        capNhatLienHe(gv.getTaiKhoan(), req.email(), req.soDienThoai());
        ganThongTin(gv, req);
        List<String> lop = phanCongRepository.timTrongNamHienHanh(List.of(maGiaoVien)).stream()
                .sorted(THU_TU_PHAN_CONG).map(NhanSuService::moTaPhanCong).toList();
        return GiaoVienDto.from(gv, lop);
    }

    private static void ganThongTin(GiaoVien gv, GiaoVienRequest req) {
        gv.setHoTen(req.hoTen().trim());
        gv.setNgaySinh(req.ngaySinh());
        gv.setGioiTinh(req.gioiTinh());
        gv.setChuyenMon(chuanHoa(req.chuyenMon()));
        gv.setNgayVaoLam(req.ngayVaoLam());
    }

    /** Lớp chủ nhiệm đứng trước, sau đó các lớp dạy phụ theo tên lớp. */
    private static final Comparator<PhanCongGiangDay> THU_TU_PHAN_CONG = Comparator
            .comparing((PhanCongGiangDay p) -> !HangSo.VaiTroLop.CHU_NHIEM.equals(p.getVaiTroLop()))
            .thenComparing(p -> p.getLopHoc().getTenLop());

    private static String moTaPhanCong(PhanCongGiangDay p) {
        return p.getLopHoc().getTenLop()
                + (HangSo.VaiTroLop.CHU_NHIEM.equals(p.getVaiTroLop()) ? " (chủ nhiệm)" : " (dạy phụ)");
    }

    // ================================================================== Phụ huynh

    @Transactional(readOnly = true)
    public TrangDto<PhuHuynhDto> danhSachPhuHuynh(String tuKhoa, Boolean hoatDong, Pageable pageable) {
        Page<PhuHuynh> page = phuHuynhRepository.timKiem(chuanHoa(tuKhoa), hoatDong, pageable);
        List<Integer> ids = page.getContent().stream().map(PhuHuynh::getMaPhuHuynh).toList();
        Map<Integer, Long> soCon = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] r : treEmRepository.demConTheoPhuHuynh(ids)) {
                soCon.put((Integer) r[0], (Long) r[1]);
            }
        }
        return TrangDto.tu(page, page.getContent().stream()
                .map(p -> PhuHuynhDto.from(p, soCon.getOrDefault(p.getMaPhuHuynh(), 0L))).toList());
    }

    @Transactional
    public KetQuaTaoTaiKhoan<PhuHuynhDto> taoPhuHuynh(PhuHuynhRequest req) {
        String matKhau = matKhauHoacSinh(req.matKhau());
        TaiKhoan tk = taoTaiKhoan(req.tenDangNhap(), matKhau, req.email(), req.soDienThoai(), HangSo.TenVaiTro.PHU_HUYNH);
        PhuHuynh ph = new PhuHuynh();
        ph.setTaiKhoan(tk);
        ganThongTin(ph, req);
        phuHuynhRepository.save(ph);
        return new KetQuaTaoTaiKhoan<>(PhuHuynhDto.from(ph, 0), tk.getTenDangNhap(),
                coChu(req.matKhau()) ? null : matKhau);
    }

    @Transactional
    public PhuHuynhDto suaPhuHuynh(Integer maPhuHuynh, PhuHuynhRequest req) {
        PhuHuynh ph = phuHuynhRepository.findWithTaiKhoanByMaPhuHuynh(maPhuHuynh)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy phụ huynh"));
        capNhatLienHe(ph.getTaiKhoan(), req.email(), req.soDienThoai());
        ganThongTin(ph, req);
        long soCon = treEmRepository.findByPhuHuynh_MaPhuHuynh(maPhuHuynh).size();
        return PhuHuynhDto.from(ph, soCon);
    }

    private static void ganThongTin(PhuHuynh ph, PhuHuynhRequest req) {
        ph.setHoTen(req.hoTen().trim());
        ph.setQuanHeVoiTre(req.quanHeVoiTre().trim());
        ph.setNgheNghiep(chuanHoa(req.ngheNghiep()));
        ph.setDiaChi(req.diaChi().trim());
    }

    // ================================================================== Thao tác trên tài khoản

    /**
     * Khóa: xóa luôn refresh token => không làm mới phiên được nữa. Access token đang cầm vẫn dùng được
     * tối đa đến khi hết hạn (15 phút) vì JWT không trạng thái; đây là đánh đổi đã chấp nhận.
     */
    @Transactional
    public void doiTrangThai(Integer maTaiKhoan, boolean hoatDong, Integer maTaiKhoanAdmin) {
        if (maTaiKhoan.equals(maTaiKhoanAdmin)) {
            throw AppException.badRequest("Không thể tự khóa tài khoản của chính mình");
        }
        TaiKhoan tk = taiKhoanRepository.findById(maTaiKhoan)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy tài khoản"));
        tk.setTrangThai(hoatDong);
        if (!hoatDong) {
            tk.setRefreshToken(null);
            quenMatKhauService.huyMa(tk.getMaTaiKhoan());
        }
    }

    /** Sinh mật khẩu tạm mới, đăng xuất mọi phiên của tài khoản đó. Mật khẩu tạm chỉ trả về 01 lần. */
    @Transactional
    public KetQuaTaoTaiKhoan<Void> datLaiMatKhau(Integer maTaiKhoan, Integer maTaiKhoanAdmin) {
        if (maTaiKhoan.equals(maTaiKhoanAdmin)) {
            throw AppException.badRequest("Hãy dùng chức năng đổi mật khẩu cho tài khoản của chính mình");
        }
        TaiKhoan tk = taiKhoanRepository.findById(maTaiKhoan)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy tài khoản"));
        String matKhau = sinhMatKhauTam();
        tk.setMatKhauHash(passwordEncoder.encode(matKhau));
        tk.setRefreshToken(null);
        quenMatKhauService.huyMa(maTaiKhoan);
        return new KetQuaTaoTaiKhoan<>(null, tk.getTenDangNhap(), matKhau);
    }

    // ================================================================== Hỗ trợ

    private TaiKhoan taoTaiKhoan(String tenDangNhap, String matKhau, String email, String soDienThoai, String vaiTro) {
        if (!coChu(tenDangNhap)) {
            throw AppException.badRequest("Vui lòng nhập tên đăng nhập");
        }
        String ten = tenDangNhap.trim();
        String sdt = soDienThoai.trim();
        String mail = chuanHoa(email);
        // Kiểm tra trước để báo lỗi rõ ràng; UNIQUE trong CSDL vẫn là chốt chặn cuối (=> 409)
        if (taiKhoanRepository.existsByTenDangNhap(ten)) {
            throw AppException.conflict("Tên đăng nhập '" + ten + "' đã tồn tại");
        }
        if (taiKhoanRepository.existsBySoDienThoai(sdt)) {
            throw AppException.conflict("Số điện thoại " + sdt + " đã được dùng cho tài khoản khác");
        }
        if (mail != null && taiKhoanRepository.existsByEmail(mail)) {
            throw AppException.conflict("Email " + mail + " đã được dùng cho tài khoản khác");
        }
        TaiKhoan tk = new TaiKhoan();
        tk.setTenDangNhap(ten);
        tk.setMatKhauHash(passwordEncoder.encode(matKhau));
        tk.setEmail(mail);
        tk.setSoDienThoai(sdt);
        tk.setVaiTro(vaiTroRepository.findByTenVaiTro(vaiTro)
                .orElseThrow(() -> new IllegalStateException("Thiếu vai trò " + vaiTro + " trong CSDL")));
        tk.setTrangThai(true);
        return taiKhoanRepository.save(tk);
    }

    private void capNhatLienHe(TaiKhoan tk, String email, String soDienThoai) {
        String sdt = soDienThoai.trim();
        String mail = chuanHoa(email);
        if (taiKhoanRepository.existsBySoDienThoaiAndMaTaiKhoanNot(sdt, tk.getMaTaiKhoan())) {
            throw AppException.conflict("Số điện thoại " + sdt + " đã được dùng cho tài khoản khác");
        }
        if (mail != null && taiKhoanRepository.existsByEmailAndMaTaiKhoanNot(mail, tk.getMaTaiKhoan())) {
            throw AppException.conflict("Email " + mail + " đã được dùng cho tài khoản khác");
        }
        tk.setSoDienThoai(sdt);
        tk.setEmail(mail);
    }

    private static String matKhauHoacSinh(String matKhau) {
        return coChu(matKhau) ? matKhau : sinhMatKhauTam();
    }

    static String sinhMatKhauTam() {
        StringBuilder sb = new StringBuilder(DO_DAI_MAT_KHAU_TAM);
        for (int i = 0; i < DO_DAI_MAT_KHAU_TAM; i++) {
            sb.append(KY_TU_MAT_KHAU.charAt(RANDOM.nextInt(KY_TU_MAT_KHAU.length())));
        }
        return sb.toString();
    }

    private static boolean coChu(String s) {
        return s != null && !s.isBlank();
    }

    /** Chuỗi rỗng / toàn khoảng trắng => null (cột NULL được, và Email có UNIQUE lọc theo NOT NULL). */
    private static String chuanHoa(String s) {
        return coChu(s) ? s.trim() : null;
    }
}
