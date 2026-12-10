import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, DatePicker, Empty, Form, Image, Input, Popconfirm, Spin, Tag, Upload } from 'antd'
import { CameraOutlined, CheckOutlined } from '@ant-design/icons'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { hienLoi } from '../../../utils/loiForm'
import { MAU_DON_THUOC } from '../../../utils/donTu'
import nenAnh from '../../../utils/nenAnh'

const NGAY = 'YYYY-MM-DD'
const DAN_TRUOC = 14 // khớp DonTuService.DAN_THUOC_TRUOC_TOI_DA

function FormDanThuoc({ con, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [anh, setAnh] = useState([])
  const [dangGui, setDangGui] = useState(false)

  const gui = async (v) => {
    setDangGui(true)
    try {
      const file = anh[0] ? await nenAnh(anh[0].originFileObj) : null
      await phuHuynhApi.guiDonThuoc(con.maTre, v.ngayApDung.format(NGAY), v.chiTietThuoc, file)
      message.success('Đã gửi đơn dặn thuốc cho cô')
      form.resetFields()
      setAnh([])
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Form form={form} layout="vertical" onFinish={gui} className="the-form-don" initialValues={{ ngayApDung: dayjs() }}
      requiredMark={false}>
      {con.tienSuDiUng && (
        <Alert type="warning" showIcon style={{ marginBottom: 12 }} title={`Dị ứng đã khai báo: ${con.tienSuDiUng}`} />
      )}
      <Form.Item name="ngayApDung" label="Ngày uống" rules={[{ required: true, message: 'Chọn ngày' }]}>
        <DatePicker format="dddd, DD/MM/YYYY" inputReadOnly allowClear={false} style={{ width: '100%' }}
          disabledDate={(d) => d.isBefore(dayjs(), 'day') || d.isAfter(dayjs().add(DAN_TRUOC, 'day'), 'day')} />
      </Form.Item>
      <Form.Item name="chiTietThuoc" label="Tên thuốc, liều lượng, giờ uống"
        rules={[{ required: true, whitespace: true, message: 'Vui lòng ghi thuốc cần cho bé uống' }]}>
        <Input.TextArea rows={3} maxLength={1000} placeholder="VD: Siro ho Prospan 5ml, uống sau bữa trưa (khoảng 11h30)" />
      </Form.Item>
      <Form.Item label="Ảnh đơn thuốc / vỏ thuốc (không bắt buộc)">
        <Upload listType="picture" maxCount={1} accept="image/jpeg,image/png,image/webp" fileList={anh}
          beforeUpload={() => false} onChange={({ fileList }) => setAnh(fileList.slice(-1))}>
          {anh.length === 0 && <Button icon={<CameraOutlined />}>Chụp / chọn ảnh</Button>}
        </Upload>
      </Form.Item>
      <Button type="primary" htmlType="submit" block loading={dangGui}>Gửi đơn dặn thuốc</Button>
    </Form>
  )
}

function TheDonThuoc({ con, don, onXong }) {
  const { message } = App.useApp()
  const daUong = don.trangThaiUong === 'Đã cho uống'
  const huy = async () => {
    try {
      await phuHuynhApi.huyDonThuoc(con.maTre, don.maDonThuoc)
      message.success('Đã hủy đơn dặn thuốc')
    } catch (err) {
      message.error(err.message)
    } finally {
      onXong()
    }
  }
  return (
    <div className="the-don" data-trang-thai={don.trangThaiUong}>
      <div className="the-don-dau">
        <strong className="viet-hoa-dau">{dayjs(don.ngayApDung).format('dddd, DD/MM')}</strong>
        <Tag color={MAU_DON_THUOC[don.trangThaiUong]}>{don.trangThaiUong}</Tag>
      </div>
      <div style={{ display: 'flex', gap: 10 }}>
        <p style={{ flex: 1 }}>{don.chiTietThuoc}</p>
        {don.anhDonThuoc && (
          <Image src={don.anhDonThuoc} alt="Ảnh đơn thuốc" width={56} height={56} style={{ objectFit: 'cover', borderRadius: 6 }} />
        )}
      </div>
      <div className="the-don-cuoi">
        {daUong ? (
          <span className="da-uong"><CheckOutlined /> Cô {don.giaoVienXacNhan} cho uống lúc {dayjs(don.thoiGianChoUong).format('HH:mm')}</span>
        ) : <span>Cô sẽ xác nhận khi cho bé uống</span>}
        {!daUong && !dayjs(don.ngayApDung).isBefore(dayjs(), 'day') && (
          <Popconfirm title="Hủy đơn dặn thuốc này?" okText="Hủy đơn" cancelText="Không" onConfirm={huy}>
            <Button type="link" size="small" danger>Hủy đơn</Button>
          </Popconfirm>
        )}
      </div>
    </div>
  )
}

/** Dặn thuốc + lịch sử; cô xác nhận cho uống thì tự tải lại (thông báo loại DanThuoc). */
export default function DanThuoc({ con }) {
  const hamTai = useCallback(() => phuHuynhApi.getDonThuoc(con.maTre), [con.maTre])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'DanThuoc' && taiLai())

  return (
    <div>
      <FormDanThuoc con={con} onXong={taiLai} />
      <h4 className="tieu-de-muc">Đơn đã gửi</h4>
      {loi && <Alert type="error" showIcon title={loi.message} />}
      {dangTai && !data ? <Spin /> : (data ?? []).length === 0 ? (
        <Empty description="Chưa có đơn dặn thuốc nào" image={Empty.PRESENTED_IMAGE_SIMPLE} />
      ) : (
        data.map((d) => <TheDonThuoc key={d.maDonThuoc} con={con} don={d} onXong={taiLai} />)
      )}
    </div>
  )
}
