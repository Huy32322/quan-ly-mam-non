package com.mamnon.repository;

import com.mamnon.entity.TaiKhoan;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TaiKhoanRepository extends JpaRepository<TaiKhoan, Integer> {

    /** Đăng nhập bằng tên đăng nhập HOẶC số điện thoại (SĐT là UNIQUE). */
    @EntityGraph(attributePaths = "vaiTro")
    @Query("select t from TaiKhoan t where t.tenDangNhap = :dinhDanh or t.soDienThoai = :dinhDanh")
    Optional<TaiKhoan> timTheoTenDangNhapHoacSdt(@Param("dinhDanh") String dinhDanh);

    /** Tài khoản đang hoạt động của 1 vai trò (VD báo mọi Admin khi phụ huynh gửi biên lai). */
    @Query("select t.maTaiKhoan from TaiKhoan t where t.vaiTro.tenVaiTro = :tenVaiTro and t.trangThai = true")
    List<Integer> maTaiKhoanTheoVaiTro(@Param("tenVaiTro") String tenVaiTro);

    boolean existsByTenDangNhap(String tenDangNhap);

    boolean existsBySoDienThoai(String soDienThoai);

    boolean existsByEmail(String email);

    /** Quên mật khẩu bằng email (index lọc UX_TaiKhoan_Email: email là duy nhất). */
    Optional<TaiKhoan> findByEmail(String email);

    boolean existsBySoDienThoaiAndMaTaiKhoanNot(String soDienThoai, Integer maTaiKhoan);

    boolean existsByEmailAndMaTaiKhoanNot(String email, Integer maTaiKhoan);

    /** Dashboard: số tài khoản đang hoạt động theo vai trò. */
    long countByVaiTro_TenVaiTroAndTrangThaiTrue(String tenVaiTro);
}
