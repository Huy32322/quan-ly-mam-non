import { Tabs, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import BangTaiKhoan from './BangTaiKhoan'
import { GIAO_VIEN, PHU_HUYNH } from './cauHinh'

const TABS = [
  { key: 'giao-vien', label: 'Giáo viên', children: <BangTaiKhoan cauHinh={GIAO_VIEN} /> },
  { key: 'phu-huynh', label: 'Phụ huynh', children: <BangTaiKhoan cauHinh={PHU_HUYNH} /> },
]

/** Admin - Tài khoản & Nhân sự. Tab đang mở lưu trên URL (?tab=) để F5 / gửi link không mất. */
export default function TaiKhoanPage() {
  const [params, setParams] = useSearchParams()
  const tab = TABS.some((t) => t.key === params.get('tab')) ? params.get('tab') : 'giao-vien'

  return (
    <>
      <Typography.Title level={3} style={{ marginTop: 0 }}>Tài khoản & Nhân sự</Typography.Title>
      <Tabs activeKey={tab} items={TABS} destroyOnHidden
        onChange={(key) => setParams({ tab: key }, { replace: true })} />
    </>
  )
}
