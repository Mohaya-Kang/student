/**
 * Axios 实例：与 Spring Boot 后端 /api/v1 交互
 * 开发环境通过 Vite proxy 转发到 http://localhost:8080
 */
import axios from 'axios'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api/v1',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem('access_token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (res) => {
    const body = res.data
    if (body && typeof body.success === 'boolean') {
      if (!body.success) {
        return Promise.reject(new Error(body.message || body.code || '请求失败'))
      }
      // 统一：res.data 为业务 data 字段，便于 await 后直接使用
      return { ...res, data: body.data }
    }
    return res
  },
  (err) => {
    const d = err.response?.data
    const msg =
      (d && d.message) || err.response?.statusText || err.message || '网络错误'
    return Promise.reject(new Error(msg))
  }
)

export default http
