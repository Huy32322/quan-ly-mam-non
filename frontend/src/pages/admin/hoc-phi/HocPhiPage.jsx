import { Badge, Tabs, Typography } from 'antd'
import { useSearchParams } from 'react-router-dom'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import DuyetThanhToanTab from './DuyetThanhToanTab'
import HoaDonThangTab from './HoaDonThangTab'
import KhoanThuTab from './KhoanThuTab'

const KHOA = ['hoa-don', 'duyet', 'khoan-thu']

/**
 * Admin - Học phí: chốt sổ hóa đơn tháng từ điểm danh (tách theo lớp), duyệt biên lai chuyển khoản,
 * danh mục khoản thu. ?tab= trên URL; tab Duyệt hiện số biên lai đang chờ (cập nhật realtime).
 */
export default function HocPhiPage() {
  const [params, setParams] = useSearchParams()
  const tab = KHOA.includes(params.get('tab')) ? params.get('tab') : 'hoa-don'
  const dem = useTaiDuLieu(adminApi.demChoDuyet)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'HocPhi' && dem.taiLai())
  const soCho = dem.data?.soLuong ?? 0

  const items = [
    { key: 'hoa-don', label: 'Hóa đơn theo tháng', children: <HoaDonThangTab onDoi={dem.taiLai} /> },
    {
      key: 'duyet',
      label: (
        <span>
          Duyệt thanh toán <Badge count={soCho} size="small" style={{ marginInlineStart: 4 }} />
        </span>
      ),
      children: <DuyetThanhToanTab onDoi={dem.taiLai} />,
    },
    { key: 'khoan-thu', label: 'Khoản thu', children: <KhoanThuTab /> },
  ]

  return (
    <>
      <Typography.Title level={3} style={{ marginTop: 0 }}>Học phí</Typography.Title>
      <Tabs activeKey={tab} items={items} destroyOnHidden
        onChange={(key) => setParams({ tab: key }, { replace: true })} />
    </>
  )
}
