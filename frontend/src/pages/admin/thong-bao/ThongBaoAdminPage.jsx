import { Tabs, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import GuiThongBaoTab from './GuiThongBaoTab'
import LichSuGuiTab from './LichSuGuiTab'
import TinTrangChuTab from './TinTrangChuTab'

const KHOA = ['gui', 'lich-su', 'tin-tuc']

/** Tin tức & Thông báo: gửi thông báo nội bộ theo phạm vi, lịch sử các đợt gửi, tin đăng trang chủ. ?tab= trên URL. */
export default function ThongBaoAdminPage() {
  const [params, setParams] = useSearchParams()
  const tab = KHOA.includes(params.get('tab')) ? params.get('tab') : 'gui'
  const items = [
    { key: 'gui', label: 'Gửi thông báo', children: <GuiThongBaoTab onDaGui={() => setParams({ tab: 'lich-su' }, { replace: true })} /> },
    { key: 'lich-su', label: 'Lịch sử gửi', children: <LichSuGuiTab /> },
    { key: 'tin-tuc', label: 'Tin trang chủ', children: <TinTrangChuTab /> },
  ]
  return (
    <>
      <Typography.Title level={3} style={{ marginTop: 0 }}>Tin tức & Thông báo</Typography.Title>
      <Tabs activeKey={tab} items={items} destroyOnHidden onChange={(key) => setParams({ tab: key }, { replace: true })} />
    </>
  )
}
