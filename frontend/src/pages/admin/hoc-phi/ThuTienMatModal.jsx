import { useState } from 'react'
import { App, Button, Form, Input, Modal } from 'antd'
import adminApi from '../../../api/adminApi'
import { hienLoi } from '../../../utils/loiForm'
import { thangVN, tienVN } from '../../../utils/hocPhi'

/** Ghi nhận phụ huynh nộp tiền mặt tại văn phòng: gạch nợ ngay, phụ huynh nhận thông báo + tải được biên lai. */
export default function ThuTienMatModal({ hd, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)

  const gui = async ({ ghiChu }) => {
    setDangGui(true)
    try {
      await adminApi.thuTienMat(hd.maHoaDon, ghiChu?.trim() || null)
      message.success(`Đã thu ${tienVN(hd.tongTien)} tiền mặt của ${hd.hoTen}`)
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangGui(false)
    }
  }

  return (
    <Modal open title="Thu tiền mặt" onCancel={onClose} mask={{ closable: false }} width={460}
      footer={[
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="gui" type="primary" loading={dangGui} onClick={() => form.submit()}>
          Xác nhận đã thu {tienVN(hd.tongTien)}
        </Button>,
      ]}>
      <p style={{ marginTop: 0 }}>
        Hóa đơn #{hd.maHoaDon} · {hd.hoTen} · {hd.tenLop} · tháng {thangVN(hd.thang, hd.nam)}
      </p>
      <Form form={form} layout="vertical" onFinish={gui}>
        <Form.Item name="ghiChu" label="Ghi chú (in trên biên lai)" style={{ marginBottom: 0 }}>
          <Input maxLength={255} placeholder="VD: Mẹ bé nộp tại văn phòng" />
        </Form.Item>
      </Form>
    </Modal>
  )
}
