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

  // Đơn xin nghỉ (tuNgay, denNgay dạng YYYY-MM-DD) - chỉ hủy được khi cô chưa xử lý
  getDonNghi: (maTre) => axiosClient.get(`/phu-huynh/con/${maTre}/don-nghi`),
  guiDonNghi: (maTre, body) => axiosClient.post(`/phu-huynh/con/${maTre}/don-nghi`, body),
  huyDonNghi: (maTre, maDon) => axiosClient.delete(`/phu-huynh/con/${maTre}/don-nghi/${maDon}`),
  // Đơn dặn thuốc (multipart: ngayApDung, chiTietThuoc, anh tùy chọn) - hủy được khi cô chưa cho uống
  getDonThuoc: (maTre) => axiosClient.get(`/phu-huynh/con/${maTre}/don-thuoc`),
  guiDonThuoc: (maTre, ngayApDung, chiTietThuoc, anh) => {
    const fd = new FormData()
    fd.append('ngayApDung', ngayApDung)
    fd.append('chiTietThuoc', chiTietThuoc)
    if (anh) fd.append('anh', anh)
    return axiosClient.post(`/phu-huynh/con/${maTre}/don-thuoc`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    })
  },
  huyDonThuoc: (maTre, maDon) => axiosClient.delete(`/phu-huynh/con/${maTre}/don-thuoc/${maDon}`),
  // Thực đơn tuần theo khối của con (kèm từ khóa dị ứng có trong món), lịch sử đo sức khỏe
  getThucDon: (maTre, tuan) => axiosClient.get(`/phu-huynh/con/${maTre}/thuc-don`, { params: { tuan } }),
  getTangTruong: (maTre) => axiosClient.get(`/phu-huynh/con/${maTre}/suc-khoe`),
  // Hóa đơn học phí của con (mới nhất trước) + tổng còn phải đóng
  getHocPhi: (maTre) => axiosClient.get(`/phu-huynh/con/${maTre}/hoc-phi`),
  // Thanh toán 1 hóa đơn: VietQR + lịch sử giao dịch, gửi ảnh biên lai chuyển khoản, tải biên lai PDF
  getThanhToan: (maTre, maHoaDon) => axiosClient.get(`/phu-huynh/con/${maTre}/hoa-don/${maHoaDon}/thanh-toan`),
  guiBienLai: (maTre, maHoaDon, { anh, ghiChu }) => {
    const fd = new FormData()
    fd.append('anh', anh)
    if (ghiChu) fd.append('ghiChu', ghiChu)
    return axiosClient.post(`/phu-huynh/con/${maTre}/hoa-don/${maHoaDon}/bien-lai`, fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    })
  },
  taiBienLai: (maTre, maHoaDon) =>
    axiosClient.get(`/phu-huynh/con/${maTre}/hoa-don/${maHoaDon}/bien-lai.pdf`, { responseType: 'blob' }),
}

export default phuHuynhApi
