import { useEffect } from 'react'
import { Link, Outlet, useLocation } from 'react-router-dom'
import { Button, ConfigProvider, Dropdown } from 'antd'
import { AppstoreOutlined, LoginOutlined, MenuOutlined } from '@ant-design/icons'
import Brand from '../components/Brand'
import { trangChuCua, useAuth } from '../auth/authContext'
import { MUC_DIEU_HUONG, THEME_CONG_KHAI, TRUONG } from '../pages/public/wishAngle'
import logo from '../assets/wish-angle/logo-wish.png'
import '../pages/public/congKhai.css'

const NAM_HIEN_TAI = new Date().getFullYear()

/** Mục điều hướng đang chọn: "/#muc" theo hash; trang Tin tức (/tin-tuc...) thuộc mục "Tin tức & Sự kiện". */
function dangChon(den, { pathname, hash }) {
  if (den === '/') return pathname === '/' && !hash
  if (den === '/#tin-tuc' && pathname.startsWith('/tin-tuc')) return true
  return pathname === '/' && hash === den.slice(1)
}

export default function PublicLayout() {
  const { trangThai, nguoiDung } = useAuth()
  const location = useLocation()

  // Liên kết "/#muc": cuộn tới khối tương ứng (react-router không tự cuộn theo hash). Mỗi lần bấm có key mới
  // nên bấm lại cùng một mục vẫn cuộn.
  useEffect(() => {
    if (!location.hash) {
      window.scrollTo(0, 0)
      return
    }
    const id = decodeURIComponent(location.hash.slice(1))
    const khung = requestAnimationFrame(() => {
      document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
    })
    return () => cancelAnimationFrame(khung)
  }, [location.pathname, location.hash, location.key])

  const daDangNhap = trangThai === 'da-dang-nhap'
  const nutHeader = daDangNhap
    ? { den: trangChuCua(nguoiDung.vaiTro), chu: 'Vào trang quản lý', icon: <AppstoreOutlined /> }
    : { den: '/dang-nhap', chu: 'Đăng nhập Hệ thống', icon: <LoginOutlined /> }

  const mucMenu = MUC_DIEU_HUONG.map((m) => ({ key: m.den, label: <Link to={m.den}>{m.nhan}</Link> }))
  const mucDangChon = MUC_DIEU_HUONG.find((m) => dangChon(m.den, location))?.den

  return (
    <ConfigProvider theme={THEME_CONG_KHAI}>
      <div className="wa-trang">
        <header className="wa-header">
          <div className="wa-khung">
            <Brand daDu />
            <nav className="wa-nav" aria-label="Điều hướng chính">
              {MUC_DIEU_HUONG.map((m) => {
                const chon = m.den === mucDangChon
                return (
                  <Link key={m.den} to={m.den} className={chon ? 'dang-chon' : undefined}
                    aria-current={chon ? 'page' : undefined}>
                    {m.nhan}
                  </Link>
                )
              })}
            </nav>
            <Dropdown menu={{ items: mucMenu, selectedKeys: mucDangChon ? [mucDangChon] : [] }}
              trigger={['click']} placement="bottomRight">
              <Button className="wa-nut-menu" size="large" icon={<MenuOutlined />} aria-label="Mở menu" />
            </Dropdown>
            <Link to={nutHeader.den} className="wa-nut wa-nut-chinh wa-nut-header" aria-label={nutHeader.chu}>
              {nutHeader.icon}
              <span className="chu-nut-header">{nutHeader.chu}</span>
            </Link>
          </div>
        </header>

        <main>
          <Outlet />
        </main>

        <footer className="wa-footer" id="lien-he">
          <div className="wa-khung">
            <div className="wa-footer-luoi">
              <div>
                <div className="wa-footer-ten">
                  <img src={logo} alt="" width={64} height={53} />
                  <div>
                    <span>Trường Mầm non</span>
                    <strong>{TRUONG.ten}</strong>
                  </div>
                </div>
                <p className="wa-footer-khau-hieu">
                  Nuôi dưỡng hạnh phúc hôm nay,<br />vững bước tương lai ngày mai.
                </p>
                <p className="wa-footer-gia-tri">Yêu thương · Tôn trọng · Đồng hành</p>
              </div>
              <div>
                <h3>Ghé thăm trường</h3>
                <p>{TRUONG.diaChi[0]}<br />{TRUONG.diaChi[1]}</p>
                <h4>Giờ làm việc</h4>
                <p>{TRUONG.gioLamViec}</p>
              </div>
              <div>
                <h3>Liên kết nhanh</h3>
                <ul className="wa-footer-lien-ket">
                  {MUC_DIEU_HUONG.slice(1).map((m) => (
                    <li key={m.den}><Link to={m.den}>{m.nhan}</Link></li>
                  ))}
                </ul>
              </div>
              <div>
                <h3>Tuyển sinh &amp; hỗ trợ</h3>
                <a className="wa-so-dien-thoai" href={`tel:${TRUONG.soDienThoai}`}>{TRUONG.soDienThoai}</a>
                <p className="wa-footer-ho-tro">Cùng ba mẹ chọn khởi đầu tốt nhất.</p>
                <a className="wa-nut wa-nut-tu-van" href={`tel:${TRUONG.soDienThoai}`}>Tư vấn tuyển sinh</a>
              </div>
            </div>
            <div className="wa-footer-cuoi">
              <div>
                © {NAM_HIEN_TAI} {TRUONG.tenDayDu}.
              </div>
              <div className="wa-footer-chinh-sach">
                <span>Chính sách bảo mật</span>
                <span>Điều khoản sử dụng</span>
              </div>
            </div>
          </div>
        </footer>
      </div>
    </ConfigProvider>
  )
}
