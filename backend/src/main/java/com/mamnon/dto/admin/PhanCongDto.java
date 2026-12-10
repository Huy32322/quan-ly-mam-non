package com.mamnon.dto.admin;

import com.mamnon.entity.PhanCongGiangDay;

public record PhanCongDto(Integer maPhanCong, Integer maLop, Integer maGiaoVien, String hoTenGiaoVien, String vaiTroLop) {

    public static PhanCongDto from(PhanCongGiangDay p) {
        return new PhanCongDto(p.getMaPhanCong(), p.getLopHoc().getMaLop(), p.getGiaoVien().getMaGiaoVien(),
                p.getGiaoVien().getHoTen(), p.getVaiTroLop());
    }
}
