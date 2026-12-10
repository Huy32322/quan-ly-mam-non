import axiosClient from './axiosClient'

/** Hồ sơ của chính người đang đăng nhập (mọi vai trò). */
const taiKhoanApi = {
  getHoSo: () => axiosClient.get('/tai-khoan/toi'),
  capNhatHoSo: (body) => axiosClient.put('/tai-khoan/toi', body),
  doiAnhDaiDien: (anh) => {
    const fd = new FormData()
    fd.append('anh', anh)
    return axiosClient.post('/tai-khoan/toi/anh-dai-dien', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    })
  },
}

export default taiKhoanApi
