import { useEffect, useRef, useState } from 'react'
import { Select } from 'antd'
import adminApi from '../../../api/adminApi'

const nhan = (p) => `${p.hoTen} (${p.quanHeVoiTre}) – ${p.soDienThoai ?? 'chưa có SĐT'}`

/**
 * Chọn phụ huynh, tìm trên server theo tên / SĐT / tên đăng nhập (có thể có hàng trăm phụ huynh).
 * `banDau`: phụ huynh đang gắn với trẻ (khi sửa) để ô hiện đúng tên trước khi tìm.
 */
export default function ChonPhuHuynh({ value, onChange, banDau, ...props }) {
  const [dsTim, setDsTim] = useState([])
  const [tuKhoa, setTuKhoa] = useState('')
  const [dangTim, setDangTim] = useState(false)
  const henGio = useRef()

  useEffect(() => {
    let daHuy = false
    clearTimeout(henGio.current)
    henGio.current = setTimeout(() => {
      setDangTim(true)
      adminApi.getPhuHuynh({ tuKhoa: tuKhoa || undefined, kichThuoc: 20 })
        .then((kq) => !daHuy && setDsTim(kq.items))
        .catch(() => !daHuy && setDsTim([]))
        .finally(() => !daHuy && setDangTim(false))
    }, tuKhoa ? 300 : 0)
    return () => {
      daHuy = true
      clearTimeout(henGio.current)
    }
  }, [tuKhoa])

  const options = dsTim.map((p) => ({ value: p.maPhuHuynh, label: nhan(p) }))
  if (banDau && !options.some((o) => o.value === banDau.maPhuHuynh)) {
    options.unshift({ value: banDau.maPhuHuynh, label: nhan(banDau) })
  }

  return (
    <Select
      {...props}
      value={value}
      onChange={onChange}
      options={options}
      loading={dangTim}
      placeholder="Gõ tên hoặc số điện thoại phụ huynh"
      notFoundContent={dangTim ? 'Đang tìm…' : 'Không tìm thấy phụ huynh'}
      showSearch={{ filterOption: false, onSearch: (v) => setTuKhoa(v.trim()) }}
    />
  )
}
