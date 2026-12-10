/**
 * Thu nhỏ ảnh chụp từ điện thoại trước khi tải lên (ảnh gốc 4-8MB vượt giới hạn 5MB của máy chủ):
 * cạnh dài tối đa 1600px, JPEG chất lượng 0.85 (thường còn 200-500KB). Ảnh nhỏ sẵn thì giữ nguyên.
 * Trình duyệt không đọc được ảnh (VD HEIC) thì trả lại file gốc để máy chủ báo lỗi rõ ràng.
 */
const CANH_TOI_DA = 1600
const NGUONG = 1024 * 1024

export default async function nenAnh(file) {
  if (file.size <= NGUONG || !/^image\/(jpeg|png|webp)$/.test(file.type)) return file
  try {
    const anh = await createImageBitmap(file)
    const tiLe = Math.min(1, CANH_TOI_DA / Math.max(anh.width, anh.height))
    const canvas = document.createElement('canvas')
    canvas.width = Math.round(anh.width * tiLe)
    canvas.height = Math.round(anh.height * tiLe)
    canvas.getContext('2d').drawImage(anh, 0, 0, canvas.width, canvas.height)
    anh.close()
    const blob = await new Promise((xong) => canvas.toBlob(xong, 'image/jpeg', 0.85))
    if (!blob || blob.size >= file.size) return file
    return new File([blob], file.name.replace(/\.\w+$/, '') + '.jpg', { type: 'image/jpeg' })
  } catch {
    return file
  }
}
