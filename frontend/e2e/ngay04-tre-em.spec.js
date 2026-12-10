import { chupAnh, dangNhapVao, expect, test } from './fixtures'

// Trẻ test có tên bắt đầu bằng "E2E": database/05_don_du_lieu_e2e.sql xóa trước và sau khi chạy.
const TEN_TRE = 'E2E Bé Kiểm Thử'
// Ảnh PNG 1x1 hợp lệ (backend kiểm tra chữ ký file, không tin đuôi .png)
const ANH_PNG = Buffer.from(
  'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNk+M9QDwADhgGAWjR9awAAAABJRU5ErkJggg==', 'base64')

const hang = (page, chu) => page.locator('.ant-table-tbody tr.ant-table-row', { hasText: chu })
const thongBao = (page, chu) => page.locator('.ant-message-notice', { hasText: chu })

async function chonOption(page, oChon, chu) {
  await oChon.click()
  await page.locator('.ant-select-dropdown:visible .ant-select-item-option', { hasText: chu }).first().click()
}

async function moTrangHoSoTre(page) {
  await dangNhapVao(page, 'admin')
  await page.getByRole('menuitem', { name: /Hồ sơ trẻ/ }).click()
  await expect(page).toHaveURL(/\/admin\/tre-em$/)
  await expect(page.getByRole('heading', { name: 'Hồ sơ trẻ' })).toBeVisible()
}

async function timTre(page, tuKhoa) {
  const o = page.getByPlaceholder('Tên trẻ, mã HS, tên / SĐT phụ huynh')
  await o.fill(tuKhoa)
  await o.press('Enter')
}

async function doiTrangThai(page, tenThaoTac) {
  await page.getByRole('button', { name: /Đổi trạng thái/ }).click()
  await page.getByRole('menuitem', { name: tenThaoTac }).click()
  const xacNhan = page.getByRole('dialog', { name: new RegExp(`${tenThaoTac} cho 1 trẻ`) })
  await xacNhan.getByRole('button', { name: tenThaoTac }).click()
  await expect(xacNhan).toBeHidden()
}

test.describe('Ngày 4 - Admin: hồ sơ trẻ, xếp lớp, chuyển lớp', () => {
  test.describe.configure({ mode: 'serial' })

  test('danh sách trẻ năm hiện hành: lọc theo lớp, tìm theo SĐT phụ huynh', async ({ page }) => {
    await moTrangHoSoTre(page)
    await expect(page.getByText('30 trẻ')).toBeVisible()
    await expect(hang(page, 'Nguyễn Minh Khang')).toContainText('Dị ứng tôm, cua')
    await chupAnh(page, '10-admin-ho-so-tre')

    await chonOption(page, page.getByLabel('Lớp', { exact: true }), 'Lá 1')
    await expect(page.getByText('8 trẻ')).toBeVisible()
    await expect(page.locator('.ant-table-tbody tr.ant-table-row')).toHaveCount(8)

    await timTre(page, '0912000001')
    await expect(page.locator('.ant-table-tbody tr.ant-table-row')).toHaveCount(1) // con thứ 2 học Chồi 1
    await expect(hang(page, 'Nguyễn Minh Khang')).toContainText('Nguyễn Văn Hùng')
  })

  test('thêm trẻ lệch tuổi: hỏi xác nhận, có ảnh đại diện; sửa hồ sơ', async ({ page }) => {
    await moTrangHoSoTre(page)
    await page.getByRole('button', { name: 'Thêm trẻ' }).click()
    const dlg = page.getByRole('dialog', { name: 'Thêm hồ sơ trẻ' })

    await dlg.getByRole('button', { name: 'Lưu' }).click()
    await expect(dlg.getByText('Vui lòng nhập họ tên')).toBeVisible()
    await expect(dlg.getByText('Vui lòng chọn phụ huynh')).toBeVisible()

    await dlg.getByLabel('Họ tên').fill(TEN_TRE)
    await dlg.getByLabel('Tên ở nhà').fill('Kem')
    await dlg.getByLabel('Ngày sinh').fill('05/05/2023')
    await dlg.getByLabel('Ngày sinh').press('Enter')
    await dlg.getByLabel('Nữ').check()
    await chonOption(page, dlg.getByLabel('Lớp', { exact: true }), 'Lá 1')
    // Phụ huynh: tìm trên server theo SĐT
    await dlg.getByLabel('Phụ huynh').fill('0912000005')
    // Chờ kết quả tìm (gõ xong 300ms mới gọi API) thay danh sách ban đầu rồi mới bấm
    const goiY = page.locator('.ant-select-dropdown:visible .ant-select-item-option')
    await expect(goiY).toHaveCount(1)
    await goiY.filter({ hasText: 'Hoàng Văn Long' }).click()
    await dlg.locator('input[type=file]').setInputFiles({ name: 'be.png', mimeType: 'image/png', buffer: ANH_PNG })
    await expect(dlg.getByText('Đã chọn: be.png')).toBeVisible()
    await chupAnh(page, '11-admin-them-tre')
    await dlg.getByRole('button', { name: 'Lưu' }).click()

    // Sinh 2023 => 3 tuổi, không phải Khối Lá: hỏi lại, "Chọn lại" thì form vẫn mở
    const canhBao = page.getByRole('dialog', { name: 'Không đúng độ tuổi của khối' })
    await expect(canhBao).toContainText('sinh năm 2023, 3 tuổi')
    await canhBao.getByRole('button', { name: 'Chọn lại' }).click()
    await expect(dlg).toBeVisible()
    await dlg.getByRole('button', { name: 'Lưu' }).click()
    await canhBao.getByRole('button', { name: 'Vẫn xếp lớp' }).click()
    await expect(thongBao(page, `Đã thêm trẻ ${TEN_TRE} – mã HS2026`)).toBeVisible()
    await expect(dlg).toBeHidden()

    await timTre(page, 'E2E')
    const dong = hang(page, TEN_TRE)
    await expect(dong).toContainText('Lá 1')
    await expect(dong).toContainText('Hoàng Văn Long')
    // Ảnh đã tải lên và xem được qua /uploads (proxy Vite -> backend)
    const anh = dong.locator('img')
    await expect(anh).toHaveAttribute('src', /\/uploads\/tre-em\/[0-9a-f-]+\.png$|res\.cloudinary\.com/)
    await expect.poll(() => anh.evaluate((img) => img.complete && img.naturalWidth)).toBe(1)

    await dong.getByRole('button', { name: `Sửa ${TEN_TRE}` }).click()
    const sua = page.getByRole('dialog', { name: new RegExp(`Hồ sơ ${TEN_TRE} – HS2026`) })
    await expect(sua.getByLabel('Họ tên')).toHaveValue(TEN_TRE)
    await sua.getByLabel('Tiền sử dị ứng').fill('E2E dị ứng đậu phộng')
    await sua.getByRole('button', { name: 'Lưu' }).click()
    await expect(thongBao(page, `Đã cập nhật hồ sơ ${TEN_TRE}`)).toBeVisible()
    await expect(hang(page, TEN_TRE)).toContainText('E2E dị ứng đậu phộng')
  })

  test('bảo lưu -> không chuyển lớp được -> đi học lại -> chuyển sang lớp đúng tuổi', async ({ page }) => {
    await moTrangHoSoTre(page)
    await timTre(page, 'E2E')
    await hang(page, TEN_TRE).getByRole('checkbox').check()
    await expect(page.getByText('Đã chọn 1 trẻ')).toBeVisible()
    await doiTrangThai(page, 'Bảo lưu')
    await expect(thongBao(page, 'Bảo lưu')).toBeVisible()
    await expect(hang(page, TEN_TRE)).toHaveCount(0) // đang lọc "Đang học"

    await chonOption(page, page.getByLabel('Trạng thái học'), 'Bảo lưu')
    await hang(page, TEN_TRE).getByRole('checkbox').check()
    await page.getByRole('button', { name: /Chuyển \/ lên lớp/ }).click()
    const chuyen = page.getByRole('dialog', { name: 'Chuyển / lên lớp cho 1 trẻ' })
    await chonOption(page, chuyen.getByLabel('Lớp đích'), 'Mầm 1')
    await chuyen.getByRole('button', { name: 'Chuyển lớp' }).click()
    await expect(thongBao(page, 'Chỉ chuyển được trẻ đang học')).toBeVisible()
    await chuyen.getByRole('button', { name: /Hủy/ }).click()

    await doiTrangThai(page, 'Đi học lại')
    await chonOption(page, page.getByLabel('Trạng thái học'), 'Đang học')
    await hang(page, TEN_TRE).getByRole('checkbox').check()
    await page.getByRole('button', { name: /Chuyển \/ lên lớp/ }).click()
    await chonOption(page, chuyen.getByLabel('Lớp đích'), 'Mầm 1')
    await chupAnh(page, '12-admin-chuyen-lop')
    await chuyen.getByRole('button', { name: 'Chuyển lớp' }).click()
    // 3 tuổi đúng Khối Mầm: không hỏi xác nhận
    await expect(thongBao(page, 'Đã chuyển 1 trẻ sang lớp Mầm 1')).toBeVisible()
    await expect(hang(page, TEN_TRE)).toContainText('Mầm 1')
  })
})
