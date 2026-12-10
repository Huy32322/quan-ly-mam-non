/** Số tháng tuổi -> chữ: 18 -> "18 tháng", 24 -> "2 tuổi", 30 -> "2 tuổi 6 tháng" */
export function moTaThang(thang) {
  if (thang < 24) return `${thang} tháng`
  const nam = Math.floor(thang / 12)
  const du = thang % 12
  return du ? `${nam} tuổi ${du} tháng` : `${nam} tuổi`
}

/** Số tháng tuổi tính đến hôm nay (ngaySinh dạng 'YYYY-MM-DD'). */
export function tuoiThang(ngaySinh, homNay = new Date()) {
  const [nam, thang, ngay] = ngaySinh.split('-').map(Number)
  let soThang = (homNay.getFullYear() - nam) * 12 + (homNay.getMonth() + 1 - thang)
  if (homNay.getDate() < ngay) soThang -= 1
  return Math.max(soThang, 0)
}
