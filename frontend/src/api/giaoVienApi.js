import axiosClient from './axiosClient'

/** API phân hệ Giáo viên (/api/giao-vien/**): backend tự kiểm tra giáo viên có phụ trách lớp không. */
const giaoVienApi = {
  getLopCuaToi: () => axiosClient.get('/giao-vien/lop'),
  getTreTrongLop: (maLop) => axiosClient.get(`/giao-vien/lop/${maLop}/tre`),

  // Điểm danh: ngay dạng YYYY-MM-DD (bỏ trống = hôm nay), thang dạng YYYY-MM
  getDiemDanhNgay: (maLop, ngay) => axiosClient.get(`/giao-vien/lop/${maLop}/diem-danh`, { params: { ngay } }),
  luuDiemDanh: (maLop, body) => axiosClient.put(`/giao-vien/lop/${maLop}/diem-danh`, body),
  traTre: (maLop, maTre, body) => axiosClient.put(`/giao-vien/lop/${maLop}/diem-danh/${maTre}/tra-tre`, body),
  getDiemDanhThang: (maLop, thang) => axiosClient.get(`/giao-vien/lop/${maLop}/diem-danh/thang`, { params: { thang } }),
}

export default giaoVienApi
