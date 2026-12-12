import { chupAnh, dangNhapVao, expect, test } from './fixtures'

// Admin soạn thực đơn ở tuần năm 2099 (05_don_du_lieu_e2e.sql xóa). Số đo sức khỏe ghi cho trẻ E2E (06 tạo sẵn
// 2 lần đo của An). Thực đơn mẫu 07-11/12/2026 có "tôm rim" ngày 10/12; An dị ứng tôm.
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })

const dd = (d) => `${String(d.getDate()).padStart(2, '0')}/${String(d.getMonth() + 1).padStart(2, '0')}`
const iso = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
function thuHai(nam, thang, ngay) {
  const d = new Date(nam, thang - 1, ngay)
  d.setDate(d.getDate() - ((d.getDay() + 6) % 7))
  return d
}
const cong = (d, n) => new Date(d.getFullYear(), d.getMonth(), d.getDate() + n)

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

test.describe('Ngày 9 - Thực đơn + sức khỏe, tăng trưởng', () => {
  test('admin soạn thực đơn tuần, lưu cho 2 khối, sửa, sao chép sang tuần sau, xóa', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    const t2 = thuHai(2099, 6, 3)
    await dangNhapVao(page, 'admin')
    await page.goto(`/admin/thuc-don?tuan=${iso(cong(t2, 2))}`)
    await expect(page.getByText(`${dd(t2)} - ${dd(cong(t2, 4))}/2099`)).toBeVisible()

    await page.getByRole('button', { name: `Thêm thực đơn Khối Lá ngày ${dd(t2)}` }).click()
    const hop = page.getByRole('dialog')
    await hop.getByRole('button', { name: 'Lưu thực đơn' }).click()
    await expect(hop.getByText('Vui lòng nhập bữa sáng')).toBeVisible()
    await hop.getByLabel('Bữa sáng').fill('E2E Cháo gà hạt sen')
    await hop.getByLabel('Bữa trưa').fill('E2E Cơm, cá basa sốt cà, canh bí đỏ')
    await hop.getByLabel('Bữa xế').fill('E2E Sữa chua')
    await hop.getByLabel('Tổng năng lượng (kcal)').fill('1150')
    await hop.getByLabel('Khối Chồi').check()
    await chupAnh(page, '30-admin-soan-thuc-don')
    await hop.getByRole('button', { name: 'Lưu thực đơn' }).click()
    await expect(thongBao(page, 'Đã lưu thực đơn cho 2 khối')).toBeVisible()
    await expect(hop).toBeHidden()
    const dongT2 = dong(page, dd(t2))
    await expect(dongT2.getByText('E2E Cháo gà hạt sen')).toHaveCount(2)
    await expect(dongT2).toContainText('1150 kcal')

    // Sửa bữa trưa Khối Lá
    await page.getByRole('button', { name: `Sửa thực đơn Khối Lá ngày ${dd(t2)}` }).click()
    await expect(hop.getByLabel('Bữa trưa')).toHaveValue('E2E Cơm, cá basa sốt cà, canh bí đỏ')
    await hop.getByLabel('Bữa trưa').fill('E2E Cơm, gà xào nấm, canh rau ngót')
    await hop.getByRole('button', { name: 'Lưu thực đơn' }).click()
    await expect(thongBao(page, 'Đã lưu thực đơn')).toBeVisible()
    await expect(dongT2).toContainText('E2E Cơm, gà xào nấm')
    await chupAnh(page, '31-admin-thuc-don-tuan')

    // Chọn một khối: mỗi bữa một cột, ngày chưa có thực đơn chỉ còn nút Thêm của khối đó
    await page.locator('.chon-khoi-thuc-don').getByText('Khối Lá', { exact: true }).click()
    await expect(page).toHaveURL(/khoi=\d+/)
    await expect(page.getByRole('columnheader', { name: 'Bữa trưa' })).toBeVisible()
    await expect(dongT2.getByText('E2E Cơm, gà xào nấm, canh rau ngót', { exact: true })).toBeVisible()
    await expect(page.getByRole('button', { name: `Sửa thực đơn Khối Chồi ngày ${dd(t2)}` })).toHaveCount(0)
    await expect(page.getByRole('button', { name: `Thêm thực đơn Khối Lá ngày ${dd(cong(t2, 1))}` })).toBeVisible()
    await chupAnh(page, '31b-admin-thuc-don-mot-khoi')
    await page.locator('.chon-khoi-thuc-don').getByText('Tất cả khối', { exact: true }).click()
    await expect(page).not.toHaveURL(/khoi=/)

    // Tuần sau: sao chép tuần trước
    await page.getByRole('button', { name: 'Tuần sau' }).click()
    await expect(page).toHaveURL(new RegExp(`tuan=${iso(cong(t2, 7))}`))
    await page.getByRole('button', { name: 'Sao chép tuần trước' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Sao chép' }).click()
    await expect(thongBao(page, 'Đã sao chép 2 thực đơn từ tuần trước')).toBeVisible()
    await expect(dong(page, dd(cong(t2, 7))).getByText('E2E Cháo gà hạt sen')).toHaveCount(2)

    // Xóa thực đơn Khối Chồi tuần sau
    await page.getByRole('button', { name: `Sửa thực đơn Khối Chồi ngày ${dd(cong(t2, 7))}` }).click()
    await hop.getByRole('button', { name: 'Xóa' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa' }).click()
    await expect(thongBao(page, 'Đã xóa thực đơn')).toBeVisible()
    await expect(dong(page, dd(cong(t2, 7))).getByText('E2E Cháo gà hạt sen')).toHaveCount(1)

    // Tuần đã qua: chỉ xem
    await page.goto('/admin/thuc-don?tuan=2026-11-30')
    await expect(page.getByText('30/11 - 04/12/2026')).toBeVisible()
    await expect(page.getByRole('button', { name: /^Thêm thực đơn/ })).toHaveCount(0)
    await expect(page.getByRole('button', { name: 'Sao chép tuần trước' })).toHaveCount(0)
  })

  test('cô nhập số đo -> BMI, đánh giá; phụ huynh thấy biểu đồ tăng trưởng cập nhật ngay', async ({ page, browser }) => {
    await page.setViewportSize({ width: 1024, height: 768 })

    // --- Phụ huynh mở trang Tăng trưởng của An (2 lần đo có sẵn) trước
    const ctx = await browser.newContext({ viewport: { width: 390, height: 844 }, locale: 'vi-VN', isMobile: true })
    const ph = await ctx.newPage()
    const loiPh = theoDoiLoi(ph)
    await dangNhapVao(ph, 'e2eph01')
    await ph.locator('.the-con', { hasText: 'E2E Trần An' }).getByRole('link', { name: 'Tăng trưởng' }).click()
    await expect(ph).toHaveURL(/\/phu-huynh\/tang-truong\?con=\d+/)
    await expect(ph.getByRole('heading', { name: 'Tăng trưởng' })).toBeVisible()
    await expect(ph.locator('.bang-so-do tbody tr')).toHaveCount(2)
    await expect(ph.getByRole('button', { name: 'Thông báo' })).toHaveAttribute('data-ket-noi', 'da-ket-noi')

    // --- Cô nhập số đo hôm nay
    await dangNhapVao(page, 'e2egvdd')
    await page.getByRole('menuitem', { name: /Sức khỏe/ }).click()
    await expect(page).toHaveURL(/\/giao-vien\/suc-khoe/)
    const an = dong(page, 'E2E Trần An')
    await expect(an).toContainText('111,8 cm')
    await page.getByLabel('Chiều cao E2E Trần An').fill('100')
    await page.getByLabel('Cân nặng E2E Trần An').fill('19,2')
    await page.getByRole('button', { name: 'Lưu số đo' }).click()
    await expect(thongBao(page, 'thấp hơn lần đo')).toBeVisible()
    await page.getByLabel('Chiều cao E2E Trần An').fill('112,6')
    await expect(an).toContainText('+0,8 cm')
    await expect(an).toContainText('15,14')
    await expect(an).toContainText('Bình thường')
    await page.getByLabel('Chiều cao E2E Phạm Chi').fill('108')
    await expect(page.getByText('2 trẻ chưa lưu')).toBeVisible()
    await page.getByRole('button', { name: 'Lưu số đo' }).click()
    await expect(thongBao(page, 'Vui lòng nhập đủ chiều cao và cân nặng cho E2E Phạm Chi')).toBeVisible()
    await page.getByLabel('Cân nặng E2E Phạm Chi').fill('17,5')
    await chupAnh(page, '32-gv-nhap-suc-khoe')
    await page.getByRole('button', { name: 'Lưu số đo' }).click()
    await expect(thongBao(page, 'Đã lưu số đo 2 trẻ')).toBeVisible()
    await expect(page.getByText(/Đã đo 2\/\d/)).toBeVisible()
    await expect(page.getByRole('button', { name: 'Lưu số đo' })).toBeDisabled()

    // --- Phụ huynh: thông báo + trang tự tải lại (3 lần đo, biểu đồ 2 chỉ số)
    await expect(ph.locator('.ant-notification-notice', { hasText: 'Kết quả đo sức khỏe của E2E Trần An' })).toBeVisible()
    await expect(ph.locator('.bang-so-do tbody tr')).toHaveCount(3)
    await expect(ph.locator('.chi-so', { hasText: 'Chiều cao' })).toContainText('112,6 cm')
    await expect(ph.locator('.chi-so', { hasText: 'Chiều cao' })).toContainText('+0,8 cm')
    await expect(ph.locator('figure.bieu-do')).toHaveCount(2)
    await expect(ph.locator('figure.bieu-do').first().locator('.recharts-line-dot')).toHaveCount(3)
    // An và Chi cùng phụ huynh => 2 thông báo; đóng hết trước khi chụp
    const nutDong = ph.locator('.ant-notification-notice-close')
    await expect(async () => {
      if (await nutDong.count()) await nutDong.first().click({ timeout: 1000 })
      await expect(nutDong).toHaveCount(0, { timeout: 500 })
    }).toPass({ timeout: 10000 })
    await chupAnh(ph, '33-ph-tang-truong')

    // --- Cô xóa số đo nhập nhầm của Chi
    await dong(page, 'E2E Phạm Chi').getByRole('button', { name: 'Xóa số đo E2E Phạm Chi' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa' }).click()
    await expect(thongBao(page, 'Đã xóa số đo của E2E Phạm Chi')).toBeVisible()
    await expect(page.getByLabel('Chiều cao E2E Phạm Chi')).toHaveValue('')

    await ctx.close()
    expect(loiPh, 'Trang phụ huynh không được có lỗi JavaScript / console.error').toEqual([])
  })

  test('phụ huynh xem thực đơn tuần theo khối của con, được nhắc món gây dị ứng', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await dangNhapVao(page, 'e2eph01')
    await page.locator('.the-con', { hasText: 'E2E Trần An' }).getByRole('link', { name: 'Thực đơn tuần' }).click()
    await expect(page).toHaveURL(/\/phu-huynh\/thuc-don\?con=\d+/)
    const con = new URL(page.url()).searchParams.get('con')
    await page.goto(`/phu-huynh/thuc-don?con=${con}&tuan=2026-12-09`)
    await expect(page.getByRole('heading', { name: 'Thực đơn Khối Lá' })).toBeVisible()
    await expect(page.getByText('07/12 - 11/12/2026')).toBeVisible()
    await expect(page.locator('.the-thuc-don')).toHaveCount(5)
    await expect(page.locator('.the-thuc-don[data-ngay="2026-12-10"]')).toContainText('Có món chứa: tôm')
    await expect(page.locator('.the-thuc-don[data-ngay="2026-12-07"] .canh-bao-di-ung')).toHaveCount(0)
    await chupAnh(page, '34-ph-thuc-don')

    // Bé khác (Bình) không dị ứng: không có cảnh báo
    await page.locator('.ant-segmented-item-label', { hasText: /^Bin$/ }).click()
    await expect(page.locator('.the-thuc-don')).toHaveCount(5)
    await expect(page.locator('.canh-bao-di-ung')).toHaveCount(0)
    await page.getByRole('button', { name: 'Tuần sau' }).click()
    await expect(page.getByText('14/12 - 18/12/2026')).toBeVisible()
    await expect(page.locator('.the-thuc-don')).toHaveCount(5)
    // Demo chỉ đăng 2 tuần (07/12 - 18/12): tuần 21/12 chưa có
    await page.getByRole('button', { name: 'Tuần sau' }).click()
    await expect(page.getByText('21/12 - 25/12/2026')).toBeVisible()
    await expect(page.getByText('Nhà trường chưa đăng thực đơn tuần này')).toBeVisible()
  })
})
