import { useState } from 'react'
import { App, AutoComplete, Form, Modal, TimePicker, Typography } from 'antd'
import dayjs from 'dayjs'
import giaoVienApi from '../../../api/giaoVienApi'
import { hienLoi } from '../../../utils/loiForm'
import { sangGio, tachNguoiDon, tuGio } from './tienIch'

/**
 * Trả trẻ: ghi người đón + giờ về. Gợi ý người đón từ hồ sơ (phụ huynh + người được phép đưa đón)
 * để giáo viên đối chiếu trước khi giao trẻ.
 */
export default function TraTreModal({ maLop, ngay, dong, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)
  const { tre } = dong
  const laHomNay = ngay === dayjs().format('YYYY-MM-DD')
  const goiY = [`${tre.tenPhuHuynh} (${tre.quanHePhuHuynh})`, ...tachNguoiDon(tre.nguoiDuaDonChoPhep)]

  const xacNhan = async () => {
    let v
    try {
      v = await form.validateFields()
    } catch {
      return
    }
    setDangGui(true)
    try {
      await giaoVienApi.traTre(maLop, tre.maTre, { ngay, nguoiDon: v.nguoiDon, gioVe: tuGio(v.gioVe) })
      message.success(`Đã trả ${tre.hoTen} cho ${v.nguoiDon.trim()}`)
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Modal open title={`Trả trẻ: ${tre.hoTen}`} okText="Xác nhận đã trả" confirmLoading={dangGui}
      onOk={xacNhan} onCancel={onClose} mask={{ closable: false }}>
      <Typography.Paragraph type="secondary" style={{ marginTop: 8 }}>
        Đến lớp lúc {dong.gioDen ?? '–'}. Chỉ giao trẻ cho người có trong danh sách đưa đón;
        người lạ cần gọi phụ huynh ({tre.sdtPhuHuynh}) xác nhận trước.
      </Typography.Paragraph>
      <Form form={form} layout="vertical" initialValues={{ gioVe: laHomNay ? dayjs() : null }}>
        <Form.Item name="nguoiDon" label="Người đón" rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập người đón' }]}>
          <AutoComplete options={goiY.map((g) => ({ value: g }))} placeholder="Chọn hoặc nhập tên người đón" />
        </Form.Item>
        <Form.Item name="gioVe" label="Giờ về" rules={[{ required: !laHomNay, message: 'Vui lòng chọn giờ về' }]}>
          <TimePicker format="HH:mm" minuteStep={5} needConfirm={false}
            disabledTime={() => ({
              disabledHours: () => {
                const den = sangGio(dong.gioDen)
                return den ? [...Array(den.hour()).keys()] : []
              },
            })} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
