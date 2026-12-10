import axiosClient from './axiosClient'

const authApi = {
  /** @returns {Promise<{accessToken, hetHanSauGiay, nguoiDung}>} */
  login: (dinhDanh, matKhau) => axiosClient.post('/auth/login', { dinhDanh, matKhau }),
  logout: () => axiosClient.post('/auth/logout'),
  me: () => axiosClient.get('/auth/me'),
}

export default authApi
