import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { Dropdown } from 'antd'
import { LogoutOutlined, UserOutlined } from '@ant-design/icons'
import ChuongThongBao from '../components/thong-bao/ChuongThongBao'
import { PARENT_TABS } from '../routes/menus'
import { useAuth } from '../auth/authContext'

/** Giao diện Phụ huynh: Mobile-first (390px), thanh tab cố định ở đáy màn hình. */
export default function ParentLayout() {
  const navigate = useNavigate()
  const { nguoiDung, dangXuat } = useAuth()

  const onDangXuat = async () => {
    await dangXuat()
    navigate('/dang-nhap', { replace: true })
  }

  return (
    <div className="parent-shell">
      <div className="parent-topbar">
        <Dropdown
          trigger={['click']}
          menu={{
            items: [
              { key: 'tai-khoan', icon: <UserOutlined />, label: 'Tài khoản của tôi' },
              { key: 'logout', icon: <LogoutOutlined />, label: 'Đăng xuất' },
            ],
            onClick: ({ key }) => (key === 'logout' ? onDangXuat() : navigate('/phu-huynh/tai-khoan')),
          }}>
          <div style={{ cursor: 'pointer', lineHeight: 1.3 }}>
            <div style={{ fontSize: 12, opacity: 0.85 }}>🌼 Hoa Nắng xin chào</div>
            <strong>{nguoiDung?.hoTen}</strong>
          </div>
        </Dropdown>
        <ChuongThongBao denTrang="/phu-huynh/thong-bao" sang />
      </div>
      <div className="parent-content">
        <Outlet />
      </div>
      <nav className="parent-tabbar">
        {PARENT_TABS.map((tab) => (
          <NavLink key={tab.key} to={`/phu-huynh/${tab.path}`}>
            {tab.icon}
            <span>{tab.label}</span>
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
