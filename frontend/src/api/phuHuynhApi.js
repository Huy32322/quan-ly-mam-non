import axiosClient from './axiosClient'

/** API phân hệ Phụ huynh (/api/phu-huynh/**): backend chỉ trả dữ liệu con của chính phụ huynh. */
const phuHuynhApi = {
  getCon: () => axiosClient.get('/phu-huynh/con'),
  // thang dạng YYYY-MM (bỏ trống = tháng này)
  getDiemDanhThang: (maTre, thang) => axiosClient.get(`/phu-huynh/con/${maTre}/diem-danh`, { params: { thang } }),
  // Sổ liên lạc theo tháng (mới nhất trước), phản hồi cô, album ảnh của con
  getSoLienLac: (maTre, thang) => axiosClient.get(`/phu-huynh/con/${maTre}/so-lien-lac`, { params: { thang } }),
  phanHoi: (maTre, maNhatKy, phanHoi) =>
    axiosClient.put(`/phu-huynh/con/${maTre}/so-lien-lac/${maNhatKy}/phan-hoi`, { phanHoi }),
  getAlbum: (maTre) => axiosClient.get(`/phu-huynh/con/${maTre}/album`),
}

export default phuHuynhApi
