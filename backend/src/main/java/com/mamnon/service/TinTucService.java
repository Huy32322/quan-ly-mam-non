package com.mamnon.service;

import com.mamnon.common.HangSo;
import com.mamnon.common.exception.AppException;
import com.mamnon.dto.TrangDto;
import com.mamnon.dto.publicsite.TinCongKhaiDto;
import com.mamnon.dto.thongbao.TinTucRequest;
import com.mamnon.entity.ThongBao;
import com.mamnon.repository.ThongBaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tin trang chủ = ThongBao loại ChungTruong (không có người nhận). Chỉ thao tác được trên đúng loại này. */
@Service
@RequiredArgsConstructor
public class TinTucService {

    private static final String LOAI = HangSo.LoaiThongBao.CHUNG_TRUONG;
    private static final Sort MOI_NHAT = Sort.by(Sort.Order.desc("ngayTao"), Sort.Order.desc("maThongBao"));

    private final ThongBaoRepository thongBaoRepository;
    private final ThongBaoService thongBaoService;

    @Transactional(readOnly = true)
    public TrangDto<TinCongKhaiDto> danhSach(int trang, int kichThuoc) {
        return TrangDto.tu(thongBaoRepository.findByLoaiThongBao(LOAI, PageRequest.of(trang, kichThuoc, MOI_NHAT)),
                TinCongKhaiDto::from);
    }

    @Transactional(readOnly = true)
    public TinCongKhaiDto chiTiet(Integer maThongBao) {
        return TinCongKhaiDto.from(tim(maThongBao));
    }

    @Transactional
    public TinCongKhaiDto dang(TinTucRequest req) {
        return TinCongKhaiDto.from(thongBaoService.dangTinCongKhai(req.tieuDe().trim(), req.noiDung().trim()));
    }

    @Transactional
    public TinCongKhaiDto sua(Integer maThongBao, TinTucRequest req) {
        ThongBao tb = tim(maThongBao);
        tb.setTieuDe(req.tieuDe().trim());
        tb.setNoiDung(req.noiDung().trim());
        return TinCongKhaiDto.from(tb);
    }

    @Transactional
    public void xoa(Integer maThongBao) {
        thongBaoRepository.delete(tim(maThongBao));
    }

    private ThongBao tim(Integer maThongBao) {
        return thongBaoRepository.findByMaThongBaoAndLoaiThongBao(maThongBao, LOAI)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy tin tức"));
    }
}
