/**
 * Xếp trẻ lệch độ tuổi của khối: backend trả 409 + errors.canhBao = 'LECH_TUOI'.
 * Hỏi admin, đồng ý thì gửi lại với boQuaCanhBaoTuoi = true.
 *
 * @param modal  modal từ App.useApp()
 * @param goi    (boQuaCanhBaoTuoi) => Promise
 * @returns kết quả của lần gọi thành công, hoặc null nếu admin chọn "Chọn lại"
 */
export async function guiCoXacNhanTuoi(modal, goi) {
  try {
    return await goi(false)
  } catch (err) {
    if (err?.status !== 409 || err?.errors?.canhBao !== 'LECH_TUOI') throw err
    const dongY = await new Promise((resolve) => {
      modal.confirm({
        title: 'Không đúng độ tuổi của khối',
        content: err.message,
        okText: 'Vẫn xếp lớp',
        cancelText: 'Chọn lại',
        onOk: () => resolve(true),
        onCancel: () => resolve(false),
      })
    })
    return dongY ? goi(true) : null
  }
}

/** Nhãn lớp trong ô chọn: "Lá 1 – Khối Lá (8/25)" */
export const nhanLop = (l) => `${l.tenLop} – ${l.tenKhoi} (${l.siSo}/${l.siSoToiDa})`

export const MAU_TRANG_THAI = { 'Đang học': 'green', 'Bảo lưu': 'orange', 'Đã tốt nghiệp': 'blue' }
