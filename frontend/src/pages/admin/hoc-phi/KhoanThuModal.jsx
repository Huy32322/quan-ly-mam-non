import { useState } from 'react'
import { App, Button, Form, Input, InputNumber, Modal, Radio, Switch } from 'antd'
import adminApi from '../../../api/adminApi'
import { hienLoi } from '../../../utils/loiForm'
import { LOAI_TINH_PHI, nhapTien } from '../../../utils/hocPhi'

/** Thêm / sửa khoản thu. Khoản đã nằm trong hóa đơn không đổi được cách tính. */
export default function KhoanThuModal({ khoan, onClose, onXong }) {
  const { message } = App.useApp()
  const [form] = Form.useForm()
  const [dangLuu, setDangLuu] = useState(false)

  const luu = async (v) => {
    setDangLuu(true)
    try {
      if (khoan) await adminApi.suaKhoanThu(khoan.maKhoanThu, v)
      else await adminApi.themKhoanThu(v)
      message.success(khoan ? 'Đã lưu khoản thu' : 'Đã thêm khoản thu')
      onXong()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangLuu(false)
    }
  }

  return (
    <Modal open title={khoan ? 'Sửa khoản thu' : 'Thêm khoản thu'} onCancel={onClose} mask={{ closable: false }}
      width={480}
      footer={[
        <Button key="huy" onClick={onClose}>Hủy</Button>,
        <Button key="luu" type="primary" loading={dangLuu} onClick={() => form.submit()}>Lưu</Button>,
      ]}>
      <Form form={form} layout="vertical" onFinish={luu} requiredMark={false}
        initialValues={khoan ?? { loaiTinhPhi: 'CoDinhThang', dangApDung: true }}>
        <Form.Item name="tenKhoanThu" label="Tên khoản thu"
          rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên khoản thu' }]}>
          <Input maxLength={100} placeholder="VD: Phí năng khiếu" />
        </Form.Item>
        <Form.Item name="loaiTinhPhi" label="Cách tính"
          extra={khoan?.daSuDung ? 'Khoản thu đã nằm trong hóa đơn nên không đổi được cách tính' : undefined}>
          <Radio.Group optionType="button" disabled={khoan?.daSuDung}
            options={Object.entries(LOAI_TINH_PHI).map(([value, { nhan }]) => ({ value, label: nhan }))} />
        </Form.Item>
        <Form.Item name="donGia" label="Đơn giá"
          rules={[{ required: true, message: 'Vui lòng nhập đơn giá' }]}
          extra="Theo ngày ăn: nhân với số ngày trẻ có ăn bán trú trong tháng (theo điểm danh)">
          <InputNumber min={0} max={100000000} step={1000} precision={0} suffix="đ" style={{ width: 220 }}
            {...nhapTien} placeholder="VD: 300.000" />
        </Form.Item>
        <Form.Item name="dangApDung" label="Đang áp dụng" valuePropName="checked" style={{ marginBottom: 0 }}>
          <Switch />
        </Form.Item>
      </Form>
    </Modal>
  )
}
