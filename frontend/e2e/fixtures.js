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
  // animations: 'disabled' cho hiệu ứng (chuyển tab, mở hộp thoại) chạy xong ngay, ảnh không bị mờ
  await page.screenshot({ path: `test-results/anh/${ten}.png`, fullPage: true, animations: 'disabled' })
}

/**
 * Chọn 1 mục trong Select của antd rồi kiểm tra ô đã hiện đúng mục đó; chưa đúng thì làm lại.
 * (Bấm vào mục khi danh sách vừa mở / vừa tải lại đôi khi không ăn, làm test lúc đạt lúc không.)
 */
export async function chonOption(page, oChon, chu) {
  const goc = oChon.locator('xpath=ancestor::*[contains(concat(" ", normalize-space(@class), " "), " ant-select ")][1]')
  await expect(async () => {
    if (!(await page.locator('.ant-select-dropdown:visible').count())) await oChon.click()
    await page.locator('.ant-select-dropdown:visible .ant-select-item-option', { hasText: chu }).first().click({ timeout: 2000 })
    await expect(goc).toContainText(chu, { timeout: 1000 })
  }).toPass({ timeout: 10000 })
}
