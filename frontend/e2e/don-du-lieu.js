import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'

/**
 * globalSetup + globalTeardown của Playwright: test giao diện ghi thật vào CSDL demo (không rollback được
 * như test backend), nên trước và sau mỗi lần chạy xóa các bản ghi test (tiền tố e2e / E2E, năm 2099-2100).
 * Dùng sqlcmd + Windows auth như các script trong database/. Đổi máy chủ: biến E2E_SQL_SERVER.
 */
export default function donDuLieuE2e() {
  const script = fileURLToPath(new URL('../../database/05_don_du_lieu_e2e.sql', import.meta.url))
  execFileSync('sqlcmd', ['-S', process.env.E2E_SQL_SERVER || 'localhost', '-E', '-f', '65001', '-b', '-i', script], {
    stdio: 'pipe',
  })
}
