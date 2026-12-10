package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.dto.thongke.TongQuanDto;
import com.mamnon.dto.thongke.TongQuanDto.ChuyenCanNgay;
import com.mamnon.dto.thongke.TongQuanDto.DiemDanhHomNay;
import com.mamnon.dto.thongke.TongQuanDto.HocPhiThang;
import com.mamnon.dto.thongke.TongQuanDto.LopHomNay;
import com.mamnon.dto.thongke.TongQuanDto.MucTheChat;
import com.mamnon.dto.thongke.TongQuanDto.SoLieu;
import com.mamnon.dto.thongke.TongQuanDto.TheChat;
import com.mamnon.dto.thongke.TongQuanDto.TheoKhoi;
import com.mamnon.dto.thongke.TongQuanDto.ViecCanLam;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.NamHoc;
import com.mamnon.entity.SucKhoeDinhKy;
import com.mamnon.repository.DiemDanhRepository;
import com.mamnon.repository.DonDanThuocRepository;
import com.mamnon.repository.DonXinNghiRepository;
import com.mamnon.repository.GiaoDichThanhToanRepository;
import com.mamnon.repository.HoaDonHocPhiRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.NamHocRepository;
import com.mamnon.repository.SucKhoeDinhKyRepository;
import com.mamnon.repository.TaiKhoanRepository;
import com.mamnon.repository.TreEmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Số liệu dashboard admin (năm học hiện hành, tính tại ngày hôm nay theo Clock). Chỉ đọc. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ThongKeService {

    /** Số ngày học gần nhất (có điểm danh) trên biểu đồ chuyên cần. */
    static final int SO_NGAY_CHUYEN_CAN = 20;
    /** Số tháng gần nhất (tính cả tháng này) trên biểu đồ học phí. */
    static final int SO_THANG_HOC_PHI = 6;
    /** Nhóm BMI cho trẻ dưới 24 tháng (không tự đánh giá, xem DanhGiaBmi). */
    static final String DUOI_24_THANG = "Dưới 24 tháng";
    private static final List<String> THU_TU_THE_CHAT = List.of(DanhGiaBmi.GAY, DanhGiaBmi.BINH_THUONG,
            DanhGiaBmi.THUA_CAN, DanhGiaBmi.BEO_PHI, DUOI_24_THANG);

    private final NgayLamViec ngayLamViec;
    private final NamHocRepository namHocRepository;
    private final LopHocRepository lopHocRepository;
    private final TreEmRepository treEmRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final DiemDanhRepository diemDanhRepository;
    private final DonXinNghiRepository donXinNghiRepository;
    private final DonDanThuocRepository donDanThuocRepository;
    private final GiaoDichThanhToanRepository giaoDichRepository;
    private final HoaDonHocPhiRepository hoaDonRepository;
    private final SucKhoeDinhKyRepository sucKhoeRepository;

    public TongQuanDto tongQuan() {
        LocalDate homNay = ngayLamViec.homNay();
        boolean laNgayHoc = homNay.getDayOfWeek().compareTo(DayOfWeek.FRIDAY) <= 0;
        NamHoc nam = namHocRepository.findByDangHienHanhTrue().orElse(null);
        List<LopHoc> dsLop = nam == null ? List.of()
                : lopHocRepository.findByNamHoc_MaNamHocOrderByKhoi_DoTuoiTuAscTenLopAsc(nam.getMaNamHoc());
        List<Integer> maCacLop = dsLop.stream().map(LopHoc::getMaLop).toList();
        Map<Integer, Long> siSo = nam == null ? Map.of()
                : treEmRepository.demTheoLop(nam.getMaNamHoc(), HangSo.TrangThaiHoc.DANG_HOC).stream()
                .collect(Collectors.toMap(r -> (Integer) r[0], r -> ((Number) r[1]).longValue()));
        long treDangHoc = siSo.values().stream().mapToLong(Long::longValue).sum();

        return new TongQuanDto(homNay, laNgayHoc,
                nam == null ? null : nam.getMaNamHoc(), nam == null ? null : nam.getTenNamHoc(),
                soLieu(dsLop, siSo, treDangHoc),
                diemDanhHomNay(dsLop, maCacLop, siSo, homNay),
                viecCanLam(maCacLop, homNay),
                nam == null ? List.of() : chuyenCan(maCacLop, nam, homNay),
                hocPhi(homNay),
                theChat(maCacLop, treDangHoc));
    }

    private SoLieu soLieu(List<LopHoc> dsLop, Map<Integer, Long> siSo, long treDangHoc) {
        Map<String, long[]> theoKhoi = new LinkedHashMap<>();
        for (LopHoc l : dsLop) {
            long[] v = theoKhoi.computeIfAbsent(l.getKhoi().getTenKhoi(), k -> new long[2]);
            v[0]++;
            v[1] += siSo.getOrDefault(l.getMaLop(), 0L);
        }
        return new SoLieu(treDangHoc, dsLop.size(),
                taiKhoanRepository.countByVaiTro_TenVaiTroAndTrangThaiTrue(HangSo.TenVaiTro.GIAO_VIEN),
                taiKhoanRepository.countByVaiTro_TenVaiTroAndTrangThaiTrue(HangSo.TenVaiTro.PHU_HUYNH),
                theoKhoi.entrySet().stream()
                        .map(e -> new TheoKhoi(e.getKey(), (int) e.getValue()[0], e.getValue()[1])).toList());
    }

    private DiemDanhHomNay diemDanhHomNay(List<LopHoc> dsLop, List<Integer> maCacLop, Map<Integer, Long> siSo,
                                          LocalDate homNay) {
        // [coMat, vangCoPhep, vangKhongPhep, coAn] theo lớp
        Map<Integer, long[]> dem = new HashMap<>();
        if (!maCacLop.isEmpty()) {
            for (Object[] r : diemDanhRepository.thongKeNgayTheoLop(maCacLop, homNay)) {
                long[] v = dem.computeIfAbsent((Integer) r[0], k -> new long[4]);
                long so = ((Number) r[3]).longValue();
                switch ((String) r[1]) {
                    case HangSo.TrangThaiDiemDanh.CO_MAT -> {
                        v[0] += so;
                        if (Boolean.TRUE.equals(r[2])) {
                            v[3] += so;
                        }
                    }
                    case HangSo.TrangThaiDiemDanh.VANG_CO_PHEP -> v[1] += so;
                    default -> v[2] += so;
                }
            }
        }
        List<LopHomNay> ds = new ArrayList<>();
        long[] tong = new long[6];
        for (LopHoc l : dsLop) {
            long[] v = dem.getOrDefault(l.getMaLop(), new long[4]);
            long si = siSo.getOrDefault(l.getMaLop(), 0L);
            long chua = Math.max(0, si - v[0] - v[1] - v[2]);
            ds.add(new LopHomNay(l.getMaLop(), l.getTenLop(), l.getKhoi().getTenKhoi(), si, v[0], v[1], v[2], chua, v[3]));
            tong[0] += si;
            tong[1] += v[0];
            tong[2] += v[1];
            tong[3] += v[2];
            tong[4] += chua;
            tong[5] += v[3];
        }
        return new DiemDanhHomNay(tong[0], tong[1], tong[2], tong[3], tong[4], tong[5], ds);
    }

    private ViecCanLam viecCanLam(List<Integer> maCacLop, LocalDate homNay) {
        long donNghi = maCacLop.isEmpty() ? 0 : donXinNghiRepository
                .countByTreEm_LopHienTai_MaLopInAndTrangThaiDuyet(maCacLop, HangSo.TrangThaiDonNghi.CHO_DUYET);
        long donThuoc = maCacLop.isEmpty() ? 0 : donDanThuocRepository
                .countByTreEm_LopHienTai_MaLopInAndNgayApDungAndTrangThaiUong(maCacLop, homNay,
                        HangSo.TrangThaiUong.CHUA_UONG);
        Object[] quaHan = hoaDonRepository.quaHan(HangSo.TrangThaiHoaDon.CHUA_THANH_TOAN, homNay).getFirst();
        return new ViecCanLam(giaoDichRepository.countByTrangThaiGiaoDich(HangSo.TrangThaiGiaoDich.CHO_XAC_NHAN),
                donNghi, donThuoc, ((Number) quaHan[0]).longValue(), tien(quaHan[1]));
    }

    /**
     * SO_NGAY_CHUYEN_CAN ngày gần nhất có điểm danh, trong năm học, không quá 3 tháng trước, ĐẾN HÔM QUA:
     * hôm nay các lớp đang điểm danh dở (đã có bảng "điểm danh hôm nay"), tính vào sẽ làm đường xu hướng tụt giả.
     */
    private List<ChuyenCanNgay> chuyenCan(List<Integer> maCacLop, NamHoc nam, LocalDate homNay) {
        if (maCacLop.isEmpty()) {
            return List.of();
        }
        LocalDate tu = homNay.minusMonths(3);
        if (tu.isBefore(nam.getNgayBatDau())) {
            tu = nam.getNgayBatDau();
        }
        LocalDate homQua = homNay.minusDays(1);
        LocalDate den = homQua.isAfter(nam.getNgayKetThuc()) ? nam.getNgayKetThuc() : homQua;
        if (den.isBefore(tu)) {
            return List.of();
        }
        List<Object[]> rows = diemDanhRepository.chuyenCanTheoNgay(maCacLop, HangSo.TrangThaiDiemDanh.CO_MAT, tu, den);
        return rows.subList(Math.max(0, rows.size() - SO_NGAY_CHUYEN_CAN), rows.size()).stream().map(r -> {
            long coMat = ((Number) r[1]).longValue();
            long tong = ((Number) r[2]).longValue();
            double tiLe = tong == 0 ? 0 : Math.round(coMat * 1000.0 / tong) / 10.0;
            return new ChuyenCanNgay((LocalDate) r[0], coMat, tong, tiLe);
        }).toList();
    }

    /** SO_THANG_HOC_PHI tháng gần nhất (kể cả tháng chưa chốt sổ: số 0). */
    private List<HocPhiThang> hocPhi(LocalDate homNay) {
        YearMonth den = YearMonth.from(homNay);
        YearMonth tu = den.minusMonths(SO_THANG_HOC_PHI - 1L);
        Map<YearMonth, Object[]> theoThang = hoaDonRepository.tongHopTheoThang(ma(tu), ma(den),
                        HangSo.TrangThaiHoaDon.DA_THANH_TOAN).stream()
                .collect(Collectors.toMap(r -> YearMonth.of((Integer) r[0], (Integer) r[1]), r -> r));
        List<HocPhiThang> ds = new ArrayList<>();
        for (YearMonth ym = tu; !ym.isAfter(den); ym = ym.plusMonths(1)) {
            Object[] r = theoThang.get(ym);
            BigDecimal phaiThu = r == null ? BigDecimal.ZERO : tien(r[2]);
            BigDecimal daThu = r == null ? BigDecimal.ZERO : tien(r[3]);
            ds.add(new HocPhiThang(ym.getMonthValue(), ym.getYear(), phaiThu, daThu, phaiThu.subtract(daThu),
                    r == null ? 0 : ((Number) r[4]).longValue()));
        }
        return ds;
    }

    /** Kết quả sum / coalesce có thể về BigDecimal hoặc số nguyên tùy nhánh: chuẩn hóa về BigDecimal. */
    private static BigDecimal tien(Object v) {
        if (v == null) {
            return BigDecimal.ZERO;
        }
        return v instanceof BigDecimal b ? b : new BigDecimal(v.toString());
    }

    private static int ma(YearMonth ym) {
        return ym.getYear() * 100 + ym.getMonthValue();
    }

    private TheChat theChat(List<Integer> maCacLop, long treDangHoc) {
        List<SucKhoeDinhKy> moiNhat = maCacLop.isEmpty() ? List.of()
                : sucKhoeRepository.lanDoMoiNhat(maCacLop, HangSo.TrangThaiHoc.DANG_HOC);
        Map<String, Long> dem = new HashMap<>();
        // Cùng 1 ngày đo có thể có 2 dòng nếu dữ liệu lỗi: mỗi trẻ chỉ tính 1 lần
        long soTreDaDo = moiNhat.stream().map(s -> s.getTreEm().getMaTre()).distinct().count();
        moiNhat.stream()
                .collect(Collectors.toMap(s -> s.getTreEm().getMaTre(), s -> s, (a, b) -> a))
                .values().forEach(s -> {
                    int tuoiThang = (int) ChronoUnit.MONTHS.between(s.getTreEm().getNgaySinh(), s.getNgayDo());
                    BigDecimal bmi = s.getChiSoBMI() != null ? s.getChiSoBMI()
                            : DanhGiaBmi.bmi(s.getChieuCaoCm(), s.getCanNangKg());
                    String dg = DanhGiaBmi.danhGia(bmi, tuoiThang);
                    dem.merge(dg == null ? DUOI_24_THANG : dg, 1L, Long::sum);
                });
        List<MucTheChat> ds = THU_TU_THE_CHAT.stream()
                .map(k -> new MucTheChat(k, dem.getOrDefault(k, 0L))).toList();
        return new TheChat(ds, Math.max(0, treDangHoc - soTreDaDo));
    }
}
