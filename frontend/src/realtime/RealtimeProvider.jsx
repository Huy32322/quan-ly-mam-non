import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { Client } from '@stomp/stompjs'
import { App } from 'antd'
import { lamMoiPhien, tokenStore } from '../api/axiosClient'
import thongBaoApi from '../api/thongBaoApi'
import { useAuth } from '../auth/authContext'
import { RealtimeContext } from './realtimeContext'

const HANG_DOI = '/user/queue/thong-bao'

/** ws(s)://<cùng host>/ws (dev: proxy Vite chuyển sang backend); deploy khác domain thì đặt VITE_WS_URL. */
function diaChiWs() {
  if (import.meta.env.VITE_WS_URL) return import.meta.env.VITE_WS_URL
  const giaThuc = window.location.protocol === 'https:' ? 'wss' : 'ws'
  return `${giaThuc}://${window.location.host}/ws`
}

/**
 * Kết nối STOMP khi đã đăng nhập: nhận thông báo đẩy về hàng đợi riêng, giữ số chưa đọc cho chuông,
 * hiện toast và báo cho các trang đang nghe (useThongBaoMoi).
 * - Access token gửi trong frame CONNECT (trình duyệt không gửi header khi bắt tay WebSocket).
 * - Máy chủ từ chối vì token hết hạn => làm mới phiên (dùng chung promise với axios) rồi tự kết nối lại.
 * - Mỗi lần (kết nối lại) thành công đều đếm lại số chưa đọc để không lệch khi đã mất kết nối một lúc.
 */
export default function RealtimeProvider({ children }) {
  const { trangThai, nguoiDung } = useAuth()
  const { notification } = App.useApp()
  const [ketNoi, setKetNoi] = useState('tat')
  const [soChuaDoc, setSoChuaDoc] = useState(0)
  const nguoiNghe = useRef(new Set())
  const laPhuHuynh = nguoiDung?.vaiTro === 'PhuHuynh'

  const taiLaiSoChuaDoc = useCallback(async () => {
    try {
      setSoChuaDoc(await thongBaoApi.demChuaDoc())
    } catch {
      // mất mạng: giữ số cũ, lần kết nối lại sẽ đếm lại
    }
  }, [])

  const dangKy = useCallback((fn) => {
    nguoiNghe.current.add(fn)
    return () => nguoiNghe.current.delete(fn)
  }, [])

  useEffect(() => {
    if (trangThai !== 'da-dang-nhap') return undefined

    const client = new Client({
      brokerURL: diaChiWs(),
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      beforeConnect: async () => {
        setKetNoi('dang-ket-noi')
        if (!tokenStore.get()) {
          await lamMoiPhien().catch(() => {})
        }
        client.connectHeaders = { Authorization: `Bearer ${tokenStore.get()}` }
      },
      onConnect: () => {
        setKetNoi('da-ket-noi')
        taiLaiSoChuaDoc()
        client.subscribe(HANG_DOI, (tin) => {
          const tb = JSON.parse(tin.body)
          setSoChuaDoc((n) => n + 1)
          notification.info({
            key: `tb-${tb.maThongBao}`,
            title: tb.tieuDe,
            description: tb.noiDung,
            placement: laPhuHuynh ? 'top' : 'topRight',
            duration: 6,
          })
          nguoiNghe.current.forEach((fn) => fn(tb))
        })
      },
      onStompError: (frame) => {
        // Token hết hạn (15 phút): làm mới rồi để client tự kết nối lại sau reconnectDelay
        if ((frame.headers.message ?? '').includes('hết hạn')) {
          lamMoiPhien().catch(() => {})
        }
      },
      onWebSocketClose: () => setKetNoi('dang-ket-noi'),
    })

    // Trì hoãn 1 nhịp: StrictMode (dev) gắn-gỡ-gắn lại effect; mở rồi đóng ngay socket đang CONNECTING
    // khiến trình duyệt in lỗi ra console.
    const hen = setTimeout(() => client.activate(), 0)
    return () => {
      clearTimeout(hen)
      client.deactivate()
      setKetNoi('tat')
    }
  }, [trangThai, laPhuHuynh, notification, taiLaiSoChuaDoc])

  const value = useMemo(
    () => ({ ketNoi, soChuaDoc: trangThai === 'da-dang-nhap' ? soChuaDoc : 0, taiLaiSoChuaDoc, dangKy }),
    [ketNoi, soChuaDoc, trangThai, taiLaiSoChuaDoc, dangKy],
  )
  return <RealtimeContext.Provider value={value}>{children}</RealtimeContext.Provider>
}
