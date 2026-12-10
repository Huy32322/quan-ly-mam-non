import { useState } from 'react'
import { App, Button, Form, Input, Modal, Tag } from 'antd'
import adminApi from '../../../api/adminApi'
import { hienLoi } from '../../../utils/loiForm'
import { tienVN } from '../../../utils/hocPhi'

const LY_DO_NHANH = ['Ảnh mờ, không đọc được', 'Số tiền không khớp', 'Chưa thấy tiền về tài khoản trường', 'Sai nội dung chuyển khoản']

/** Từ chối biên lai chuyển khoản: bắt buộc có lý do (phụ huynh nhận được để gửi lại). */
export default function TuChoiModal({ dong, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)

  const gui = async ({ lyDo }) => {
    setDangGui(true)
    try {
      await adminApi.tuChoiGiaoDich(dong.giaoDich.maGiaoDich, lyDo.trim())
      message.success(`Đã từ chối biên lai của ${dong.hoaDon.hoTen}`)
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Modal open title="Từ chối biên lai" onCancel={onClose} mask={{ closable: false }} width={480}
      footer={[
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="gui" danger type="primary" loading={dangGui} onClick={() => form.submit()}>Từ chối biên lai</Button>,
      ]}>
      <p style={{ marginTop: 0 }}>
        {dong.hoaDon.hoTen} · {dong.hoaDon.tenLop} · tháng {dong.hoaDon.thang}/{dong.hoaDon.nam} · {tienVN(dong.giaoDich.soTien)}
      </p>
      <Form form={form} layout="vertical" onFinish={gui} requiredMark={false}>
        <Form.Item name="lyDo" label="Lý do (gửi cho phụ huynh)"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập lý do từ chối' }]}>
          <Input.TextArea maxLength={200} showCount autoSize={{ minRows: 2, maxRows: 4 }} />
        </Form.Item>
      </Form>
      <div className="ly-do-nhanh">
        {LY_DO_NHANH.map((l) => (
          <Tag.CheckableTag key={l} checked={false} onChange={() => form.setFieldsValue({ lyDo: l })}>{l}</Tag.CheckableTag>
        ))}
      </div>
    </Modal>
  )
}
