import { chupAnh, dangNhapVao, expect, test } from './fixtures'

// Dùng hóa đơn THÁNG TRƯỚC của lớp "E2E Lá Điểm Danh" (06 có điểm danh 3 ngày đầu tháng trước):
// An 1.835.000 đ (chuyển khoản + biên lai), Bình 1.790.000 đ (tiền mặt). Spec tự chốt sổ nếu ngày 10 chưa chạy.
// Ảnh VietQR (img.vietqr.io) được giả lập bằng page.route: test không cần mạng.
const LOP = 'E2E Lá Điểm Danh'
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })

const homNay = new Date()
const thangTruoc = new Date(homNay.getFullYear(), homNay.getMonth() - 1, 1)
const THANG = `${thangTruoc.getMonth() + 1}/${thangTruoc.getFullYear()}`
const THANG_URL = `${thangTruoc.getFullYear()}-${String(thangTruoc.getMonth() + 1).padStart(2, '0')}`

/** Ảnh PNG vẽ bằng canvas trong trình duyệt (ảnh thật để máy chủ kiểm tra magic bytes). */
async function taoAnh(page, ten, chu, rong = 300, cao = 420) {
  const b64 = await page.evaluate(([c, w, h]) => {
    const cv = document.createElement('canvas')
    cv.width = w
    cv.height = h
    const g = cv.getContext('2d')
    g.fillStyle = '#ffffff'
    g.fillRect(0, 0, w, h)
    g.fillStyle = '#1f7a5c'
    g.fillRect(0, 0, w, 56)
    g.fillStyle = '#222'
    g.font = 'bold 22px sans-serif'
    g.fillText(c, 20, 110)
    g.strokeStyle = '#222'
    for (let x = 20; x < w - 20; x += 16) for (let y = 140; y < h - 20; y += 16) if ((x * 7 + y * 3) % 5 < 2) g.strokeRect(x, y, 12, 12)
    return cv.toDataURL('image/png').split(',')[1]
  }, [chu, rong, cao])
  return { name: ten, mimeType: 'image/png', buffer: Buffer.from(b64, 'base64') }
}

/** Giả lập ảnh mã VietQR: một ô vuông kiểu QR vẽ sẵn. */
async function giaLapVietQr(page) {
  const anh = await taoAnh(page, 'qr.png', 'VietQR', 260, 260)
  await page.route('https://img.vietqr.io/**', (route) => route.fulfill({ status: 200, contentType: 'image/png', body: anh.buffer }))
}

/** Admin chốt sổ tháng trước cho lớp E2E (chốt lại không đổi hóa đơn đã có giao dịch). */
async function chotSoLopE2e(page) {
  await page.goto(`/admin/hoc-phi?thang=${THANG_URL}`)
  await page.locator('.bang-tong-hop-lop').getByRole('button', { name: LOP }).click()
  await expect(page).toHaveURL(/lop=\d+/)
  await expect(page.locator('.bang-tong-hop-lop .dong-dang-chon')).toContainText(LOP)
  const hop = page.getByRole('dialog')
  // Nút bị khóa trong lúc bảng đang tải lại theo lớp: bấm lại tới khi hộp thoại mở
  await expect(async () => {
    await page.getByRole('button', { name: `Chốt sổ tháng ${THANG}` }).click({ timeout: 2000 })
    await expect(hop).toBeVisible({ timeout: 1000 })
  }).toPass({ timeout: 10000 })
  // Bắt buộc phạm vi 1 lớp: chốt "tất cả lớp" sẽ lập hóa đơn cho lớp demo
  await expect(hop.getByLabel(`Lớp ${LOP}`)).toBeChecked()
  await hop.getByRole('button', { name: 'Chốt sổ' }).click()
  await expect(hop).toBeHidden()
  await expect(dong(page, 'E2E Trần An')).toContainText('1.835.000 đ')
}

async function dongThongBaoNoi(page) {
  const nutDong = page.locator('.ant-notification-notice-close')
  await expect(async () => {
    if (await nutDong.count()) await nutDong.first().click({ timeout: 1000 })
    await expect(nutDong).toHaveCount(0, { timeout: 500 })
  }).toPass({ timeout: 10000 })
}

test.describe('Ngày 11 - Thanh toán: VietQR, biên lai, duyệt / từ chối, tiền mặt, biên lai PDF, nhắc hạn', () => {
  test('phụ huynh gửi biên lai -> admin từ chối có lý do -> gửi lại -> admin xác nhận -> tải biên lai PDF', async ({ page, browser }) => {
    test.setTimeout(90_000)
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await chotSoLopE2e(page)

    // --- Phụ huynh: mở hóa đơn của An, thấy mã VietQR và nội dung chuyển khoản
    const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
    const ph = await ctx.newPage()
    await giaLapVietQr(ph)
    await dangNhapVao(ph, 'e2eph01')
    await ph.locator('.parent-tabbar').getByRole('link', { name: 'Học phí' }).click()
    await expect(ph.getByRole('button', { name: 'Thông báo' })).toHaveAttribute('data-ket-noi', 'da-ket-noi')
    await ph.locator('.the-hoa-don').getByRole('button', { name: 'Thanh toán' }).click()
    await expect(ph).toHaveURL(/hd=\d+/)
    const ngan = ph.locator('.drawer-thanh-toan')
    await expect(ngan.locator('.tt-tong')).toContainText('1.835.000 đ')
    const qr = ngan.getByRole('img', { name: `Mã VietQR học phí tháng ${THANG}` })
    await expect(qr).toBeVisible()
    const src = await qr.getAttribute('src')
    expect(src).toMatch(/^https:\/\/img\.vietqr\.io\/image\/.+\.png\?amount=1835000&addInfo=HP\d+%20/)
    await expect(ngan.locator('.tt-dong', { hasText: 'Nội dung' })).toContainText(new RegExp(`HP\\d+ \\w+ T${thangTruoc.getMonth() + 1} ${thangTruoc.getFullYear()}`))
    await expect(qr).toHaveJSProperty('complete', true)
    await chupAnh(ph, '39-ph-vietqr')

    // Gửi khi chưa chọn ảnh
    await ngan.getByRole('button', { name: 'Gửi biên lai' }).click()
    await expect(thongBao(ph, 'Vui lòng chọn ảnh biên lai chuyển khoản')).toBeVisible()
    await ngan.locator('input[type=file]').setInputFiles(await taoAnh(ph, 'bien-lai-1.png', 'Chuyen khoan 1'))
    await ngan.getByLabel('Ghi chú biên lai').fill('Chuyển từ tài khoản của bố')
    await ngan.getByRole('button', { name: 'Gửi biên lai' }).click()
    await expect(thongBao(ph, 'Đã gửi biên lai, nhà trường sẽ xác nhận sớm')).toBeVisible()
    await expect(ngan.getByText('Nhà trường đang đối chiếu biên lai')).toBeVisible()
    await expect(ngan.getByRole('button', { name: 'Gửi biên lai' })).toHaveCount(0)
    await expect(ngan.locator('.tt-giao-dich')).toContainText('Chờ xác nhận')

    // --- Admin: thông báo realtime + badge, hàng đợi duyệt
    await expect(page.locator('.ant-notification-notice', { hasText: 'Biên lai học phí chờ xác nhận: E2E Trần An' })).toBeVisible()
    await dongThongBaoNoi(page)
    await expect(dong(page, 'E2E Trần An')).toContainText('Chờ xác nhận')
    await dong(page, 'E2E Trần An').getByRole('button', { name: 'Duyệt biên lai' }).click()
    await expect(page.getByRole('tab', { name: /Duyệt thanh toán/ })).toHaveAttribute('aria-selected', 'true')
    await expect(page.getByRole('tab', { name: /Duyệt thanh toán/ }).locator('.ant-badge-count')).toBeVisible()
    const hang = dong(page, 'E2E Trần An')
    await expect(hang).toContainText('1.835.000 đ')
    await expect(hang).toContainText(/HP\d+ \w+ T\d+ \d{4}/)
    await expect(hang.getByRole('img', { name: 'Biên lai của E2E Trần An' })).toBeVisible()
    await chupAnh(page, '40-admin-duyet-thanh-toan')

    // Từ chối: lý do bắt buộc, chọn lý do nhanh
    await page.getByRole('button', { name: 'Từ chối biên lai của E2E Trần An' }).click()
    const hop = page.getByRole('dialog')
    await hop.getByRole('button', { name: 'Từ chối biên lai' }).click()
    await expect(hop.getByText('Vui lòng nhập lý do từ chối')).toBeVisible()
    await hop.locator('.ly-do-nhanh').getByText('Ảnh mờ, không đọc được').click()
    await expect(hop.getByLabel('Lý do (gửi cho phụ huynh)')).toHaveValue('Ảnh mờ, không đọc được')
    await hop.getByRole('button', { name: 'Từ chối biên lai' }).click()
    await expect(thongBao(page, 'Đã từ chối biên lai của E2E Trần An')).toBeVisible()
    await expect(hop).toBeHidden()
    await expect(dong(page, 'E2E Trần An')).toHaveCount(0)

    // --- Phụ huynh: thông báo + lý do, gửi lại
    await expect(ph.locator('.ant-notification-notice', { hasText: `Biên lai học phí tháng ${THANG} của bé E2E Trần An chưa được xác nhận` })).toBeVisible()
    await expect(ngan.locator('.ghi-chu.tu-choi')).toContainText('Từ chối: Ảnh mờ, không đọc được')
    await expect(ngan.locator('.tt-tong')).toContainText('Chưa thanh toán')
    await dongThongBaoNoi(ph)
    await chupAnh(ph, '41-ph-bien-lai-bi-tu-choi')
    await ngan.locator('input[type=file]').setInputFiles(await taoAnh(ph, 'bien-lai-2.png', 'Chuyen khoan 2'))
    await ngan.getByRole('button', { name: 'Gửi biên lai' }).click()
    await expect(thongBao(ph, 'Đã gửi biên lai, nhà trường sẽ xác nhận sớm')).toBeVisible()

    // --- Admin xác nhận
    await expect(dong(page, 'E2E Trần An')).toBeVisible()
    await page.getByRole('button', { name: 'Xác nhận biên lai của E2E Trần An' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xác nhận' }).click()
    await expect(thongBao(page, `Đã xác nhận học phí tháng ${THANG} của E2E Trần An`)).toBeVisible()
    await expect(dong(page, 'E2E Trần An')).toHaveCount(0)

    // --- Phụ huynh: đã thanh toán, tải biên lai PDF
    await expect(ph.locator('.ant-notification-notice', { hasText: `Đã nhận học phí tháng ${THANG} của bé E2E Trần An` })).toBeVisible()
    await expect(ngan.locator('.tt-tong')).toContainText('Đã thanh toán')
    await expect(ngan.getByRole('img', { name: /Mã VietQR/ })).toHaveCount(0)
    await expect(ngan.locator('.tt-giao-dich')).toHaveCount(2)
    await dongThongBaoNoi(ph)
    const [taiVe] = await Promise.all([ph.waitForEvent('download'), ngan.getByRole('button', { name: 'Tải biên lai (PDF)' }).click()])
    expect(taiVe.suggestedFilename()).toBe(`bien-lai-hoc-phi-${thangTruoc.getMonth() + 1}-${thangTruoc.getFullYear()}.pdf`)
    const duongDan = await taiVe.path()
    const fs = await import('node:fs')
    expect(fs.readFileSync(duongDan).subarray(0, 5).toString()).toBe('%PDF-')
    await chupAnh(ph, '42-ph-da-thanh-toan')
    await ctx.close()
  })

  test('admin thu tiền mặt, xem lịch sử giao dịch, tải biên lai, gửi nhắc hạn', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await chotSoLopE2e(page)

    const binh = dong(page, 'E2E Lê Bình')
    await expect(binh).toContainText('Chưa thanh toán')
    await page.getByRole('button', { name: 'Thu tiền mặt E2E Lê Bình' }).click()
    const hop = page.getByRole('dialog')
    await hop.getByLabel('Ghi chú (in trên biên lai)').fill('Mẹ bé nộp tại văn phòng')
    await hop.getByRole('button', { name: 'Xác nhận đã thu 1.790.000 đ' }).click()
    await expect(thongBao(page, 'Đã thu 1.790.000 đ tiền mặt của E2E Lê Bình')).toBeVisible()
    await expect(hop).toBeHidden()
    await expect(binh).toContainText('Đã thanh toán')

    await binh.getByRole('button', { name: /Expand row|Mở rộng/ }).click()
    const lichSu = page.locator('.lich-su-gd').first()
    await expect(lichSu).toContainText('Tiền mặt · 1.790.000 đ')
    await expect(lichSu).toContainText('admin xử lý')
    await expect(lichSu).toContainText('Mẹ bé nộp tại văn phòng')
    await chupAnh(page, '43-admin-thu-tien-mat')

    const [taiVe] = await Promise.all([page.waitForEvent('download'), page.getByRole('button', { name: 'Tải biên lai E2E Lê Bình' }).click()])
    expect(taiVe.suggestedFilename()).toMatch(/^bien-lai-HD\d+\.pdf$/)

    // Nhắc hạn thủ công (hóa đơn E2E còn xa hạn nên số thư tùy dữ liệu: chỉ kiểm tra có phản hồi)
    await page.getByRole('button', { name: 'Gửi nhắc hạn' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Gửi' }).click()
    await expect(thongBao(page, /thông báo nhắc hạn|Không có hóa đơn nào cần nhắc hôm nay/)).toBeVisible()
  })
})
