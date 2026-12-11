import { Link, NavLink, Outlet } from 'react-router-dom'
import { Button } from 'antd'
import { AppstoreOutlined, LoginOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import { trangChuCua, useAuth } from '../auth/authContext'

const NAM_HIEN_TAI = new Date().getFullYear()

export default function PublicLayout() {
  const { trangThai, nguoiDung } = useAuth()

  return (
    <>
      <header className="public-header" style={{ height: 64 }}>
        <Brand />
        <nav className="public-nav">
          <NavLink to="/tin-tuc">Tin tức</NavLink>
        </nav>
        {trangThai === 'da-dang-nhap' ? (
          <Link to={trangChuCua(nguoiDung.vaiTro)}>
            <Button type="primary" icon={<AppstoreOutlined />} aria-label="Vào trang quản lý">
              <span className="chu-nut-header">Vào trang quản lý</span>
            </Button>
          </Link>
        ) : (
          <Link to="/dang-nhap">
            <Button type="primary" icon={<LoginOutlined />} aria-label="Đăng nhập">
              <span className="chu-nut-header">Đăng nhập</span>
            </Button>
          </Link>
        )}
      </header>
      <main>
        <Outlet />
      </main>
      <footer className="public-footer">
        <div className="container">
          © {NAM_HIEN_TAI} Trường Mầm non Hoa Nắng · Đồ án Hệ thống quản lý trường mầm non
        </div>
      </footer>
    </>
  )
}
