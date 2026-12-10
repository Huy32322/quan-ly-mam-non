// Màu & tiện ích biểu đồ dashboard. Màu dữ liệu theo bảng màu categorical cố định (slot 1 xanh, slot 2 cam),
// đã kiểm tra phân biệt cho người mù màu; chữ luôn dùng màu chữ, không dùng màu dữ liệu.
export const MAU_1 = '#257de0'
export const MAU_2 = '#f47230'
export const LUOI = '#e7e7e7'
export const CHU = '#191919'
export const CHU_PHU = '#666666'

const SO = new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 1 })

/** Trục tiền gọn: 0 / 500 N / 1,5 tr / 12 tr. */
export function tienGon(v) {
  const so = Number(v)
  if (so === 0) return '0'
  if (Math.abs(so) >= 1_000_000) return `${SO.format(so / 1_000_000)} tr`
  return `${SO.format(so / 1_000)} N`
}

export const phanTram = (v) => `${SO.format(v)}%`

/** Hình chữ nhật bo 4px ở đầu dữ liệu (phía trên), vuông ở đường gốc. */
export function duongCot(x, y, w, h, r = 4) {
  const rr = Math.max(0, Math.min(r, h, w / 2))
  return `M${x},${y + h} L${x},${y + rr} Q${x},${y} ${x + rr},${y} L${x + w - rr},${y} Q${x + w},${y} ${x + w},${y + rr} L${x + w},${y + h} Z`
}

/** Vạch trục tròn từ 0 tới >= max, khoảng soVach bước, bước là 1 / 2 / 2,5 / 5 x 10^n. */
export function vachDep(max, soVach = 4) {
  if (!(max > 0)) return [0, 1]
  const tho = max / soVach
  const mu = 10 ** Math.floor(Math.log10(tho))
  const buoc = [1, 2, 2.5, 5, 10].map((h) => h * mu).find((b) => b >= tho)
  const n = Math.ceil(max / buoc)
  return Array.from({ length: n + 1 }, (_, i) => i * buoc)
}
