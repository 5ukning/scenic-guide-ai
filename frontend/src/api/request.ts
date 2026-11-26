import axios, { type AxiosError, type InternalAxiosRequestConfig } from 'axios'
import { ErrorCode } from './errorCode'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
})

request.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const body = response.data as { code?: number; message?: string } | null
    if (body && typeof body.code === 'number' && body.code !== ErrorCode.SUCCESS) {
      if (body.code === ErrorCode.UNAUTHORIZED) {
        localStorage.removeItem('token')
        if (window.location.pathname !== '/login') {
          window.location.assign('/login')
        }
      }
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return response
  },
  (error: AxiosError) => Promise.reject(error),
)

export default request
