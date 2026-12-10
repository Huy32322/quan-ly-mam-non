package com.mamnon.excel;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.config.TruongProperties;
import com.mamnon.dto.admin.TreEmDto;
import com.mamnon.dto.giaovien.BangDiemDanhThangDto;
import com.mamnon.dto.hocphi.BangHoaDonThangDto;
import com.mamnon.dto.hocphi.ChiTietHoaDonDto;
import com.mamnon.dto.hocphi.HoaDonDto;
import com.mamnon.dto.hocphi.TongHopLopDto;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.NamHocRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import com.mamnon.service.DiemDanhService;
import com.mamnon.service.HocPhiService;
import com.mamnon.service.NgayLamViec;
import com.mamnon.service.TreEmService;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Báo cáo Excel (.xlsx): bảng điểm danh tháng của 1 lớp, hóa đơn học phí 1 tháng, danh sách trẻ.
 * Dữ liệu lấy qua đúng các service của màn hình tương ứng (cùng quy tắc, cùng kiểm tra quyền).
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BaoCaoExcelService {

    /** Giới hạn số dòng của 1 file danh sách trẻ (cả trường hiện khoảng vài trăm trẻ). */
    static final int TOI_DA_TRE = 5000;

    static final String KY_HIEU_CO_MAT = "x";
    static final String KY_HIEU_KHONG_AN = "o";
    static final String KY_HIEU_CO_PHEP = "P";
    static final String KY_HIEU_KHONG_PHEP = "K";
    private static final String[] THU = {"T2", "T3", "T4", "T5", "T6", "T7", "CN"};

    public record FileExcel(String tenFile, byte[] noiDung) {
        public static String kieu() {
            return BangTinh.KIEU_FILE;
        }
    }

    private final DiemDanhService diemDanhService;
    private final HocPhiService hocPhiService;
    private final TreEmService treEmService;
    private final TreEmRepository treEmRepository;
    private final LopHocRepository lopHocRepository;
    private final NamHocRepository namHocRepository;
    private final TruongProperties truong;
    private final NgayLamViec ngayLamViec;

    // ================================================================== Điểm danh tháng

    /** Giáo viên: chỉ lớp mình phụ trách (OwnershipService trong DiemDanhService.bangThang). */
    public FileExcel diemDanhThang(NguoiDungHienTai nd, Integer maLop, YearMonth thang) {
        return diemDanh(diemDanhService.bangThang(nd, maLop, thang));
    }

    /** Admin: mọi lớp. */
    public FileExcel diemDanhThang(Integer maLop, YearMonth thang) {
        return diemDanh(diemDanhService.bangThangCuaLop(maLop, thang));
    }

    private FileExcel diemDanh(BangDiemDanhThangDto b) {
        YearMonth ym = YearMonth.parse(b.thang());
        int soNgay = b.soNgay();
        int cotNgay = 3;
        int cotTong = cotNgay + soNgay;
        int soCot = cotTong + 4;
        long siSo = b.ds().stream().filter(BangDiemDanhThangDto.Hang::conTrongLop).count();

        try (BangTinh bt = new BangTinh()) {
            Sheet s = bt.trang("Điểm danh " + thangVN(ym).replace('/', '-'));
            int d = bt.dau(s, truong.ten(), "BẢNG ĐIỂM DANH THÁNG " + thangVN(ym),
                    "Lớp " + b.tenLop() + " · Sĩ số " + siSo + " · Xuất ngày " + ngayXuat(), soCot);

            // 2 hàng tiêu đề: số ngày + thứ; các cột còn lại gộp 2 hàng
            int d2 = d + 1;
            String[] dau = {"STT", "Mã HS", "Họ và tên"};
            String[] tong = {"Có mặt", "Vắng có phép", "Vắng không phép", "Số bữa ăn"};
            for (int i = 0; i < dau.length; i++) {
                gop2Hang(bt, s, d, i, dau[i]);
            }
            for (int i = 0; i < tong.length; i++) {
                gop2Hang(bt, s, d, cotTong + i, tong[i]);
            }
            boolean[] cuoiTuan = new boolean[soNgay + 1];
            for (int n = 1; n <= soNgay; n++) {
                DayOfWeek thu = ym.atDay(n).getDayOfWeek();
                cuoiTuan[n] = thu.getValue() >= 6;
                CellStyle st = cuoiTuan[n] ? bt.dauCotCuoiTuan : bt.dauCot;
                bt.ghi(s, d, cotNgay + n - 1, n, st);
                bt.ghi(s, d2, cotNgay + n - 1, THU[thu.getValue() - 1], st);
            }
            bt.dong(s, d).setHeightInPoints(20);
            bt.dong(s, d2).setHeightInPoints(20);

            int dong = d2 + 1;
            long[] coMatTheoNgay = new long[soNgay + 1];
            long[] tongCot = new long[4];
            int stt = 1;
            for (BangDiemDanhThangDto.Hang h : b.ds()) {
                bt.ghi(s, dong, 0, stt++, bt.oGiua);
                bt.ghi(s, dong, 1, h.maHocSinh(), bt.oGiua);
                bt.ghi(s, dong, 2, h.hoTen() + (h.conTrongLop() ? "" : " (đã chuyển lớp)"),
                        h.conTrongLop() ? bt.o : bt.oNghieng);
                Map<Integer, BangDiemDanhThangDto.O> theoNgay = h.ngay().stream()
                        .collect(Collectors.toMap(BangDiemDanhThangDto.O::ngay, Function.identity(), (a, x) -> a));
                for (int n = 1; n <= soNgay; n++) {
                    BangDiemDanhThangDto.O o = theoNgay.get(n);
                    bt.ghi(s, dong, cotNgay + n - 1, o == null ? null : kyHieu(o), cuoiTuan[n] ? bt.oCuoiTuan : bt.oGiua);
                    if (o != null && HangSo.TrangThaiDiemDanh.CO_MAT.equals(o.trangThai())) {
                        coMatTheoNgay[n]++;
                    }
                }
                long[] v = {h.soCoMat(), h.soVangCoPhep(), h.soVangKhongPhep(), h.soBuaAn()};
                for (int i = 0; i < v.length; i++) {
                    bt.ghi(s, dong, cotTong + i, v[i], bt.oSo);
                    tongCot[i] += v[i];
                }
                dong++;
            }
            // Hàng tổng: số trẻ có mặt từng ngày + tổng các cột
            bt.ghi(s, dong, 0, "Số trẻ có mặt", bt.tongNhan);
            bt.ghi(s, dong, 1, null, bt.tongNhan);
            bt.ghi(s, dong, 2, null, bt.tongNhan);
            s.addMergedRegion(new CellRangeAddress(dong, dong, 0, 2));
            for (int n = 1; n <= soNgay; n++) {
                bt.ghi(s, dong, cotNgay + n - 1, coMatTheoNgay[n] == 0 ? null : coMatTheoNgay[n], bt.tongSo);
            }
            for (int i = 0; i < tongCot.length; i++) {
                bt.ghi(s, dong, cotTong + i, tongCot[i], bt.tongSo);
            }
            bt.ghi(s, dong + 2, 0, "Ký hiệu: " + KY_HIEU_CO_MAT + " = có mặt, ăn bán trú; " + KY_HIEU_KHONG_AN
                    + " = có mặt, không ăn bán trú; " + KY_HIEU_CO_PHEP + " = vắng có phép; " + KY_HIEU_KHONG_PHEP
                    + " = vắng không phép; ô trống = chưa điểm danh / không phải ngày học. Cột xám: thứ 7, chủ nhật.",
                    bt.ghiChu);

            s.setColumnWidth(0, 6 * 256);
            s.setColumnWidth(1, 12 * 256);
            s.setColumnWidth(2, 28 * 256);
            for (int n = 1; n <= soNgay; n++) {
                s.setColumnWidth(cotNgay + n - 1, 4 * 256);
            }
            for (int i = 0; i < tong.length; i++) {
                s.setColumnWidth(cotTong + i, 10 * 256);
            }
            s.createFreezePane(cotNgay, d2 + 1);
            return new FileExcel("diem-danh-" + BangTinh.khongDau(b.tenLop()) + "-" + ym + ".xlsx", bt.xuat());
        }
    }

    private static void gop2Hang(BangTinh bt, Sheet s, int dong, int cot, String ten) {
        bt.ghi(s, dong, cot, ten, bt.dauCot);
        bt.ghi(s, dong + 1, cot, null, bt.dauCot);
        s.addMergedRegion(new CellRangeAddress(dong, dong + 1, cot, cot));
    }

    static String kyHieu(BangDiemDanhThangDto.O o) {
        return switch (o.trangThai()) {
            case HangSo.TrangThaiDiemDanh.CO_MAT -> o.coAnBanTru() ? KY_HIEU_CO_MAT : KY_HIEU_KHONG_AN;
            case HangSo.TrangThaiDiemDanh.VANG_CO_PHEP -> KY_HIEU_CO_PHEP;
            default -> KY_HIEU_KHONG_PHEP;
        };
    }

    // ================================================================== Hóa đơn tháng

    /** Khoản thu xuất hiện trong các hóa đơn: phí cố định trước, tiền ăn sau (cùng thứ tự với chi tiết hóa đơn). */
    private record Cot(Integer maKhoanThu, String ten) {
    }

    public FileExcel hoaDonThang(int thang, int nam, Integer maLop) {
        BangHoaDonThangDto b = hocPhiService.bangThang(thang, nam, maLop);
        YearMonth ym = YearMonth.of(nam, thang);
        String tenLop = maLop == null ? null : b.dsLop().stream().filter(l -> l.maLop().equals(maLop))
                .map(TongHopLopDto::tenLop).findFirst().orElse(null);

        Map<Integer, Cot> cacKhoan = new LinkedHashMap<>();
        b.ds().stream().flatMap(h -> h.chiTiet().stream())
                .sorted((x, y) -> {
                    boolean anX = HangSo.LoaiTinhPhi.THEO_NGAY_AN.equals(x.loaiTinhPhi());
                    boolean anY = HangSo.LoaiTinhPhi.THEO_NGAY_AN.equals(y.loaiTinhPhi());
                    return anX != anY ? Boolean.compare(anX, anY) : x.maKhoanThu().compareTo(y.maKhoanThu());
                })
                .forEach(c -> cacKhoan.putIfAbsent(c.maKhoanThu(), new Cot(c.maKhoanThu(), c.tenKhoanThu())));
        List<Cot> cot = new ArrayList<>(cacKhoan.values());

        Map<Integer, TreEm> tre = b.ds().isEmpty() ? Map.of()
                : treEmRepository.findChiTietByMaTreIn(b.ds().stream().map(HoaDonDto::maTre).distinct().toList())
                .stream().collect(Collectors.toMap(TreEm::getMaTre, Function.identity()));

        try (BangTinh bt = new BangTinh()) {
            // ---- Trang 1: từng hóa đơn
            List<String> dau = new ArrayList<>(List.of("STT", "Lớp", "Mã HS", "Họ tên trẻ", "Phụ huynh", "Số điện thoại",
                    "Số ngày ăn"));
            cot.forEach(c -> dau.add(c.ten() + " (đ)"));
            dau.addAll(List.of("Tổng tiền (đ)", "Trạng thái", "Hạn thanh toán", "Ngày thanh toán"));
            int cotTien = 7;
            int cotTong = cotTien + cot.size();

            Sheet s = bt.trang("Hóa đơn " + thangVN(ym).replace('/', '-'));
            int d = bt.dau(s, truong.ten(), "HÓA ĐƠN HỌC PHÍ THÁNG " + thangVN(ym),
                    (tenLop == null ? "Tất cả lớp" : "Lớp " + tenLop) + " · " + b.ds().size() + " hóa đơn · Xuất ngày "
                            + ngayXuat(), dau.size());
            bt.dauCot(s, d, dau.toArray(String[]::new));
            int dong = d + 1;
            int stt = 1;
            BigDecimal[] tongKhoan = new BigDecimal[cot.size()];
            Arrays.fill(tongKhoan, BigDecimal.ZERO);
            BigDecimal tongTien = BigDecimal.ZERO;
            long tongNgayAn = 0;
            for (HoaDonDto h : b.ds()) {
                TreEm t = tre.get(h.maTre());
                bt.ghi(s, dong, 0, stt++, bt.oGiua);
                bt.ghi(s, dong, 1, h.tenLop(), bt.o);
                bt.ghi(s, dong, 2, h.maHocSinh(), bt.oGiua);
                bt.ghi(s, dong, 3, h.hoTen(), bt.o);
                bt.ghi(s, dong, 4, t == null ? null : t.getPhuHuynh().getHoTen(), bt.o);
                bt.ghi(s, dong, 5, t == null ? null : t.getPhuHuynh().getTaiKhoan().getSoDienThoai(), bt.oGiua);
                bt.ghi(s, dong, 6, h.soNgayAnThucTe(), bt.oSo);
                Map<Integer, BigDecimal> theoKhoan = h.chiTiet().stream()
                        .collect(Collectors.toMap(ChiTietHoaDonDto::maKhoanThu, ChiTietHoaDonDto::thanhTien, BigDecimal::add));
                for (int i = 0; i < cot.size(); i++) {
                    BigDecimal v = theoKhoan.get(cot.get(i).maKhoanThu());
                    bt.ghi(s, dong, cotTien + i, v, bt.oTien);
                    if (v != null) {
                        tongKhoan[i] = tongKhoan[i].add(v);
                    }
                }
                bt.ghi(s, dong, cotTong, h.tongTien(), bt.oTien);
                bt.ghi(s, dong, cotTong + 1, h.trangThaiThanhToan() + (h.quaHan() ? " (quá hạn)" : ""),
                        h.quaHan() ? bt.oDo : bt.o);
                bt.ghi(s, dong, cotTong + 2, h.hanThanhToan(), bt.oNgay);
                bt.ghi(s, dong, cotTong + 3, h.ngayThanhToan(), bt.oNgayGio);
                tongTien = tongTien.add(h.tongTien());
                tongNgayAn += h.soNgayAnThucTe();
                dong++;
            }
            bt.ghi(s, dong, 0, "Tổng cộng", bt.tongNhan);
            for (int c = 1; c < 6; c++) {
                bt.ghi(s, dong, c, null, bt.tongNhan);
            }
            s.addMergedRegion(new CellRangeAddress(dong, dong, 0, 5));
            bt.ghi(s, dong, 6, tongNgayAn, bt.tongSo);
            for (int i = 0; i < cot.size(); i++) {
                bt.ghi(s, dong, cotTien + i, tongKhoan[i], bt.tongTien);
            }
            bt.ghi(s, dong, cotTong, tongTien, bt.tongTien);
            for (int c = cotTong + 1; c <= cotTong + 3; c++) {
                bt.ghi(s, dong, c, null, bt.tongNhan);
            }
            if (b.ds().isEmpty()) {
                bt.ghi(s, dong + 2, 0, "Tháng " + thangVN(ym) + " chưa có hóa đơn (chưa chốt sổ).", bt.ghiChu);
            }
            int[] rong = new int[dau.size()];
            int[] dauRong = {6, 12, 12, 26, 24, 14, 10};
            System.arraycopy(dauRong, 0, rong, 0, dauRong.length);
            for (int i = 0; i < cot.size(); i++) {
                rong[cotTien + i] = 16;
            }
            rong[cotTong] = 16;
            rong[cotTong + 1] = 26;
            rong[cotTong + 2] = 14;
            rong[cotTong + 3] = 17;
            bt.doRong(s, rong);
            s.createFreezePane(4, d + 1);

            // ---- Trang 2: tổng hợp theo lớp
            Sheet s2 = bt.trang("Tổng hợp theo lớp");
            String[] dau2 = {"Lớp", "Khối", "Sĩ số", "Số hóa đơn", "Phải thu (đ)", "Đã thu (đ)", "Còn phải thu (đ)",
                    "Chưa thanh toán", "Chờ xác nhận", "Đã thanh toán"};
            int e = bt.dau(s2, truong.ten(), "TỔNG HỢP HỌC PHÍ THÁNG " + thangVN(ym), "Xuất ngày " + ngayXuat(),
                    dau2.length);
            bt.dauCot(s2, e, dau2);
            int r = e + 1;
            BigDecimal[] t3 = {BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO};
            long[] dem = new long[5];
            for (TongHopLopDto l : b.dsLop()) {
                if (maLop != null && !maLop.equals(l.maLop())) {
                    continue;
                }
                bt.ghi(s2, r, 0, l.tenLop(), bt.o);
                bt.ghi(s2, r, 1, l.tenKhoi(), bt.o);
                Object[] v = {l.siSo(), l.soHoaDon(), l.tongPhaiThu(), l.daThu(), l.conLai(),
                        l.soChuaThanhToan(), l.soChoXacNhan(), l.soDaThanhToan()};
                for (int i = 0; i < v.length; i++) {
                    bt.ghi(s2, r, 2 + i, v[i], bt.oSo);
                }
                t3[0] = t3[0].add(l.tongPhaiThu());
                t3[1] = t3[1].add(l.daThu());
                t3[2] = t3[2].add(l.conLai());
                dem[0] += l.siSo();
                dem[1] += l.soHoaDon();
                dem[2] += l.soChuaThanhToan();
                dem[3] += l.soChoXacNhan();
                dem[4] += l.soDaThanhToan();
                r++;
            }
            bt.ghi(s2, r, 0, "Tổng cộng", bt.tongNhan);
            bt.ghi(s2, r, 1, null, bt.tongNhan);
            Object[] tv = {dem[0], dem[1], t3[0], t3[1], t3[2], dem[2], dem[3], dem[4]};
            for (int i = 0; i < tv.length; i++) {
                bt.ghi(s2, r, 2 + i, tv[i], bt.tongSo);
            }
            bt.doRong(s2, 14, 14, 9, 11, 16, 16, 17, 12, 12, 12);
            s2.createFreezePane(1, e + 1);

            String ten = "hoa-don-" + ym + (tenLop == null ? "" : "-" + BangTinh.khongDau(tenLop)) + ".xlsx";
            return new FileExcel(ten, bt.xuat());
        }
    }

    // ================================================================== Danh sách trẻ

    public FileExcel danhSachTre(Integer maNamHoc, Integer maLop, String trangThai, String tuKhoa) {
        if (trangThai != null && !trangThai.isBlank() && !List.of(HangSo.TrangThaiHoc.DANG_HOC,
                HangSo.TrangThaiHoc.BAO_LUU, HangSo.TrangThaiHoc.DA_TOT_NGHIEP).contains(trangThai)) {
            throw AppException.badRequest("Trạng thái học không hợp lệ");
        }
        List<TreEmDto> ds = treEmService.danhSach(maNamHoc, maLop, trangThai, tuKhoa, PageRequest.of(0, TOI_DA_TRE))
                .items();
        List<String> moTa = new ArrayList<>();
        String tenLop = null;
        if (maLop != null) {
            tenLop = lopHocRepository.findById(maLop).map(l -> l.getTenLop())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy lớp"));
            moTa.add("Lớp " + tenLop);
        }
        if (maNamHoc != null) {
            moTa.add("Năm học " + namHocRepository.findById(maNamHoc).map(n -> n.getTenNamHoc())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy năm học")));
        }
        if (trangThai != null && !trangThai.isBlank()) {
            moTa.add(trangThai);
        }
        if (tuKhoa != null && !tuKhoa.isBlank()) {
            moTa.add("Tìm \"" + tuKhoa.trim() + "\"");
        }
        moTa.add(ds.size() + " trẻ");
        moTa.add("Xuất ngày " + ngayXuat());

        String[] dau = {"STT", "Mã HS", "Họ và tên", "Tên gọi ở nhà", "Ngày sinh", "Giới tính", "Lớp", "Khối",
                "Năm học", "Trạng thái", "Phụ huynh", "Quan hệ", "Số điện thoại", "Dị ứng / lưu ý sức khỏe",
                "Người được đón trẻ"};
        try (BangTinh bt = new BangTinh()) {
            Sheet s = bt.trang("Danh sách trẻ");
            int d = bt.dau(s, truong.ten(), "DANH SÁCH TRẺ", String.join(" · ", moTa), dau.length);
            bt.dauCot(s, d, dau);
            int dong = d + 1;
            int stt = 1;
            for (TreEmDto t : ds) {
                Object[] v = {stt++, t.maHocSinh(), t.hoTen(), t.biDanh(), t.ngaySinh(), t.gioiTinh(), t.tenLop(),
                        t.tenKhoi(), t.tenNamHoc(), t.trangThaiHoc(), t.tenPhuHuynh(), t.quanHePhuHuynh(),
                        t.sdtPhuHuynh(), t.tienSuDiUng(), t.nguoiDuaDonChoPhep()};
                for (int i = 0; i < v.length; i++) {
                    CellStyle st = switch (i) {
                        case 0, 1, 5, 12 -> bt.oGiua;
                        case 4 -> bt.oNgay;
                        default -> bt.o;
                    };
                    bt.ghi(s, dong, i, v[i], st);
                }
                dong++;
            }
            bt.doRong(s, 6, 12, 26, 14, 12, 9, 10, 14, 11, 13, 24, 10, 14, 32, 32);
            s.createFreezePane(3, d + 1);
            s.setAutoFilter(new CellRangeAddress(d, Math.max(d, dong - 1), 0, dau.length - 1));
            String ten = "danh-sach-tre" + (tenLop == null ? "" : "-" + BangTinh.khongDau(tenLop)) + ".xlsx";
            return new FileExcel(ten, bt.xuat());
        }
    }

    // ================================================================== Chung

    private static String thangVN(YearMonth ym) {
        return String.format("%02d/%d", ym.getMonthValue(), ym.getYear());
    }

    private String ngayXuat() {
        return ngayLamViec.homNay().format(NgayLamViec.NGAY_VN);
    }
}
