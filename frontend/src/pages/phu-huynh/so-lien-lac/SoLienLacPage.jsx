import { useState } from 'react'
import { Alert, Empty, Segmented, Spin, Typography } from 'antd'
import useConDangChon from '../useConDangChon'
import AlbumCon from './AlbumCon'
import NhatKyThang from './NhatKyThang'

/** Phụ huynh - Sổ liên lạc: nhật ký cô ghi mỗi ngày (phản hồi được) và album ảnh của bé. */
export default function SoLienLacPage() {
  const { ds, conChon, chonCon, loi, dangTai } = useConDangChon()
  const [tab, setTab] = useState('nhat-ky')

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!conChon) return <Empty description="Chưa có hồ sơ con nào gắn với tài khoản này" />

  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 12 }}>Sổ liên lạc</Typography.Title>
      {ds.length > 1 && (
        <Segmented block value={conChon.maTre} onChange={chonCon} style={{ marginBottom: 8 }}
          options={ds.map((c) => ({ value: c.maTre, label: c.biDanh || c.hoTen.split(' ').pop() }))} />
      )}
      <Segmented block value={tab} onChange={setTab} style={{ marginBottom: 12 }}
        options={[{ value: 'nhat-ky', label: 'Nhật ký' }, { value: 'album', label: 'Album ảnh' }]} />
      {tab === 'nhat-ky'
        ? <NhatKyThang key={conChon.maTre} con={conChon} />
        : <AlbumCon key={conChon.maTre} con={conChon} />}
    </div>
  )
}
