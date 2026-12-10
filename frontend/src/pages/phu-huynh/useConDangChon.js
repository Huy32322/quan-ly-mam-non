import { useSearchParams } from 'react-router-dom'
import phuHuynhApi from '../../api/phuHuynhApi'
import useTaiDuLieu from '../../hooks/useTaiDuLieu'

/** Danh sách con + bé đang xem (?con= trên URL để F5 không mất). Mặc định bé đầu tiên. */
export default function useConDangChon() {
  const con = useTaiDuLieu(phuHuynhApi.getCon)
  const [params, setParams] = useSearchParams()
  const ds = con.data ?? []
  const conChon = ds.find((c) => c.maTre === Number(params.get('con'))) ?? ds[0]
  const chonCon = (maTre) => {
    const moi = new URLSearchParams(params)
    moi.set('con', maTre)
    setParams(moi, { replace: true })
  }
  return { ...con, ds, conChon, chonCon }
}
