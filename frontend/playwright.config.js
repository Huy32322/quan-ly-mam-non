import { defineConfig, devices } from '@playwright/test'

/**
 * Test giao diện end-to-end (trình duyệt thật, backend thật, CSDL demo).
 *   npm run e2e                 : cần backend đang chạy ở http://localhost:8080
 *   E2E_BACKEND=http://localhost:18080 npm run e2e : trỏ tới backend khác (scripts/kiem-tra.ps1 dùng)
 * Playwright tự bật một Vite riêng ở cổng 5180 nên không đụng tới `npm run dev` đang mở.
 */
const BACKEND = process.env.E2E_BACKEND || 'http://localhost:8080'
const PORT = 5180

export default defineConfig({
  testDir: './e2e',
  // Xóa dữ liệu test (tiền tố e2e/E2E) trước và sau khi chạy
  globalSetup: './e2e/chuan-bi-du-lieu.js',
  globalTeardown: './e2e/don-du-lieu.js',
  // Mỗi tài khoản chỉ có 01 phiên (1 cột RefreshToken): chạy tuần tự để các test không đá phiên của nhau
  workers: 1,
  fullyParallel: false,
  retries: 0,
  timeout: 30_000,
  expect: { timeout: 8_000 },
  reporter: [['list'], ['html', { open: 'never', outputFolder: 'playwright-report' }]],
  outputDir: 'test-results',
  use: {
    baseURL: `http://localhost:${PORT}`,
    locale: 'vi-VN',
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: `npx vite --port ${PORT} --strictPort --bypass-lock`,
    url: `http://localhost:${PORT}`,
    reuseExistingServer: false,
    timeout: 60_000,
    env: { VITE_PROXY_TARGET: BACKEND },
  },
})
