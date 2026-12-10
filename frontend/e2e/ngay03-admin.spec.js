import { chupAnh, dangNhap, dangNhapVao, expect, MAT_KHAU, test } from './fixtures'

// Dữ liệu tạo trong test dùng tiền tố e2e / E2E và năm 2099-2100: e2e/don-du-lieu.js xóa trước và sau khi chạy
const GV_MOI = { ten: 'e2egv01', hoTen: 'Đỗ Thị Kiểm Thử', sdt: '0987999901' }

const hang = (page, chu) => page.locator('.ant-table-tbody tr', { hasText: chu })
// Có thể có nhiều thông báo cùng lúc: tìm đúng thông báo chứa nội dung cần kiểm tra
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })

async function dangXuat(page) {
  await page.locator('.ant-layout-header').getByText('Quản trị viên').hover()
  await page.getByRole('menuitem', { name: 'Đăng xuất' }).click()
  await expect(page).toHaveURL(/\/dang-nhap$/)
}

async function chonOption(page, oChon, chu) {
  await oChon.click()
  await page.locator('.ant-select-dropdown:visible .ant-select-item-option', { hasText: chu }).click()
}

test.describe('Ngày 3 - Admin: tài khoản, năm học, lớp học, phân công', () => {
  test('danh sách giáo viên: tìm kiếm, thấy lớp phụ trách; tab phụ huynh có số con', async ({ page }) => {
    await dangNhapVao(page, 'admin')
    await page.getByRole('menuitem', { name: /Tài khoản & Nhân sự/ }).click()
    await expect(page).toHaveURL(/\/admin\/tai-khoan$/)
    await expect(page.getByRole('heading', { name: 'Tài khoản & Nhân sự' })).toBeVisible()
    await expect(hang(page, 'gv04')).toBeVisible()

    await page.getByPlaceholder('Tìm theo họ tên, tên đăng nhập, SĐT').fill('gv01')
    await page.getByPlaceholder('Tìm theo họ tên, tên đăng nhập, SĐT').press('Enter')
    await expect(page.locator('.ant-table-tbody tr.ant-table-row')).toHaveCount(1)
    await expect(hang(page, 'gv01')).toContainText('Lá 1 (chủ nhiệm)')
    await expect(hang(page, 'gv01')).toContainText('Chồi 1')
    await chupAnh(page, '06-admin-giao-vien')

    await page.getByRole('tab', { name: 'Phụ huynh' }).click()
    await expect(page).toHaveURL(/tab=phu-huynh/)
    await page.getByPlaceholder('Tìm theo họ tên, tên đăng nhập, SĐT').fill('0912000001')
    await page.getByPlaceholder('Tìm theo họ tên, tên đăng nhập, SĐT').press('Enter')
    await expect(hang(page, 'Nguyễn Văn Hùng').locator('td').nth(4)).toHaveText('2')
  })

  test('form thêm giáo viên: báo lỗi từng ô, trùng SĐT báo lỗi từ máy chủ', async ({ page }) => {
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/tai-khoan')
    await page.getByRole('button', { name: 'Thêm giáo viên' }).click()
    const dlg = page.getByRole('dialog', { name: 'Thêm giáo viên' })
    await dlg.getByRole('button', { name: 'Tạo tài khoản' }).click()
    await expect(dlg.getByText('Vui lòng nhập tên đăng nhập')).toBeVisible()
    await expect(dlg.getByText('Vui lòng nhập họ tên')).toBeVisible()

    await dlg.getByLabel('Tên đăng nhập').fill('9abc')
    await expect(dlg.getByText(/bắt đầu bằng chữ cái/)).toBeVisible()

    await dlg.getByLabel('Tên đăng nhập').fill('e2etrungsdt')
    await dlg.getByLabel('Họ tên').fill('Trùng Số')
    await dlg.getByLabel('Ngày sinh').fill('15/03/1995')
    await dlg.getByLabel('Ngày sinh').press('Enter')
    await dlg.getByLabel('Số điện thoại').fill('0912000001')
    await dlg.getByRole('button', { name: 'Tạo tài khoản' }).click()
    await expect(thongBao(page, 'Số điện thoại 0912000001 đã được dùng')).toBeVisible()
    await expect(dlg).toBeVisible() // lỗi thì form vẫn mở, không mất dữ liệu đã nhập
  })

  test('tạo giáo viên -> mật khẩu tạm đăng nhập được -> admin khóa -> không đăng nhập được nữa', async ({ page }) => {
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/tai-khoan')
    await page.getByRole('button', { name: 'Thêm giáo viên' }).click()
    const dlg = page.getByRole('dialog', { name: 'Thêm giáo viên' })
    await dlg.getByLabel('Tên đăng nhập').fill(GV_MOI.ten)
    await dlg.getByLabel('Họ tên').fill(GV_MOI.hoTen)
    await dlg.getByLabel('Ngày sinh').fill('15/03/1995')
    await dlg.getByLabel('Ngày sinh').press('Enter')
    await dlg.getByLabel('Chuyên môn').fill('Mầm non')
    await dlg.getByLabel('Số điện thoại').fill(GV_MOI.sdt)
    await dlg.getByRole('button', { name: 'Tạo tài khoản' }).click()

    const mk = page.getByRole('dialog', { name: 'Mật khẩu tạm' })
    await expect(mk).toContainText(GV_MOI.ten)
    const matKhauTam = (await mk.getByTestId('mat-khau-tam').textContent()).trim()
    expect(matKhauTam).toMatch(/^[A-Za-z0-9]{10}$/)
    await chupAnh(page, '07-admin-mat-khau-tam')
    await mk.getByRole('button', { name: 'Đã ghi lại' }).click()
    await expect(hang(page, GV_MOI.ten)).toContainText('Chưa phân công')

    // Giáo viên mới đăng nhập bằng SĐT + mật khẩu tạm
    await dangXuat(page)
    await dangNhapVao(page, GV_MOI.sdt, matKhauTam)
    await expect(page).toHaveURL(/\/giao-vien\//)
    // Tên giáo viên nằm trong menu của avatar
    await page.locator('.ant-layout-header .ant-avatar').hover()
    await expect(page.getByRole('menuitem', { name: GV_MOI.hoTen })).toBeVisible()
    await page.getByRole('menuitem', { name: 'Đăng xuất' }).click()

    // Admin khóa tài khoản
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/tai-khoan')
    await page.getByRole('button', { name: `Khóa ${GV_MOI.ten}` }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Khóa', exact: true }).click()
    await expect(thongBao(page, `Đã khóa tài khoản ${GV_MOI.ten}`)).toBeVisible()
    await expect(hang(page, GV_MOI.ten)).toContainText('Đã khóa')

    await dangXuat(page)
    await dangNhap(page, GV_MOI.ten, matKhauTam)
    await expect(page.getByText('Tài khoản đã bị khóa, vui lòng liên hệ nhà trường')).toBeVisible()
    await expect(page).toHaveURL(/\/dang-nhap$/)
  })

  test('lớp học: tạo lớp, phân công (chặn chủ nhiệm 2 lớp), xóa lớp', async ({ page }) => {
    await dangNhapVao(page, 'admin')
    await page.getByRole('menuitem', { name: /Năm học & Lớp học/ }).click()
    await expect(page.locator('.ant-table-tbody tr.ant-table-row')).toHaveCount(4)
    await expect(hang(page, 'Lá 1')).toContainText('Nguyễn Thị Lan Anh')
    await chupAnh(page, '08-admin-lop-hoc')

    // Tạo lớp
    await page.getByRole('button', { name: 'Thêm lớp' }).click()
    const dlg = page.getByRole('dialog', { name: 'Thêm lớp' })
    await dlg.getByLabel('Tên lớp').fill('E2E Lá 9')
    await chonOption(page, dlg.getByLabel('Khối'), 'Khối Lá')
    await dlg.getByLabel('Phòng học').fill('P.999')
    await dlg.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, 'Đã tạo lớp E2E Lá 9')).toBeVisible()
    await expect(hang(page, 'E2E Lá 9')).toContainText('Chưa có')

    // Phân công: gv02 đã chủ nhiệm Chồi 1 => không được chủ nhiệm thêm lớp
    await page.getByRole('button', { name: 'Phân công E2E Lá 9' }).click()
    const drawer = page.getByRole('dialog', { name: /Phân công giáo viên – E2E Lá 9/ })
    await expect(drawer.getByText('Lớp chưa có giáo viên')).toBeVisible()
    await chonOption(page, drawer.getByLabel('Giáo viên', { exact: true }), 'Trần Thị Thu Hà')
    await drawer.getByRole('button', { name: /Phân công$/ }).click()
    await expect(thongBao(page, 'đã chủ nhiệm lớp Chồi 1')).toBeVisible()

    await chonOption(page, drawer.getByLabel('Vai trò trong lớp'), 'Giáo viên phụ')
    await drawer.getByRole('button', { name: /Phân công$/ }).click()
    await expect(drawer.getByTestId('phan-cong').filter({ hasText: 'Trần Thị Thu Hà' })).toContainText('Giáo viên phụ')
    await chupAnh(page, '09-admin-phan-cong')
    await drawer.getByRole('button', { name: 'Đóng' }).click()
    await expect(hang(page, 'E2E Lá 9')).toContainText('Trần Thị Thu Hà')

    // Xóa lớp (chưa có trẻ => được, kèm xóa phân công)
    await page.getByRole('button', { name: 'Xóa E2E Lá 9' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa', exact: true }).click()
    await expect(thongBao(page, 'Đã xóa lớp E2E Lá 9')).toBeVisible()
    await expect(hang(page, 'E2E Lá 9')).toHaveCount(0)
  })

  test('năm học: tạo năm mới, năm hiện hành không xóa được, xóa năm trống', async ({ page }) => {
    await dangNhapVao(page, 'admin')
    await page.goto('/admin/lop-hoc?tab=nam-hoc')
    await expect(hang(page, '2026-2027')).toContainText('Hiện hành')
    await expect(page.getByRole('button', { name: 'Xóa 2026-2027' })).toBeDisabled()

    await page.getByRole('button', { name: 'Thêm năm học' }).click()
    const dlg = page.getByRole('dialog', { name: 'Thêm năm học' })
    await dlg.getByLabel('Tên năm học').fill('2099-2100')
    const ngay = dlg.locator('.ant-picker-range input')
    await ngay.nth(0).fill('01/09/2099')
    await ngay.nth(0).press('Enter')
    await ngay.nth(1).fill('31/05/2100')
    await ngay.nth(1).press('Enter')
    await dlg.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, 'Đã tạo năm học 2099-2100')).toBeVisible()
    await expect(hang(page, '2099-2100')).toContainText('01/09/2099')
    await expect(hang(page, '2099-2100').getByRole('button', { name: 'Đặt hiện hành' })).toBeVisible()

    await page.getByRole('button', { name: 'Xóa 2099-2100' }).click()
    await page.locator('.ant-popconfirm').getByRole('button', { name: 'Xóa', exact: true }).click()
    await expect(hang(page, '2099-2100')).toHaveCount(0)
  })

  test('giáo viên gõ thẳng URL quản trị bị đưa về trang của mình', async ({ page }) => {
    await dangNhap(page, 'gv03', MAT_KHAU)
    await expect(page).toHaveURL(/\/giao-vien\//)
    await page.goto('/admin/tai-khoan')
    await expect(page).toHaveURL(/\/giao-vien\/lop-cua-toi$/)
  })
})
