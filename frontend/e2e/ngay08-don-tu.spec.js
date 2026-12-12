import { chupAnh, dangNhapVao, expect, test } from './fixtures'

test.use({ viewport: { width: 1024, height: 768 } })

// Dữ liệu từ database/06_du_lieu_e2e.sql: lớp "E2E Lá Điểm Danh" (e2egvdd), 3 bé của e2eph01:
// An (Su, dị ứng tôm), Bình (Bin, có đơn nghỉ đã xác nhận hôm nay), Chi.
// Spec ngày 5/6 chỉ điểm danh hôm nay => ngày học liền trước hôm nay còn trống, dùng cho đơn "nghỉ bù" của Chi.
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
// Segmented: ô radio bị ẩn, bấm vào nhãn chữ
const chonMuc = (page, chu) => page.locator('.ant-segmented-item-label', { hasText: new RegExp(`^${chu}$`) }).click()

const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
const laNgayHoc = (d) => d.getDay() !== 0 && d.getDay() !== 6
function ngayHoc(buoc) {
  const d = new Date()
  do d.setDate(d.getDate() + buoc)
  while (!laNgayHoc(d))
  return d
}
const soNgayGiua = (a, b) => Math.round((new Date(iso(b)) - new Date(iso(a))) / 86400000)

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

/** Mở trang Đơn từ của phụ huynh trên khung điện thoại, chờ kết nối realtime. */
async function moPhuHuynh(browser) {
  const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
  const ph = await ctx.newPage()
  const loi = theoDoiLoi(ph)
  await dangNhapVao(ph, 'e2eph01')
  await ph.getByRole('link', { name: 'Đơn từ' }).click()
  await expect(ph).toHaveURL(/\/phu-huynh\/don-tu/)
  await expect(ph.getByRole('button', { name: 'Thông báo' })).toHaveAttribute('data-ket-noi', 'da-ket-noi')
  return { ctx, ph, loi }
}

async function chonNgay(page, nhan, ngay) {
  await page.getByLabel(nhan).click()
  await page.locator(`.ant-picker-dropdown:visible td[title="${iso(ngay)}"]`).click()
}

test.describe('Ngày 8 - Đơn xin nghỉ + dặn thuốc', () => {
  test('phụ huynh xin nghỉ bù -> cô xác nhận -> điểm danh "Vắng có phép", phụ huynh thấy ngay', async ({ page, browser }) => {
    const ngayBu = ngayHoc(-1)

    // --- Cô mở màn Đơn từ trước, chờ đơn đến
    await dangNhapVao(page, 'e2egvdd')
    await page.getByRole('menuitem', { name: /Đơn từ/ }).click()
    await expect(page).toHaveURL(/\/giao-vien\/don-tu/)
    await expect(page.getByRole('button', { name: 'Thông báo' })).toHaveAttribute('data-ket-noi', 'da-ket-noi')
    await expect(dong(page, 'E2E Phạm Chi')).toHaveCount(0)

    // --- Phụ huynh gửi đơn cho Chi
    const { ctx, ph, loi } = await moPhuHuynh(browser)
    await chonMuc(ph, 'Chi')
    await expect(ph.getByRole('radio', { name: 'Chi' })).toBeChecked()
    await chonNgay(ph, 'Từ ngày', ngayBu)
    await ph.getByRole('button', { name: 'Gửi đơn xin nghỉ' }).click()
    await expect(ph.getByText('Vui lòng ghi lý do nghỉ')).toBeVisible()
    await ph.getByRole('button', { name: 'Bé bị sốt' }).click()
    await ph.getByLabel('Lý do').fill('E2E bé bị sốt, gia đình xin nghỉ bù')
    await ph.getByRole('button', { name: 'Gửi đơn xin nghỉ' }).click()
    await expect(ph.locator('.ant-message-notice', { hasText: 'Đã gửi đơn, cô sẽ xác nhận sớm' })).toBeVisible()
    const theDon = ph.locator('.the-don', { hasText: 'E2E bé bị sốt' })
    await expect(theDon).toContainText('Chờ duyệt')
    await expect(theDon).toContainText('1 ngày học')
    await chupAnh(ph, '24-ph-xin-nghi')

    // --- Cô thấy đơn mới ngay (không tải lại trang), xác nhận kèm lời nhắn
    const donChi = dong(page, 'E2E Phạm Chi')
    await expect(donChi).toContainText('E2E bé bị sốt')
    await expect(donChi).toContainText('nghỉ bù')
    await expect(page.getByRole('tab', { name: /Đơn xin nghỉ/ })).toContainText(/\d/)
    await donChi.getByRole('button', { name: 'Xác nhận đơn E2E Phạm Chi' }).click()
    const hop = page.getByRole('dialog', { name: 'Xác nhận đơn nghỉ' })
    await expect(hop).toContainText('Vắng có phép')
    await hop.getByLabel('Lời nhắn cho phụ huynh').fill('E2E chúc bé mau khỏe')
    await chupAnh(page, '25-gv-xac-nhan-don-nghi')
    await hop.getByRole('button', { name: 'Xác nhận' }).click()
    await expect(thongBao(page, 'Đã xác nhận cho E2E Phạm Chi nghỉ')).toBeVisible()
    await expect(hop).toBeHidden()
    await expect(dong(page, 'E2E Phạm Chi')).toHaveCount(0) // đang lọc "Chờ duyệt"
    await chonMuc(page, 'Đã xác nhận')
    await expect(dong(page, 'E2E Phạm Chi').first()).toContainText('Đã xác nhận')

    // --- Phụ huynh nhận thông báo + thẻ đơn tự đổi trạng thái
    await expect(ph.locator('.ant-notification-notice', { hasText: 'Đơn nghỉ của E2E Phạm Chi đã được xác nhận' })).toBeVisible()
    await expect(theDon).toContainText('Đã xác nhận')
    await expect(theDon.getByRole('button', { name: 'Hủy đơn' })).toHaveCount(0)
    await chupAnh(ph, '26-ph-don-da-xac-nhan')

    // --- Điểm danh ngày nghỉ bù của Chi đã thành "Vắng có phép"
    await page.getByRole('menuitem', { name: /Điểm danh/ }).click()
    await expect(dong(page, 'E2E Trần An')).toBeVisible()
    for (let i = 0; i < soNgayGiua(ngayBu, new Date()); i += 1) {
      await page.getByRole('button', { name: 'Ngày trước' }).click()
    }
    await expect(dong(page, 'E2E Phạm Chi').getByRole('radio', { name: 'Có phép' })).toBeChecked()

    await ctx.close()
    expect(loi, 'Trang phụ huynh không được có lỗi JavaScript / console.error').toEqual([])
  })

  test('trùng đơn nghỉ bị chặn; đơn chờ duyệt hủy được', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await dangNhapVao(page, 'e2eph01')
    await page.getByRole('link', { name: 'Đơn từ' }).click()
    await chonMuc(page, 'Bin')
    await expect(page.locator('.the-don', { hasText: 'E2E bé bị sốt' })).toContainText('Đã xác nhận') // đơn hôm nay có sẵn

    // Hôm nay Bình đã có đơn được xác nhận
    await page.getByLabel('Lý do').fill('E2E trùng ngày')
    await page.getByRole('button', { name: 'Gửi đơn xin nghỉ' }).click()
    // Thứ 7 / CN: đơn cho riêng hôm nay bị chặn sớm hơn vì không có ngày học nào
    await expect(thongBao(page, laNgayHoc(new Date())
      ? 'Đã có đơn nghỉ (đang chờ hoặc đã xác nhận) trùng ngày với đơn này'
      : 'Khoảng ngày đã chọn không có ngày học nào')).toBeVisible()

    // Gửi cho ngày học kế tiếp rồi hủy
    await chonNgay(page, 'Từ ngày', ngayHoc(1))
    await page.getByLabel('Lý do').fill('E2E về quê, sẽ hủy')
    await page.getByRole('button', { name: 'Gửi đơn xin nghỉ' }).click()
    const theDon = page.locator('.the-don', { hasText: 'E2E về quê, sẽ hủy' })
    await expect(theDon).toContainText('Chờ duyệt')
    await theDon.getByRole('button', { name: 'Hủy đơn' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Hủy đơn' }).click()
    await expect(thongBao(page, 'Đã hủy đơn')).toBeVisible()
    await expect(theDon).toHaveCount(0)
  })

  test('phụ huynh dặn thuốc kèm ảnh -> cô cho uống -> phụ huynh nhận thông báo', async ({ page, browser }) => {
    const { ctx, ph, loi } = await moPhuHuynh(browser)
    await chonMuc(ph, 'Dặn thuốc')
    await expect(ph.getByRole('radio', { name: 'Su' })).toBeChecked()
    await expect(ph.getByText('Dị ứng đã khai báo: E2E dị ứng tôm')).toBeVisible()
    await ph.getByLabel('Tên thuốc, liều lượng, giờ uống').fill('E2E siro ho 5ml sau bữa trưa')
    const anh = await ph.evaluate(() => {
      const c = document.createElement('canvas')
      c.width = 240
      c.height = 160
      const g = c.getContext('2d')
      g.fillStyle = '#d9e8ff'
      g.fillRect(0, 0, 240, 160)
      g.fillStyle = '#1d39c4'
      g.font = 'bold 28px sans-serif'
      g.fillText('Siro 5ml', 60, 90)
      return c.toDataURL('image/png').split(',')[1]
    })
    await ph.locator('input[type=file]').setInputFiles({ name: 'don-thuoc.png', mimeType: 'image/png', buffer: Buffer.from(anh, 'base64') })
    await ph.getByRole('button', { name: 'Gửi đơn dặn thuốc' }).click()
    await expect(ph.locator('.ant-message-notice', { hasText: 'Đã gửi đơn dặn thuốc cho cô' })).toBeVisible()
    const theDon = ph.locator('.the-don', { hasText: 'E2E siro ho' })
    await expect(theDon).toContainText('Chưa uống')
    await expect(theDon.getByRole('img', { name: 'Ảnh đơn thuốc' })).toBeVisible()
    await chupAnh(ph, '27-ph-dan-thuoc')

    // --- Cô xem đơn thuốc hôm nay, thấy cảnh báo dị ứng + ảnh, xác nhận cho uống
    await dangNhapVao(page, 'e2egvdd')
    await page.getByRole('menuitem', { name: /Đơn từ/ }).click()
    await page.getByRole('tab', { name: 'Dặn thuốc' }).click()
    const the = page.locator('.the-don-thuoc', { hasText: 'E2E siro ho' })
    await expect(the).toContainText('E2E Trần An')
    await expect(the.locator('.canh-bao-di-ung')).toContainText('E2E dị ứng tôm')
    await expect(the.getByRole('img', { name: 'Đơn thuốc của E2E Trần An' })).toBeVisible()
    await the.getByRole('button', { name: 'Đã cho uống E2E Trần An' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Đã cho uống' }).click()
    await expect(thongBao(page, 'Đã ghi nhận cho E2E Trần An uống thuốc')).toBeVisible()
    await expect(the).toContainText(/cho uống lúc \d{2}:\d{2}/)
    await expect(the.getByRole('button', { name: 'Đã cho uống E2E Trần An' })).toHaveCount(0)
    await chupAnh(page, '28-gv-dan-thuoc')

    // --- Phụ huynh thấy ngay
    await expect(ph.locator('.ant-notification-notice', { hasText: 'E2E Trần An đã được cho uống thuốc' })).toBeVisible()
    await expect(theDon).toContainText('Đã cho uống')
    await expect(theDon).toContainText(/cho uống lúc \d{2}:\d{2}/)
    await expect(theDon.getByRole('button', { name: 'Hủy đơn' })).toHaveCount(0)
    await chupAnh(ph, '29-ph-da-cho-uong')

    await ctx.close()
    expect(loi, 'Trang phụ huynh không được có lỗi JavaScript / console.error').toEqual([])
  })
})
