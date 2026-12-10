import { Link } from 'react-router-dom'

export default function Brand({ light = false, to = '/' }) {
  return (
    <Link to={to} className="brand" style={light ? { color: '#fff' } : undefined}>
      <span className="brand-logo">🌼</span>
      <span>Mầm non Hoa Nắng</span>
    </Link>
  )
}
