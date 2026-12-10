import { useState } from 'react'
import { App, Button, Form, Input, Modal } from 'antd'
import adminApi from '../../../api/adminApi'
import { hienLoi } from '../../../utils/loiForm'

/** Đăng tin mới (tin = null) hoặc sửa tin. Nội dung giữ nguyên xuống dòng khi hiển thị. */
export default function TinTucModal({ tin, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangLuu, setDangLuu] = useState(false)

  const luu = async (v) => {
    setDangLuu(true)
    try {
      const body = { tieuDe: v.tieuDe.trim(), noiDung: v.noiDung.trim() }
      if (tin) await adminApi.suaTin(tin.maThongBao, body)
      else await adminApi.dangTin(body)
      message.success(tin ? 'Đã lưu tin' : 'Đã đăng tin lên trang chủ')
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangLuu(false)
    }
  }

  return (
    <Modal open title={tin ? 'Sửa tin' : 'Đăng tin trang chủ'} onCancel={onClose} mask={{ closable: false }} width={640}
      footer={[
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="luu" type="primary" loading={dangLuu} onClick={() => form.submit()}>{tin ? 'Lưu' : 'Đăng tin'}</Button>,
      ]}>
      <Form form={form} layout="vertical" onFinish={luu} requiredMark={false}
        initialValues={{ tieuDe: tin?.tieuDe ?? '', noiDung: tin?.noiDung ?? '' }}>
        <Form.Item name="tieuDe" label="Tiêu đề"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tiêu đề' }, { max: 200 }]}>
          <Input maxLength={200} />
        </Form.Item>
        <Form.Item name="noiDung" label="Nội dung" extra="Ai cũng xem được trên trang chủ: không đưa thông tin riêng của trẻ."
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập nội dung' }]}>
          <Input.TextArea maxLength={10000} showCount autoSize={{ minRows: 6, maxRows: 14 }} />
        </Form.Item>
      </Form>
    </Modal>
  )
}
