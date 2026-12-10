package com.mamnon.repository;

import com.mamnon.entity.DonXinNghi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface DonXinNghiRepository extends JpaRepository<DonXinNghi, Integer> {

    List<DonXinNghi> findByTreEm_MaTreOrderByNgayGuiDesc(Integer maTre);

    List<DonXinNghi> findByTreEm_LopHienTai_MaLopOrderByNgayGuiDesc(Integer maLop);

    /** Trẻ có đơn nghỉ ở trạng thái `trangThai` phủ ngày `ngay` (gợi ý "Vắng có phép" khi điểm danh). */
    @Query("""
            select distinct d.treEm.maTre from DonXinNghi d
            where d.treEm.maTre in :dsTre and d.trangThaiDuyet = :trangThai and :ngay between d.tuNgay and d.denNgay""")
    List<Integer> treCoDonNghi(@Param("dsTre") Collection<Integer> dsTre, @Param("trangThai") String trangThai,
                               @Param("ngay") LocalDate ngay);
}
