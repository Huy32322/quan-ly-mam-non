import { useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, Empty, Image, Popconfirm, Table, Typography } from 'antd'
import adminApi from '../../../api/adminApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { thangVN, tienVN } from '../../../utils/hocPhi'
import TuChoiModal from './TuChoiModal'

/** Hàng đợi biên lai chuyển khoản phụ huynh gửi (cũ trước): đối chiếu sao kê rồi xác nhận hoặc từ chối. */
export default function DuyetThanhToanTab({ onDoi }) {
  const { message } = App.useApp()
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(adminApi.getChoDuyet)
  const [tuChoi, setTuChoi] = useState(null)
  const [dangXacNhan, setDangXacNhan] = useState(null)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'HocPhi' && taiLai())

  const xong = () => {
    taiLai()
    onDoi?.()
  }

  const xacNhan = async (d) => {
    setDangXacNhan(d.giaoDich.maGiaoDich)
    try {
      await adminApi.xacNhanGiaoDich(d.giaoDich.maGiaoDich)
      message.success(`Đã xác nhận học phí tháng ${thangVN(d.hoaDon.thang, d.hoaDon.nam)} của ${d.hoaDon.hoTen}`)
      xong()
    } catch (err) {
      message.error(err.message)
      taiLai()
    } finally {
      setDangXacNhan(null)
    }
  }

  const cot = [
    {
      title: 'Biên lai',
      key: 'anh',
      width: 92,
      render: (_, d) => (
        <Image src={d.giaoDich.anhMinhChung} width={64} height={64} alt={`Biên lai của ${d.hoaDon.hoTen}`}
          style={{ objectFit: 'cover', borderRadius: 6 }} />
      ),
    },
    {
      title: 'Học sinh',
      key: 'tre',
      width: 210,
      render: (_, d) => (
        <div>
          <div style={{ fontWeight: 500 }}>{d.hoaDon.hoTen}</div>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>
            {d.hoaDon.tenLop} · tháng {thangVN(d.hoaDon.thang, d.hoaDon.nam)} · HĐ #{d.hoaDon.maHoaDon}
          </Typography.Text>
        </div>
      ),
    },
    {
      title: 'Số tiền',
      key: 'tien',
      width: 120,
      align: 'right',
      render: (_, d) => <strong className="so-tien">{tienVN(d.giaoDich.soTien)}</strong>,
    },
    {
      title: 'Nội dung chuyển khoản đúng',
      dataIndex: 'noiDungChuyenKhoan',
      width: 240,
      render: (nd) => <Typography.Text code copyable>{nd}</Typography.Text>,
    },
    {
      title: 'Phụ huynh',
      key: 'ph',
      width: 160,
      render: (_, d) => (
        <div>
          <div>{d.tenPhuHuynh}</div>
          <Typography.Text type="secondary" style={{ fontSize: 12 }}>{d.soDienThoai}</Typography.Text>
        </div>
      ),
    },
    {
      title: 'Gửi lúc',
      key: 'luc',
      width: 170,
      render: (_, d) => (
        <div>
          <div>{dayjs(d.giaoDich.thoiGianTao).format('HH:mm DD/MM/YYYY')}</div>
          {d.giaoDich.ghiChu && <Typography.Text type="secondary" style={{ fontSize: 12 }}>{d.giaoDich.ghiChu}</Typography.Text>}
        </div>
      ),
    },
    {
      title: '',
      key: 'thao-tac',
      width: 180,
      align: 'right',
      render: (_, d) => (
        <div style={{ display: 'inline-flex', gap: 8 }}>
          <Popconfirm title={`Xác nhận đã nhận ${tienVN(d.giaoDich.soTien)}?`}
            description="Hóa đơn sẽ chuyển sang Đã thanh toán và phụ huynh nhận được biên lai."
            okText="Xác nhận" cancelText="Không" onConfirm={() => xacNhan(d)}>
            <Button type="primary" loading={dangXacNhan === d.giaoDich.maGiaoDich}
              aria-label={`Xác nhận biên lai của ${d.hoaDon.hoTen}`}>Xác nhận</Button>
          </Popconfirm>
          <Button danger onClick={() => setTuChoi(d)} aria-label={`Từ chối biên lai của ${d.hoaDon.hoTen}`}>Từ chối</Button>
        </div>
      ),
    },
  ]

  return (
    <>
      <Typography.Paragraph type="secondary">
        Đối chiếu số tiền và nội dung chuyển khoản với sao kê ngân hàng trước khi xác nhận. Biên lai mới đến tự hiện ở đây.
      </Typography.Paragraph>
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      <Table rowKey={(d) => d.giaoDich.maGiaoDich} columns={cot} dataSource={data ?? []} loading={dangTai}
        pagination={false} size="middle"
        locale={{ emptyText: <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} description="Không có biên lai nào chờ xác nhận" /> }} />
      {tuChoi && (
        <TuChoiModal dong={tuChoi} onClose={() => setTuChoi(null)} onXong={() => { setTuChoi(null); xong() }} />
      )}
    </>
  )
}
