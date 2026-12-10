import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { Badge, Dropdown } from 'antd'
import { BellOutlined, LogoutOutlined } from '@ant-design/icons'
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
            items: [{ key: 'logout', icon: <LogoutOutlined />, label: 'Đăng xuất' }],
            onClick: onDangXuat,
          }}>
          <div style={{ cursor: 'pointer', lineHeight: 1.3 }}>
            <div style={{ fontSize: 12, opacity: 0.85 }}>🌼 Hoa Nắng xin chào</div>
            <strong>{nguoiDung?.hoTen}</strong>
          </div>
        </Dropdown>
        <Badge count={0} size="small">
          <BellOutlined style={{ fontSize: 20, color: '#fff', cursor: 'pointer' }}
            onClick={() => navigate('/phu-huynh/thong-bao')} />
        </Badge>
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
