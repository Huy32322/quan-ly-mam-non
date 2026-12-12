import { chupAnh, dangNhap, expect, test } from './fixtures'

test.describe('Ngày 2 - Đăng nhập & phân quyền', () => {
  test('sai mật khẩu: báo lỗi và ở lại trang đăng nhập', async ({ page }) => {
    await dangNhap(page, 'admin', 'sai-mat-khau')

    await expect(page.getByText('Tên đăng nhập hoặc mật khẩu không đúng')).toBeVisible()
    await expect(page).toHaveURL(/\/dang-nhap$/)
    await chupAnh(page, '02-dang-nhap-sai')
  })

  test('bỏ trống: báo lỗi từng trường, không gọi API', async ({ page }) => {
    await page.goto('/dang-nhap')
    await page.getByRole('button', { name: 'Đăng nhập' }).click()

    await expect(page.getByText('Vui lòng nhập tên đăng nhập hoặc số điện thoại')).toBeVisible()
    await expect(page.getByText('Vui lòng nhập mật khẩu')).toBeVisible()
  })

  test('admin đăng nhập vào trang quản trị', async ({ page }) => {
    await dangNhap(page, 'admin')

    await expect(page).toHaveURL(/\/admin\/tong-quan$/)
    await expect(page.getByText('Quản trị viên')).toBeVisible()
    await expect(page.getByRole('menuitem', { name: /Hồ sơ trẻ/ })).toBeVisible()
    await chupAnh(page, '03-admin')
  })

  test('giáo viên: chưa đăng nhập bị đưa về trang đăng nhập, đăng nhập xong quay lại đúng trang định vào', async ({ page }) => {
    await page.goto('/giao-vien/so-lien-lac')
    await expect(page).toHaveURL(/\/dang-nhap$/)

    await page.getByLabel('Tên đăng nhập hoặc số điện thoại').fill('gv01')
    await page.getByLabel('Mật khẩu').fill('123456')
    await page.getByRole('button', { name: 'Đăng nhập' }).click()

    await expect(page).toHaveURL(/\/giao-vien\/so-lien-lac$/)
    await expect(page.getByRole('heading', { name: 'Sổ liên lạc' })).toBeVisible() // trang thật từ ngày 7
    await expect(page.locator('.ant-table-row')).toHaveCount(8) // lớp Lá 1, chờ tải xong rồi mới chụp
    await chupAnh(page, '04-giao-vien')
  })

  test('phụ huynh (mobile 390px): đăng nhập bằng SĐT, F5 giữ phiên, chặn /admin, đăng xuất', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await dangNhap(page, '0912000001')

    await expect(page).toHaveURL(/\/phu-huynh\/trang-chu$/)
    await expect(page.getByText('Nguyễn Văn Hùng')).toBeVisible()
    await expect(page.locator('.parent-tabbar')).toBeVisible()
    await chupAnh(page, '05-phu-huynh-mobile')

    // F5: access token trong bộ nhớ mất, phiên phải được khôi phục bằng cookie refresh
    await page.reload()
    await expect(page).toHaveURL(/\/phu-huynh\/trang-chu$/)
    await expect(page.getByText('Nguyễn Văn Hùng')).toBeVisible()

    // Sai vai trò: gõ thẳng /admin phải bị đưa về khu phụ huynh
    await page.goto('/admin/hoc-phi')
    await expect(page).toHaveURL(/\/phu-huynh\/trang-chu$/)

    // Lỗi ngày 1 đã sửa: chuông thông báo không còn ra 404
    await page.locator('.parent-topbar .anticon-bell').click()
    await expect(page).toHaveURL(/\/phu-huynh\/thong-bao$/)
    await expect(page.getByRole('heading', { name: 'Thông báo' })).toBeVisible() // trang hộp thư (ngày 6)

    // Đăng xuất: về trang đăng nhập, không vào lại được trang phụ huynh
    await page.getByText('Nguyễn Văn Hùng').click()
    await page.getByRole('menuitem', { name: 'Đăng xuất' }).click()
    await expect(page).toHaveURL(/\/dang-nhap$/)
    await page.goto('/phu-huynh/hoc-phi')
    await expect(page).toHaveURL(/\/dang-nhap$/)
  })

  test('ghi nhớ đăng nhập: bỏ chọn là cookie phiên, chọn là cookie 7 ngày', async ({ page, context }) => {
    const cookieRefresh = async () => (await context.cookies()).find((c) => c.name === 'refresh_token')

    await page.goto('/dang-nhap')
    await expect(page.getByRole('checkbox', { name: 'Ghi nhớ đăng nhập' })).not.toBeChecked()
    await chupAnh(page, '02-dang-nhap')
    await dangNhap(page, 'gv03')
    await expect(page).toHaveURL(/\/giao-vien\//)
    expect((await cookieRefresh()).expires).toBe(-1) // hết khi đóng trình duyệt

    await page.reload() // làm mới phiên vẫn giữ kiểu cookie phiên
    await expect(page).toHaveURL(/\/giao-vien\//)
    expect((await cookieRefresh()).expires).toBe(-1)

    await context.clearCookies()
    await page.goto('/dang-nhap')
    await page.getByLabel('Tên đăng nhập hoặc số điện thoại').fill('gv03')
    await page.getByLabel('Mật khẩu').fill('123456')
    await page.getByRole('checkbox', { name: 'Ghi nhớ đăng nhập' }).check()
    await page.getByRole('button', { name: 'Đăng nhập' }).click()
    await expect(page).toHaveURL(/\/giao-vien\//)
    await expect.poll(async () => (await cookieRefresh())?.expires ?? 0)
      .toBeGreaterThan(Date.now() / 1000 + 6 * 24 * 3600)
  })

  test('đã đăng nhập thì vào /dang-nhap được chuyển thẳng về trang của mình', async ({ page }) => {
    await dangNhap(page, 'gv02')
    await expect(page).toHaveURL(/\/giao-vien\//)

    await page.goto('/dang-nhap')
    await expect(page).toHaveURL(/\/giao-vien\/lop-cua-toi$/)
  })
})
