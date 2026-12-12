import { useState } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Button, Dropdown, Layout, Menu } from 'antd'
import { DownOutlined, IdcardOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import AnhDaiDien from '../components/AnhDaiDien'
import logo from '../assets/wish-angle/logo-may.png'
import TrangTriMenu from '../components/TrangTriMenu'
import ChuongThongBao from '../components/thong-bao/ChuongThongBao'
import { ADMIN_MENU } from '../routes/menus'
import { useAuth } from '../auth/authContext'

const { Header, Sider, Content } = Layout

/** Giao diện Admin: tối ưu Desktop 1440px, menu dọc bên trái (nền sáng, luôn hiện khi cuộn). */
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
        onBreakpoint={setCollapsed} className="khung-menu">
        <div className="khung-menu-logo">
          {collapsed
            ? <Link to="/admin" aria-label="Trang tổng quan"><img src={logo} alt="Wish Angle" width={52} height={52} /></Link>
            : <Brand daDu to="/admin" />}
        </div>
        <Menu
          mode="inline"
          selectedKeys={selected ? [selected] : []}
          items={ADMIN_MENU.map(({ key, label, icon }) => ({ key, label, icon }))}
          onClick={({ key }) => navigate(`/admin/${key}`)}
        />
        {!collapsed && <TrangTriMenu />}
      </Sider>
      <Layout>
        <Header className="thanh-tren">
          <Button type="text" onClick={() => setCollapsed(!collapsed)} aria-label={collapsed ? 'Mở menu' : 'Thu gọn menu'}
            icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />} />
          <span className="thanh-tren-phai">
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
              <span className="nguoi-dung-tren">
                <AnhDaiDien src={nguoiDung?.anhDaiDien} hoTen={nguoiDung?.hoTen} size={40} />
                <span className="nguoi-dung-tren-chu">
                  <strong>{nguoiDung?.hoTen}</strong>
                  <span>Quản trị hệ thống</span>
                </span>
                <DownOutlined style={{ fontSize: 11, color: '#64748b' }} />
              </span>
            </Dropdown>
          </span>
        </Header>
        <Content className="noi-dung-admin">
          <Outlet />
        </Content>
      </Layout>
    </Layout>
  )
}
