import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { Spin } from 'antd'
import { trangChuCua, useAuth } from '../auth/authContext'

/**
 * Chặn route theo đăng nhập + vai trò.
 * - Đang khôi phục phiên: hiện vòng quay.
 * - Chưa đăng nhập: về /dang-nhap, nhớ trang định vào để quay lại sau khi đăng nhập.
 * - Sai vai trò: về trang chủ của vai trò mình (VD phụ huynh gõ /admin -> /phu-huynh).
 * Đây chỉ là lớp giao diện; backend vẫn kiểm tra quyền ở mọi API.
 */
export default function ProtectedRoute({ vaiTro }) {
  const { trangThai, nguoiDung } = useAuth()
  const location = useLocation()

  if (trangThai === 'dang-tai') {
    return <Spin fullscreen description="Đang tải..." />
  }
  if (trangThai !== 'da-dang-nhap') {
    return <Navigate to="/dang-nhap" replace state={{ from: location.pathname }} />
  }
  if (vaiTro && nguoiDung.vaiTro !== vaiTro) {
    return <Navigate to={trangChuCua(nguoiDung.vaiTro)} replace />
  }
  return <Outlet />
}
