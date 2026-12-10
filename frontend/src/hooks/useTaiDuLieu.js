import { useCallback, useEffect, useState } from 'react'

/**
 * Gọi API khi `hamTai` đổi (bọc hamTai bằng useCallback theo bộ lọc) hoặc khi gọi `taiLai()`.
 * - Bỏ kết quả của lần gọi cũ nếu đã có lần gọi mới hơn (gõ tìm kiếm nhanh không bị hiện nhầm kết quả cũ).
 * - Giữ dữ liệu cũ trong lúc tải lại để bảng không bị nháy trắng.
 */
export default function useTaiDuLieu(hamTai) {
  const [lan, setLan] = useState(0)
  const [kq, setKq] = useState({ cua: null, lan: -1, data: undefined, loi: null })

  useEffect(() => {
    let daHuy = false
    hamTai().then(
      (data) => {
        if (!daHuy) setKq({ cua: hamTai, lan, data, loi: null })
      },
      (loi) => {
        if (!daHuy) setKq((cu) => ({ ...cu, cua: hamTai, lan, loi }))
      },
    )
    return () => {
      daHuy = true
    }
  }, [hamTai, lan])

  const taiLai = useCallback(() => setLan((n) => n + 1), [])
  const dangTai = kq.cua !== hamTai || kq.lan !== lan
  return { data: kq.data, loi: kq.loi, dangTai, taiLai }
}
