import { Segmented, Typography } from 'antd'

/** Chọn lớp khi giáo viên dạy nhiều lớp (VD: chủ nhiệm 1 lớp + dạy phụ 1 lớp). */
export default function ChonLop({ ds, lopChon, chonLop }) {
  if (ds.length <= 1) {
    return lopChon ? <Typography.Text strong style={{ fontSize: 16 }}>Lớp {lopChon.tenLop}</Typography.Text> : null
  }
  return (
    <Segmented value={lopChon?.maLop} onChange={chonLop} aria-label="Chọn lớp"
      options={ds.map((l) => ({ value: l.maLop, label: `${l.tenLop}${l.vaiTroLop === 'Giáo viên phụ' ? ' (phụ)' : ''}` }))} />
  )
}
