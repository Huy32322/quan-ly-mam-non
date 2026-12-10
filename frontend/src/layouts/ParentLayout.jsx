import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { Badge } from 'antd'
import { BellOutlined } from '@ant-design/icons'
import { PARENT_TABS } from '../routes/menus'

/** Giao diện Phụ huynh: Mobile-first (390px), thanh tab cố định ở đáy màn hình. */
export default function ParentLayout() {
  const navigate = useNavigate()

  return (
    <div className="parent-shell">
      <div className="parent-topbar">
        <strong>🌼 Hoa Nắng</strong>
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
