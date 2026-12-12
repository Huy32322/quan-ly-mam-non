import { useState } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { Button, Dropdown, Layout, Menu } from 'antd'
import { DownOutlined, IdcardOutlined, LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import AnhDaiDien from '../components/AnhDaiDien'
import TrangTriMenu from '../components/TrangTriMenu'
import logo from '../assets/wish-angle/logo-may.png'
import ChuongThongBao from '../components/thong-bao/ChuongThongBao'
import { TEACHER_MENU } from '../routes/menus'
import { useAuth } from '../auth/authContext'

const { Header, Sider, Content } = Layout

/**
 * Giao diện Giáo viên: tối ưu Tablet/Laptop 1024px. Cùng khung với admin: menu dọc bên trái (luôn hiện khi cuộn,
 * dưới 992px tự thu gọn còn biểu tượng), thanh trên có nút thu gọn, thông báo, tài khoản.
 */
export default function TeacherLayout() {
  const [thuGon, setThuGon] = useState(false)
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
      <Sider collapsible collapsed={thuGon} trigger={null} width={232} breakpoint="lg" onBreakpoint={setThuGon}
        className="khung-menu">
        <div className="khung-menu-logo">
          {thuGon
            ? <Link to="/giao-vien" aria-label="Lớp của tôi"><img src={logo} alt="Wish Angle" width={52} height={52} /></Link>
            : <Brand daDu to="/giao-vien" />}
        </div>
        <Menu
          mode="inline"
          selectedKeys={selected ? [selected] : []}
          items={TEACHER_MENU.map(({ key, label, icon }) => ({ key, label, icon }))}
          onClick={({ key }) => navigate(`/giao-vien/${key}`)}
        />
        {!thuGon && <TrangTriMenu />}
      </Sider>
      <Layout>
        <Header className="thanh-tren thanh-tren-gv">
          <Button type="text" onClick={() => setThuGon(!thuGon)} aria-label={thuGon ? 'Mở menu' : 'Thu gọn menu'}
            icon={thuGon ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />} />
          <span className="thanh-tren-phai">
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
              <span className="nguoi-dung-tren">
                <AnhDaiDien src={nguoiDung?.anhDaiDien} hoTen={nguoiDung?.hoTen} size={40} />
                <span className="nguoi-dung-tren-chu">
                  <strong>{nguoiDung?.hoTen}</strong>
                  <span>Giáo viên</span>
                </span>
                <DownOutlined style={{ fontSize: 11, color: '#64748b' }} />
              </span>
            </Dropdown>
          </span>
        </Header>
        <Content className="noi-dung-gv">
          <div className="khung-trang">
            <Outlet />
          </div>
        </Content>
      </Layout>
    </Layout>
  )
}
