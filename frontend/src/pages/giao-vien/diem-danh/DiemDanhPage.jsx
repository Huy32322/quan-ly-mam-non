import { Alert, Empty, Spin, Tabs, Typography } from 'antd'
import ChonLop from '../ChonLop'
import useLopDangChon from '../useLopDangChon'
import BangNgay from './BangNgay'
import BangThang from './BangThang'

/** Giáo viên - Điểm danh: điểm danh đến / về theo ngày và bảng tổng hợp tháng của lớp đang chọn. */
export default function DiemDanhPage() {
  const { ds, lopChon, chonLop, loi, dangTai } = useLopDangChon()

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!lopChon) return <Empty description="Bạn chưa được phân công lớp nào trong năm học này." />

  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 8, flexWrap: 'wrap' }}>
        <Typography.Title level={3} style={{ margin: 0 }}>Điểm danh</Typography.Title>
        <ChonLop ds={ds} lopChon={lopChon} chonLop={chonLop} />
      </div>
      <Tabs destroyOnHidden items={[
        { key: 'ngay', label: 'Theo ngày', children: <BangNgay maLop={lopChon.maLop} /> },
        { key: 'thang', label: 'Bảng tháng', children: <BangThang maLop={lopChon.maLop} /> },
      ]} />
    </>
  )
}
