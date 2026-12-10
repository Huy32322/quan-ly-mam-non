import { Button } from 'antd'
import { LeftOutlined, RightOutlined } from '@ant-design/icons'
import dayjs from 'dayjs'
import { dauTuan, NGAY } from '../utils/tuan'

/** ‹ Tuần dd/MM - dd/MM/YYYY › + "Tuần này". tuan: thứ hai của tuần (YYYY-MM-DD). */
export default function ChonTuan({ tuan, onChange, gon = false }) {
  const tuanNay = dauTuan(dayjs())
  const tu = dayjs(tuan)
  return (
    <div className="chon-tuan">
      <Button icon={<LeftOutlined />} aria-label="Tuần trước" onClick={() => onChange(tu.subtract(7, 'day').format(NGAY))} />
      <span className="chon-tuan-nhan" aria-live="polite">
        {!gon && 'Tuần '}{tu.format('DD/MM')} - {tu.add(4, 'day').format('DD/MM/YYYY')}
      </span>
      <Button icon={<RightOutlined />} aria-label="Tuần sau" onClick={() => onChange(tu.add(7, 'day').format(NGAY))} />
      {tuan !== tuanNay && <Button type="link" onClick={() => onChange(tuanNay)}>Tuần này</Button>}
    </div>
  )
}
