import dayjs from 'dayjs'

export const NGAY = 'YYYY-MM-DD'

/** Thứ hai của tuần chứa ngày (YYYY-MM-DD). */
export function dauTuan(ngay) {
  const d = dayjs(ngay)
  return d.subtract((d.day() + 6) % 7, 'day').format(NGAY)
}
