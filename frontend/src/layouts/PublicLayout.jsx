import { Link, Outlet } from 'react-router-dom'
import { Button } from 'antd'
import { LoginOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'

const NAM_HIEN_TAI = new Date().getFullYear()

export default function PublicLayout() {
  return (
    <>
      <header className="public-header" style={{ height: 64 }}>
        <Brand />
        <Link to="/dang-nhap">
          <Button type="primary" icon={<LoginOutlined />}>
            Đăng nhập
          </Button>
        </Link>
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
