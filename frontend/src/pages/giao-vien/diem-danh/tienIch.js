import dayjs from 'dayjs'

export const CO_MAT = 'Có mặt'
export const CO_PHEP = 'Vắng có phép'
export const KHONG_PHEP = 'Vắng không phép'

export const LUA_CHON_TRANG_THAI = [
  { value: CO_MAT, label: 'Có mặt' },
  { value: CO_PHEP, label: 'Có phép' },
  { value: KHONG_PHEP, label: 'Không phép' },
]

/** 'HH:mm' <-> dayjs cho TimePicker (không cần plugin customParseFormat). */
export function sangGio(chuoi) {
  if (!chuoi) return null
  const [gio, phut] = chuoi.split(':').map(Number)
  return dayjs().hour(gio).minute(phut).second(0)
}

export const tuGio = (d) => (d ? d.format('HH:mm') : null)

/** "Bà ngoại Lan - 0909..., Chú Tư" -> ["Bà ngoại Lan - 0909...", "Chú Tư"] (gợi ý người đón). */
export function tachNguoiDon(chuoi) {
  return (chuoi ?? '').split(/[\n;,]+/).map((s) => s.trim()).filter(Boolean)
}
