import axiosClient from './axiosClient'

/** Hộp thư thông báo của người đang đăng nhập (mọi vai trò). */
const thongBaoApi = {
  getCuaToi: (trang = 0, kichThuoc = 20) => axiosClient.get('/thong-bao/cua-toi', { params: { trang, kichThuoc } }),
  demChuaDoc: () => axiosClient.get('/thong-bao/chua-doc').then((d) => d.soLuong),
  danhDauDaDoc: (maThongBao) => axiosClient.patch(`/thong-bao/${maThongBao}/da-doc`),
  danhDauTatCa: () => axiosClient.patch('/thong-bao/da-doc-tat-ca'),
}

export default thongBaoApi
