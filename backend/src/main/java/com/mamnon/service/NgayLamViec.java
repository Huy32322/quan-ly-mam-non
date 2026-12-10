package com.mamnon.service;

import com.mamnon.entity.LopHoc;
import com.mamnon.entity.NamHoc;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Quy tắc ngày giáo viên được ghi / sửa dữ liệu theo ngày (điểm danh, sổ liên lạc):
 * từ hôm nay lùi lại {@value #SO_NGAY_DUOC_SUA} ngày, không ghi trước ngày tương lai, nằm trong năm học của lớp.
 */
@Component
@RequiredArgsConstructor
public class NgayLamViec {

    /** Học phí tháng chốt từ điểm danh nên chỉ cho sửa trong 7 ngày gần nhất. */
    public static final int SO_NGAY_DUOC_SUA = 7;
    public static final DateTimeFormatter NGAY_VN = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Clock clock;

    public LocalDate homNay() {
        return LocalDate.now(clock);
    }

    /** Tên việc trong câu báo lỗi: "không {ghi} trước được", "Chỉ sửa được {sua} trong 7 ngày". */
    public record Viec(String ghi, String sua) {
    }

    public static final Viec DIEM_DANH = new Viec("điểm danh", "điểm danh");
    public static final Viec SO_LIEN_LAC = new Viec("ghi sổ liên lạc", "sổ liên lạc");
    public static final Viec SUC_KHOE = new Viec("nhập số đo", "số đo sức khỏe");

    /** Lý do không được ghi / sửa ngày này cho lớp (rỗng = được). */
    public Optional<String> loiNgaySua(LopHoc lop, LocalDate ngay, Viec viec) {
        LocalDate homNay = homNay();
        NamHoc nam = lop.getNamHoc();
        if (ngay.isAfter(homNay)) {
            return Optional.of("Chưa đến ngày " + ngay.format(NGAY_VN) + ", không " + viec.ghi() + " trước được");
        }
        if (ngay.isBefore(nam.getNgayBatDau()) || ngay.isAfter(nam.getNgayKetThuc())) {
            return Optional.of("Ngày " + ngay.format(NGAY_VN) + " nằm ngoài năm học " + nam.getTenNamHoc());
        }
        if (ngay.isBefore(homNay.minusDays(SO_NGAY_DUOC_SUA))) {
            return Optional.of("Chỉ sửa được " + viec.sua() + " trong " + SO_NGAY_DUOC_SUA
                    + " ngày gần nhất. Cần sửa ngày cũ hơn, vui lòng báo quản trị");
        }
        return Optional.empty();
    }
}
