import { createContext, useContext } from 'react'

export const AuthContext = createContext(null)

/** Vai trò backend -> trang chủ của phân hệ tương ứng. */
export const TRANG_CHU_THEO_VAI_TRO = {
  Admin: '/admin',
  GiaoVien: '/giao-vien',
  PhuHuynh: '/phu-huynh',
}

export const trangChuCua = (vaiTro) => TRANG_CHU_THEO_VAI_TRO[vaiTro] || '/'

/**
 * @returns {{
 *   trangThai: 'dang-tai' | 'da-dang-nhap' | 'chua-dang-nhap',
 *   nguoiDung: null | { maTaiKhoan, tenDangNhap, vaiTro, hoTen, anhDaiDien, maGiaoVien, maPhuHuynh },
 *   dangNhap: (dinhDanh: string, matKhau: string, ghiNho?: boolean) => Promise<object>,
 *   dangXuat: () => Promise<void>,
 *   capNhatPhien: (phien: { accessToken, nguoiDung }) => void,
 *   capNhatNguoiDung: (thayDoi: object) => void,
 * }}
 */
export function useAuth() {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth phải được dùng bên trong <AuthProvider>')
  }
  return ctx
}
