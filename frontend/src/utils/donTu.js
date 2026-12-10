import dayjs from 'dayjs'

/** Màu Tag theo trạng thái đơn (khớp HangSo ở backend). */
export const MAU_DON_NGHI = { 'Chờ duyệt': 'gold', 'Đã xác nhận': 'green', 'Từ chối': 'red' }
export const MAU_DON_THUOC = { 'Chưa uống': 'gold', 'Đã cho uống': 'green' }

/** "Thứ năm, 10/12" hoặc "10/12 → 12/12" (tuNgay, denNgay dạng YYYY-MM-DD). */
export function khoangNgay(tu, den) {
  if (tu === den) return dayjs(tu).format('dddd, DD/MM/YYYY')
  return `${dayjs(tu).format('DD/MM')} → ${dayjs(den).format('DD/MM/YYYY')}`
}

/** "10/12 lúc 07:45" từ chuỗi yyyy-MM-ddTHH:mm:ss. */
export const ngayGio = (s) => (s ? dayjs(s).format('DD/MM [lúc] HH:mm') : '')
