import { Avatar } from 'antd'

/** Cặp nền / chữ nhạt cho ảnh đại diện chữ cái; chọn theo tên nên mỗi người luôn giữ một màu. */
const BANG_MAU = [
  ['#ccfbf1', '#0f766e'],
  ['#e0f2fe', '#0369a1'],
  ['#fef3c7', '#b45309'],
  ['#ffe4e6', '#be123c'],
  ['#ede9fe', '#6d28d9'],
  ['#ecfccb', '#4d7c0f'],
]

/** "Nguyễn Minh Khang" -> "MK" (2 chữ cuối: tên đệm + tên, cách gọi quen thuộc ở Việt Nam). */
function chuCaiDau(hoTen = '') {
  const tu = hoTen.trim().split(/\s+/).filter((t) => /\p{L}/u.test(t))
  return tu.slice(-2).map((t) => t.match(/\p{L}/u)[0].toUpperCase()).join('')
}

function mauTheoTen(hoTen = '') {
  let h = 0
  for (const c of hoTen) h = (h * 31 + c.codePointAt(0)) % 9973
  return BANG_MAU[h % BANG_MAU.length]
}

/** Ảnh đại diện: có ảnh thì hiện ảnh, chưa có thì hiện chữ cái đầu trên nền màu nhạt. */
export default function AnhDaiDien({ src, hoTen, size = 40, style, ...props }) {
  const [nen, chu] = mauTheoTen(hoTen)
  return (
    <Avatar size={size} src={src || undefined} alt={hoTen} {...props}
      style={{ flexShrink: 0, background: src ? undefined : nen, color: chu, fontWeight: 600,
        fontSize: Math.round(size * 0.38), ...style }}>
      {chuCaiDau(hoTen) || '?'}
    </Avatar>
  )
}
