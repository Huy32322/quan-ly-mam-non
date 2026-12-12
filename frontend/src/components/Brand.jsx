import { Link } from 'react-router-dom'
import logo from '../assets/wish-angle/logo-wish.png'
import logoMay from '../assets/wish-angle/logo-may.png'

/**
 * Logo trường (đám mây "Wish") + tên. Bản đầy đủ dùng logo-wish.png, bản nhỏ chỉ đám mây (logo-may.png).
 * daDu: kiểu header trang công khai, 2 dòng "Trường Mầm non" / "Wish Angle".
 */
export default function Brand({ light = false, to = '/', daDu = false }) {
  if (daDu) {
    return (
      <Link to={to} className="brand brand-day-du" aria-label="Trường Mầm non Wish Angle - Trang chủ">
        <img src={logo} alt="" width={72} height={60} className="brand-hoa" />
        <span className="brand-chu">
          <span className="brand-dong-1">Trường Mầm non</span>
          <span className="brand-dong-2">Wish Angle</span>
        </span>
      </Link>
    )
  }
  return (
    <Link to={to} className="brand" style={light ? { color: '#fff' } : undefined}>
      <span className="brand-logo"><img src={logoMay} alt="" width={34} height={34} /></span>
      <span>Mầm non Wish Angle</span>
    </Link>
  )
}
