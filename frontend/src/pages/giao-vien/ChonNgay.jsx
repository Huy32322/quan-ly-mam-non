import { Button, DatePicker } from 'antd'
import { LeftOutlined, RightOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'

export const NGAY = 'YYYY-MM-DD'

/**
 * Thanh chọn ngày ‹ [ngày] › + "Về hôm nay". ngay dạng YYYY-MM-DD.
 * soNgaySau: số ngày tương lai được chọn (mặc định 0 = không chọn ngày tương lai).
 */
export default function ChonNgay({ ngay, onChange, nhan = 'Ngày', soNgaySau = 0 }) {
  const homNay = dayjs().format(NGAY)
  const toiDa = dayjs().add(soNgaySau, 'day').format(NGAY)
  return (
    <div style={{ display: 'flex', gap: 8, alignItems: 'center', marginBottom: 16 }}>
      <Button icon={<LeftOutlined />} aria-label="Ngày trước" onClick={() => onChange(dayjs(ngay).subtract(1, 'day').format(NGAY))} />
      <DatePicker value={dayjs(ngay)} format="dddd, DD/MM/YYYY" allowClear={false} aria-label={nhan}
        style={{ width: 210 }} disabledDate={(d) => d.format(NGAY) > toiDa}
        onChange={(d) => d && onChange(d.format(NGAY))} />
      <Button icon={<RightOutlined />} aria-label="Ngày sau" disabled={ngay >= toiDa}
        onClick={() => onChange(dayjs(ngay).add(1, 'day').format(NGAY))} />
      {ngay !== homNay && <Button type="link" onClick={() => onChange(homNay)}>Về hôm nay</Button>}
    </div>
  )
}
