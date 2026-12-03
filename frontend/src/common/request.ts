import axios, {
  type AxiosError,
  type AxiosInstance,
  type AxiosRequestConfig,
  type AxiosResponse,
  type InternalAxiosRequestConfig,
} from 'axios'
import { ErrorCode } from '@/api/errorCode'
import { showToast } from './toast'

export { ErrorCode }

export const TOKEN_STORAGE_KEY = 'token'
export const LOGIN_PATH = '/login'

/** Mirrors api.yaml components.schemas.Result. */
export interface Result<T = unknown> {
  code: number
  message: string
  data?: T
}

export class RequestError extends Error {
  readonly code: number
  readonly data?: unknown

  constructor(code: number, message: string, data?: unknown) {
    super(message)
    this.name = 'RequestError'
    this.code = code
    this.data = data
  }
}

export type RequestErrorHandler = (error: RequestError) => void

let errorHandler: RequestErrorHandler | null = null

export function setRequestErrorHandler(handler: RequestErrorHandler | null): void {
  errorHandler = handler
}

function notify(error: RequestError): void {
  if (errorHandler) {
    try {
      errorHandler(error)
    } catch (handlerError) {
      console.error(handlerError)
    }
    return
  }
  console.error(`[${error.code}] ${error.message}`)
  try {
    showToast(error.message, 'error')
  } catch {
    // 提示通道异常不得影响原始错误向调用方传播
  }
}

function defaultMessage(code: number): string {
  switch (code) {
    case ErrorCode.PARAM_ERROR:
      return '请求参数有误'
    case ErrorCode.UNAUTHORIZED:
      return '登录已过期，请重新登录'
    case ErrorCode.FORBIDDEN:
      return '没有权限访问该资源'
    case ErrorCode.NOT_FOUND:
      return '请求的资源不存在'
    case ErrorCode.INTERNAL_ERROR:
      return '服务异常，请稍后再试'
    default:
      return '请求失败'
  }
}

/**
 * 兜底用：仅当响应体不符合 Result 结构时，才用 HTTP 状态码映射业务码。
 * 正常业务判断一律走 Result.code，不依赖 HTTP 状态码。
 */
const KNOWN_CODES: ReadonlySet<number> = new Set(
  Object.values(ErrorCode)
    .map(Number)
    .filter((value) => !Number.isNaN(value)),
)

function isResultBody(value: unknown): value is Result {
  if (value === null || typeof value !== 'object') return false
  return typeof (value as Result).code === 'number'
}

function readToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_STORAGE_KEY)
  } catch {
    return null
  }
}

export function clearToken(): void {
  try {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
  } catch {
    // localStorage may be unavailable (e.g. privacy mode); ignore.
  }
}

let redirectingToLogin = false

/** 登录流程页：这些页面上的 401（如账号密码错误）应原地 toast 提示，不触发全局跳转。 */
const LOGIN_FLOW_PATHS: ReadonlySet<string> = new Set(['/login', '/account'])

/** 返回 true 表示已发生跳转；处于登录流程页时不跳转，交由调用方正常提示。 */
function redirectToLogin(): boolean {
  if (LOGIN_FLOW_PATHS.has(window.location.pathname)) return false
  if (redirectingToLogin) return true
  redirectingToLogin = true
  window.location.assign(LOGIN_PATH)
  return true
}

function processError(error: RequestError): RequestError {
  if (error.code === ErrorCode.UNAUTHORIZED) {
    clearToken()
    // 已跳转登录页时不再提示，避免登录页闪一条「登录已过期」；
    // 停留在登录页时的 401（如账号密码错误）仍需正常提示。
    if (redirectToLogin()) return error
  }
  notify(error)
  return error
}

function fromAxiosError(error: AxiosError): RequestError {
  const response = error.response
  const body: unknown = response?.data
  if (isResultBody(body)) {
    return new RequestError(body.code, body.message || defaultMessage(body.code), body.data)
  }
  const status = response?.status
  if (status !== undefined && KNOWN_CODES.has(status)) {
    return new RequestError(status, defaultMessage(status))
  }
  if (!response) {
    return new RequestError(ErrorCode.INTERNAL_ERROR, '网络连接失败，请稍后重试')
  }
  return new RequestError(ErrorCode.INTERNAL_ERROR, defaultMessage(ErrorCode.INTERNAL_ERROR))
}

/**
 * 业务层可见的请求实例。
 * 响应拦截器已解包 Result.data，因此泛型 T 直接表示业务数据类型，而非 AxiosResponse。
 */
export type RequestInstance = Omit<
  AxiosInstance,
  'request' | 'get' | 'delete' | 'head' | 'options' | 'post' | 'put' | 'patch'
> & {
  request<T = unknown>(config: AxiosRequestConfig): Promise<T>
  get<T = unknown>(url: string, config?: AxiosRequestConfig): Promise<T>
  delete<T = unknown>(url: string, config?: AxiosRequestConfig): Promise<T>
  head<T = unknown>(url: string, config?: AxiosRequestConfig): Promise<T>
  options<T = unknown>(url: string, config?: AxiosRequestConfig): Promise<T>
  post<T = unknown>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
  put<T = unknown>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
  patch<T = unknown>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T>
}

const instance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 10000,
})

instance.interceptors.request.use((config: InternalAxiosRequestConfig) => {
  const token = readToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

instance.interceptors.response.use(
  (response: AxiosResponse) => {
    const body: unknown = response.data
    if (!isResultBody(body)) {
      // 非 Result 结构（如文件流）不解包，原样返回响应体
      return body as unknown as AxiosResponse
    }
    if (body.code !== ErrorCode.SUCCESS) {
      const error = new RequestError(
        body.code,
        body.message || defaultMessage(body.code),
        body.data,
      )
      return Promise.reject(processError(error))
    }
    // 成功统一解包 Result.data，调用方无需再嵌套取值
    return body.data as unknown as AxiosResponse
  },
  (error: AxiosError) => Promise.reject(processError(fromAxiosError(error))),
)

export const request = instance as unknown as RequestInstance

export default request
