// Học phí: định dạng tiền, nhãn trạng thái hóa đơn, cách tính khoản thu (khớp HangSo.java)

const DINH_DANG = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 0 })

/** 1835000 -> "1.835.000 đ" */
export const tienVN = (so) => `${DINH_DANG.format(Number(so ?? 0))} đ`

/** Ô nhập tiền: hiện dấu chấm ngăn nghìn, đọc lại bỏ dấu. */
export const nhapTien = {
  formatter: (v) => (v === undefined || v === null || v === '' ? '' : DINH_DANG.format(Number(v))),
  parser: (v) => (v ? v.replace(/\D/g, '') : ''),
}

export const LOAI_TINH_PHI = {
  CoDinhThang: { nhan: 'Cố định theo tháng', mau: 'blue' },
  TheoNgayAn: { nhan: 'Theo ngày ăn', mau: 'gold' },
}

export const TRANG_THAI_HD = {
  'Chưa thanh toán': 'orange',
  'Chờ xác nhận': 'processing',
  'Đã thanh toán': 'success',
}

/** "11/2026" */
export const thangVN = (thang, nam) => `${thang}/${nam}`

/** Thông điệp sau khi chốt sổ (khớp KetQuaChotSoDto.thongDiep phía backend). */
export function thongDiepChotSo(kq) {
  const phan = [`Đã chốt sổ tháng ${thangVN(kq.thang, kq.nam)} cho ${kq.soLop} lớp: ${kq.soTaoMoi} hóa đơn mới`]
  if (kq.soCapNhat) phan.push(`${kq.soCapNhat} hóa đơn tính lại`)
  if (kq.soGiuNguyen) phan.push(`giữ nguyên ${kq.soGiuNguyen} hóa đơn đã thu / đang chờ xác nhận`)
  if (kq.soHuy) phan.push(`hủy ${kq.soHuy} hóa đơn không còn ngày điểm danh`)
  let s = phan.join(', ')
  if (kq.soTreChuaDiemDanh) s += `. ${kq.soTreChuaDiemDanh} trẻ chưa có ngày điểm danh nào nên chưa lập hóa đơn`
  return s
}

export const TRANG_THAI_GD = {
  'Chờ xác nhận': 'processing',
  'Đã xác nhận': 'success',
  'Từ chối': 'error',
}
