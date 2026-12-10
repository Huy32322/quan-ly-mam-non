import { Tabs, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import HoaDonThangTab from './HoaDonThangTab'
import KhoanThuTab from './KhoanThuTab'

const TABS = [
  { key: 'hoa-don', label: 'Hóa đơn theo tháng', children: <HoaDonThangTab /> },
  { key: 'khoan-thu', label: 'Khoản thu', children: <KhoanThuTab /> },
]

/** Admin - Học phí: chốt sổ hóa đơn tháng từ điểm danh (tách theo lớp) và danh mục khoản thu. ?tab= trên URL. */
export default function HocPhiPage() {
  const [params, setParams] = useSearchParams()
  const tab = TABS.some((t) => t.key === params.get('tab')) ? params.get('tab') : 'hoa-don'
  return (
    <>
      <Typography.Title level={3} style={{ marginTop: 0 }}>Học phí</Typography.Title>
      <Tabs activeKey={tab} items={TABS} destroyOnHidden
        onChange={(key) => setParams({ tab: key }, { replace: true })} />
    </>
  )
}
