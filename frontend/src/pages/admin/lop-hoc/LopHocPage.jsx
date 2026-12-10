import { Tabs, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import KhoiLopTab from './KhoiLopTab'
import LopHocTab from './LopHocTab'
import NamHocTab from './NamHocTab'

const TABS = [
  { key: 'lop', label: 'Lớp học & Phân công', children: <LopHocTab /> },
  { key: 'nam-hoc', label: 'Năm học', children: <NamHocTab /> },
  { key: 'khoi', label: 'Khối lớp', children: <KhoiLopTab /> },
]

/** Admin - Năm học & Lớp học. destroyOnHidden: chuyển tab là tải lại (đổi năm học/khối thấy ngay ở tab Lớp). */
export default function LopHocPage() {
  const [params, setParams] = useSearchParams()
  const tab = TABS.some((t) => t.key === params.get('tab')) ? params.get('tab') : 'lop'

  return (
    <>
      <Typography.Title level={3} style={{ marginTop: 0 }}>Năm học & Lớp học</Typography.Title>
      <Tabs activeKey={tab} items={TABS} destroyOnHidden
        onChange={(key) => setParams({ tab: key }, { replace: true })} />
    </>
  )
}
