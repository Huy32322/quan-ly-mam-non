import { chupAnh, dangNhapVao, expect, test } from './fixtures'

// Giáo viên dùng tablet / laptop nhỏ
test.use({ viewport: { width: 1024, height: 768 } })

// Lớp, giáo viên, trẻ E2E do database/06_du_lieu_e2e.sql tạo trước khi chạy; "E2E Lê Bình" có đơn nghỉ hôm nay.
const LOP_E2E = 'E2E Lá Điểm Danh'

const dong = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })
const the = (page, tenLop) => page.locator('.ant-card', { hasText: `Lớp ${tenLop}` })

test.describe('Ngày 5 - Giáo viên: lớp của tôi, điểm danh', () => {
  test('gv01: thấy 2 lớp (chủ nhiệm + dạy phụ), hồ sơ trẻ, bảng tháng; không mở được lớp khác qua URL', async ({ page }) => {
    await dangNhapVao(page, 'gv01')
    await expect(page).toHaveURL(/\/giao-vien\/lop-cua-toi/)
    await expect(the(page, 'Lá 1')).toContainText('Chủ nhiệm')
    await expect(the(page, 'Chồi 1')).toContainText('Dạy phụ')
    await expect(page.getByRole('heading', { name: 'Trẻ lớp Lá 1 (8)' })).toBeVisible()
    const khang = page.locator('.the-tre', { hasText: 'Nguyễn Minh Khang' })
    await expect(khang).toContainText('Dị ứng tôm, cua')
    await expect(khang.getByRole('link', { name: /0912000001/ })).toHaveAttribute('href', 'tel:0912000001')
    await chupAnh(page, '13-gv-lop-cua-toi')

    await the(page, 'Chồi 1').click()
    await expect(page.getByRole('heading', { name: 'Trẻ lớp Chồi 1 (8)' })).toBeVisible()
    await expect(page.locator('.the-tre', { hasText: 'Nguyễn Ngọc Hân' })).toBeVisible()

    // ?lop= của lớp không được phân công (Mầm 1) => vẫn chỉ hiện lớp của mình
    await page.goto('/giao-vien/diem-danh?lop=2')
    await expect(page.getByRole('radio', { name: 'Lá 1' })).toBeChecked()
    await expect(dong(page, 'Phạm Đức Huy')).toHaveCount(0)
    await expect(dong(page, 'Nguyễn Minh Khang')).toBeVisible()

    await page.getByRole('tab', { name: 'Bảng tháng' }).click()
    await expect(page.locator('.bang-thang .ant-table-tbody tr.ant-table-row')).toHaveCount(8)
    await expect(page.locator('.bang-thang .ant-spin-blur')).toHaveCount(0)
    await chupAnh(page, '14-gv-bang-thang')
  })

  test('điểm danh nhanh -> sửa từng trẻ -> lưu -> trả trẻ -> thẻ lớp cập nhật', async ({ page }) => {
    await dangNhapVao(page, 'e2egvdd')
    await expect(the(page, LOP_E2E)).toContainText('Chưa điểm danh 3')
    await page.getByRole('button', { name: `Điểm danh lớp ${LOP_E2E}` }).click()
    await expect(page).toHaveURL(/\/giao-vien\/diem-danh\?lop=\d+/)

    const an = dong(page, 'E2E Trần An')
    const binh = dong(page, 'E2E Lê Bình')
    const chi = dong(page, 'E2E Phạm Chi')
    await expect(binh).toContainText('Có đơn nghỉ')
    await expect(an).toContainText('E2E dị ứng tôm')
    const nutLuu = page.getByRole('button', { name: 'Lưu điểm danh' })
    await expect(nutLuu).toBeDisabled()

    // Trẻ có đơn nghỉ được đánh "Vắng có phép", còn lại "Có mặt"
    await page.getByRole('button', { name: /Trẻ còn lại có mặt/ }).click()
    await expect(an.getByRole('radio', { name: 'Có mặt' })).toBeChecked()
    await expect(binh.getByRole('radio', { name: 'Có phép' })).toBeChecked()
    await expect(page.getByText('3 trẻ chưa lưu')).toBeVisible()
    // Chi vắng không phép: ô ăn bán trú bị khóa
    await chi.getByText('Không phép').click()
    await expect(chi.getByRole('checkbox')).toBeDisabled()
    await expect(chi.getByRole('checkbox')).not.toBeChecked()
    await chupAnh(page, '15-gv-diem-danh')

    await nutLuu.click()
    await expect(thongBao(page, 'Đã lưu điểm danh 3 trẻ')).toBeVisible()
    await expect(page.getByText('Có mặt 1', { exact: true })).toBeVisible()
    await expect(page.getByText('Vắng có phép 1', { exact: true })).toBeVisible()
    await expect(page.getByText('Vắng không phép 1', { exact: true })).toBeVisible()
    await expect(an.locator('.ant-picker input')).toHaveValue(/^\d{2}:\d{2}$/) // giờ đến = lúc lưu
    await expect(nutLuu).toBeDisabled()

    // Trả trẻ: gợi ý người đón lấy từ hồ sơ
    await an.getByRole('button', { name: 'Trả trẻ E2E Trần An' }).click()
    const hop = page.getByRole('dialog', { name: 'Trả trẻ: E2E Trần An' })
    await hop.getByRole('button', { name: 'Xác nhận đã trả' }).click()
    await expect(hop.getByText('Vui lòng nhập người đón')).toBeVisible()
    await hop.getByLabel('Người đón').click()
    await page.locator('.ant-select-dropdown:visible .ant-select-item-option', { hasText: 'Bà ngoại E2E' }).click()
    await hop.getByRole('button', { name: 'Xác nhận đã trả' }).click()
    await expect(thongBao(page, 'Đã trả E2E Trần An cho Bà ngoại E2E')).toBeVisible()
    await expect(an).toContainText('Bà ngoại E2E')
    await expect(binh.getByRole('button', { name: /Trả trẻ/ })).toHaveCount(0) // vắng thì không có trả trẻ

    await page.getByRole('menuitem', { name: /Lớp của tôi/ }).click()
    await expect(the(page, LOP_E2E)).toContainText('Có mặt 1')
    await expect(the(page, LOP_E2E)).toContainText('Vắng 2')
    await expect(the(page, LOP_E2E)).toContainText('Chưa điểm danh 0')
  })

  test('ngày quá 7 ngày: chỉ xem, không sửa được', async ({ page }) => {
    await dangNhapVao(page, 'e2egvdd')
    await page.getByRole('menuitem', { name: /Điểm danh/ }).click()
    await expect(dong(page, 'E2E Trần An')).toBeVisible()
    for (let i = 0; i < 8; i += 1) {
      await page.getByRole('button', { name: 'Ngày trước' }).click()
    }
    await expect(page.getByText(/Chỉ sửa được điểm danh trong 7 ngày gần nhất/)).toBeVisible()
    await expect(dong(page, 'E2E Trần An').getByRole('radio', { name: 'Có mặt' })).toBeDisabled()
    await expect(page.getByRole('button', { name: /Trẻ còn lại có mặt/ })).toBeDisabled()
    await expect(page.getByRole('button', { name: 'Lưu điểm danh' })).toHaveCount(0)
    await page.getByRole('button', { name: 'Về hôm nay' }).click()
    await expect(page.getByRole('button', { name: 'Lưu điểm danh' })).toBeVisible()
  })
})
