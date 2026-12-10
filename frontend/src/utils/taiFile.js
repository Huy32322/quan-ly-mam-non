/**
 * Lưu Blob (VD biên lai PDF tải qua axios có token) thành file trên máy người dùng.
 * Dùng thẻ <a download> tạm thời; điện thoại sẽ mở / lưu theo trình duyệt.
 */
export default function luuFile(blob, tenFile) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = tenFile
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
