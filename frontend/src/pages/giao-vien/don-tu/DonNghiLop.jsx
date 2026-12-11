import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, Input, Modal, Segmented, Table, Tag, Typography } from 'antd'
import { CheckOutlined, CloseOutlined } from '@ant-design/icons'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { khoangNgay, MAU_DON_NGHI, ngayGio } from '../../../utils/donTu'

const LOC = [
  { value: 'Chờ duyệt', label: 'Chờ duyệt' },
  { value: 'Đã xác nhận', label: 'Đã xác nhận' },
  { value: 'Từ chối', label: 'Từ chối' },
  { value: '', label: 'Tất cả' },
]

/** Hộp xác nhận / từ chối, kèm lời nhắn tùy chọn gửi phụ huynh. */
function XuLyModal({ maLop, don, trangThai, onClose, onXong }) {
  const { message } = App.useApp()
  const [ghiChu, setGhiChu] = useState('')
  const [dangGui, setDangGui] = useState(false)
  const xacNhan = trangThai === 'Đã xác nhận'

  const gui = async () => {
    setDangGui(true)
    try {
      await giaoVienApi.xuLyDonNghi(maLop, don.maDonNghi, trangThai, ghiChu.trim())
      message.success(xacNhan ? `Đã xác nhận cho ${don.hoTenTre} nghỉ` : 'Đã từ chối đơn nghỉ')
      onXong()
    } catch (err) {
      message.error(err.message)
      onXong()
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Modal open title={xacNhan ? 'Xác nhận đơn nghỉ' : 'Từ chối đơn nghỉ'} onCancel={onClose} mask={{ closable: false }}
      footer={[
        <Button key="huy" onClick={onClose}>Đóng</Button>,
        <Button key="ok" type="primary" danger={!xacNhan} loading={dangGui} onClick={gui}>
          {xacNhan ? 'Xác nhận' : 'Từ chối'}
        </Button>,
      ]}>
      <p style={{ marginTop: 0 }}>
        <strong>{don.hoTenTre}</strong> nghỉ {khoangNgay(don.tuNgay, don.denNgay)} ({don.soNgayHoc} ngày học).
      </p>
      {xacNhan && (
        <Alert type="info" showIcon style={{ marginBottom: 12 }}
          title="Các ngày học trong đơn sẽ được điểm danh “Vắng có phép”, không tính suất ăn bán trú. Ngày bé đã có mặt được giữ nguyên." />
      )}
      <Input.TextArea rows={3} maxLength={300} showCount style={{ marginBottom: 20 }} value={ghiChu} onChange={(e) => setGhiChu(e.target.value)}
        aria-label="Lời nhắn cho phụ huynh"
        placeholder={xacNhan ? 'Lời nhắn cho phụ huynh (không bắt buộc), VD: Chúc bé mau khỏe' : 'Lý do từ chối (không bắt buộc)'} />
    </Modal>
  )
}

/** Danh sách đơn xin nghỉ của lớp, lọc theo trạng thái; phụ huynh gửi đơn mới thì tự tải lại. */
export default function DonNghiLop({ maLop, onDoi }) {
  const [loc, setLoc] = useState('Chờ duyệt')
  const [xuLy, setXuLy] = useState(null) // { don, trangThai }
  const hamTai = useCallback(() => giaoVienApi.getDonNghi(maLop, loc || undefined), [maLop, loc])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'NoiBo' && taiLai())
  const homNay = dayjs().format('YYYY-MM-DD')

  const cot = [
    { title: 'Trẻ', dataIndex: 'hoTenTre', key: 'tre', width: 150, render: (v) => <strong>{v}</strong> },
    {
      title: 'Ngày nghỉ',
      key: 'ngay',
      width: 170,
      render: (_, d) => (
        <>
          <div style={{ textTransform: 'capitalize' }}>{khoangNgay(d.tuNgay, d.denNgay)}</div>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>
            {d.soNgayHoc} ngày học{d.denNgay < homNay ? ' · nghỉ bù' : ''}
          </Typography.Text>
        </>
      ),
    },
    { title: 'Lý do', dataIndex: 'lyDo', key: 'lyDo' },
    {
      title: 'Phụ huynh',
      key: 'ph',
      width: 150,
      render: (_, d) => (
        <>
          <div>{d.tenPhuHuynh}</div>
          {d.sdtPhuHuynh && <a href={`tel:${d.sdtPhuHuynh}`} style={{ fontSize: 12 }}>{d.sdtPhuHuynh}</a>}
        </>
      ),
    },
    { title: 'Gửi lúc', dataIndex: 'ngayGui', key: 'gui', width: 110, render: ngayGio },
    {
      title: '',
      key: 'xl',
      width: 200,
      render: (_, d) => d.trangThaiDuyet === 'Chờ duyệt' ? (
        <div style={{ display: 'flex', gap: 6 }}>
          <Button size="small" type="primary" icon={<CheckOutlined />} aria-label={`Xác nhận đơn ${d.hoTenTre}`}
            onClick={() => setXuLy({ don: d, trangThai: 'Đã xác nhận' })}>Xác nhận</Button>
          <Button size="small" danger icon={<CloseOutlined />} aria-label={`Từ chối đơn ${d.hoTenTre}`}
            onClick={() => setXuLy({ don: d, trangThai: 'Từ chối' })}>Từ chối</Button>
        </div>
      ) : <Tag color={MAU_DON_NGHI[d.trangThaiDuyet]}>{d.trangThaiDuyet}</Tag>,
    },
  ]

  return (
    <>
      <Segmented value={loc} onChange={setLoc} options={LOC} style={{ marginBottom: 12 }} aria-label="Lọc đơn nghỉ" />
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey="maDonNghi" size="middle" columns={cot} dataSource={data ?? []} loading={dangTai} scroll={{ x: 940 }}
        pagination={{ pageSize: 10, hideOnSinglePage: true }}
        locale={{ emptyText: loc === 'Chờ duyệt' ? 'Không có đơn nào đang chờ duyệt' : 'Chưa có đơn nào' }} />
      {xuLy && (
        <XuLyModal maLop={maLop} don={xuLy.don} trangThai={xuLy.trangThai} onClose={() => setXuLy(null)}
          onXong={() => { setXuLy(null); taiLai(); onDoi() }} />
      )}
    </>
  )
}
