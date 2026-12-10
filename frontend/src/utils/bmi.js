/**
 * BMI + đánh giá THAM KHẢO cho trẻ từ 24 tháng (khớp backend DanhGiaBmi.java):
 * dưới 13 gầy, 13 - dưới 17,5 bình thường, 17,5 - dưới 19 thừa cân, từ 19 béo phì.
 */
export const DANH_GIA = {
  GAY: 'Gầy (BMI thấp)',
  BINH_THUONG: 'Bình thường',
  THUA_CAN: 'Thừa cân',
  BEO_PHI: 'Béo phì',
}

export const MAU_DANH_GIA = {
  [DANH_GIA.GAY]: 'orange',
  [DANH_GIA.BINH_THUONG]: 'green',
  [DANH_GIA.THUA_CAN]: 'gold',
  [DANH_GIA.BEO_PHI]: 'red',
}

/** BMI làm tròn 2 chữ số, null nếu thiếu số đo. */
export function tinhBmi(caoCm, nangKg) {
  if (!caoCm || !nangKg) return null
  const m = caoCm / 100
  return Math.round((nangKg / (m * m)) * 100) / 100
}

export function danhGia(bmi, tuoiThang) {
  if (bmi == null || tuoiThang < 24) return null
  if (bmi < 13) return DANH_GIA.GAY
  if (bmi < 17.5) return DANH_GIA.BINH_THUONG
  return bmi < 19 ? DANH_GIA.THUA_CAN : DANH_GIA.BEO_PHI
}

/** Số kiểu Việt Nam: 14.95 -> "14,95". */
export const soVN = (x, le = 2, it = 0) =>
  x == null ? '' : Number(x).toLocaleString('vi-VN', { minimumFractionDigits: it, maximumFractionDigits: le })

/** BMI luôn 2 chữ số thập phân: 15 -> "15,00". */
export const bmiVN = (x) => soVN(x, 2, 2)
