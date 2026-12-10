package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.thongbao.ThongBaoDto;
import com.mamnon.entity.KhoiLop;
import com.mamnon.entity.LopHoc;
import com.mamnon.entity.ThongBao;
import com.mamnon.event.ThongBaoDaTaoEvent;
import com.mamnon.repository.KhoiLopRepository;
import com.mamnon.repository.LopHocRepository;
import com.mamnon.repository.TaiKhoanRepository;
import com.mamnon.repository.ThongBaoRepository;
import com.mamnon.repository.TreEmRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * [Sửa thiết kế 1] Gửi thông báo theo mô hình fan-out:
 * mỗi người nhận có 01 dòng ThongBao riêng => DaDoc phản ánh đúng trạng thái đọc của từng người.
 */
@Service
@RequiredArgsConstructor
public class ThongBaoService {

    private final ThongBaoRepository thongBaoRepository;
    private final TreEmRepository treEmRepository;
    private final TaiKhoanRepository taiKhoanRepository;
    private final LopHocRepository lopHocRepository;
    private final KhoiLopRepository khoiLopRepository;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * Phạm vi gửi: chỉ điền tối đa MỘT trong ba trường; để trống cả ba = toàn bộ phụ huynh đang có con học.
     */
    public record PhamViGui(Integer maTaiKhoan, Integer maLop, Integer maKhoi) {

        public static PhamViGui caNhan(Integer maTaiKhoan) {
            return new PhamViGui(maTaiKhoan, null, null);
        }

        public static PhamViGui lop(Integer maLop) {
            return new PhamViGui(null, maLop, null);
        }

        public static PhamViGui khoi(Integer maKhoi) {
            return new PhamViGui(null, null, maKhoi);
        }

        public static PhamViGui toanTruong() {
            return new PhamViGui(null, null, null);
        }
    }

    public record KetQuaGui(UUID maDotGui, int soNguoiNhan) {
    }

    /** Đăng tin công khai lên trang chủ (không có người nhận). */
    @Transactional
    public ThongBao dangTinCongKhai(String tieuDe, String noiDung) {
        ThongBao tb = new ThongBao();
        tb.setTieuDe(tieuDe);
        tb.setNoiDung(noiDung);
        tb.setLoaiThongBao(HangSo.LoaiThongBao.CHUNG_TRUONG);
        return thongBaoRepository.save(tb);
    }

    /** Gửi thông báo nội bộ / hệ thống tới 01 người, 01 lớp, 01 khối hoặc toàn trường. */
    @Transactional
    public KetQuaGui gui(String tieuDe, String noiDung, String loaiThongBao, PhamViGui phamVi) {
        if (HangSo.LoaiThongBao.CHUNG_TRUONG.equals(loaiThongBao)) {
            throw AppException.badRequest("Tin công khai hãy dùng chức năng đăng tin trang chủ");
        }
        int soTruongDien = (phamVi.maTaiKhoan() != null ? 1 : 0) + (phamVi.maLop() != null ? 1 : 0)
                + (phamVi.maKhoi() != null ? 1 : 0);
        if (soTruongDien > 1) {
            throw AppException.badRequest("Chỉ chọn một phạm vi gửi: cá nhân, lớp hoặc khối");
        }

        LopHoc lop = null;
        KhoiLop khoi = null;
        List<Integer> nguoiNhan;
        String dangHoc = HangSo.TrangThaiHoc.DANG_HOC;

        if (phamVi.maTaiKhoan() != null) {
            if (!taiKhoanRepository.existsById(phamVi.maTaiKhoan())) {
                throw AppException.notFound("Không tìm thấy tài khoản người nhận");
            }
            nguoiNhan = List.of(phamVi.maTaiKhoan());
        } else if (phamVi.maLop() != null) {
            lop = lopHocRepository.findById(phamVi.maLop())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy lớp học"));
            khoi = lop.getKhoi();
            nguoiNhan = treEmRepository.timTaiKhoanPhuHuynhTheoLop(lop.getMaLop(), dangHoc);
        } else if (phamVi.maKhoi() != null) {
            khoi = khoiLopRepository.findById(phamVi.maKhoi())
                    .orElseThrow(() -> AppException.notFound("Không tìm thấy khối lớp"));
            nguoiNhan = treEmRepository.timTaiKhoanPhuHuynhTheoKhoi(khoi.getMaKhoi(), dangHoc);
        } else {
            nguoiNhan = treEmRepository.timTaiKhoanPhuHuynhToanTruong(dangHoc);
        }

        if (nguoiNhan.isEmpty()) {
            throw AppException.badRequest("Phạm vi đã chọn không có người nhận nào");
        }

        UUID maDotGui = UUID.randomUUID();
        List<ThongBao> danhSach = new ArrayList<>(nguoiNhan.size());
        for (Integer maTaiKhoan : nguoiNhan) {
            ThongBao tb = new ThongBao();
            tb.setTieuDe(tieuDe);
            tb.setNoiDung(noiDung);
            tb.setLoaiThongBao(loaiThongBao);
            tb.setNguoiNhan(taiKhoanRepository.getReferenceById(maTaiKhoan));
            tb.setKhoi(khoi);
            tb.setLopHoc(lop);
            tb.setMaDotGui(maDotGui);
            danhSach.add(tb);
        }
        luuVaPhat(danhSach);
        return new KetQuaGui(maDotGui, danhSach.size());
    }

    /** Thư riêng cho 01 tài khoản (mỗi người một nội dung, VD: điểm danh của con mình). */
    public record ThuRieng(Integer maTaiKhoan, String tieuDe, String noiDung) {
    }

    /**
     * Gửi nhiều thư riêng trong cùng 01 đợt (VD: giáo viên lưu điểm danh cả lớp => mỗi phụ huynh 1 thư về con mình).
     * lop: lưu vết lớp phát sinh (có thể null). Rỗng thì không làm gì.
     */
    @Transactional
    public KetQuaGui guiRieng(String loaiThongBao, List<ThuRieng> dsThu, LopHoc lop) {
        if (HangSo.LoaiThongBao.CHUNG_TRUONG.equals(loaiThongBao)) {
            throw AppException.badRequest("Tin công khai hãy dùng chức năng đăng tin trang chủ");
        }
        if (dsThu.isEmpty()) {
            return new KetQuaGui(null, 0);
        }
        UUID maDotGui = UUID.randomUUID();
        List<ThongBao> danhSach = new ArrayList<>(dsThu.size());
        for (ThuRieng thu : dsThu) {
            ThongBao tb = new ThongBao();
            tb.setTieuDe(thu.tieuDe());
            tb.setNoiDung(thu.noiDung());
            tb.setLoaiThongBao(loaiThongBao);
            tb.setNguoiNhan(taiKhoanRepository.getReferenceById(thu.maTaiKhoan()));
            if (lop != null) {
                tb.setLopHoc(lop);
                tb.setKhoi(lop.getKhoi());
            }
            tb.setMaDotGui(maDotGui);
            danhSach.add(tb);
        }
        luuVaPhat(danhSach);
        return new KetQuaGui(maDotGui, danhSach.size());
    }

    /** Lưu rồi phát sự kiện; listener chỉ đẩy WebSocket sau khi giao dịch commit. */
    private void luuVaPhat(List<ThongBao> danhSach) {
        thongBaoRepository.saveAll(danhSach);
        eventPublisher.publishEvent(new ThongBaoDaTaoEvent(danhSach.stream()
                .map(tb -> new ThongBaoDaTaoEvent.ThongBaoMoi(tb.getNguoiNhan().getMaTaiKhoan(), ThongBaoDto.from(tb)))
                .toList()));
    }

    /** Hộp thư của 01 người, mới nhất trước. */
    @Transactional(readOnly = true)
    public TrangDto<ThongBaoDto> hopThu(Integer maTaiKhoan, int trang, int kichThuoc) {
        return TrangDto.tu(thongBaoRepository.findByNguoiNhan_MaTaiKhoanOrderByNgayTaoDesc(
                maTaiKhoan, PageRequest.of(trang, kichThuoc)), ThongBaoDto::from);
    }

    @Transactional
    public int danhDauTatCaDaDoc(Integer maTaiKhoan) {
        return thongBaoRepository.danhDauTatCaDaDoc(maTaiKhoan);
    }

    @Transactional(readOnly = true)
    public long demChuaDoc(Integer maTaiKhoan) {
        return thongBaoRepository.countByNguoiNhan_MaTaiKhoanAndDaDocFalse(maTaiKhoan);
    }

    /** Chỉ chủ thông báo mới đánh dấu được; người khác gọi sẽ nhận 404 (không lộ sự tồn tại). */
    @Transactional
    public void danhDauDaDoc(Integer maThongBao, Integer maTaiKhoan) {
        if (thongBaoRepository.danhDauDaDoc(maThongBao, maTaiKhoan) == 0) {
            throw AppException.notFound("Không tìm thấy thông báo");
        }
    }
}
