import { useState } from 'react'
import { Alert, Button, Card, Form, Input, Spin, Typography } from 'antd'
import { LockOutlined, UserOutlined } from '@ant-design/icons'
import { Link, Navigate, useLocation } from 'react-router-dom'
import Brand from '../../components/Brand'
import { trangChuCua, useAuth } from '../../auth/authContext'

const { Text } = Typography

const TAI_KHOAN_DEMO = [
  { ten: 'admin', moTa: 'Admin' },
  { ten: 'gv01', moTa: 'Giáo viên' },
  { ten: 'ph01', moTa: 'Phụ huynh' },
]

/** Cổng đăng nhập tập trung: tự điều hướng vào phân hệ theo vai trò tài khoản. */
export default function LoginPage() {
  const { trangThai, nguoiDung, dangNhap } = useAuth()
  const location = useLocation()
  const [form] = Form.useForm()
  const [dangGui, setDangGui] = useState(false)
  const [loi, setLoi] = useState(null)

  if (trangThai === 'dang-tai') {
    return <Spin fullscreen description="Đang tải..." />
  }
  if (trangThai === 'da-dang-nhap') {
    // Điều hướng sau đăng nhập chỉ đặt ở đây: dangNhap() đổi trạng thái là trang render lại vào nhánh này ngay.
    // (Trước đây onFinish tự điều hướng về from nhưng nhánh này chạy trước nên luôn về trang chủ, mất trang định vào.)
    const trangChu = trangChuCua(nguoiDung.vaiTro)
    const from = location.state?.from
    // Chỉ quay lại trang cũ nếu trang đó thuộc phân hệ của vai trò vừa đăng nhập
    const thuocPhanHe = from === trangChu || from?.startsWith(`${trangChu}/`)
    return <Navigate to={thuocPhanHe ? from : trangChu} replace />
  }

  const onFinish = async ({ dinhDanh, matKhau }) => {
    setDangGui(true)
    setLoi(null)
    try {
      await dangNhap(dinhDanh.trim(), matKhau)
    } catch (err) {
      setLoi(err.message)
      setDangGui(false)
    }
  }

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 16,
      background: 'linear-gradient(135deg, #e8f5ef 0%, #fdf6e3 100%)' }}>
      <Card style={{ width: '100%', maxWidth: 400 }}>
        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: 24 }}>
          <Brand />
        </div>
        {loi && <Alert type="error" showIcon title={loi} style={{ marginBottom: 16 }} />}
        <Form form={form} layout="vertical" size="large" onFinish={onFinish} requiredMark={false}
          disabled={dangGui}>
          <Form.Item name="dinhDanh" label="Tên đăng nhập hoặc số điện thoại"
            rules={[{ required: true, whitespace: true, message: 'Vui lòng nhập tên đăng nhập hoặc số điện thoại' }]}>
            <Input prefix={<UserOutlined />} placeholder="VD: ph01 hoặc 0912000001" autoComplete="username" />
          </Form.Item>
          <Form.Item name="matKhau" label="Mật khẩu" style={{ marginBottom: 8 }}
            rules={[{ required: true, message: 'Vui lòng nhập mật khẩu' }]}>
            <Input.Password prefix={<LockOutlined />} autoComplete="current-password" />
          </Form.Item>
          <div style={{ textAlign: 'right', marginBottom: 16 }}>
            <Link to="/quen-mat-khau">Quên mật khẩu?</Link>
          </div>
          <Button type="primary" htmlType="submit" block loading={dangGui}>
            Đăng nhập
          </Button>
        </Form>

        {import.meta.env.DEV && (
          <div style={{ marginTop: 16, textAlign: 'center' }}>
            <Text type="secondary">Tài khoản demo (mật khẩu 123456): </Text>
            {TAI_KHOAN_DEMO.map((tk, i) => (
              <span key={tk.ten}>
                {i > 0 && ' · '}
                <a onClick={() => form.setFieldsValue({ dinhDanh: tk.ten, matKhau: '123456' })}>{tk.moTa}</a>
              </span>
            ))}
          </div>
        )}
        <div style={{ marginTop: 8, textAlign: 'center' }}>
          <Link to="/">← Về trang chủ</Link>
        </div>
      </Card>
    </div>
  )
}
