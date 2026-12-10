import { chupAnh, expect, test } from './fixtures'

test.describe('Ngày 1 - Trang chủ công khai', () => {
  test('hiển thị chương trình theo độ tuổi và tin tức lấy từ API', async ({ page }) => {
    await page.goto('/')

    await expect(page.getByRole('heading', { name: 'Chương trình theo độ tuổi' })).toBeVisible()
    for (const khoi of ['Nhà trẻ', 'Khối Mầm', 'Khối Chồi', 'Khối Lá']) {
      await expect(page.getByRole('heading', { name: khoi, exact: true })).toBeVisible()
    }
    await expect(page.getByText('Lịch nghỉ Tết Dương lịch 2027')).toBeVisible()
    await expect(page.getByRole('button', { name: 'Đăng nhập cổng thông tin' })).toBeVisible()
    await chupAnh(page, '01-trang-chu')
  })

  test('đường dẫn không tồn tại hiện trang 404', async ({ page }) => {
    await page.goto('/khong-ton-tai')
    await expect(page.getByText('Trang bạn tìm không tồn tại')).toBeVisible()
  })
})
