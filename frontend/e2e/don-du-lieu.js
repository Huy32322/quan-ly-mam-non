import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

/**
 * Test giao diện ghi thật vào CSDL demo (không rollback được như test backend), nên:
 * - globalTeardown (file này): xóa mọi bản ghi test (tiền tố e2e / E2E, năm 2099-2100).
 * - globalSetup (chuan-bi-du-lieu.js): xóa như trên rồi tạo dữ liệu riêng cho test (06_du_lieu_e2e.sql).
 * Dùng sqlcmd + Windows auth như các script trong database/. Đổi máy chủ: biến E2E_SQL_SERVER.
 */
export function chaySql(tenFile) {
  const script = fileURLToPath(new URL(`../../database/${tenFile}`, import.meta.url))
  execFileSync('sqlcmd', ['-S', process.env.E2E_SQL_SERVER || 'localhost', '-E', '-f', '65001', '-b', '-i', script], {
    stdio: 'pipe',
  })
}

export default function donDuLieuE2e() {
  chaySql('05_don_du_lieu_e2e.sql')
}
