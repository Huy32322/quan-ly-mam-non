import { chupAnh, dangNhapVao, expect, test } from './fixtures'

// Giáo viên dùng tablet / laptop nhỏ; phụ huynh mở trên điện thoại (trình duyệt riêng, tài khoản riêng)
test.use({ viewport: { width: 1024, height: 768 } })

// Dữ liệu từ database/06_du_lieu_e2e.sql: e2egvdd chủ nhiệm "E2E Lá Điểm Danh", e2eph01 là phụ huynh 3 trẻ E2E
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })
const chuong = (page) => page.getByRole('button', { name: 'Thông báo' })
const soTrenChuong = (page) => chuong(page).locator('.ant-badge-count')

/** Trang mở trong context mới không có fixture loiTrang: tự gom lỗi JS / console.error. */
function theoDoiLoi(page) {
  const loi = []
  page.on('pageerror', (err) => loi.push(`pageerror: ${err.message}`))
  page.on('console', (msg) => {
    if (msg.type() === 'error' && !/Failed to load resource.*status of 4\d\d/.test(msg.text())) {
      loi.push(`console.error: ${msg.text()}`)
    }
  })
  return loi
}

/** Đặt trạng thái cho 1 trẻ ở màn điểm danh hôm nay và lưu (không đổi gì thì nút Lưu bị khóa => bỏ qua). */
async function datTrangThai(page, tenTre, nhan) {
  await dong(page, tenTre).getByText(nhan, { exact: true }).click()
  const nutLuu = page.getByRole('button', { name: 'Lưu điểm danh' })
  if (await nutLuu.isEnabled()) {
    await nutLuu.click()
    await expect(page.locator('.ant-message-notice', { hasText: /Đã lưu điểm danh/ })).toBeVisible()
    await expect(nutLuu).toBeDisabled()
  }
}

test.describe('Ngày 6 - Thông báo realtime', () => {
  test('cô điểm danh -> phụ huynh nhận ngay: toast, chuông, thẻ con cập nhật; đọc thông báo', async ({ page, browser }) => {
    // --- Giáo viên mở màn điểm danh, đưa "E2E Phạm Chi" về "Không phép" (nếu test trước đã đổi)
    await dangNhapVao(page, 'e2egvdd')
    await page.getByRole('menuitem', { name: /Điểm danh/ }).click()
    await expect(dong(page, 'E2E Phạm Chi')).toBeVisible()
    await datTrangThai(page, 'E2E Phạm Chi', 'Không phép')

    // --- Phụ huynh đăng nhập trên điện thoại, đọc hết thông báo cũ
    const ctxPh = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
    const ph = await ctxPh.newPage()
    const loiPh = theoDoiLoi(ph)
    await dangNhapVao(ph, 'e2eph01')
    await expect(ph).toHaveURL(/\/phu-huynh\/trang-chu/)
    const theChi = ph.locator('.the-con', { hasText: 'E2E Phạm Chi' })
    await expect(theChi).toContainText('Vắng mặt')
    await expect(ph.locator('.the-con')).toHaveCount(3)
    await expect(ph.locator('.the-con', { hasText: 'E2E Trần An' })).toContainText('Dị ứng: E2E dị ứng tôm')

    await chuong(ph).click()
    await expect(ph).toHaveURL(/\/phu-huynh\/thong-bao/)
    // (Chạy cả bộ thì ngày 5 đã tạo sẵn thông báo; chạy riêng thì có thư "vắng mặt" vừa tạo ở trên)
    await expect(ph.locator('.muc-thong-bao').first()).toBeVisible()
    const docTatCa = ph.getByRole('button', { name: 'Đọc tất cả' })
    await docTatCa.click()
    await expect(docTatCa).toBeDisabled()
    await expect(ph.locator('.muc-thong-bao.chua-doc')).toHaveCount(0)
    await expect(soTrenChuong(ph)).toHaveCount(0)
    await ph.getByRole('link', { name: 'Trang chủ' }).click()
    await expect(chuong(ph)).toHaveAttribute('data-ket-noi', 'da-ket-noi')

    // --- Cô đổi sang "Có mặt": phụ huynh thấy ngay, không cần tải lại trang
    await datTrangThai(page, 'E2E Phạm Chi', 'Có mặt')
    await expect(ph.locator('.ant-notification-notice', { hasText: 'E2E Phạm Chi đã đến lớp' })).toBeVisible()
    await expect(soTrenChuong(ph)).toHaveAttribute('title', '1')
    await expect(theChi).toContainText(/Đã đến lớp lúc \d{2}:\d{2}/)
    await expect(theChi.locator('.thong-ke-thang')).toContainText('ngày đi học')
    await expect(ph.locator('.khung-thong-bao .muc-thong-bao.chua-doc').first()).toContainText('E2E Phạm Chi đã đến lớp')
    await chupAnh(ph, '17-ph-trang-chu-realtime')

    // --- Mở thông báo, bấm đọc: chuông về 0
    await chuong(ph).click()
    const moiNhat = ph.locator('.muc-thong-bao').first()
    await expect(moiNhat).toHaveClass(/chua-doc/)
    await expect(moiNhat).toContainText('Bé E2E Phạm Chi đã đến lớp E2E Lá Điểm Danh lúc')
    await chupAnh(ph, '18-ph-thong-bao')
    await moiNhat.click()
    await expect(moiNhat).not.toHaveClass(/chua-doc/)
    await expect(soTrenChuong(ph)).toHaveCount(0)

    // --- Chuông của giáo viên: hộp thư nhanh (giáo viên E2E chưa có thông báo)
    await chuong(page).click()
    await expect(page.locator('.hop-thu-nhanh')).toContainText('Chưa có thông báo')
    await chupAnh(page, '19-gv-chuong-thong-bao')

    await ctxPh.close()
    expect(loiPh, 'Trang phụ huynh không được có lỗi JavaScript / console.error').toEqual([])
  })

  test('phụ huynh không mở được hộp thư khi chưa đăng nhập; admin có chuông trên thanh đầu trang', async ({ page }) => {
    await page.goto('/phu-huynh/thong-bao')
    await expect(page).toHaveURL(/\/dang-nhap/)
    await dangNhapVao(page, 'admin')
    await expect(chuong(page)).toHaveAttribute('data-ket-noi', 'da-ket-noi')
    await chuong(page).click()
    await expect(page.locator('.hop-thu-nhanh')).toContainText('Thông báo')
  })
})
