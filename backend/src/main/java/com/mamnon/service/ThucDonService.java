package com.mamnon.service;

import com.mamnon.common.exception.AppException;
import com.mamnon.dto.publicsite.KhoiLopDto;
import com.mamnon.dto.thucdon.LuuThucDonRequest;
import com.mamnon.dto.thucdon.ThucDonCuaConDto;
import com.mamnon.dto.thucdon.ThucDonDto;
import com.mamnon.dto.thucdon.ThucDonTuanDto;
import com.mamnon.entity.KhoiLop;
import com.mamnon.entity.ThucDon;
import com.mamnon.entity.TreEm;
import com.mamnon.repository.KhoiLopRepository;
import com.mamnon.repository.ThucDonRepository;
import com.mamnon.repository.TreEmRepository;
import com.mamnon.security.NguoiDungHienTai;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Thực đơn theo tuần (thứ 2 - thứ 6), mỗi khối mỗi ngày 1 thực đơn (UNIQUE NgayApDung + MaKhoi).
 * Admin soạn / sửa / sao chép tuần; ngày đã qua chỉ xem (giữ lịch sử). Phụ huynh xem theo khối lớp của con,
 * kèm nhắc món có thể gây dị ứng.
 */
@Service
@RequiredArgsConstructor
public class ThucDonService {

    private final ThucDonRepository thucDonRepository;
    private final KhoiLopRepository khoiLopRepository;
    private final TreEmRepository treEmRepository;
    private final OwnershipService ownership;
    private final NgayLamViec ngayLamViec;

    public static LocalDate dauTuan(LocalDate ngay) {
        return ngay.with(DayOfWeek.MONDAY);
    }

    // ================================================================== Admin

    @Transactional(readOnly = true)
    public ThucDonTuanDto tuan(LocalDate ngay) {
        LocalDate tu = dauTuan(ngay == null ? ngayLamViec.homNay() : ngay);
        LocalDate den = tu.plusDays(4);
        List<ThucDonDto> ds = thucDonRepository.findByNgayApDungBetweenOrderByNgayApDungAsc(tu, den).stream()
                .map(ThucDonDto::from).toList();
        List<KhoiLopDto> khoi = khoiLopRepository.findAllByOrderByDoTuoiTuAsc().stream().map(KhoiLopDto::from).toList();
        return new ThucDonTuanDto(tu, den, !den.isBefore(ngayLamViec.homNay()), khoi, ds);
    }

    /** Tạo mới hoặc sửa thực đơn của (ngày, khối). */
    @Transactional
    public ThucDonDto luu(LuuThucDonRequest req) {
        KhoiLop khoi = khoiLopRepository.findById(req.maKhoi())
                .orElseThrow(() -> AppException.notFound("Không tìm thấy khối lớp"));
        kiemTraNgaySua(req.ngayApDung());
        ThucDon t = thucDonRepository.findByNgayApDungAndKhoi_MaKhoi(req.ngayApDung(), req.maKhoi()).orElseGet(() -> {
            ThucDon moi = new ThucDon();
            moi.setNgayApDung(req.ngayApDung());
            moi.setKhoi(khoi);
            return moi;
        });
        t.setBuaSang(req.buaSang().trim());
        t.setBuaTrua(req.buaTrua().trim());
        t.setBuaXe(req.buaXe().trim());
        t.setTongCalo(req.tongCalo());
        t.setGhiChu(req.ghiChu() == null || req.ghiChu().isBlank() ? null : req.ghiChu().trim());
        thucDonRepository.saveAndFlush(t);
        return ThucDonDto.from(t);
    }

    @Transactional
    public void xoa(Integer maThucDon) {
        ThucDon t = thucDonRepository.findById(maThucDon)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy thực đơn"));
        kiemTraNgaySua(t.getNgayApDung());
        thucDonRepository.delete(t);
    }

    /** Sao chép mọi khối từ tuần nguồn sang tuần đích theo thứ trong tuần; không ghi đè ngày đã có thực đơn. */
    @Transactional
    public int saoChep(LocalDate tuTuan, LocalDate denTuan) {
        LocalDate nguon = dauTuan(tuTuan);
        LocalDate dich = dauTuan(denTuan);
        if (nguon.equals(dich)) {
            throw AppException.badRequest("Tuần nguồn và tuần đích phải khác nhau");
        }
        LocalDate homNay = ngayLamViec.homNay();
        if (dich.plusDays(4).isBefore(homNay)) {
            throw AppException.badRequest("Không sao chép vào tuần đã qua");
        }
        List<ThucDon> dsNguon = thucDonRepository.findByNgayApDungBetweenOrderByNgayApDungAsc(nguon, nguon.plusDays(4));
        if (dsNguon.isEmpty()) {
            throw AppException.badRequest("Tuần " + nguon.format(NgayLamViec.NGAY_VN) + " chưa có thực đơn để sao chép");
        }
        Map<String, ThucDon> daCo = thucDonRepository.findByNgayApDungBetweenOrderByNgayApDungAsc(dich, dich.plusDays(4))
                .stream().collect(Collectors.toMap(t -> khoa(t.getNgayApDung(), t.getKhoi().getMaKhoi()), Function.identity()));
        List<ThucDon> moi = new ArrayList<>();
        for (ThucDon n : dsNguon) {
            LocalDate ngay = dich.plusDays(n.getNgayApDung().getDayOfWeek().getValue() - 1L);
            if (ngay.isBefore(homNay) || daCo.containsKey(khoa(ngay, n.getKhoi().getMaKhoi()))) {
                continue;
            }
            ThucDon t = new ThucDon();
            t.setNgayApDung(ngay);
            t.setKhoi(n.getKhoi());
            t.setBuaSang(n.getBuaSang());
            t.setBuaTrua(n.getBuaTrua());
            t.setBuaXe(n.getBuaXe());
            t.setTongCalo(n.getTongCalo());
            t.setGhiChu(n.getGhiChu());
            moi.add(t);
        }
        thucDonRepository.saveAllAndFlush(moi);
        return moi.size();
    }

    private void kiemTraNgaySua(LocalDate ngay) {
        if (ngay.getDayOfWeek() == DayOfWeek.SATURDAY || ngay.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw AppException.badRequest("Thực đơn chỉ áp dụng cho ngày học thứ 2 - thứ 6");
        }
        if (ngay.isBefore(ngayLamViec.homNay())) {
            throw AppException.badRequest("Ngày " + ngay.format(NgayLamViec.NGAY_VN)
                    + " đã qua, không sửa thực đơn được (giữ làm lịch sử)");
        }
    }

    private static String khoa(LocalDate ngay, Integer maKhoi) {
        return ngay + "#" + maKhoi;
    }

    // ================================================================== Phụ huynh

    @Transactional(readOnly = true)
    public ThucDonCuaConDto cuaCon(NguoiDungHienTai nd, Integer maTre, LocalDate ngay) {
        ownership.phuHuynhCuaTre(nd, maTre);
        TreEm tre = treEmRepository.findChiTietByMaTre(maTre).orElseThrow(() -> AppException.notFound("Không tìm thấy trẻ"));
        LocalDate tu = dauTuan(ngay == null ? ngayLamViec.homNay() : ngay);
        LocalDate den = tu.plusDays(4);
        if (tre.getLopHienTai() == null) {
            return new ThucDonCuaConDto(tu, den, null, tre.getTienSuDiUng(), List.of());
        }
        KhoiLop khoi = tre.getLopHienTai().getKhoi();
        List<String> tuKhoa = DiUng.tuKhoa(tre.getTienSuDiUng());
        List<ThucDonDto> ds = thucDonRepository
                .findByKhoi_MaKhoiAndNgayApDungBetweenOrderByNgayApDungAsc(khoi.getMaKhoi(), tu, den).stream()
                .map(t -> ThucDonDto.from(t, DiUng.timTrong(tuKhoa, t.getBuaSang(), t.getBuaTrua(), t.getBuaXe())))
                .toList();
        return new ThucDonCuaConDto(tu, den, khoi.getTenKhoi(), tre.getTienSuDiUng(), ds);
    }
}
