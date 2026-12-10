import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Avatar, Dropdown, Layout, Menu } from 'antd'
import { IdcardOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import ChuongThongBao from '../components/thong-bao/ChuongThongBao'
import { TEACHER_MENU } from '../routes/menus'
import { useAuth } from '../auth/authContext'

const { Header, Content } = Layout

/** Giao diện Giáo viên: tối ưu Tablet/Laptop 1024px, menu ngang để có nhiều chỗ cho danh sách lớp. */
export default function TeacherLayout() {
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const { nguoiDung, dangXuat } = useAuth()
  const selected = TEACHER_MENU.find((m) => pathname.startsWith(`/giao-vien/${m.path}`))?.key

  const onDangXuat = async () => {
    await dangXuat()
    navigate('/dang-nhap', { replace: true })
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header style={{ display: 'flex', alignItems: 'center', gap: 24, padding: '0 20px',
        borderBottom: '1px solid #e6ece9' }}>
        <Brand to="/giao-vien" />
        <Menu
          mode="horizontal"
          style={{ flex: 1, minWidth: 0, borderBottom: 'none' }}
          selectedKeys={selected ? [selected] : []}
          items={TEACHER_MENU.map(({ key, label, icon }) => ({ key, label, icon }))}
          onClick={({ key }) => navigate(`/giao-vien/${key}`)}
        />
        <ChuongThongBao />
        <Dropdown
          menu={{
            items: [
              { key: 'ten', label: nguoiDung?.hoTen, disabled: true },
              { type: 'divider' },
              { key: 'ho-so', icon: <IdcardOutlined />, label: 'Hồ sơ cá nhân' },
              { key: 'logout', icon: <LogoutOutlined />, label: 'Đăng xuất' },
            ],
            onClick: ({ key }) => (key === 'logout' ? onDangXuat() : key === 'ho-so' && navigate('/giao-vien/ho-so')),
          }}>
          <Avatar src={nguoiDung?.anhDaiDien} icon={<UserOutlined />}
            style={{ background: '#1f7a5c', cursor: 'pointer' }} />
        </Dropdown>
      </Header>
      <Content style={{ padding: 20, maxWidth: 1280, width: '100%', margin: '0 auto' }}>
        <div style={{ background: '#fff', borderRadius: 12, padding: 20, minHeight: 360 }}>
          <Outlet />
        </div>
      </Content>
    </Layout>
  )
}
