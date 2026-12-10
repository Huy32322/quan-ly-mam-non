import { useState } from 'react'
import dayjs from 'dayjs'
import { Alert, Empty, Spin, Typography } from 'antd'
import ChonLop from '../ChonLop'
import ChonNgay, { NGAY } from '../ChonNgay'
import useLopDangChon from '../useLopDangChon'
import GhiSoLienLac from './GhiSoLienLac'

/** Giáo viên - Sổ liên lạc: ghi ăn / ngủ / vệ sinh / nhận xét cả lớp theo ngày, đăng ảnh hoạt động, xem phản hồi. */
export default function SoLienLacPage() {
  const { ds, lopChon, chonLop, loi, dangTai } = useLopDangChon()
  const [ngay, setNgay] = useState(() => dayjs().format(NGAY))

  if (loi) return <Alert type="error" showIcon title={loi.message} />
  if (dangTai && ds.length === 0) return <Spin />
  if (!lopChon) return <Empty description="Bạn chưa được phân công lớp nào trong năm học này." />

  return (
    <>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 16, flexWrap: 'wrap' }}>
        <Typography.Title level={3} style={{ margin: 0 }}>Sổ liên lạc</Typography.Title>
        <ChonLop ds={ds} lopChon={lopChon} chonLop={chonLop} />
      </div>
      <ChonNgay ngay={ngay} onChange={setNgay} nhan="Ngày ghi sổ" />
      <GhiSoLienLac key={`${lopChon.maLop}-${ngay}`} maLop={lopChon.maLop} ngay={ngay} />
    </>
  )
}
