import { test as base, expect } from '@playwright/test'

export const MAT_KHAU = '123456'

/**
 * Fixture dùng chung: mọi test tự động thất bại nếu trang có lỗi JavaScript hoặc console.error.
 * Bỏ qua "Failed to load resource" với mã 4xx (lỗi nghiệp vụ có chủ đích); mã 5xx vẫn làm test thất bại.
 */
export const test = base.extend({
  loiTrang: [
    async ({ page }, use) => {
      const loi = []
      page.on('pageerror', (err) => loi.push(`pageerror: ${err.message}`))
      page.on('console', (msg) => {
        if (msg.type() !== 'error') return
        const text = msg.text()
        // Lỗi nghiệp vụ 4xx (401 refresh khi chưa đăng nhập, 409 trùng dữ liệu...) là hành vi đúng, test tự kiểm tra thông báo.
        // 5xx vẫn tính là lỗi.
        if (/Failed to load resource.*status of 4\d\d/.test(text)) return
        loi.push(`console.error: ${text}`)
      })
      await use(loi)
      expect(loi, 'Trang không được có lỗi JavaScript / console.error').toEqual([])
    },
    { auto: true },
  ],
})

export { expect }

/** Đăng nhập qua giao diện. */
export async function dangNhap(page, dinhDanh, matKhau = MAT_KHAU) {
  await page.goto('/dang-nhap')
  await page.getByLabel('Tên đăng nhập hoặc số điện thoại').fill(dinhDanh)
  await page.getByLabel('Mật khẩu').fill(matKhau)
  await page.getByRole('button', { name: 'Đăng nhập' }).click()
}

/**
 * Đăng nhập và CHỜ rời trang đăng nhập. Phải chờ trước khi page.goto(...) sang trang khác,
 * nếu không lệnh goto sẽ hủy request đăng nhập đang chạy và bị đá về /dang-nhap.
 */
export async function dangNhapVao(page, dinhDanh, matKhau = MAT_KHAU) {
  await dangNhap(page, dinhDanh, matKhau)
  await expect(page).not.toHaveURL(/\/dang-nhap$/)
}

/** Chụp ảnh màn hình để người dùng xem lại (frontend/test-results/anh/). */
export async function chupAnh(page, ten) {
  await page.screenshot({ path: `test-results/anh/${ten}.png`, fullPage: true })
}
