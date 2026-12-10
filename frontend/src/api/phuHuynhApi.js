import axiosClient from './axiosClient'

/** API phân hệ Phụ huynh (/api/phu-huynh/**): backend chỉ trả dữ liệu con của chính phụ huynh. */
const phuHuynhApi = {
  getCon: () => axiosClient.get('/phu-huynh/con'),
  // thang dạng YYYY-MM (bỏ trống = tháng này)
  getDiemDanhThang: (maTre, thang) => axiosClient.get(`/phu-huynh/con/${maTre}/diem-danh`, { params: { thang } }),
}

export default phuHuynhApi
