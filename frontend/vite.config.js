import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Địa chỉ backend cho proxy khi dev. Test E2E (Playwright) đổi sang backend chạy thử ở cổng khác.
const BACKEND = process.env.VITE_PROXY_TARGET || 'http://localhost:8080'

const boOrigin = (proxy) => {
  proxy.on('proxyReq', (req) => req.removeHeader('origin'))
  proxy.on('proxyReqWs', (req) => req.removeHeader('origin'))
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Khi dev: gọi /api/... sẽ được chuyển tiếp sang Spring Boot, không vướng CORS
    // Bỏ header Origin: với trình duyệt đây là gọi cùng nguồn, CORS không áp dụng.
    // Nếu giữ Origin thì Vite chạy cổng khác 5173 (VD test E2E ở 5180) sẽ bị backend chặn 403 "Invalid CORS request".
    proxy: {
      '/api': { target: BACKEND, configure: boOrigin },
      '/ws': { target: BACKEND, ws: true, configure: boOrigin },
      // Ảnh lưu trên ổ đĩa của backend khi chưa cấu hình Cloudinary
      '/uploads': { target: BACKEND },
    },
  },
})
