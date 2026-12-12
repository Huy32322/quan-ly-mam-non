import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { Dropdown } from 'antd'
import { LogoutOutlined, UserOutlined } from '@ant-design/icons'
import ChuongThongBao from '../components/thong-bao/ChuongThongBao'
import { PARENT_TABS } from '../routes/menus'
import { useAuth } from '../auth/authContext'
import logo from '../assets/wish-angle/logo-may.png'

/**
 * Giao diện Phụ huynh: Mobile-first (390px), thanh tab cố định ở đáy màn hình.
 * Trên màn hình rộng (mở bằng máy tính) ứng dụng nằm trong khung điện thoại giữa nền màu của trường.
 */
export default function ParentLayout() {
  const navigate = useNavigate()
  const { nguoiDung, dangXuat } = useAuth()

  const onDangXuat = async () => {
    await dangXuat()
    navigate('/dang-nhap', { replace: true })
  }

  return (
    <div className="parent-nen">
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
            <div className="parent-chao">
              <span className="parent-logo"><img src={logo} alt="" width={36} height={36} /></span>
              <span>
                <span className="parent-chao-nho">Wish Angle xin chào</span>
                <strong>{nguoiDung?.hoTen}</strong>
              </span>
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
              <span className="parent-tab-icon">{tab.icon}</span>
              <span>{tab.label}</span>
            </NavLink>
          ))}
        </nav>
      </div>
    </div>
  )
}
