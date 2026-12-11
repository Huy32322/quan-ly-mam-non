import { test, expect, dangNhapVao, chupAnh } from './fixtures.js'

/**
 * Ngày 14: điều hướng, phân quyền và IDOR trên giao diện (backend đã có IdorVaPhanQuyenTest dò mọi route).
 * Ở đây kiểm phần frontend: gõ URL sang khu của vai trò khác, sửa ?con= / ?lop= sang ID của người khác.
 * Chỉ đọc. ID 1 là trẻ / lớp demo (không thuộc e2eph01 / e2egvdd).
 */

const NGUOI_KHAC = 1

async function dangXuatNhanh(page) {
  // Access token chỉ nằm trong bộ nhớ: xóa cookie refresh rồi tải lại trang là mất phiên
  await page.context().clearCookies()
  await page.goto('/')
}

test('mỗi vai trò gõ URL khu khác bị đưa về trang của mình', async ({ page }) => {
  const caSai = [
    ['e2eph01', '/giao-vien/diem-danh', /\/phu-huynh\/trang-chu$/],
    ['e2eph01', '/admin/hoc-phi', /\/phu-huynh\/trang-chu$/],
    ['e2egvdd', '/phu-huynh/hoc-phi', /\/giao-vien\/lop-cua-toi$/],
    ['e2egvdd', '/admin/tre-em', /\/giao-vien\/lop-cua-toi$/],
    ['admin', '/giao-vien/diem-danh', /\/admin\/tong-quan$/],
    ['admin', '/phu-huynh/hoc-phi', /\/admin\/tong-quan$/],
  ]
  for (const [tk, url, ve] of caSai) {
    await dangNhapVao(page, tk)
    await page.goto(url)
    await expect(page, `${tk} vào ${url}`).toHaveURL(ve)
    await dangXuatNhanh(page)
  }
})

/**
 * Theo dõi mọi request API có mã trong đường dẫn (`/con/{id}/`, `/lop/{id}/`) và danh sách mã của chính người dùng
 * (lấy từ API danh sách con / lớp). Trả về hàm kiểm: mọi mã đã gọi phải thuộc danh sách của mình.
 */
function theoDoiMa(page, tienTo, apiDanhSach, truongMa) {
  const daGoi = []
  let cuaMinh = null
  page.on('request', (r) => {
    const m = new RegExp(`${tienTo}/(\\d+)(/|\\?|$)`).exec(new URL(r.url()).pathname)
    if (m) daGoi.push(Number(m[1]))
  })
  page.on('response', async (r) => {
    if (new URL(r.url()).pathname === apiDanhSach && r.ok()) {
      cuaMinh = (await r.json()).data.map((x) => x[truongMa])
    }
  })
  return {
    soLanGoi: () => daGoi.length,
    kiem: () => {
      expect(cuaMinh, 'đã tải danh sách của mình').not.toBeNull()
      expect(cuaMinh).not.toContain(NGUOI_KHAC)
      expect(daGoi.filter((ma) => !cuaMinh.includes(ma)), 'Không được gọi API với mã của người khác').toEqual([])
    },
  }
}

test('phụ huynh sửa ?con= thành con người khác: vẫn xem con mình, không gọi API của trẻ đó', async ({ page }) => {
  const td = theoDoiMa(page, '/api/phu-huynh/con', '/api/phu-huynh/con', 'maTre')
  await dangNhapVao(page, 'e2eph01')
  for (const trang of ['hoc-phi', 'so-lien-lac', 'don-tu', 'thuc-don', 'tang-truong']) {
    const truoc = td.soLanGoi()
    await page.goto(`/phu-huynh/${trang}?con=${NGUOI_KHAC}`)
    await page.waitForLoadState('networkidle')
    expect(td.soLanGoi(), `trang ${trang} đã tải dữ liệu của một bé`).toBeGreaterThan(truoc)
    await expect(page.locator('.ant-alert-error')).toHaveCount(0)
  }
  td.kiem()
})

test('giáo viên sửa ?lop= sang lớp khác: vẫn ở lớp mình, không gọi API lớp đó', async ({ page }) => {
  const td = theoDoiMa(page, '/api/giao-vien/lop', '/api/giao-vien/lop', 'maLop')
  await dangNhapVao(page, 'e2egvdd')
  for (const trang of ['diem-danh', 'so-lien-lac', 'don-tu', 'suc-khoe']) {
    const truoc = td.soLanGoi()
    await page.goto(`/giao-vien/${trang}?lop=${NGUOI_KHAC}`)
    await page.waitForLoadState('networkidle')
    expect(td.soLanGoi(), `trang ${trang} đã tải dữ liệu của một lớp`).toBeGreaterThan(truoc)
    await expect(page.getByText('E2E Lá Điểm Danh').first()).toBeVisible()
    await expect(page.locator('.ant-alert-error')).toHaveCount(0)
  }
  td.kiem()
})

test('admin mở Học phí từ menu: mặc định tháng trước, không báo lỗi (lỗi cũ: 01/2001)', async ({ page }) => {
  await dangNhapVao(page, 'admin')
  await page.getByRole('menuitem', { name: 'Học phí' }).click()
  await expect(page).toHaveURL(/\/admin\/hoc-phi$/)
  const d = new Date()
  d.setDate(1)
  d.setMonth(d.getMonth() - 1)
  const thangTruoc = `${String(d.getMonth() + 1).padStart(2, '0')}/${d.getFullYear()}`
  await expect(page.getByLabel('Chọn tháng')).toHaveValue(thangTruoc)
  await expect(page.locator('.ant-alert-error')).toHaveCount(0)
  await expect(page.getByRole('heading', { name: `Hóa đơn tháng ${d.getMonth() + 1}/${d.getFullYear()}` })).toBeVisible()
  await chupAnh(page, '52-admin-hoc-phi-mac-dinh')
})
