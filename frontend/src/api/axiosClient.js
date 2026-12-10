import axios from 'axios'

/**
 * Axios dùng chung. Backend luôn trả { success, message, data, errors }:
 * - Thành công: trả thẳng phần `data`.
 * - Lỗi: Error có .message tiếng Việt, .status, .errors (lỗi theo từng trường).
 *
 * Token:
 * - Access token chỉ giữ trong bộ nhớ (biến module), KHÔNG lưu localStorage => giảm rủi ro XSS.
 * - Refresh token nằm trong cookie HttpOnly do backend đặt; trình duyệt tự gửi tới /api/auth/*.
 * - Gặp 401: tự gọi /auth/refresh (1 lần, dùng chung cho mọi request đang chờ) rồi gửi lại request.
 */
const BASE_URL = import.meta.env.VITE_API_URL || '/api'
const KHONG_GAN_TOKEN = ['/auth/login', '/auth/refresh', '/auth/logout']

let accessToken = null
let khiHetPhien = null
let dangLamMoi = null

export const tokenStore = {
  get: () => accessToken,
  set: (token) => {
    accessToken = token
  },
  clear: () => {
    accessToken = null
  },
  /** Đăng ký callback khi phiên hết hạn hẳn (refresh thất bại) - AuthProvider dùng để đưa về trang đăng nhập. */
  onExpired: (callback) => {
    khiHetPhien = callback
  },
}

const axiosClient = axios.create({
  baseURL: BASE_URL,
  timeout: 15000,
  withCredentials: true,
  headers: { 'Content-Type': 'application/json' },
})

// Client riêng cho refresh: không đi qua interceptor (tránh vòng lặp 401 -> refresh -> 401)
const refreshClient = axios.create({ baseURL: BASE_URL, timeout: 15000, withCredentials: true })

/**
 * Làm mới phiên bằng cookie. Dùng chung 1 promise nếu nhiều nơi gọi cùng lúc:
 * gọi 2 lần song song sẽ khiến lần sau bị backend coi là "dùng lại token cũ" và thu hồi phiên.
 */
export function lamMoiPhien() {
  if (!dangLamMoi) {
    dangLamMoi = refreshClient
      .post('/auth/refresh')
      .then((res) => {
        const phien = res.data.data
        accessToken = phien.accessToken
        return phien
      })
      .catch((error) => {
        accessToken = null
        throw chuanHoaLoi(error)
      })
      .finally(() => {
        dangLamMoi = null
      })
  }
  return dangLamMoi
}

function chuanHoaLoi(error) {
  const body = error.response?.data
  const status = error.response?.status
  let thongDiep = body?.message
  if (!thongDiep) {
    if (error.code === 'ECONNABORTED') thongDiep = 'Máy chủ phản hồi quá lâu, vui lòng thử lại'
    else if (status) thongDiep = `Máy chủ báo lỗi (mã ${status}), vui lòng thử lại`
    else thongDiep = 'Không kết nối được máy chủ'
  }
  const err = new Error(thongDiep)
  err.status = error.response?.status
  err.errors = body?.errors
  return err
}

const laApiXacThuc = (url = '') => KHONG_GAN_TOKEN.some((p) => url.startsWith(p))

axiosClient.interceptors.request.use((config) => {
  if (accessToken && !laApiXacThuc(config.url)) {
    config.headers.Authorization = `Bearer ${accessToken}`
  }
  return config
})

axiosClient.interceptors.response.use(
  // Tải file (responseType 'blob', VD biên lai PDF): trả nguyên Blob
  (response) => (response.config.responseType === 'blob' ? response.data : response.data?.data),
  async (error) => {
    const config = error.config
    // Lỗi khi tải file: thân lỗi là Blob chứa JSON { message } => đọc ra để hiện thông báo tiếng Việt
    if (error.response?.data instanceof Blob) {
      try {
        error.response.data = JSON.parse(await error.response.data.text())
      } catch {
        // không phải JSON: giữ thông báo mặc định theo mã lỗi
      }
    }
    if (error.response?.status === 401 && config && !config._daThuLai && !laApiXacThuc(config.url)) {
      config._daThuLai = true
      try {
        await lamMoiPhien()
        return axiosClient(config)
      } catch {
        khiHetPhien?.()
      }
    }
    return Promise.reject(chuanHoaLoi(error))
  },
)

export default axiosClient
