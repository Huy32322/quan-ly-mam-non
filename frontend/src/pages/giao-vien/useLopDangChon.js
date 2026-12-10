import { useSearchParams } from 'react-router-dom'
import giaoVienApi from '../../api/giaoVienApi'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'

/**
 * Danh sách lớp của giáo viên + lớp đang chọn (lưu trên URL ?lop= để F5 / chuyển trang không mất).
 * Mặc định lớp đầu tiên (lớp chủ nhiệm đứng trước).
 */
export default function useLopDangChon() {
  const lop = useTaiDuLieu(giaoVienApi.getLopCuaToi)
  const [params, setParams] = useSearchParams()
  const ds = lop.data ?? []
  const maTrenUrl = Number(params.get('lop'))
  const lopChon = ds.find((l) => l.maLop === maTrenUrl) ?? ds[0]

  const chonLop = (maLop) => {
    const moi = new URLSearchParams(params)
    moi.set('lop', maLop)
    setParams(moi, { replace: true })
  }
  return { ...lop, ds, lopChon, chonLop }
}
