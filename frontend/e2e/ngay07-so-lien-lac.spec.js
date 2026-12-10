import { chupAnh, dangNhapVao, expect, test } from './fixtures'

test.use({ viewport: { width: 1024, height: 768 } })

// Dữ liệu từ database/06_du_lieu_e2e.sql. Spec ngày 5/6 có thể đã điểm danh trước (Bình vắng có phép):
// test chỉ ghi sổ cho "E2E Trần An" (không bao giờ vắng) và không đếm số trẻ.
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })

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

/** Ảnh PNG 320x200 vẽ bằng canvas trong trình duyệt (ảnh thật để máy chủ kiểm tra magic bytes). */
async function taoAnh(page, ten, mau) {
  const b64 = await page.evaluate((m) => {
    const c = document.createElement('canvas')
    c.width = 320
    c.height = 200
    const g = c.getContext('2d')
    g.fillStyle = m
    g.fillRect(0, 0, 320, 200)
    g.fillStyle = '#fff'
    g.font = 'bold 48px sans-serif'
    g.fillText('E2E', 112, 118)
    return c.toDataURL('image/png').split(',')[1]
  }, mau)
  return { name: ten, mimeType: 'image/png', buffer: Buffer.from(b64, 'base64') }
}

test.describe('Ngày 7 - Sổ liên lạc 2 chiều + album ảnh', () => {
  test('cô ghi sổ + đăng ảnh -> phụ huynh xem, phản hồi -> cô thấy ngay', async ({ page, browser }) => {
    // --- Giáo viên ghi sổ cho An
    await dangNhapVao(page, 'e2egvdd')
    await page.getByRole('menuitem', { name: /Sổ liên lạc/ }).click()
    await expect(page).toHaveURL(/\/giao-vien\/so-lien-lac/)
    const an = dong(page, 'E2E Trần An')
    await expect(an).toBeVisible()

    const oAn = page.getByLabel('Ăn E2E Trần An')
    await oAn.click()
    await page.locator('.ant-select-dropdown:visible .ant-select-item-option', { hasText: 'Ăn hết suất' }).click()
    await expect(oAn).toHaveValue('Ăn hết suất')
    await page.getByLabel('Ngủ E2E Trần An').fill('Ngủ ngon, dậy sớm')
    await page.getByLabel('Nhận xét E2E Trần An').fill('E2E bé vẽ tranh rất đẹp')
    await expect(page.getByText(/\d trẻ chưa lưu/)).toBeVisible()
    await page.getByRole('button', { name: 'Điền mặc định cho trẻ chưa ghi' }).click()
    await expect(page.getByLabel('Vệ sinh E2E Trần An')).toHaveValue('Bình thường')
    await expect(page.getByLabel('Ăn E2E Trần An')).toHaveValue('Ăn hết suất') // không đè ô đã có
    await page.getByRole('button', { name: 'Lưu sổ liên lạc' }).click()
    await expect(thongBao(page, /Đã lưu sổ liên lạc \d trẻ/)).toBeVisible()
    await expect(page.getByRole('button', { name: 'Lưu sổ liên lạc' })).toBeDisabled()
    await chupAnh(page, '20-gv-so-lien-lac')

    // --- Đăng 2 ảnh, gắn cho An
    await page.getByRole('button', { name: 'Đăng ảnh hoạt động' }).click()
    const hop = page.getByRole('dialog', { name: 'Đăng ảnh hoạt động' })
    await hop.locator('input[type=file]').setInputFiles([await taoAnh(page, 've-tranh.png', '#1f7a5c'),
      await taoAnh(page, 'san-choi.png', '#e08a1e')])
    await expect(hop.locator('.ant-upload-list-item')).toHaveCount(2)
    await hop.getByRole('button', { name: 'Đăng ảnh' }).click()
    await expect(thongBao(page, 'Vui lòng chọn ít nhất 1 bé có trong ảnh')).toBeVisible()
    await hop.getByLabel('E2E Trần An').check()
    await chupAnh(page, '21-gv-dang-anh')
    await hop.getByRole('button', { name: 'Đăng ảnh' }).click()
    await expect(thongBao(page, 'Đã đăng 2 ảnh cho 1 bé')).toBeVisible()
    await expect(hop).toBeHidden()
    await expect(page.getByRole('button', { name: 'Ảnh của E2E Trần An' })).toContainText('2')

    // --- Phụ huynh xem trên điện thoại, phản hồi
    const ctxPh = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
    const ph = await ctxPh.newPage()
    const loiPh = theoDoiLoi(ph)
    await dangNhapVao(ph, 'e2eph01')
    await ph.getByRole('link', { name: 'Sổ LL' }).click()
    await expect(ph).toHaveURL(/\/phu-huynh\/so-lien-lac/)
    await expect(ph.getByRole('radio', { name: 'Su' })).toBeChecked() // con lớn nhất: E2E Trần An (Su)
    const homNay = ph.locator('.the-so-lien-lac').first()
    await expect(homNay).toContainText('Ăn hết suất')
    await expect(homNay).toContainText('Ngủ ngon, dậy sớm')
    await expect(homNay).toContainText('E2E bé vẽ tranh rất đẹp')
    await expect(homNay.locator('img')).toHaveCount(2)
    await homNay.getByRole('textbox').fill('E2E cảm ơn cô, tối nay bé kể chuyện vẽ tranh')
    await homNay.getByRole('button', { name: 'Gửi' }).click()
    await expect(ph.locator('.ant-message-notice', { hasText: 'Đã gửi phản hồi cho cô' })).toBeVisible()
    await expect(homNay).toContainText('Bạn phản hồi: E2E cảm ơn cô')
    await chupAnh(ph, '22-ph-so-lien-lac')

    await ph.getByText('Album ảnh').click()
    await expect(ph.locator('.album-ngay img')).toHaveCount(2)
    await chupAnh(ph, '23-ph-album')

    // --- Cô nhận thông báo và thấy phản hồi ngay trên bảng (không tải lại trang)
    await expect(page.locator('.ant-notification-notice', { hasText: 'Phụ huynh E2E Trần An phản hồi' })).toBeVisible()
    await expect(an.locator('.phan-hoi-ph')).toContainText('E2E cảm ơn cô')

    // --- Gỡ 1 ảnh khỏi album của An
    await page.getByRole('button', { name: 'Ảnh của E2E Trần An' }).click()
    const hopAnh = page.getByRole('dialog', { name: 'Ảnh của E2E Trần An' })
    await expect(hopAnh.locator('img')).toHaveCount(2)
    await hopAnh.getByRole('button', { name: 'Gỡ' }).first().click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Gỡ' }).click()
    await expect(thongBao(page, 'Đã gỡ ảnh')).toBeVisible()
    await expect(hopAnh.locator('img')).toHaveCount(1)

    await ctxPh.close()
    expect(loiPh, 'Trang phụ huynh không được có lỗi JavaScript / console.error').toEqual([])
  })
})
