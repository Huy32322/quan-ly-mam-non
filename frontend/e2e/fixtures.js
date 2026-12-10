import { test as base, expect } from '@playwright/test'

export const MAT_KHAU = '123456'

/**
 * Fixture dùng chung: mọi test tự động thất bại nếu trang có lỗi JavaScript hoặc console.error.
 * Bỏ qua lỗi "Failed to load resource ... 401": đó là /auth/refresh khi chưa đăng nhập (hành vi đúng).
 */
export const test = base.extend({
  loiTrang: [
    async ({ page }, use) => {
      const loi = []
      page.on('pageerror', (err) => loi.push(`pageerror: ${err.message}`))
      page.on('console', (msg) => {
        if (msg.type() !== 'error') return
        const text = msg.text()
        if (/Failed to load resource.*(401|403)/.test(text)) return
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

/** Chụp ảnh màn hình để người dùng xem lại (frontend/test-results/anh/). */
export async function chupAnh(page, ten) {
  await page.screenshot({ path: `test-results/anh/${ten}.png`, fullPage: true })
}
