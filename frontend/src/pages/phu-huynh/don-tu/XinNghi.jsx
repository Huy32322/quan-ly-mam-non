import { useCallback, useState } from 'react'
import dayjs from 'dayjs'
import { Alert, App, Button, DatePicker, Empty, Form, Input, Popconfirm, Spin, Tag } from 'antd'
import phuHuynhApi from '../../../api/phuHuynhApi'
import useTaiDuLieu from '../../../hooks/useTaiDuLieu'
import { useThongBaoMoi } from '../../../realtime/realtimeContext'
import { hienLoi } from '../../../utils/loiForm'
import { khoangNgay, MAU_DON_NGHI, ngayGio } from '../../../utils/donTu'

const NGAY = 'YYYY-MM-DD'
const XIN_BU = 7 // khớp DonTuService.XIN_BU_TOI_DA
const XIN_TRUOC = 60
const LY_DO_NHANH = ['Bé bị ốm', 'Bé bị sốt', 'Gia đình có việc', 'Về quê']

function FormXinNghi({ con, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)
  const tuNgay = Form.useWatch('tuNgay', form)
  const ngoaiKhoang = (d) => d.isBefore(dayjs().subtract(XIN_BU, 'day'), 'day') || d.isAfter(dayjs().add(XIN_TRUOC, 'day'), 'day')

  const gui = async (v) => {
    setDangGui(true)
    try {
      const den = v.denNgay ?? v.tuNgay
      await phuHuynhApi.guiDonNghi(con.maTre, { tuNgay: v.tuNgay.format(NGAY), denNgay: den.format(NGAY), lyDo: v.lyDo })
      message.success('Đã gửi đơn, cô sẽ xác nhận sớm')
      form.resetFields()
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Form form={form} layout="vertical" onFinish={gui} className="the-form-don" initialValues={{ tuNgay: dayjs() }}
      requiredMark={false}>
      <div style={{ display: 'flex', gap: 8 }}>
        <Form.Item name="tuNgay" label="Từ ngày" style={{ flex: 1 }} rules={[{ required: true, message: 'Chọn ngày' }]}>
          <DatePicker format="DD/MM/YYYY" inputReadOnly allowClear={false} disabledDate={ngoaiKhoang} style={{ width: '100%' }}
            onChange={(d) => { const den = form.getFieldValue('denNgay'); if (den && d && den.isBefore(d, 'day')) form.setFieldValue('denNgay', null) }} />
        </Form.Item>
        <Form.Item name="denNgay" label="Đến ngày" style={{ flex: 1 }}>
          <DatePicker format="DD/MM/YYYY" inputReadOnly placeholder="Nghỉ 1 ngày" style={{ width: '100%' }}
            disabledDate={(d) => ngoaiKhoang(d) || (tuNgay && d.isBefore(tuNgay, 'day'))} />
        </Form.Item>
      </div>
      <Form.Item name="lyDo" label="Lý do" rules={[{ required: true, whitespace: true, message: 'Vui lòng ghi lý do nghỉ' }]}
        style={{ marginBottom: 8 }}>
        <Input.TextArea rows={2} maxLength={500} placeholder="VD: Bé bị sốt, gia đình xin cho bé nghỉ ở nhà" />
      </Form.Item>
      <div className="goi-y-nhanh">
        {LY_DO_NHANH.map((l) => (
          <Button key={l} size="small" shape="round" onClick={() => form.setFieldValue('lyDo', l)}>{l}</Button>
        ))}
      </div>
      <Button type="primary" htmlType="submit" block loading={dangGui}>Gửi đơn xin nghỉ</Button>
    </Form>
  )
}

function TheDonNghi({ con, don, onXong }) {
  const { message } = App.useApp()
  const huy = async () => {
    try {
      await phuHuynhApi.huyDonNghi(con.maTre, don.maDonNghi)
      message.success('Đã hủy đơn')
    } catch (err) {
      message.error(err.message)
    } finally {
      onXong()
    }
  }
  return (
    <div className="the-don" data-trang-thai={don.trangThaiDuyet}>
      <div className="the-don-dau">
        <strong className="viet-hoa-dau">{khoangNgay(don.tuNgay, don.denNgay)}</strong>
        <Tag color={MAU_DON_NGHI[don.trangThaiDuyet]}>{don.trangThaiDuyet}</Tag>
      </div>
      <p>{don.lyDo}</p>
      <div className="the-don-cuoi">
        <span>{don.soNgayHoc} ngày học · gửi {ngayGio(don.ngayGui)}</span>
        {don.trangThaiDuyet === 'Chờ duyệt' && (
          <Popconfirm title="Hủy đơn xin nghỉ này?" okText="Hủy đơn" cancelText="Không" onConfirm={huy}>
            <Button type="link" size="small" danger>Hủy đơn</Button>
          </Popconfirm>
        )}
      </div>
    </div>
  )
}

/** Gửi đơn xin nghỉ + lịch sử đơn; cô xác nhận / từ chối thì tự tải lại (thông báo loại DiemDanh). */
export default function XinNghi({ con }) {
  const hamTai = useCallback(() => phuHuynhApi.getDonNghi(con.maTre), [con.maTre])
  const { data, loi, dangTai, taiLai } = useTaiDuLieu(hamTai)
  useThongBaoMoi((tb) => tb.loaiThongBao === 'DiemDanh' && taiLai())

  return (
    <div>
      <FormXinNghi con={con} onXong={taiLai} />
      <h4 className="tieu-de-muc">Đơn đã gửi</h4>
      {loi && <Alert type="error" showIcon title={loi.message} />}
      {dangTai && !data ? <Spin /> : (data ?? []).length === 0 ? (
        <Empty description="Chưa có đơn xin nghỉ nào" image={Empty.PRESENTED_IMAGE_SIMPLE} />
      ) : (
        data.map((d) => <TheDonNghi key={d.maDonNghi} con={con} don={d} onXong={taiLai} />)
      )}
    </div>
  )
}
