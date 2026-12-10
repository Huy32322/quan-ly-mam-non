import fs from 'node:fs'
import { chonOption, chupAnh, dangNhapVao, expect, test } from './fixtures'

// Ngày 13: dashboard admin (chỉ đọc) + báo cáo Excel. Chỉ xuất / xem, không ghi dữ liệu.
// Lớp "E2E Lá Điểm Danh" do 06_du_lieu_e2e.sql tạo; không khẳng định số tổng toàn trường.
const LOP = 'E2E Lá Điểm Danh'
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })

const homNay = new Date()
const thang = (d) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`
const THANG_NAY = thang(homNay)
const THANG_TRUOC = thang(new Date(homNay.getFullYear(), homNay.getMonth() - 1, 1))

/** Bấm nút, chờ file tải về, kiểm tra tên + chữ ký zip "PK" của file .xlsx. */
async function taiExcel(page, nut, tenFile) {
  const [taiVe] = await Promise.all([page.waitForEvent('download'), nut.click()])
  expect(taiVe.suggestedFilename()).toBe(tenFile)
  expect(fs.readFileSync(await taiVe.path()).subarray(0, 2).toString()).toBe('PK')
  await expect(thongBao(page, `Đã tải ${tenFile}`)).toBeVisible()
}

test.describe('Ngày 13 - tổng quan và báo cáo Excel', () => {
  test('admin xem tổng quan: số liệu, điểm danh hôm nay, biểu đồ, xuất Excel điểm danh lớp', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/tong-quan')
    await expect(page.getByRole('heading', { name: 'Tổng quan' })).toBeVisible()

    const soLieu = page.getByRole('region', { name: 'Số liệu chính' })
    for (const nhan of ['Trẻ đang học', 'Lớp học', 'Giáo viên', 'Phụ huynh']) await expect(soLieu).toContainText(nhan)
    // Lớp E2E có trong bảng điểm danh hôm nay, kèm tiến độ "đã điểm danh x/y"
    await expect(dong(page, LOP)).toBeVisible()
    await expect(dong(page, LOP).getByLabel(/E2E Lá Điểm Danh đã điểm danh \d+\/\d+/)).toBeVisible()
    await expect(page.locator('.viec-can-lam li')).toHaveCount(4)
    await expect(page.getByLabel(/^Biên lai chuyển khoản chờ xác nhận: \d+$/)).toBeVisible()

    // Biểu đồ chuyên cần + bảng số liệu thay thế
    await expect(page.getByRole('figure', { name: /Biểu đồ tỉ lệ có mặt/ })).toBeVisible()
    const bang = page.locator('.xem-dang-bang').first()
    await bang.locator('summary').click()
    await expect(bang.locator('tbody tr').first()).toBeVisible()
    await expect(bang.locator('thead')).toContainText('Tỉ lệ')
    await expect(page.getByRole('figure', { name: 'Biểu đồ phân loại thể chất theo BMI' })).toBeVisible()
    await chupAnh(page, '49-admin-tong-quan')

    await chonOption(page, page.getByLabel('Lớp điểm danh'), LOP)
    await taiExcel(page, page.getByRole('button', { name: 'Xuất Excel bảng điểm danh' }),
      `diem-danh-e2e-la-diem-danh-${THANG_NAY}.xlsx`)
  })

  test('biểu đồ học phí: cột chồng đã thu + còn phải thu, gợi ý khi rê chuột, bảng số liệu', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    // Giữ phản hồi thật, chỉ thay số liệu học phí bằng 6 tháng cố định (DB demo chưa chốt sổ tháng nào)
    await page.route('**/api/admin/thong-ke/tong-quan', async (route) => {
      const res = await route.fetch()
      const json = await res.json()
      json.data.hocPhi = json.data.hocPhi.map((m, i) => {
        if (i < 2) return { ...m, phaiThu: 0, daThu: 0, conLai: 0, soHoaDon: 0 }
        const phaiThu = 40_000_000 + i * 2_500_000
        const daThu = i === 5 ? 18_000_000 : phaiThu - (5 - i) * 1_500_000
        return { ...m, phaiThu, daThu, conLai: phaiThu - daThu, soHoaDon: 30 }
      })
      await route.fulfill({ response: res, json })
    })
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/tong-quan')
    const the = page.locator('.ant-card', { hasText: 'Học phí 6 tháng gần nhất' })
    const bieuDo = the.getByRole('figure', { name: /Biểu đồ học phí 6 tháng/ })
    await expect(bieuDo).toBeVisible()
    await expect(the.locator('.chu-giai')).toContainText('Đã thu')
    await expect(the.locator('.chu-giai')).toContainText('Còn phải thu')
    // Trục tiền vạch tròn, đơn vị "tr"
    await expect(bieuDo.getByText('60 tr', { exact: true })).toBeVisible()

    // Rê chuột vào cột tháng hiện tại (cột cuối): gợi ý có phải thu / đã thu / còn phải thu
    const cot = bieuDo.locator('.recharts-bar-rectangle path')
    await expect(cot.first()).toBeVisible()
    await cot.last().hover()
    const goiY = page.locator('.goi-y-bieu-do')
    await expect(goiY).toContainText('Phải thu 52.500.000 đ')
    await expect(goiY).toContainText('Đã thu 18.000.000 đ')
    await expect(goiY).toContainText('Còn phải thu 34.500.000 đ')

    await the.locator('.xem-dang-bang summary').click()
    const hang = the.locator('.xem-dang-bang tbody tr')
    await expect(hang).toHaveCount(6)
    await expect(hang.last()).toContainText('Chưa chốt sổ')
    await the.screenshot({ path: 'test-results/anh/51-admin-bieu-do-hoc-phi.png', animations: 'disabled' })
  })

  test('admin xuất danh sách trẻ theo bộ lọc và hóa đơn tháng', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/tre-em')
    await chonOption(page, page.getByRole('combobox', { name: 'Lớp', exact: true }), LOP)
    await expect(dong(page, 'E2E Trần An')).toBeVisible()
    await taiExcel(page, page.getByRole('button', { name: 'Xuất Excel' }), 'danh-sach-tre-e2e-la-diem-danh.xlsx')

    await page.goto(`/admin/hoc-phi?thang=${THANG_TRUOC}`)
    await expect(page.locator('.bang-tong-hop-lop')).toBeVisible()
    await taiExcel(page, page.getByRole('button', { name: 'Xuất Excel' }), `hoa-don-${THANG_TRUOC}.xlsx`)
  })

  test('giáo viên xuất Excel bảng điểm danh tháng của lớp mình', async ({ page }) => {
    await page.setViewportSize({ width: 1024, height: 800 })
    await dangNhapVao(page, 'e2egvdd')
    await page.goto('/giao-vien/diem-danh')
    await page.getByRole('tab', { name: 'Bảng tháng' }).click()
    await expect(dong(page, 'E2E Trần An')).toBeVisible()
    await chupAnh(page, '50-gv-bang-thang-xuat-excel')
    await taiExcel(page, page.getByRole('button', { name: 'Xuất Excel' }), `diem-danh-e2e-la-diem-danh-${THANG_NAY}.xlsx`)
  })
})
