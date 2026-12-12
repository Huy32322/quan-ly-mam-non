import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { chonOption, chupAnh, dangNhap, dangNhapVao, expect, test } from './fixtures'

// Thông báo theo phạm vi chỉ gửi cho lớp "E2E Lá Điểm Danh" (1 phụ huynh e2eph01 + 1 giáo viên e2egvdd), không gửi toàn trường.
// Tin trang chủ test có tiêu đề "E2E ..." (05_don_du_lieu_e2e.sql xóa).
// Quên mật khẩu: backend chưa cấu hình SMTP nên email được ghi ra thư mục hộp thư dev; test đọc mã OTP từ đó
// (E2E_HOP_THU do scripts/kiem-tra.ps1 đặt, mặc định backend/hop-thu-dev của backend chạy bằng mvnw ở thư mục backend).
const LOP = 'E2E Lá Điểm Danh'
const HOP_THU = process.env.E2E_HOP_THU
  || path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../../backend/hop-thu-dev')
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })

/** Mã OTP trong email mới nhất gửi tới `den` sau thời điểm `tuLuc` (ms). */
function maOtpMoiNhat(den, tuLuc) {
  if (!fs.existsSync(HOP_THU)) return null
  const thu = fs.readdirSync(HOP_THU)
    .map((ten) => path.join(HOP_THU, ten))
    .filter((p) => fs.statSync(p).mtimeMs >= tuLuc)
    .sort()
    .reverse()
    .map((p) => fs.readFileSync(p, 'utf8'))
    .find((t) => t.includes(`\nTo: ${den}\n`))
  return thu?.match(/Subject: .*?(\d{6})/)?.[1] ?? null
}

/** Ảnh PNG vẽ bằng canvas trong trình duyệt (ảnh thật để máy chủ kiểm tra magic bytes). */
async function taoAnh(page) {
  const b64 = await page.evaluate(() => {
    const c = document.createElement('canvas')
    c.width = 200
    c.height = 200
    const g = c.getContext('2d')
    g.fillStyle = '#f5b841'
    g.fillRect(0, 0, 200, 200)
    g.fillStyle = '#1f7a5c'
    g.beginPath()
    g.arc(100, 100, 60, 0, Math.PI * 2)
    g.fill()
    return c.toDataURL('image/png').split(',')[1]
  })
  return { name: 'avatar.png', mimeType: 'image/png', buffer: Buffer.from(b64, 'base64') }
}

test.describe('Ngày 12 - Thông báo theo phạm vi, tin trang chủ, hồ sơ cá nhân, quên mật khẩu', () => {
  test('admin gửi thông báo cho lớp (phụ huynh + giáo viên) -> phụ huynh nhận realtime -> lịch sử thấy đã đọc', async ({ page, browser }) => {
    const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
    const ph = await ctx.newPage()
    await dangNhapVao(ph, 'e2eph01')
    await expect(ph.getByRole('button', { name: 'Thông báo' })).toHaveAttribute('data-ket-noi', 'da-ket-noi')

    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await page.getByRole('menuitem', { name: /Tin tức & Thông báo/ }).click()
    await expect(page).toHaveURL(/\/admin\/thong-bao/)
    await expect(page.locator('.so-nguoi-nhan')).toContainText(/Sẽ gửi tới \d+ người \(toàn trường\)/)

    await page.getByLabel('Phụ huynh và giáo viên').check()
    await page.getByLabel('Theo lớp').check()
    await expect(page.locator('.so-nguoi-nhan')).toHaveText('Chọn phạm vi để xem số người nhận')
    await expect(page.getByRole('button', { name: 'Gửi thông báo' })).toBeDisabled()
    await chonOption(page, page.getByLabel('Lớp', { exact: true }), LOP)
    await expect(page.locator('.so-nguoi-nhan')).toHaveText(`Sẽ gửi tới 2 người (lớp ${LOP})`)

    await page.getByLabel('Tiêu đề').fill('E2E Họp phụ huynh cuối học kỳ I')
    await page.getByLabel('Nội dung').fill('Kính mời phụ huynh dự họp lúc 17h thứ Sáu.\nĐịa điểm: phòng lớp.')
    await expect(page.locator('.khung-xem-truoc')).toContainText('E2E Họp phụ huynh cuối học kỳ I')
    await chupAnh(page, '44-admin-gui-thong-bao')
    await page.getByRole('button', { name: 'Gửi thông báo' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Gửi' }).click()
    await expect(thongBao(page, 'Đã gửi thông báo tới 2 người')).toBeVisible()

    // Chuyển sang lịch sử: đợt vừa gửi đứng đầu
    await expect(page.getByRole('tab', { name: 'Lịch sử gửi' })).toHaveAttribute('aria-selected', 'true')
    const dot = dong(page, 'E2E Họp phụ huynh cuối học kỳ I')
    await expect(dot).toContainText(`Lớp ${LOP}`)
    await expect(dot).toContainText('1 phụ huynh · 1 giáo viên')
    await expect(dot).toContainText('0/2')

    // Phụ huynh: thông báo realtime, mở hộp thư và đọc
    await expect(ph.locator('.ant-notification-notice', { hasText: 'E2E Họp phụ huynh cuối học kỳ I' })).toBeVisible()
    await ph.goto('/phu-huynh/thong-bao')
    await ph.locator('.muc-thong-bao', { hasText: 'E2E Họp phụ huynh cuối học kỳ I' }).click()
    await expect(ph.locator('.muc-thong-bao', { hasText: 'E2E Họp phụ huynh cuối học kỳ I' })).not.toHaveClass(/chua-doc/)
    await ctx.close()

    await page.getByRole('button', { name: 'Tải lại' }).click()
    await expect(dot).toContainText('1/2')
    await page.locator('.ant-segmented-item-label', { hasText: 'Học phí' }).click()
    await expect(dong(page, 'E2E Họp phụ huynh cuối học kỳ I')).toHaveCount(0)
    await page.locator('.ant-segmented-item-label', { hasText: 'Nội bộ' }).click()
    await expect(dot).toBeVisible()
    await chupAnh(page, '45-admin-lich-su-gui')
  })

  test('admin đăng, sửa, xóa tin trang chủ; khách xem trên trang chủ và trang chi tiết', async ({ page, browser }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/thong-bao?tab=tin-tuc')
    await page.getByRole('button', { name: 'Đăng tin mới' }).click()
    const hop = page.getByRole('dialog')
    await hop.getByRole('button', { name: 'Đăng tin' }).click()
    await expect(hop.getByText('Vui lòng nhập tiêu đề')).toBeVisible()
    await hop.getByLabel('Tiêu đề').fill('E2E Vui Tết Trung thu cùng bé')
    await hop.getByLabel('Nội dung').fill('Chương trình rước đèn, phá cỗ cho các bé.\n\nThời gian: 16h thứ Sáu tuần này.')
    await hop.getByRole('button', { name: 'Đăng tin' }).click()
    await expect(thongBao(page, 'Đã đăng tin lên trang chủ')).toBeVisible()
    await expect(hop).toBeHidden()
    await expect(dong(page, 'E2E Vui Tết Trung thu cùng bé')).toBeVisible()

    // Khách (chưa đăng nhập): trang chủ -> chi tiết
    const khachCtx = await browser.newContext({ viewport: { width: 1440, height: 900 }, locale: 'vi-VN' })
    const khach = await khachCtx.newPage()
    await khach.goto('/')
    await khach.locator('.wa-the-tin', { hasText: 'E2E Vui Tết Trung thu cùng bé' }).click()
    await expect(khach).toHaveURL(/\/tin-tuc\/\d+$/)
    await expect(khach.getByRole('heading', { name: 'E2E Vui Tết Trung thu cùng bé' })).toBeVisible()
    await expect(khach.locator('.tin-chi-tiet .noi-dung')).toContainText('Thời gian: 16h thứ Sáu tuần này.')
    await chupAnh(khach, '46-khach-chi-tiet-tin')
    const urlTin = khach.url()

    // Sửa rồi xóa
    await page.getByRole('button', { name: 'Sửa tin E2E Vui Tết Trung thu cùng bé' }).click()
    await hop.getByLabel('Tiêu đề').fill('E2E Vui Tết Trung thu cùng bé (dời sang thứ Bảy)')
    await hop.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, 'Đã lưu tin')).toBeVisible()
    await khach.reload()
    await expect(khach.getByRole('heading', { name: 'E2E Vui Tết Trung thu cùng bé (dời sang thứ Bảy)' })).toBeVisible()

    await page.getByRole('button', { name: 'Xóa tin E2E Vui Tết Trung thu cùng bé (dời sang thứ Bảy)' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa' }).click()
    await expect(thongBao(page, 'Đã xóa tin')).toBeVisible()
    await expect(dong(page, 'E2E Vui Tết Trung thu cùng bé')).toHaveCount(0)
    await khach.goto(urlTin)
    await expect(khach.getByText('Không tìm thấy tin', { exact: true })).toBeVisible()
    await khachCtx.close()
  })

  test('phụ huynh sửa hồ sơ, đổi ảnh, đổi mật khẩu; quên mật khẩu bằng mã OTP email', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await dangNhapVao(page, 'e2eph01')
    await page.locator('.parent-tabbar').getByRole('link', { name: 'Tôi' }).click()
    await expect(page).toHaveURL(/\/phu-huynh\/tai-khoan/)
    await expect(page.locator('.ho-so-dau')).toContainText('E2E Phụ Huynh')
    await expect(page.locator('.ho-so-dau')).toContainText('e2eph01')

    // Email + địa chỉ
    await page.getByLabel('Email').fill('sai-email')
    await page.getByRole('button', { name: 'Lưu thông tin' }).click()
    await expect(page.getByText('Email không hợp lệ')).toBeVisible()
    await page.getByLabel('Email').fill('e2eph01@example.com')
    await page.getByLabel('Địa chỉ').fill('2 Đường Kiểm Thử, TP.HCM')
    await page.getByRole('button', { name: 'Lưu thông tin' }).click()
    await expect(thongBao(page, 'Đã lưu thông tin')).toBeVisible()

    // Ảnh đại diện
    await page.locator('.ho-so-dau input[type=file]').setInputFiles(await taoAnh(page))
    await expect(thongBao(page, 'Đã đổi ảnh đại diện')).toBeVisible()
    await expect(page.locator('.ho-so-dau .ant-avatar img')).toHaveAttribute('src', /anh-dai-dien/)

    // Đổi mật khẩu: sai mật khẩu hiện tại, nhập lại không khớp, rồi thành công (phiên vẫn giữ)
    await page.getByLabel('Mật khẩu hiện tại').fill('sai-mat-khau')
    await page.getByLabel('Mật khẩu mới', { exact: true }).fill('E2eMoi@123')
    await page.getByLabel('Nhập lại mật khẩu mới').fill('E2eMoi@12')
    await page.getByRole('button', { name: 'Đổi mật khẩu' }).click()
    await expect(page.getByText('Mật khẩu nhập lại không khớp')).toBeVisible()
    await page.getByLabel('Nhập lại mật khẩu mới').fill('E2eMoi@123')
    await page.getByRole('button', { name: 'Đổi mật khẩu' }).click()
    await expect(page.getByText('Mật khẩu hiện tại không đúng')).toBeVisible()
    await page.getByLabel('Mật khẩu hiện tại').fill('123456')
    await page.getByRole('button', { name: 'Đổi mật khẩu' }).click()
    await expect(thongBao(page, 'Đã đổi mật khẩu')).toBeVisible()
    await chupAnh(page, '47-ph-ho-so-ca-nhan')
    await page.reload() // làm mới phiên bằng cookie mới: vẫn đăng nhập
    await expect(page.locator('.ho-so-dau')).toContainText('E2E Phụ Huynh')

    // Đăng xuất -> quên mật khẩu bằng email
    await page.getByRole('button', { name: 'Đăng xuất' }).click()
    await expect(page).toHaveURL(/\/dang-nhap$/)
    await page.getByRole('link', { name: 'Quên mật khẩu?' }).click()
    await expect(page).toHaveURL(/\/quen-mat-khau$/)
    const tuLuc = Date.now() - 1000
    await page.getByLabel('Tên đăng nhập, số điện thoại hoặc email').fill('e2eph01@example.com')
    await page.getByRole('button', { name: 'Gửi mã xác nhận' }).click()
    await expect(page.getByText('mã 6 số đã được gửi tới email đó')).toBeVisible()
    await expect(page.getByRole('button', { name: /Gửi lại mã sau \d+ giây/ })).toBeDisabled()

    let ma = null
    await expect.poll(() => (ma = maOtpMoiNhat('e2eph01@example.com', tuLuc)), { timeout: 10000 }).toMatch(/^\d{6}$/)
    const sai = ma === '000000' ? '111111' : '000000'
    await page.getByLabel('Mã xác nhận').fill(sai)
    await page.getByLabel('Mật khẩu mới', { exact: true }).fill('123456')
    await page.getByLabel('Nhập lại mật khẩu mới').fill('123456')
    await page.getByRole('button', { name: 'Đặt lại mật khẩu' }).click()
    // Lỗi nằm ngay dưới ô mã (không phải thông báo chung)
    await expect(page.locator('.ant-form-item', { hasText: 'Mã xác nhận' }).locator('.ant-form-item-explain'))
      .toHaveText('Mã xác nhận không đúng hoặc đã hết hạn')
    await page.getByLabel('Mã xác nhận').fill(ma)
    await chupAnh(page, '48-quen-mat-khau-nhap-ma')
    await page.getByRole('button', { name: 'Đặt lại mật khẩu' }).click()
    await expect(page.getByText('Đã đặt lại mật khẩu')).toBeVisible()

    await page.getByRole('button', { name: 'Đăng nhập' }).click()
    await expect(page).toHaveURL(/\/dang-nhap$/)
    await dangNhap(page, 'e2eph01', 'E2eMoi@123')
    await expect(page.getByText('Tên đăng nhập hoặc mật khẩu không đúng')).toBeVisible()
    await dangNhapVao(page, 'e2eph01', '123456')
    await expect(page).toHaveURL(/\/phu-huynh/)
  })
})
