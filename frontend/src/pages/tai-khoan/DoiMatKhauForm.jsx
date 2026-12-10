import { useState } from 'react'
import { App, Button, Form, Input } from 'antd'
import authApi from '../../api/authApi'
import { useAuth } from '../../auth/authContext'
import { hienLoi } from '../../utils/loiForm'

/** Đổi mật khẩu khi đang đăng nhập. Backend cấp phiên mới nên người dùng không bị đăng xuất. */
export default function DoiMatKhauForm() {
  const { message } = App.useApp()
  const { capNhatPhien } = useAuth()
  const [form] = Form.useForm()
  const [dangLuu, setDangLuu] = useState(false)

  const luu = async ({ matKhauCu, matKhauMoi }) => {
    setDangLuu(true)
    try {
      capNhatPhien(await authApi.doiMatKhau(matKhauCu, matKhauMoi))
      message.success('Đã đổi mật khẩu')
      form.resetFields()
    } catch (err) {
      hienLoi(err, { form, message })
    } finally {
      setDangLuu(false)
    }
  }

  return (
    <Form form={form} layout="vertical" onFinish={luu} requiredMark={false}>
      <Form.Item name="matKhauCu" label="Mật khẩu hiện tại" rules={[{ required: true, message: 'Vui lòng nhập mật khẩu hiện tại' }]}>
        <Input.Password autoComplete="current-password" />
      </Form.Item>
      <Form.Item name="matKhauMoi" label="Mật khẩu mới" extra="Từ 6 đến 72 ký tự"
        rules={[
          { required: true, message: 'Vui lòng nhập mật khẩu mới' },
          { min: 6, max: 72, message: 'Mật khẩu mới từ 6 đến 72 ký tự' },
        ]}>
        <Input.Password autoComplete="new-password" />
      </Form.Item>
      <Form.Item name="xacNhan" label="Nhập lại mật khẩu mới" dependencies={['matKhauMoi']}
        rules={[
          { required: true, message: 'Vui lòng nhập lại mật khẩu mới' },
          ({ getFieldValue }) => ({
            validator: (_, v) => (!v || v === getFieldValue('matKhauMoi')
              ? Promise.resolve() : Promise.reject(new Error('Mật khẩu nhập lại không khớp'))),
          }),
        ]}>
        <Input.Password autoComplete="new-password" />
      </Form.Item>
      <Button type="primary" htmlType="submit" loading={dangLuu}>Đổi mật khẩu</Button>
    </Form>
  )
}
