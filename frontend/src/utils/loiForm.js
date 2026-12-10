/**
 * Hiện lỗi từ backend: lỗi theo từng trường (err.errors) gắn thẳng dưới ô nhập tương ứng,
 * lỗi không thuộc ô nào trên form thì hiện thông báo chung.
 */
export function hienLoi(err, { form, message }) {
  const errors = err?.errors
  if (form && errors && typeof errors === 'object') {
    // getFieldsError() liệt kê mọi ô đang có trên form (kể cả ô chưa nhập gì)
    const coTren = new Set(form.getFieldsError().map((f) => f.name.join('.')))
    const fields = []
    const conLai = []
    for (const [name, loi] of Object.entries(errors)) {
      if (coTren.has(name)) fields.push({ name, errors: [String(loi)] })
      else conLai.push(String(loi))
    }
    if (fields.length > 0) form.setFields(fields)
    if (conLai.length > 0) message.error(conLai.join('; '))
    if (fields.length > 0 || conLai.length > 0) return
  }
  message.error(err?.message || 'Có lỗi xảy ra, vui lòng thử lại')
}
