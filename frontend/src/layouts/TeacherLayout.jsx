import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Avatar, Badge, Dropdown, Layout, Menu } from 'antd'
import { BellOutlined, LogoutOutlined, UserOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import { TEACHER_MENU } from '../routes/menus'

const { Header, Content } = Layout

/** Giao diện Giáo viên: tối ưu Tablet/Laptop 1024px, menu ngang để có nhiều chỗ cho danh sách lớp. */
export default function TeacherLayout() {
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const selected = TEACHER_MENU.find((m) => pathname.startsWith(`/giao-vien/${m.path}`))?.key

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
        <Badge count={0} size="small">
          <BellOutlined style={{ fontSize: 20 }} />
        </Badge>
        <Dropdown
          menu={{
            items: [{ key: 'logout', icon: <LogoutOutlined />, label: 'Đăng xuất' }],
            onClick: () => navigate('/dang-nhap'),
          }}>
          <Avatar icon={<UserOutlined />} style={{ background: '#1f7a5c', cursor: 'pointer' }} />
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
