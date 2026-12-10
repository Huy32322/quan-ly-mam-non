import { chaySql } from './don-du-lieu'

/** globalSetup: dọn dữ liệu test cũ (nếu lần trước bị dừng giữa chừng) rồi tạo lớp / trẻ / tài khoản E2E. */
export default function chuanBiDuLieuE2e() {
  chaySql('05_don_du_lieu_e2e.sql')
  chaySql('06_du_lieu_e2e.sql')
}
