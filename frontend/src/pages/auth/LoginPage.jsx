import { Button, Card, Form, Input, Typography } from 'antd'
import { LockOutlined, UserOutlined } from '@ant-design/icons'
import { Link } from 'react-router-dom'
import Brand from '../../components/Brand'

const { Text } = Typography

/**
 * Cổng đăng nhập tập trung cho cả 3 vai trò.
 * Ngày 2: gọi POST /api/auth/login, lưu token, điều hướng theo vai trò (Admin/GiaoVien/PhuHuynh).
 */
export default function LoginPage() {
  const onFinish = () => {
    // Ngày 2 sẽ nối API đăng nhập
  }

  return (
    <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', padding: 16,
      background: 'linear-gradient(135deg, #e8f5ef 0%, #fdf6e3 100%)' }}>
      <Card style={{ width: '100%', maxWidth: 400 }}>
        <div style={{ display: 'flex', justifyContent: 'center', marginBottom: 24 }}>
          <Brand />
        </div>
        <Form layout="vertical" size="large" onFinish={onFinish} requiredMark={false}>
          <Form.Item name="dinhDanh" label="Tên đăng nhập hoặc số điện thoại"
            rules={[{ required: true, message: 'Vui lòng nhập tên đăng nhập hoặc số điện thoại' }]}>
            <Input prefix={<UserOutlined />} placeholder="VD: ph01 hoặc 0912000001" autoComplete="username" />
          </Form.Item>
          <Form.Item name="matKhau" label="Mật khẩu"
            rules={[{ required: true, message: 'Vui lòng nhập mật khẩu' }]}>
            <Input.Password prefix={<LockOutlined />} autoComplete="current-password" />
          </Form.Item>
          <Button type="primary" htmlType="submit" block disabled>
            Đăng nhập (hoàn thiện ở Ngày 2)
          </Button>
        </Form>
        <div style={{ marginTop: 16, textAlign: 'center' }}>
          <Text type="secondary">Xem trước giao diện: </Text>
          <Link to="/admin">Admin</Link> · <Link to="/giao-vien">Giáo viên</Link> · <Link to="/phu-huynh">Phụ huynh</Link>
        </div>
        <div style={{ marginTop: 8, textAlign: 'center' }}>
          <Link to="/">← Về trang chủ</Link>
        </div>
      </Card>
    </div>
  )
}
