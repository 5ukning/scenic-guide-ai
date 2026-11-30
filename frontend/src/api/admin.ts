/**
 * M5 后台 / 登录接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `POST /api/visitor/login`（游客登录，security: []）
 *  - `POST /api/admin/login`（管理员登录，security: []）
 *  - `POST /api/admin/logout`（管理员登出）
 * 登录请求体 `LoginRequest = { username, password }`；响应 data `= { token, expiresIn, role }`。
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'

/** api.yaml LoginResponse.data。 */
export interface LoginData {
  token: string
  expiresIn: number
  role: string
}

/** 游客登录。 */
export function visitorLogin(username: string, password: string): Promise<LoginData> {
  return request.post<LoginData>('/visitor/login', { username, password })
}

/** 管理员登录。 */
export function adminLogin(username: string, password: string): Promise<LoginData> {
  return request.post<LoginData>('/admin/login', { username, password })
}

/** 管理员登出（契约未提供游客登出接口，游客端退出仅本地清除状态）。 */
export function adminLogout(): Promise<void> {
  return request.post<void>('/admin/logout')
}
