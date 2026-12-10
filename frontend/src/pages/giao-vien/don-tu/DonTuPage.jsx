import { useCallback, useState } from 'react'
import { Alert, Badge, Empty, Spin, Tabs, Typography } from 'antd'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import ChonLop from '../ChonLop'
import useLopDangChon from '../useLopDangChon'
import DonNghiLop from './DonNghiLop'
import DonThuocLop from './DonThuocLop'

/** Giáo viên - Đơn từ: duyệt đơn xin nghỉ của phụ huynh, xem và xác nhận cho uống thuốc theo đơn dặn. */
export default function DonTuPage() {
  const { ds, lopChon, chonLop, loi, dangTai } = useLopDangChon()
  const [tab, setTab] = useState('nghi')
  const maLop = lopChon?.maLop
  const hamDem = useCallback(() => (maLop ? giaoVienApi.demDonNghiCho(maLop) : Promise.resolve(null)), [maLop])
  const dem = useTaiDuLieu(hamDem)
  // Phụ huynh gửi / hủy đơn => cập nhật số đơn chờ trên tab
  useThongBaoMoi((tb) => tb.loaiThongBao === 'NoiBo' && dem.taiLai())

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!lopChon) return <Empty description="Bạn chưa được phân công lớp nào trong năm học này." />

  const soCho = dem.data?.soLuong ?? 0
  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 8, flexWrap: 'wrap' }}>
        <Typography.Title level={3} style={{ margin: 0 }}>Đơn từ</Typography.Title>
        <ChonLop ds={ds} lopChon={lopChon} chonLop={chonLop} />
      </div>
      <Tabs activeKey={tab} onChange={setTab} items={[
        {
          key: 'nghi',
          label: <Badge count={soCho} size="small" offset={[8, -2]}>Đơn xin nghỉ</Badge>,
          children: <DonNghiLop key={maLop} maLop={maLop} onDoi={dem.taiLai} />,
        },
        { key: 'thuoc', label: 'Dặn thuốc', children: <DonThuocLop key={maLop} maLop={maLop} /> },
      ]} />
    </>
  )
}
