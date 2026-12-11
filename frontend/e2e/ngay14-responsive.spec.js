import { test, expect, dangNhapVao, chupAnh } from './fixtures.js'

/**
 * Ngày 14: rà responsive. Mỗi vai trò mở MỌI trang ở nhiều độ rộng (độ rộng mục tiêu + hẹp hơn), bấm qua mọi tab
 * trong trang, và đòi hỏi: trang không cuộn ngang, không phần tử nào lòi ra ngoài khung nhìn (trừ phần tử nằm trong
 * vùng cuộn ngang có chủ đích như bảng). Chỉ đọc, không ghi dữ liệu: dùng tài khoản demo.
 * Ảnh ở độ rộng hẹp nhất: test-results/anh/rs-*.png
 */

const VAI_TRO = {
  admin: {
    tk: 'admin', goc: '/admin', rong: [1440, 1280, 1024],
    ds: ['tong-quan', 'tai-khoan', 'lop-hoc', 'tre-em', 'thuc-don', 'hoc-phi', 'thong-bao', 'ho-so'],
  },
  'giao-vien': {
    tk: 'gv01', goc: '/giao-vien', rong: [1280, 1024, 768],
    ds: ['lop-cua-toi', 'diem-danh', 'so-lien-lac', 'don-tu', 'suc-khoe', 'ho-so'],
  },
  'phu-huynh': {
    tk: 'ph01', goc: '/phu-huynh', rong: [430, 390, 360],
    ds: ['trang-chu', 'so-lien-lac', 'don-tu', 'hoc-phi', 'tai-khoan', 'thuc-don', 'thong-bao', 'tang-truong'],
  },
}

const CONG_KHAI = ['/', '/tin-tuc', '/dang-nhap', '/quen-mat-khau']

/** Chạy trong trang: độ tràn ngang của trang + tối đa 5 phần tử lòi ra ngoài khung nhìn. */
function doTran() {
  const W = document.documentElement.clientWidth
  const moTa = (el) => {
    const lop = typeof el.className === 'string' ? el.className.trim().split(/\s+/).slice(0, 3).join('.') : ''
    const chu = (el.textContent || '').trim().replace(/\s+/g, ' ').slice(0, 40)
    return `${el.tagName.toLowerCase()}${lop ? '.' + lop : ''} "${chu}"`
  }
  const biCatHoacCuon = (el) => {
    for (let p = el.parentElement; p && p !== document.body; p = p.parentElement) {
      if (getComputedStyle(p).overflowX !== 'visible') return true
    }
    return false
  }
  const ds = []
  for (const el of document.querySelectorAll('body *')) {
    const r = el.getBoundingClientRect()
    if (r.width === 0 || r.height === 0 || (r.right <= W + 1 && r.left >= -1)) continue
    const cs = getComputedStyle(el)
    if (cs.visibility === 'hidden' || cs.opacity === '0' || cs.position === 'fixed') continue
    if (biCatHoacCuon(el)) continue
    // Chỉ báo phần tử ngoài cùng (con của nó lòi ra là hệ quả)
    if (ds.some((d) => d.el.contains(el))) continue
    ds.push({ el, mo: `${moTa(el)} [${Math.round(r.left)}..${Math.round(r.right)}]` })
  }
  // Cột bảng bị các cột cố định ép hẹp: chữ xuống dòng từng ký tự (không tràn nhưng không đọc được)
  for (const o of document.querySelectorAll('th, td')) {
    const r = o.getBoundingClientRect()
    if (r.width > 0 && r.width < 60 && (o.innerText || '').trim().length >= 6 && r.height > 80) {
      ds.push({ el: o, mo: `cột bị ép ${Math.round(r.width)}px: ${moTa(o)}` })
      break
    }
  }
  return {
    tranTrang: document.documentElement.scrollWidth - W,
    ds: ds.slice(0, 5).map((d) => d.mo),
  }
}

async function choTaiXong(page) {
  await page.waitForLoadState('networkidle')
  await expect(page.locator('.ant-spin-spinning')).toHaveCount(0)
}

async function kiemTrang(page, nhan, loi) {
  // Vừa mở trang (dữ liệu demo hợp lệ) thì không được có thông báo lỗi
  const baoLoi = page.locator('.ant-alert-error:visible')
  if (await baoLoi.count()) loi.push(`${nhan}: có thông báo lỗi "${(await baoLoi.first().innerText()).trim()}"`)
  const kq = await page.evaluate(doTran)
  if (kq.tranTrang > 1 || kq.ds.length) {
    loi.push(`${nhan}: trang tràn ngang ${kq.tranTrang}px; ${kq.ds.join(' | ') || '(không rõ phần tử)'}`)
  }
}

/** Kiểm trang hiện tại rồi lần lượt từng tab (antd Tabs) trong vùng nội dung. */
async function kiemTrangVaTab(page, nhan, loi) {
  await kiemTrang(page, nhan, loi)
  const tabs = page.locator('main [role="tab"], .noi-dung [role="tab"]')
  const so = await tabs.count()
  for (let i = 1; i < so; i++) {
    const tab = tabs.nth(i)
    if (!(await tab.isVisible())) continue
    const ten = (await tab.innerText()).trim().replace(/\s+/g, ' ')
    await tab.click()
    await choTaiXong(page)
    await kiemTrang(page, `${nhan} › tab "${ten}"`, loi)
  }
}

for (const [vaiTro, cauHinh] of Object.entries(VAI_TRO)) {
  test(`responsive: ${vaiTro} (${cauHinh.rong.join(' / ')}px) - không tràn ngang`, async ({ page }) => {
    test.setTimeout(240_000)
    await page.setViewportSize({ width: cauHinh.rong[0], height: 900 })
    await dangNhapVao(page, cauHinh.tk)
    const loi = []
    for (const rong of cauHinh.rong) {
      await page.setViewportSize({ width: rong, height: vaiTro === 'phu-huynh' ? 844 : 900 })
      for (const trang of cauHinh.ds) {
        await page.goto(`${cauHinh.goc}/${trang}`)
        await choTaiXong(page)
        if (rong === cauHinh.rong.at(-1)) await chupAnh(page, `rs-${vaiTro}-${rong}-${trang}`)
        await kiemTrangVaTab(page, `${rong}px ${cauHinh.goc}/${trang}`, loi)
      }
    }
    expect(loi, 'Các trang bị tràn ngang').toEqual([])
  })
}

test('responsive: trang công khai (360 / 768 / 1440px) - không tràn ngang', async ({ page }) => {
  test.setTimeout(120_000)
  const loi = []
  for (const rong of [1440, 768, 360]) {
    await page.setViewportSize({ width: rong, height: 800 })
    for (const url of CONG_KHAI) {
      await page.goto(url)
      await choTaiXong(page)
      if (rong === 360) await chupAnh(page, `rs-cong-khai-360${url === '/' ? '-trang-chu' : url.replace(/\//g, '-')}`)
      await kiemTrang(page, `${rong}px ${url}`, loi)
    }
  }
  expect(loi, 'Các trang bị tràn ngang').toEqual([])
})
