import axiosClient from './axiosClient'

/** API phân hệ Admin (backend chỉ cho vai trò Admin gọi /api/admin/**). */
const adminApi = {
  // Giáo viên / phụ huynh: trả { items, tongSo, trang, kichThuoc }; tạo trả { hoSo, tenDangNhap, matKhauTam }
  getGiaoVien: (params) => axiosClient.get('/admin/giao-vien', { params }),
  taoGiaoVien: (body) => axiosClient.post('/admin/giao-vien', body),
  suaGiaoVien: (ma, body) => axiosClient.put(`/admin/giao-vien/${ma}`, body),

  getPhuHuynh: (params) => axiosClient.get('/admin/phu-huynh', { params }),
  taoPhuHuynh: (body) => axiosClient.post('/admin/phu-huynh', body),
  suaPhuHuynh: (ma, body) => axiosClient.put(`/admin/phu-huynh/${ma}`, body),

  doiTrangThaiTaiKhoan: (maTaiKhoan, hoatDong) =>
    axiosClient.patch(`/admin/tai-khoan/${maTaiKhoan}/trang-thai`, { hoatDong }),
  datLaiMatKhau: (maTaiKhoan) => axiosClient.post(`/admin/tai-khoan/${maTaiKhoan}/dat-lai-mat-khau`),

  // Năm học
  getNamHoc: () => axiosClient.get('/admin/nam-hoc'),
  taoNamHoc: (body) => axiosClient.post('/admin/nam-hoc', body),
  suaNamHoc: (ma, body) => axiosClient.put(`/admin/nam-hoc/${ma}`, body),
  datNamHienHanh: (ma) => axiosClient.put(`/admin/nam-hoc/${ma}/hien-hanh`),
  xoaNamHoc: (ma) => axiosClient.delete(`/admin/nam-hoc/${ma}`),

  // Khối lớp
  getKhoiLop: () => axiosClient.get('/admin/khoi-lop'),
  taoKhoiLop: (body) => axiosClient.post('/admin/khoi-lop', body),
  suaKhoiLop: (ma, body) => axiosClient.put(`/admin/khoi-lop/${ma}`, body),
  xoaKhoiLop: (ma) => axiosClient.delete(`/admin/khoi-lop/${ma}`),

  // Lớp học + phân công
  getLopHoc: (maNamHoc) => axiosClient.get('/admin/lop-hoc', { params: { maNamHoc } }),
  taoLopHoc: (body) => axiosClient.post('/admin/lop-hoc', body),
  suaLopHoc: (ma, body) => axiosClient.put(`/admin/lop-hoc/${ma}`, body),
  xoaLopHoc: (ma) => axiosClient.delete(`/admin/lop-hoc/${ma}`),
  getPhanCong: (maLop) => axiosClient.get(`/admin/lop-hoc/${maLop}/phan-cong`),
  phanCong: (maLop, body) => axiosClient.post(`/admin/lop-hoc/${maLop}/phan-cong`, body),
  huyPhanCong: (maPhanCong) => axiosClient.delete(`/admin/phan-cong/${maPhanCong}`),

  // Hồ sơ trẻ: danh sách trả { items, tongSo, trang, kichThuoc }
  getTreEm: (params) => axiosClient.get('/admin/tre-em', { params }),
  taoTreEm: (body) => axiosClient.post('/admin/tre-em', body),
  suaTreEm: (ma, body) => axiosClient.put(`/admin/tre-em/${ma}`, body),
  chuyenLop: (body) => axiosClient.post('/admin/tre-em/chuyen-lop', body),
  doiTrangThaiHoc: (dsMaTre, trangThaiHoc) => axiosClient.patch('/admin/tre-em/trang-thai', { dsMaTre, trangThaiHoc }),
  // Gửi multipart: phải ghi đè Content-Type JSON mặc định (nếu không axios đổi FormData thành JSON).
  // Trình duyệt tự thêm boundary. Cho 60s vì ảnh có thể đi tiếp lên Cloudinary.
  taiAnhTre: (ma, file) => {
    const duLieu = new FormData()
    duLieu.append('file', file)
    return axiosClient.post(`/admin/tre-em/${ma}/anh-dai-dien`, duLieu, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 60000,
    })
  },

  // Thực đơn tuần (tuan: ngày bất kỳ trong tuần, YYYY-MM-DD; bỏ trống = tuần này)
  getThucDonTuan: (tuan) => axiosClient.get('/admin/thuc-don', { params: { tuan } }),
  luuThucDon: (body) => axiosClient.put('/admin/thuc-don', body),
  xoaThucDon: (ma) => axiosClient.delete(`/admin/thuc-don/${ma}`),
  saoChepThucDon: (tuTuan, denTuan) => axiosClient.post('/admin/thuc-don/sao-chep', { tuTuan, denTuan }),

  // Học phí: khoản thu, hóa đơn tháng theo lớp, chốt sổ từ điểm danh
  getKhoanThu: () => axiosClient.get('/admin/hoc-phi/khoan-thu'),
  themKhoanThu: (body) => axiosClient.post('/admin/hoc-phi/khoan-thu', body),
  suaKhoanThu: (ma, body) => axiosClient.put(`/admin/hoc-phi/khoan-thu/${ma}`, body),
  xoaKhoanThu: (ma) => axiosClient.delete(`/admin/hoc-phi/khoan-thu/${ma}`),
  getHoaDonThang: (thang, nam, maLop) => axiosClient.get('/admin/hoc-phi/hoa-don', { params: { thang, nam, maLop } }),
  chotSoHocPhi: (body) => axiosClient.post('/admin/hoc-phi/chot-so', body),
  // Thanh toán: hàng đợi biên lai, duyệt / từ chối, tiền mặt, biên lai PDF, nhắc hạn
  getChoDuyet: () => axiosClient.get('/admin/hoc-phi/giao-dich/cho-duyet'),
  demChoDuyet: () => axiosClient.get('/admin/hoc-phi/giao-dich/cho-duyet/dem'),
  getGiaoDichHoaDon: (maHoaDon) => axiosClient.get(`/admin/hoc-phi/hoa-don/${maHoaDon}/giao-dich`),
  xacNhanGiaoDich: (ma) => axiosClient.post(`/admin/hoc-phi/giao-dich/${ma}/xac-nhan`),
  tuChoiGiaoDich: (ma, lyDo) => axiosClient.post(`/admin/hoc-phi/giao-dich/${ma}/tu-choi`, { lyDo }),
  thuTienMat: (maHoaDon, ghiChu) => axiosClient.post(`/admin/hoc-phi/hoa-don/${maHoaDon}/tien-mat`, { ghiChu }),
  taiBienLai: (maHoaDon) => axiosClient.get(`/admin/hoc-phi/hoa-don/${maHoaDon}/bien-lai.pdf`, { responseType: 'blob' }),
  nhacHanHocPhi: () => axiosClient.post('/admin/hoc-phi/nhac-han'),
  // Dashboard + báo cáo Excel (Blob)
  getTongQuan: () => axiosClient.get('/admin/thong-ke/tong-quan'),
  xuatDiemDanh: (maLop, thang) =>
    axiosClient.get('/admin/bao-cao/diem-danh.xlsx', { params: { maLop, thang }, responseType: 'blob' }),
  xuatHoaDon: (thang, nam, maLop) =>
    axiosClient.get('/admin/bao-cao/hoa-don.xlsx', { params: { thang, nam, maLop }, responseType: 'blob' }),
  xuatTreEm: (params) => axiosClient.get('/admin/bao-cao/tre-em.xlsx', { params, responseType: 'blob' }),
  // Tin trang chủ + thông báo theo phạm vi
  getTinTuc: (trang, kichThuoc) => axiosClient.get('/admin/tin-tuc', { params: { trang, kichThuoc } }),
  dangTin: (body) => axiosClient.post('/admin/tin-tuc', body),
  suaTin: (ma, body) => axiosClient.put(`/admin/tin-tuc/${ma}`, body),
  xoaTin: (ma) => axiosClient.delete(`/admin/tin-tuc/${ma}`),
  guiThongBao: (body) => axiosClient.post('/admin/thong-bao', body),
  demNguoiNhan: (params) => axiosClient.get('/admin/thong-bao/so-nguoi-nhan', { params }),
  getDotGui: (loai, trang, kichThuoc) => axiosClient.get('/admin/thong-bao/dot-gui', { params: { loai, trang, kichThuoc } }),
}

export default adminApi
