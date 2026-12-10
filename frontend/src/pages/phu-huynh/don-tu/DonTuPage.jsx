import { useState } from 'react'
import { Alert, Empty, Segmented, Spin, Typography } from 'antd'
import useConDangChon from '../useConDangChon'
import DanThuoc from './DanThuoc'
import XinNghi from './XinNghi'

/** Phụ huynh - Đơn từ: xin nghỉ cho bé và dặn cô cho bé uống thuốc. */
export default function DonTuPage() {
  const { ds, conChon, chonCon, loi, dangTai } = useConDangChon()
  const [tab, setTab] = useState('nghi')

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!conChon) return <Empty description="Chưa có hồ sơ con nào gắn với tài khoản này" />

  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 12 }}>Đơn từ</Typography.Title>
      {ds.length > 1 && (
        <Segmented block value={conChon.maTre} onChange={chonCon} style={{ marginBottom: 8 }}
          options={ds.map((c) => ({ value: c.maTre, label: c.biDanh || c.hoTen.split(' ').pop() }))} />
      )}
      <Segmented block value={tab} onChange={setTab} style={{ marginBottom: 12 }}
        options={[{ value: 'nghi', label: 'Xin nghỉ' }, { value: 'thuoc', label: 'Dặn thuốc' }]} />
      {tab === 'nghi'
        ? <XinNghi key={conChon.maTre} con={conChon} />
        : <DanThuoc key={conChon.maTre} con={conChon} />}
    </div>
  )
}
