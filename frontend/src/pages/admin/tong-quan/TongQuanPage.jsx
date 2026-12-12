import { Link } from 'react-router-dom'
import dayjs from 'dayjs'
import { Alert, Button, Card, Progress, Skeleton, Table, Typography } from 'antd'
import {
  AppstoreOutlined, AuditOutlined, ExclamationCircleOutlined, FileTextOutlined, HeartOutlined, MedicineBoxOutlined,
  ReloadOutlined, SolutionOutlined, TeamOutlined,
} from '@ant-design/icons'
import { useAuth } from '../../../auth/authContext'
import LoiChao from '../../../components/LoiChao'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { tienVN } from '../../../utils/hocPhi'
import { MAU_1 } from './bieuDo'
import BieuDoChuyenCan from './BieuDoChuyenCan'
import BieuDoHocPhi from './BieuDoHocPhi'
import BieuDoTheChat from './BieuDoTheChat'
import XuatBaoCao from './XuatBaoCao'

const vietHoaDau = (s) => s.charAt(0).toUpperCase() + s.slice(1)

function OSoLieu({ nhan, giaTri, phu, icon, mau }) {
  return (
    <div className={`o-so-lieu mau-${mau}`}>
      <span className="o-so-lieu-icon" aria-hidden="true">{icon}</span>
      <div style={{ minWidth: 0 }}>
        <div className="o-so-lieu-nhan">{nhan}</div>
        <div className="o-so-lieu-so">{giaTri}</div>
        {phu && <div className="o-so-lieu-phu">{phu}</div>}
      </div>
    </div>
  )
}

function DiemDanhHomNay({ dd, laNgayHoc }) {
  const cot = [
    {
      title: 'Lớp',
      dataIndex: 'tenLop',
      width: 170,
      render: (ten, l) => (
        <div style={{ lineHeight: 1.25 }}>
          <div style={{ fontWeight: 500 }}>{ten}</div>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>{l.tenKhoi}</Typography.Text>
        </div>
      ),
    },
    { title: 'Sĩ số', dataIndex: 'siSo', width: 56, align: 'right' },
    { title: 'Có mặt', dataIndex: 'coMat', width: 64, align: 'right' },
    { title: 'Vắng có phép', dataIndex: 'vangCoPhep', width: 76, align: 'right' },
    { title: 'Vắng không phép', dataIndex: 'vangKhongPhep', width: 84, align: 'right' },
    { title: 'Ăn bán trú', dataIndex: 'coAn', width: 68, align: 'right' },
    {
      title: 'Đã điểm danh',
      key: 'tien-do',
      render: (_, l) => {
        const da = l.siSo - l.chuaDiemDanh
        return (
          <Progress percent={l.siSo ? Math.round((da * 100) / l.siSo) : 0} size="small" strokeColor={MAU_1}
            format={() => `${da}/${l.siSo}`} aria-label={`${l.tenLop} đã điểm danh ${da}/${l.siSo}`} />
        )
      },
    },
  ]
  return (
    <>
      {!laNgayHoc && (
        <Alert type="info" showIcon style={{ marginBottom: 12 }} title="Hôm nay là cuối tuần, các lớp không điểm danh." />
      )}
      <Table rowKey="maLop" size="small" pagination={false} columns={cot} dataSource={dd.dsLop}
        summary={() => dd.dsLop.length > 1 && (
          <Table.Summary.Row className="dong-tong">
            <Table.Summary.Cell index={0}>Toàn trường</Table.Summary.Cell>
            <Table.Summary.Cell index={1} align="right">{dd.siSo}</Table.Summary.Cell>
            <Table.Summary.Cell index={2} align="right">{dd.coMat}</Table.Summary.Cell>
            <Table.Summary.Cell index={3} align="right">{dd.vangCoPhep}</Table.Summary.Cell>
            <Table.Summary.Cell index={4} align="right">{dd.vangKhongPhep}</Table.Summary.Cell>
            <Table.Summary.Cell index={5} align="right">{dd.coAn}</Table.Summary.Cell>
            <Table.Summary.Cell index={6}>
              {dd.chuaDiemDanh === 0 ? 'Đã điểm danh xong' : `Còn ${dd.chuaDiemDanh} trẻ chưa điểm danh`}
            </Table.Summary.Cell>
          </Table.Summary.Row>
        )} />
    </>
  )
}

function ViecCanLam({ v }) {
  const ds = [
    {
      key: 'bien-lai', icon: <AuditOutlined />, ten: 'Biên lai chuyển khoản chờ xác nhận', so: v.bienLaiChoDuyet,
      phu: v.bienLaiChoDuyet ? <Link to="/admin/hoc-phi?tab=duyet">Duyệt biên lai</Link> : 'Không có biên lai chờ',
    },
    {
      key: 'qua-han', icon: <ExclamationCircleOutlined />, ten: 'Hóa đơn quá hạn chưa thanh toán', so: v.hoaDonQuaHan,
      phu: v.hoaDonQuaHan ? <>{tienVN(v.tienQuaHan)} · <Link to="/admin/hoc-phi">Xem học phí</Link></> : 'Không có hóa đơn quá hạn',
    },
    {
      key: 'don-nghi', icon: <FileTextOutlined />, ten: 'Đơn xin nghỉ chờ giáo viên duyệt', so: v.donNghiChoDuyet,
      phu: 'Giáo viên chủ nhiệm xử lý trên trang của lớp',
    },
    {
      key: 'don-thuoc', icon: <MedicineBoxOutlined />, ten: 'Đơn dặn thuốc hôm nay chưa cho uống', so: v.donThuocChuaUong,
      phu: 'Giáo viên lớp xác nhận khi đã cho uống',
    },
  ]
  return (
    <ul className="viec-can-lam">
      {ds.map((d) => (
        <li key={d.key} className={d.so ? 'co-viec' : ''} aria-label={`${d.ten}: ${d.so}`}>
          <span className="viec-icon">{d.icon}</span>
          <div className="viec-chu">
            <div>{d.ten}</div>
            <Typography.Text type="secondary" style={{ fontSize: 12 }}>{d.phu}</Typography.Text>
          </div>
          <span className="viec-so">{d.so}</span>
        </li>
      ))}
    </ul>
  )
}

/**
 * Admin - Tổng quan: số liệu năm học hiện hành, điểm danh hôm nay theo lớp, việc cần xử lý,
 * chuyên cần 20 ngày học gần nhất, học phí 6 tháng, thể chất (BMI), xuất báo cáo Excel.
 * Tải lại khi có thông báo realtime mới (VD phụ huynh gửi biên lai).
 */
export default function TongQuanPage() {
  const { nguoiDung } = useAuth()
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(adminApi.getTongQuan)
  useThongBaoMoi(() => taiLai())

  if (!data) {
    return (
      <>
        <Typography.Title level={3} style={{ marginTop: 0 }}>Tổng quan</Typography.Title>
        {loi ? <Alert type="error" showIcon title={loi.message} /> : <Skeleton active paragraph={{ rows: 8 }} />}
      </>
    )
  }
  const s = data.soLieu
  const homNay = dayjs(data.homNay)
  return (
    <div className="tong-quan">
      <LoiChao mucTrang="Tổng quan" xinChao={`Xin chào, ${nguoiDung?.hoTen ?? 'bạn'}!`}
        moTa="Cùng xây dựng một môi trường giáo dục hạnh phúc cho trẻ hôm nay."
        phai={<Button icon={<ReloadOutlined />} loading={dangTai} onClick={taiLai}>Tải lại</Button>}>
        <p className="loi-chao-ngay">
          {data.tenNamHoc ? `Năm học ${data.tenNamHoc}` : 'Chưa có năm học hiện hành'} · {vietHoaDau(homNay.format('dddd, DD/MM/YYYY'))}
        </p>
      </LoiChao>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}

      <section className="hang-o-so-lieu" aria-label="Số liệu chính">
        <OSoLieu nhan="Trẻ đang học" giaTri={s.treDangHoc} icon={<TeamOutlined />} mau="xanh"
          phu={s.theoKhoi.map((k) => `${k.tenKhoi} ${k.soTre}`).join(' · ')} />
        <OSoLieu nhan="Lớp học" giaTri={s.soLop} icon={<AppstoreOutlined />} mau="lam"
          phu={s.theoKhoi.map((k) => `${k.tenKhoi} ${k.soLop}`).join(' · ')} />
        <OSoLieu nhan="Giáo viên" giaTri={s.soGiaoVien} icon={<SolutionOutlined />} mau="cam"
          phu="Tài khoản đang hoạt động" />
        <OSoLieu nhan="Phụ huynh" giaTri={s.soPhuHuynh} icon={<HeartOutlined />} mau="hong"
          phu="Tài khoản đang hoạt động" />
      </section>

      <div className="luoi-tong-quan luoi-rong-hep">
        <Card size="small" title={`Điểm danh hôm nay · ${homNay.format('DD/MM/YYYY')}`}>
          <DiemDanhHomNay dd={data.diemDanh} laNgayHoc={data.laNgayHoc} />
        </Card>
        <Card size="small" title="Việc cần xử lý">
          <ViecCanLam v={data.viec} />
        </Card>
      </div>

      <div className="luoi-tong-quan">
        <Card size="small" title={`Tỉ lệ có mặt · ${data.chuyenCan.length} ngày học gần nhất (đến hôm qua)`}>
          <BieuDoChuyenCan ds={data.chuyenCan} />
        </Card>
        <Card size="small" title="Học phí 6 tháng gần nhất">
          <BieuDoHocPhi ds={data.hocPhi} />
        </Card>
      </div>

      <div className="luoi-tong-quan">
        <Card size="small" title="Thể chất trẻ (BMI)">
          <BieuDoTheChat theChat={data.theChat} />
        </Card>
        <Card size="small" title="Xuất báo cáo Excel">
          {data.diemDanh.dsLop.length
            ? <XuatBaoCao dsLop={data.diemDanh.dsLop} maNamHoc={data.maNamHoc} />
            : <Typography.Text type="secondary">Chưa có lớp nào trong năm học hiện hành.</Typography.Text>}
        </Card>
      </div>
    </div>
  )
}
