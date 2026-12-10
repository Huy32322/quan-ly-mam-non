import { useCallback, useEffect, useState } from 'react'
import thongBaoApi from '../../api/thongBaoApi'
import { useRealtime, useThongBaoMoi } from '../../realtime/realtimeContext'

/**
 * Danh sách thông báo của tôi: tải trang đầu, "xem thêm", chèn thông báo mới đẩy về lên đầu,
 * đánh dấu đã đọc (cập nhật luôn số trên chuông).
 */
export default function useHopThu(kichThuoc = 20) {
  const { taiLaiSoChuaDoc } = useRealtime()
  const [ds, setDs] = useState([])
  const [tongSo, setTongSo] = useState(0)
  const [trang, setTrang] = useState(0)
  const [dangTai, setDangTai] = useState(true)
  const [loi, setLoi] = useState(null)

  const tai = useCallback(async (trangCanTai) => {
    setDangTai(true)
    try {
      const kq = await thongBaoApi.getCuaToi(trangCanTai, kichThuoc)
      setDs((cu) => {
        const goc = trangCanTai === 0 ? [] : cu
        const daCo = new Set(goc.map((t) => t.maThongBao))
        return [...goc, ...kq.items.filter((t) => !daCo.has(t.maThongBao))]
      })
      setTongSo(kq.tongSo)
      setTrang(trangCanTai)
      setLoi(null)
    } catch (e) {
      setLoi(e)
    } finally {
      setDangTai(false)
    }
  }, [kichThuoc])

  // Trang đầu: setState chỉ trong callback của promise (không gọi đồng bộ trong effect)
  useEffect(() => {
    let daHuy = false
    thongBaoApi.getCuaToi(0, kichThuoc).then(
      (kq) => {
        if (daHuy) return
        setDs(kq.items)
        setTongSo(kq.tongSo)
        setTrang(0)
        setDangTai(false)
      },
      (e) => {
        if (daHuy) return
        setLoi(e)
        setDangTai(false)
      },
    )
    return () => {
      daHuy = true
    }
  }, [kichThuoc])

  useThongBaoMoi((tb) => {
    setDs((cu) => (cu.some((t) => t.maThongBao === tb.maThongBao) ? cu : [tb, ...cu]))
    setTongSo((n) => n + 1)
  })

  const danhDau = useCallback(async (tb) => {
    if (tb.daDoc) return
    setDs((cu) => cu.map((t) => (t.maThongBao === tb.maThongBao ? { ...t, daDoc: true } : t)))
    try {
      await thongBaoApi.danhDauDaDoc(tb.maThongBao)
    } finally {
      taiLaiSoChuaDoc()
    }
  }, [taiLaiSoChuaDoc])

  const docTatCa = useCallback(async () => {
    await thongBaoApi.danhDauTatCa()
    setDs((cu) => cu.map((t) => ({ ...t, daDoc: true })))
    await taiLaiSoChuaDoc()
  }, [taiLaiSoChuaDoc])

  return {
    ds, tongSo, dangTai, loi, conNua: ds.length < tongSo,
    xemThem: () => tai(trang + 1), taiLai: () => tai(0), danhDau, docTatCa,
  }
}
