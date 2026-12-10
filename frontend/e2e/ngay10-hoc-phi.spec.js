import { chupAnh, dangNhapVao, expect, test } from './fixtures'

// Khoản thu test tên "E2E ..." (05_don_du_lieu_e2e.sql xóa). Chốt sổ THÁNG TRƯỚC cho riêng lớp "E2E Lá Điểm Danh":
// 06 tạo sẵn điểm danh 3 ngày đầu tháng trước: An có mặt 3 ngày, Bình 2 ngày (+1 ngày vắng có phép), Chi không có.
// Đơn giá theo 01_schema.sql: học phí 1.500.000 + cơ sở vật chất 200.000 / tháng, tiền ăn 45.000 / ngày.
const LOP = 'E2E Lá Điểm Danh'
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })

const homNay = new Date()
const thangTruoc = new Date(homNay.getFullYear(), homNay.getMonth() - 1, 1)
const THANG = `${thangTruoc.getMonth() + 1}/${thangTruoc.getFullYear()}` // "11/2026"
const THANG_URL = `${thangTruoc.getFullYear()}-${String(thangTruoc.getMonth() + 1).padStart(2, '0')}`

test.describe('Ngày 10 - Học phí: khoản thu, chốt sổ theo lớp, phụ huynh xem hóa đơn', () => {
  test('admin thêm, sửa (ngừng áp dụng), xóa khoản thu', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await page.getByRole('menuitem', { name: /Học phí/ }).click()
    await expect(page).toHaveURL(/\/admin\/hoc-phi/)
    await page.getByRole('tab', { name: 'Khoản thu' }).click()
    await expect(dong(page, 'Tiền ăn bán trú')).toContainText('45.000 đ / ngày')

    await page.getByRole('button', { name: 'Thêm khoản thu' }).click()
    const hop = page.getByRole('dialog')
    await hop.getByRole('button', { name: 'Lưu' }).click()
    await expect(hop.getByText('Vui lòng nhập tên khoản thu')).toBeVisible()
    await hop.getByLabel('Tên khoản thu').fill('E2E Phí dã ngoại')
    await hop.getByLabel('Đơn giá').fill('250000')
    await expect(hop.getByLabel('Đơn giá')).toHaveValue('250.000')
    await hop.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, 'Đã thêm khoản thu')).toBeVisible()
    await expect(dong(page, 'E2E Phí dã ngoại')).toContainText('250.000 đ / tháng')
    await expect(dong(page, 'E2E Phí dã ngoại')).toContainText('Đang áp dụng')

    // Trùng tên
    await page.getByRole('button', { name: 'Thêm khoản thu' }).click()
    await hop.getByLabel('Tên khoản thu').fill('E2E  Phí dã ngoại')
    await hop.getByLabel('Đơn giá').fill('1000')
    await hop.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, "Khoản thu 'E2E Phí dã ngoại' đã có")).toBeVisible()
    await hop.getByRole('button', { name: 'Hủy' }).click()
    await expect(hop).toBeHidden()

    // Sửa: đổi sang theo ngày ăn, ngừng áp dụng
    await page.getByRole('button', { name: 'Sửa E2E Phí dã ngoại' }).click()
    await hop.getByText('Theo ngày ăn', { exact: true }).click()
    await hop.getByLabel('Đơn giá').fill('30000')
    await hop.getByRole('switch').click()
    await chupAnh(page, '35-admin-sua-khoan-thu')
    await hop.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, 'Đã lưu khoản thu')).toBeVisible()
    await expect(dong(page, 'E2E Phí dã ngoại')).toContainText('30.000 đ / ngày')
    await expect(dong(page, 'E2E Phí dã ngoại')).toContainText('Ngừng áp dụng')

    await page.getByRole('button', { name: 'Xóa E2E Phí dã ngoại' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa' }).click()
    await expect(thongBao(page, 'Đã xóa khoản thu "E2E Phí dã ngoại"')).toBeVisible()
    await expect(dong(page, 'E2E Phí dã ngoại')).toHaveCount(0)
  })

  test('admin chốt sổ tháng trước cho 1 lớp từ điểm danh; phụ huynh nhận thông báo và xem hóa đơn', async ({ page, browser }) => {
    // --- Phụ huynh mở tab Học phí trước: chưa có hóa đơn
    const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
    const ph = await ctx.newPage()
    await dangNhapVao(ph, 'e2eph01')
    await ph.locator('.parent-tabbar').getByRole('link', { name: 'Học phí' }).click()
    await expect(ph).toHaveURL(/\/phu-huynh\/hoc-phi/)
    await expect(ph.getByText('Chưa có hóa đơn học phí nào')).toBeVisible()
    await expect(ph.getByRole('button', { name: 'Thông báo' })).toHaveAttribute('data-ket-noi', 'da-ket-noi')

    // --- Admin: tháng trước, lọc lớp E2E bằng cách bấm tên lớp trong bảng tổng hợp
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await page.goto(`/admin/hoc-phi?thang=${THANG_URL}`)
    await page.locator('.bang-tong-hop-lop').getByRole('button', { name: LOP }).click()
    await expect(page).toHaveURL(/lop=\d+/)
    await expect(page.getByText(`Chưa chốt sổ tháng ${THANG} cho lớp ${LOP}`)).toBeVisible()

    await page.getByRole('button', { name: `Chốt sổ tháng ${THANG}` }).click()
    const hop = page.getByRole('dialog')
    await expect(hop.getByLabel(`Lớp ${LOP}`)).toBeChecked()
    await expect(hop.locator('.ds-khoan-thu-chot li')).toHaveCount(3)
    await chupAnh(page, '36-admin-chot-so')
    await hop.getByRole('button', { name: 'Chốt sổ' }).click()
    await expect(thongBao(page, `Đã chốt sổ tháng ${THANG} cho 1 lớp: 2 hóa đơn mới`)).toBeVisible()
    await expect(thongBao(page, '1 trẻ chưa có ngày điểm danh')).toBeVisible()
    await expect(hop).toBeHidden()

    const an = dong(page, 'E2E Trần An')
    await expect(an).toContainText('1.835.000 đ')
    await expect(an).toContainText('Chưa thanh toán')
    await expect(dong(page, 'E2E Lê Bình')).toContainText('1.790.000 đ')
    await expect(dong(page, 'E2E Phạm Chi')).toHaveCount(0)
    await expect(page.locator('.bang-tong-hop-lop tr.ant-table-row', { hasText: LOP })).toContainText('3.625.000 đ')
    await an.getByRole('button', { name: /Expand row|Mở rộng/ }).click()
    await expect(page.locator('.bang-chi-tiet-hd').first()).toContainText('3 ngày')
    await chupAnh(page, '37-admin-hoa-don-thang')

    // Chốt lại: không có gì đổi
    await page.getByRole('button', { name: `Chốt sổ tháng ${THANG}` }).click()
    await hop.getByRole('button', { name: 'Chốt sổ' }).click()
    await expect(thongBao(page, `cho 1 lớp: 0 hóa đơn mới`)).toBeVisible()

    // --- Phụ huynh: thông báo realtime, trang tự tải lại
    await expect(ph.locator('.ant-notification-notice', { hasText: `Học phí tháng ${THANG} của bé E2E Trần An` })).toBeVisible()
    const the = ph.locator('.the-hoa-don')
    await expect(the).toHaveCount(1)
    await expect(the).toContainText(`Tháng ${THANG}`)
    await expect(the).toContainText('3 ngày × 45.000 đ')
    await expect(ph.locator('.tong-hoc-phi')).toContainText('1.835.000 đ')
    const nutDong = ph.locator('.ant-notification-notice-close')
    await expect(async () => {
      if (await nutDong.count()) await nutDong.first().click({ timeout: 1000 })
      await expect(nutDong).toHaveCount(0, { timeout: 500 })
    }).toPass({ timeout: 10000 })
    await chupAnh(ph, '38-ph-hoc-phi')

    await ph.locator('.ant-segmented-item-label', { hasText: /^Bin$/ }).click()
    await expect(the).toContainText('2 ngày × 45.000 đ')
    await expect(ph.locator('.tong-hoc-phi')).toContainText('1.790.000 đ')
    await ph.locator('.ant-segmented-item-label', { hasText: /^Chi$/ }).click()
    await expect(ph.getByText('Chưa có hóa đơn học phí nào')).toBeVisible()
    await ctx.close()
  })
})
