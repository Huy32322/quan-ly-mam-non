import axiosClient from './axiosClient'

const authApi = {
  /** @returns {Promise<{accessToken, hetHanSauGiay, nguoiDung}>} */
  login: (dinhDanh, matKhau) => axiosClient.post('/auth/login', { dinhDanh, matKhau }),
  logout: () => axiosClient.post('/auth/logout'),
  me: () => axiosClient.get('/auth/me'),
  /** Đổi mật khẩu khi đang đăng nhập: trả phiên mới (backend đặt cookie refresh mới). */
  doiMatKhau: (matKhauCu, matKhauMoi) => axiosClient.post('/auth/doi-mat-khau', { matKhauCu, matKhauMoi }),
  quenMatKhau: (dinhDanh) => axiosClient.post('/auth/quen-mat-khau', { dinhDanh }),
  datLaiMatKhau: (body) => axiosClient.post('/auth/dat-lai-mat-khau', body),
}

export default authApi
