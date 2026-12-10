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
  xuatDiemDanhThang: (maLop, thang) =>
    axiosClient.get(`/giao-vien/lop/${maLop}/diem-danh/thang.xlsx`, { params: { thang }, responseType: 'blob' }),

  // Sổ liên lạc + album (ngay dạng YYYY-MM-DD)
  getSoLienLac: (maLop, ngay) => axiosClient.get(`/giao-vien/lop/${maLop}/so-lien-lac`, { params: { ngay } }),
  luuSoLienLac: (maLop, body) => axiosClient.put(`/giao-vien/lop/${maLop}/so-lien-lac`, body),
  dangAnh: (maLop, ngay, dsMaTre, files) => {
    const fd = new FormData()
    fd.append('ngay', ngay)
    dsMaTre.forEach((m) => fd.append('dsMaTre', m))
    files.forEach((f) => fd.append('files', f))
    return axiosClient.post(`/giao-vien/lop/${maLop}/so-lien-lac/anh`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 120000,
    })
  },
  goAnh: (maLop, maTre, ngay, url) =>
    axiosClient.delete(`/giao-vien/lop/${maLop}/so-lien-lac/${maTre}/anh`, { params: { ngay, url } }),

  // Đơn từ: trangThai bỏ trống = tất cả; ngay dạng YYYY-MM-DD (bỏ trống = hôm nay)
  getDonNghi: (maLop, trangThai) => axiosClient.get(`/giao-vien/lop/${maLop}/don-nghi`, { params: { trangThai } }),
  demDonNghiCho: (maLop) => axiosClient.get(`/giao-vien/lop/${maLop}/don-nghi/cho-duyet`),
  xuLyDonNghi: (maLop, maDon, trangThai, ghiChu) =>
    axiosClient.patch(`/giao-vien/lop/${maLop}/don-nghi/${maDon}`, { trangThai, ghiChu }),
  getDonThuoc: (maLop, ngay) => axiosClient.get(`/giao-vien/lop/${maLop}/don-thuoc`, { params: { ngay } }),
  choUongThuoc: (maLop, maDon) => axiosClient.patch(`/giao-vien/lop/${maLop}/don-thuoc/${maDon}/da-cho-uong`),

  // Sức khỏe định kỳ: số đo cả lớp theo ngày; lưu nhiều trẻ; xóa số đo nhập nhầm của 1 trẻ
  getSucKhoe: (maLop, ngay) => axiosClient.get(`/giao-vien/lop/${maLop}/suc-khoe`, { params: { ngay } }),
  luuSucKhoe: (maLop, body) => axiosClient.put(`/giao-vien/lop/${maLop}/suc-khoe`, body),
  xoaSucKhoe: (maLop, maTre, ngay) => axiosClient.delete(`/giao-vien/lop/${maLop}/suc-khoe/${maTre}`, { params: { ngay } }),
}

export default giaoVienApi
