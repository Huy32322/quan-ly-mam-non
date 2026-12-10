import { useState } from 'react'
import { Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Avatar, Button, Dropdown, Layout, Menu } from 'antd'
import { IdcardOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined, UserOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import ChuongThongBao from '../components/thong-bao/ChuongThongBao'
import { ADMIN_MENU } from '../routes/menus'
import { useAuth } from '../auth/authContext'

const { Header, Sider, Content } = Layout

/** Giao diện Admin: tối ưu Desktop 1440px, menu dọc bên trái. */
export default function AdminLayout() {
  const [collapsed, setCollapsed] = useState(false)
  const navigate = useNavigate()
  const { pathname } = useLocation()
  const { nguoiDung, dangXuat } = useAuth()
  const selected = ADMIN_MENU.find((m) => pathname.startsWith(`/admin/${m.path}`))?.key

  const onDangXuat = async () => {
    await dangXuat()
    navigate('/dang-nhap', { replace: true })
  }

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Sider collapsible collapsed={collapsed} trigger={null} width={240} breakpoint="lg"
        onBreakpoint={setCollapsed}>
        <div style={{ height: 64, display: 'flex', alignItems: 'center', padding: '0 16px' }}>
          {collapsed ? <span className="brand-logo">🌼</span> : <Brand light to="/admin" />}
        </div>
        <Menu
          theme="dark"
          mode="inline"
          selectedKeys={selected ? [selected] : []}
          items={ADMIN_MENU.map(({ key, label, icon }) => ({ key, label, icon }))}
          onClick={({ key }) => navigate(`/admin/${key}`)}
        />
      </Sider>
      <Layout>
        <Header style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '0 24px',
          borderBottom: '1px solid #e6ece9' }}>
          <Button type="text" onClick={() => setCollapsed(!collapsed)}
            icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />} />
          <span style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
            <ChuongThongBao />
            <Dropdown
              menu={{
                items: [
                  { key: 'ho-so', icon: <IdcardOutlined />, label: 'Hồ sơ cá nhân' },
                  { type: 'divider' },
                  { key: 'logout', icon: <LogoutOutlined />, label: 'Đăng xuất' },
                ],
                onClick: ({ key }) => (key === 'logout' ? onDangXuat() : navigate('/admin/ho-so')),
              }}>
              <span style={{ cursor: 'pointer', display: 'flex', alignItems: 'center', gap: 8 }}>
                <Avatar src={nguoiDung?.anhDaiDien} icon={<UserOutlined />} style={{ background: '#1f7a5c' }} />
                {nguoiDung?.hoTen}
              </span>
            </Dropdown>
          </span>
        </Header>
        <Content style={{ margin: 24, padding: 24, background: '#fff', borderRadius: 12, minHeight: 360 }}>
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  )
}
