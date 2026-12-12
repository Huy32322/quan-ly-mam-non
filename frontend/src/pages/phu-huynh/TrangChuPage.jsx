import { useCallback, useState } from 'react'
import { Link } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, Card, Empty, Spin, Tag, Typography } from 'antd'
import { CoffeeOutlined, LineChartOutlined, WarningOutlined } from '@ant-design/icons'
import AnhDaiDien from '../../components/AnhDaiDien'
import phuHuynhApi from '../../api/phuHuynhApi'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../realtime/realtimeContext'
import { moTaThang, tuoiThang } from '../../utils/tuoi'
import MucThongBao from '../../components/thong-bao/MucThongBao'
import useHopThu from '../../components/thong-bao/useHopThu'

/** Trạng thái hôm nay của bé -> nhãn + màu + dòng mô tả. */
function moTaHomNay(dd) {
  if (!dd) return { nhan: 'Chưa điểm danh', mau: 'default', chiTiet: 'Cô sẽ điểm danh khi bé đến lớp' }
  if (dd.trangThai === 'Vắng có phép') return { nhan: 'Nghỉ có phép', mau: 'blue', chiTiet: 'Nhà trường đã ghi nhận bé nghỉ hôm nay' }
  if (dd.trangThai === 'Vắng không phép') {
    return { nhan: 'Vắng mặt', mau: 'red', chiTiet: 'Bé chưa đến lớp và chưa có đơn xin nghỉ' }
  }
  const bua = dd.coAnBanTru ? 'Có ăn bán trú' : 'Không ăn bán trú'
  if (dd.gioVe) {
    return { nhan: `Đã về lúc ${dd.gioVe}`, mau: 'purple', chiTiet: `Đến ${dd.gioDen ?? '--:--'} · ${dd.nguoiDon} đón · ${bua}` }
  }
  return { nhan: `Đã đến lớp${dd.gioDen ? ` lúc ${dd.gioDen}` : ''}`, mau: 'green', chiTiet: bua }
}

function ThongKeThang({ maTre, phienBan }) {
  // phienBan đổi (có thông báo điểm danh mới) => tải lại
  const hamTai = useCallback(() => phuHuynhApi.getDiemDanhThang(maTre), [maTre, phienBan]) // eslint-disable-line react-hooks/exhaustive-deps
  const { data } = useTaiDuLieu(hamTai)
  if (!data) return null
  const dem = (tt) => data.filter((d) => d.trangThai === tt).length
  return (
    <div className="thong-ke-thang">
      <div className="xanh"><strong>{dem('Có mặt')}</strong><span>ngày đi học</span></div>
      <div className="lam"><strong>{dem('Vắng có phép')}</strong><span>nghỉ có phép</span></div>
      <div className="do"><strong>{dem('Vắng không phép')}</strong><span>vắng không phép</span></div>
    </div>
  )
}

function TheCon({ con, phienBan }) {
  const hn = moTaHomNay(con.diemDanhHomNay)
  return (
    <Card className="the-con" size="small" data-ma-tre={con.maTre}>
      <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
        <AnhDaiDien size={56} src={con.anhDaiDien} hoTen={con.hoTen} />
        <div style={{ minWidth: 0 }}>
          <Typography.Text strong style={{ fontSize: 16 }}>{con.hoTen}</Typography.Text>
          {con.biDanh && <Typography.Text type="secondary"> ({con.biDanh})</Typography.Text>}
          <div className="the-con-phu">
            Lớp {con.tenLop} · {moTaThang(tuoiThang(con.ngaySinh))}
          </div>
        </div>
      </div>
      <div className="trang-thai-hom-nay">
        <Tag color={hn.mau} style={{ fontSize: 14, padding: '2px 10px' }}>{hn.nhan}</Tag>
        <span>{hn.chiTiet}</span>
      </div>
      {con.tienSuDiUng && (
        <div style={{ color: '#d4380d', fontSize: 13, marginTop: 8 }}>
          <WarningOutlined /> Dị ứng: {con.tienSuDiUng}
        </div>
      )}
      <div style={{ marginTop: 12, fontSize: 12, color: '#64748b' }}>Tháng {dayjs().format('MM/YYYY')}</div>
      <ThongKeThang maTre={con.maTre} phienBan={phienBan} />
      <div className="loi-tat">
        <Link to={`/phu-huynh/thuc-don?con=${con.maTre}`}><CoffeeOutlined /> Thực đơn tuần</Link>
        <Link to={`/phu-huynh/tang-truong?con=${con.maTre}`}><LineChartOutlined /> Tăng trưởng</Link>
      </div>
    </Card>
  )
}

function ThongBaoMoiNhat() {
  const { ds, danhDau } = useHopThu(3)
  if (ds.length === 0) return null
  return (
    <section style={{ marginTop: 20 }}>
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
        <Typography.Title level={5} style={{ margin: 0 }}>Thông báo mới</Typography.Title>
        <Link to="/phu-huynh/thong-bao">Xem tất cả</Link>
      </div>
      <div className="khung-thong-bao">
        {ds.slice(0, 3).map((tb) => <MucThongBao key={tb.maThongBao} tb={tb} onChon={danhDau} gon />)}
      </div>
    </section>
  )
}

/** Trang chủ phụ huynh: trạng thái hôm nay của từng con (cập nhật ngay khi cô điểm danh) + thông báo mới. */
export default function TrangChuPage() {
  const [phienBan, setPhienBan] = useState(0)
  const hamTai = useCallback(() => phuHuynhApi.getCon(), [])
  const { data: dsCon, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)

  useThongBaoMoi((tb) => {
    if (tb.loaiThongBao === 'DiemDanh') {
      taiLai()
      setPhienBan((n) => n + 1)
    }
  })

  return (
    <div>
      <Typography.Title level={4} style={{ marginTop: 0, marginBottom: 12 }}>
        Hôm nay, {dayjs().format('dddd DD/MM/YYYY')}
      </Typography.Title>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Spin spinning={dangTai && !dsCon}>
        {dsCon?.length === 0 && <Empty description="Chưa có hồ sơ con nào gắn với tài khoản này" />}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12, minHeight: 80 }}>
          {(dsCon ?? []).map((con) => <TheCon key={con.maTre} con={con} phienBan={phienBan} />)}
        </div>
      </Spin>
      <ThongBaoMoiNhat />
    </div>
  )
}
