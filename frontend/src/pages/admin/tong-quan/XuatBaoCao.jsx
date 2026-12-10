import { useState } from 'react'
import dayjs from 'dayjs'
import { DatePicker, Select, Typography } from 'antd'
import adminApi from '../../../api/adminApi'
import NutXuatExcel from '../../../components/NutXuatExcel'
import { khongDau } from '../../../utils/taiFile'

function Dong({ tieuDe, moTa, children }) {
  return (
    <div className="dong-bao-cao">
      <div className="dong-bao-cao-chu">
        <Typography.Text strong>{tieuDe}</Typography.Text>
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>{moTa}</Typography.Text>
      </div>
      <div className="dong-bao-cao-chon">{children}</div>
    </div>
  )
}

/** 3 báo cáo Excel: điểm danh tháng 1 lớp, hóa đơn học phí 1 tháng, danh sách trẻ đang học (năm hiện hành). */
export default function XuatBaoCao({ dsLop, maNamHoc }) {
  const [lopDd, setLopDd] = useState(dsLop[0]?.maLop)
  const [thangDd, setThangDd] = useState(() => dayjs().startOf('month'))
  const [thangHd, setThangHd] = useState(() => dayjs().subtract(1, 'month').startOf('month'))
  const [lopHd, setLopHd] = useState(0)
  const [lopTre, setLopTre] = useState(0)
  const tenLop = (ma) => dsLop.find((l) => l.maLop === ma)?.tenLop ?? ''
  const tuyChonLop = dsLop.map((l) => ({ value: l.maLop, label: l.tenLop }))
  const tatCa = [{ value: 0, label: 'Tất cả lớp' }, ...tuyChonLop]
  const thangToiDa = (d) => d.isAfter(dayjs(), 'month')

  return (
    <div className="xuat-bao-cao">
      <Dong tieuDe="Bảng điểm danh tháng" moTa="Từng trẻ theo ngày, tổng có mặt / vắng / số bữa ăn">
        <Select aria-label="Lớp điểm danh" value={lopDd} options={tuyChonLop} onChange={setLopDd} style={{ width: 130 }} />
        <DatePicker picker="month" format="MM/YYYY" allowClear={false} value={thangDd} disabledDate={thangToiDa}
          aria-label="Tháng điểm danh" onChange={setThangDd} style={{ width: 120 }} />
        <NutXuatExcel disabled={!lopDd} aria-label="Xuất Excel bảng điểm danh"
          tai={() => adminApi.xuatDiemDanh(lopDd, thangDd.format('YYYY-MM'))}
          tenFile={`diem-danh-${khongDau(tenLop(lopDd))}-${thangDd.format('YYYY-MM')}.xlsx`} />
      </Dong>
      <Dong tieuDe="Hóa đơn học phí tháng" moTa="Từng hóa đơn theo khoản thu, trạng thái; trang tổng hợp theo lớp">
        <Select aria-label="Lớp hóa đơn" value={lopHd} options={tatCa} onChange={setLopHd} style={{ width: 130 }} />
        <DatePicker picker="month" format="MM/YYYY" allowClear={false} value={thangHd} disabledDate={thangToiDa}
          aria-label="Tháng hóa đơn" onChange={setThangHd} style={{ width: 120 }} />
        <NutXuatExcel aria-label="Xuất Excel hóa đơn"
          tai={() => adminApi.xuatHoaDon(thangHd.month() + 1, thangHd.year(), lopHd || undefined)}
          tenFile={`hoa-don-${thangHd.format('YYYY-MM')}${lopHd ? `-${khongDau(tenLop(lopHd))}` : ''}.xlsx`} />
      </Dong>
      <Dong tieuDe="Danh sách trẻ đang học" moTa="Thông tin trẻ, phụ huynh, dị ứng, người đưa đón">
        <Select aria-label="Lớp danh sách trẻ" value={lopTre} options={tatCa} onChange={setLopTre} style={{ width: 130 }} />
        <NutXuatExcel aria-label="Xuất Excel danh sách trẻ"
          tai={() => adminApi.xuatTreEm({ maNamHoc, maLop: lopTre || undefined, trangThai: 'Đang học' })}
          tenFile={`danh-sach-tre${lopTre ? `-${khongDau(tenLop(lopTre))}` : ''}.xlsx`} />
      </Dong>
    </div>
  )
}
