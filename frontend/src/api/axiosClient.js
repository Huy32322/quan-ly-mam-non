import axios from 'axios'

/**
 * Axios dùng chung. Backend luôn trả { success, message, data, errors }.
 * Interceptor trả thẳng phần `data` cho chỗ gọi, và chuẩn hóa lỗi thành Error có .message tiếng Việt.
 * Ngày 2: gắn Access Token + tự refresh khi nhận 401.
 */
const axiosClient = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

axiosClient.interceptors.response.use(
  (response) => response.data?.data,
  (error) => {
    const body = error.response?.data
    const err = new Error(
      body?.message ||
        (error.code === 'ECONNABORTED'
          ? 'Máy chủ phản hồi quá lâu, vui lòng thử lại'
          : 'Không kết nối được máy chủ'),
    )
    err.status = error.response?.status
    err.errors = body?.errors
    return Promise.reject(err)
  },
)

export default axiosClient
