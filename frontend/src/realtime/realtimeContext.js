import { createContext, useContext, useEffect, useRef } from 'react'

export const RealtimeContext = createContext(null)

/**
 * @returns {{
 *   ketNoi: 'tat' | 'dang-ket-noi' | 'da-ket-noi',
 *   soChuaDoc: number,
 *   taiLaiSoChuaDoc: () => Promise<void>,
 *   dangKy: (fn: (thongBao) => void) => () => void,
 * }}
 */
export function useRealtime() {
  const ctx = useContext(RealtimeContext)
  if (!ctx) {
    throw new Error('useRealtime phải được dùng bên trong <RealtimeProvider>')
  }
  return ctx
}

/**
 * Gọi `xuLy(thongBao)` mỗi khi có thông báo mới đẩy về (VD: tải lại điểm danh khi loai = 'DiemDanh').
 * Không cần bọc xuLy bằng useCallback.
 */
export function useThongBaoMoi(xuLy) {
  const { dangKy } = useRealtime()
  const ref = useRef(xuLy)
  useEffect(() => {
    ref.current = xuLy
  })
  useEffect(() => dangKy((tb) => ref.current(tb)), [dangKy])
}
