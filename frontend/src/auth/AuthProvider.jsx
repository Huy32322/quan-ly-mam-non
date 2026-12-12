import { useCallback, useEffect, useMemo, useState } from 'react'
import authApi from '../api/authApi'
import { lamMoiPhien, tokenStore } from '../api/axiosClient'
import { AuthContext } from './authContext'

/**
 * Giữ trạng thái đăng nhập cho toàn ứng dụng.
 * Khi mở/tải lại trang: access token trong bộ nhớ đã mất, nên gọi /auth/refresh (cookie HttpOnly)
 * để khôi phục phiên mà người dùng không phải đăng nhập lại.
 */
export default function AuthProvider({ children }) {
  const [trangThai, setTrangThai] = useState('dang-tai')
  const [nguoiDung, setNguoiDung] = useState(null)

  useEffect(() => {
    tokenStore.onExpired(() => {
      setNguoiDung(null)
      setTrangThai('chua-dang-nhap')
    })
    lamMoiPhien()
      .then((phien) => {
        setNguoiDung(phien.nguoiDung)
        setTrangThai('da-dang-nhap')
      })
      .catch(() => setTrangThai('chua-dang-nhap'))
  }, [])

  const dangNhap = useCallback(async (dinhDanh, matKhau, ghiNho = true) => {
    const phien = await authApi.login(dinhDanh, matKhau, ghiNho)
    tokenStore.set(phien.accessToken)
    setNguoiDung(phien.nguoiDung)
    setTrangThai('da-dang-nhap')
    return phien.nguoiDung
  }, [])

  /** Nhận phiên mới (VD sau khi đổi mật khẩu) mà không cần đăng nhập lại. */
  const capNhatPhien = useCallback((phien) => {
    tokenStore.set(phien.accessToken)
    setNguoiDung(phien.nguoiDung)
  }, [])

  /** Cập nhật thông tin hiển thị (VD ảnh đại diện mới) cho header. */
  const capNhatNguoiDung = useCallback((thayDoi) => {
    setNguoiDung((cu) => (cu ? { ...cu, ...thayDoi } : cu))
  }, [])

  const dangXuat = useCallback(async () => {
    try {
      await authApi.logout()
    } catch {
      // Lỗi mạng khi đăng xuất vẫn xóa phiên phía trình duyệt
    }
    tokenStore.clear()
    setNguoiDung(null)
    setTrangThai('chua-dang-nhap')
  }, [])

  const value = useMemo(
    () => ({ trangThai, nguoiDung, dangNhap, dangXuat, capNhatPhien, capNhatNguoiDung }),
    [trangThai, nguoiDung, dangNhap, dangXuat, capNhatPhien, capNhatNguoiDung],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
