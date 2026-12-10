import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, Empty, Image, Popconfirm, Spin, Tag, Typography } from 'antd'
import { CheckOutlined, WarningOutlined } from '@ant-design/icons'
import giaoVienApi from '../../../api/giaoVienApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { MAU_DON_THUOC } from '../../../utils/donTu'
import ChonNgay, { NGAY } from '../ChonNgay'

function TheDonThuoc({ maLop, don, laHomNay, onXong }) {
  const { message } = App.useApp()
  const [dangGui, setDangGui] = useState(false)
  const daUong = don.trangThaiUong === 'Đã cho uống'

  const choUong = async () => {
    setDangGui(true)
    try {
      await giaoVienApi.choUongThuoc(maLop, don.maDonThuoc)
      message.success(`Đã ghi nhận cho ${don.hoTenTre} uống thuốc, phụ huynh sẽ nhận được thông báo`)
    } catch (err) {
      message.error(err.message)
    } finally {
      setDangGui(false)
      onXong()
    }
  }

  return (
    <div className={`the-don-thuoc${daUong ? ' da-uong' : ''}`} data-tre={don.hoTenTre}>
      <div className="the-don-thuoc-dau">
        <strong>{don.hoTenTre}</strong>
        <Tag color={MAU_DON_THUOC[don.trangThaiUong]}>{don.trangThaiUong}</Tag>
      </div>
      {don.tienSuDiUng && (
        <div className="canh-bao-di-ung"><WarningOutlined /> Dị ứng: {don.tienSuDiUng}</div>
      )}
      <p className="chi-tiet-thuoc">{don.chiTietThuoc}</p>
      {don.anhDonThuoc && (
        <Image src={don.anhDonThuoc} alt={`Đơn thuốc của ${don.hoTenTre}`} width={96} height={96}
          style={{ objectFit: 'cover', borderRadius: 8 }} />
      )}
      <div className="the-don-thuoc-cuoi">
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>PH: {don.tenPhuHuynh}</Typography.Text>
        {daUong ? (
          <Typography.Text type="success" style={{ fontSize: 13 }}>
            <CheckOutlined /> Cô {don.giaoVienXacNhan} cho uống lúc {dayjs(don.thoiGianChoUong).format('HH:mm')}
          </Typography.Text>
        ) : laHomNay && (
          <Popconfirm title={`Xác nhận đã cho ${don.hoTenTre} uống thuốc?`} okText="Đã cho uống" cancelText="Chưa"
            onConfirm={choUong}>
            <Button type="primary" size="small" loading={dangGui} aria-label={`Đã cho uống ${don.hoTenTre}`}>
              Đã cho uống
            </Button>
          </Popconfirm>
        )}
      </div>
    </div>
  )
}

/** Đơn dặn thuốc của lớp theo ngày (mặc định hôm nay; xem trước được 14 ngày tới). */
export default function DonThuocLop({ maLop }) {
  const [ngay, setNgay] = useState(() => dayjs().format(NGAY))
  const hamTai = useCallback(() => giaoVienApi.getDonThuoc(maLop, ngay), [maLop, ngay])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'DanThuoc' && taiLai())
  const laHomNay = ngay === dayjs().format(NGAY)
  const ds = data ?? []
  const conLai = ds.filter((d) => d.trangThaiUong === 'Chưa uống').length

  return (
    <>
      <ChonNgay ngay={ngay} onChange={setNgay} nhan="Ngày uống thuốc" soNgaySau={14} />
      {loi && <Alert type="error" showIcon title={loi.message} style={{ marginBottom: 12 }} />}
      {dangTai && !data ? <Spin /> : ds.length === 0 ? (
        <Empty description="Không có đơn dặn thuốc nào cho ngày này" />
      ) : (
        <>
          <Typography.Paragraph type="secondary">
            {ds.length} đơn{laHomNay && conLai > 0 ? ` · còn ${conLai} đơn chưa cho uống` : ''}.
            Kiểm tra dị ứng và đối chiếu ảnh đơn thuốc trước khi cho bé uống.
          </Typography.Paragraph>
          <div className="luoi-don-thuoc">
            {ds.map((d) => <TheDonThuoc key={d.maDonThuoc} maLop={maLop} don={d} laHomNay={laHomNay} onXong={taiLai} />)}
          </div>
        </>
      )}
    </>
  )
}
