/** Số tháng tuổi -> chữ: 18 -> "18 tháng", 24 -> "2 tuổi", 30 -> "2 tuổi 6 tháng" */
export function moTaThang(thang) {
  if (thang < 24) return `${thang} tháng`
  const nam = Math.floor(thang / 12)
  const du = thang % 12
  return du ? `${nam} tuổi ${du} tháng` : `${nam} tuổi`
}
