import { chupAnh, expect, test } from './fixtures'

test.describe('Ngày 1 - Trang chủ công khai', () => {
  test('hiển thị chương trình theo độ tuổi và tin tức lấy từ API', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await page.goto('/')

    await expect(page.getByRole('heading', { name: 'Lớn khôn từng ngày, theo cách của con' })).toBeVisible()
    for (const khoi of ['Nhà trẻ', 'Khối Mầm', 'Khối Chồi', 'Khối Lá']) {
      await expect(page.getByRole('heading', { name: khoi, exact: true })).toBeVisible()
    }
    // Độ tuổi tính từ CSDL (tháng): nhà trẻ theo tháng, các khối khác theo tuổi
    await expect(page.locator('.wa-the-khoi', { hasText: 'Khối Mầm' })).toContainText('3–4 tuổi')
    await expect(page.getByText('Lịch nghỉ Tết Dương lịch 2027')).toBeVisible()
    await expect(page.getByRole('heading', { name: 'Điểm danh & báo phụ huynh tức thời' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Cổng Phụ huynh / Giáo viên' })).toHaveAttribute('href', '/dang-nhap')
    // Ảnh minh họa cố định theo thứ tự tin
    await expect(page.locator('.wa-the-tin img.wa-anh-tin').first()).toHaveAttribute('src', /tin-1-co-hoa/)
    await page.waitForFunction(() => [...document.images].every((i) => i.complete))
    await chupAnh(page, '01-trang-chu')

    await page.getByRole('button', { name: 'Khám phá chương trình Khối Lá' }).click()
    await expect(page.getByRole('dialog')).toContainText('Sẵn sàng hành trang vào lớp 1')
    await page.keyboard.press('Escape')
    await expect(page.getByRole('dialog')).toBeHidden()
  })

  test('menu dẫn tới đúng phần của trang chủ, kể cả từ trang tin tức', async ({ page }) => {
    await page.setViewportSize({ width: 1440, height: 900 })
    await page.goto('/tin-tuc')
    const nav = page.getByRole('navigation', { name: 'Điều hướng chính' })
    await expect(nav.getByRole('link', { name: 'Tin tức & Sự kiện' })).toHaveAttribute('aria-current', 'page')

    for (const [muc, id] of [['Giới thiệu', 'gioi-thieu'], ['Chương trình học', 'chuong-trinh'],
      ['Liên hệ', 'lien-he'], ['Tin tức & Sự kiện', 'tin-tuc']]) {
      await nav.getByRole('link', { name: muc }).click()
      await expect(page).toHaveURL(new RegExp(`/#${id}$`))
      await expect(nav.getByRole('link', { name: muc })).toHaveAttribute('aria-current', 'page')
      await expect(page.locator(`#${id}`)).toBeInViewport()
    }
    await nav.getByRole('link', { name: 'Trang chủ' }).click()
    await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(0)

    // Màn hình hẹp: menu thu vào nút
    await page.setViewportSize({ width: 390, height: 844 })
    await page.getByRole('button', { name: 'Mở menu' }).click()
    await page.getByRole('menuitem', { name: 'Liên hệ' }).click()
    await expect(page.locator('#lien-he')).toBeInViewport()
  })

  test('đường dẫn không tồn tại hiện trang 404', async ({ page }) => {
    await page.goto('/khong-ton-tai')
    await expect(page.getByText('Trang bạn tìm không tồn tại')).toBeVisible()
  })
})
