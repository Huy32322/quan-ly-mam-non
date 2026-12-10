import { Form, Input } from 'antd'

// Khớp quy tắc ở backend (TaiKhoanRules)
const LUAT_TEN_DANG_NHAP = [
  { required: true, message: 'Vui lòng nhập tên đăng nhập' },
  {
    pattern: /^[a-zA-Z][a-zA-Z0-9._]{2,49}$/,
    message: '3-50 ký tự, bắt đầu bằng chữ cái, chỉ gồm chữ không dấu, số, dấu chấm, gạch dưới',
  },
]
const LUAT_SDT = [
  { required: true, message: 'Vui lòng nhập số điện thoại' },
  { pattern: /^0\d{9,10}$/, message: 'Gồm 10-11 chữ số, bắt đầu bằng 0' },
]

/** Ô tài khoản chỉ có khi tạo mới (tên đăng nhập không đổi được). */
export function OTaiKhoanMoi() {
  return (
    <>
      <Form.Item name="tenDangNhap" label="Tên đăng nhập" rules={LUAT_TEN_DANG_NHAP}>
        <Input autoComplete="off" />
      </Form.Item>
      <Form.Item name="matKhau" label="Mật khẩu" extra="Để trống: hệ thống tự sinh mật khẩu tạm"
        rules={[{ min: 6, message: 'Tối thiểu 6 ký tự' }]}>
        <Input.Password autoComplete="new-password" />
      </Form.Item>
    </>
  )
}

export function OLienHe() {
  return (
    <>
      <Form.Item name="soDienThoai" label="Số điện thoại" rules={LUAT_SDT}
        extra="Dùng để đăng nhập thay cho tên đăng nhập">
        <Input />
      </Form.Item>
      <Form.Item name="email" label="Email" rules={[{ type: 'email', message: 'Email không hợp lệ' }]}>
        <Input />
      </Form.Item>
    </>
  )
}
