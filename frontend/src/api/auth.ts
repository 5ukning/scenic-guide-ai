/**
 * M5 登录/鉴权接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `POST /api/visitor/login`（游客登录，M5-A00）
 *  - `POST /api/admin/login`（管理员登录）
 *  - `POST /api/admin/logout`（管理员登出，无状态 JWT，实际由前端清 token 完成）
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'

/** api.yaml LoginRequest。 */
export interface LoginRequest {
  username: string
  password: string
}

/** api.yaml LoginResponse.data。 */
export interface LoginData {
  token: string
  expiresIn: number
  role: string
}

/** 游客登录。 */
export function visitorLogin(data: LoginRequest): Promise<LoginData> {
  return request.post<LoginData>('/visitor/login', data)
}

/** 管理员登录。 */
export function adminLogin(data: LoginRequest): Promise<LoginData> {
  return request.post<LoginData>('/admin/login', data)
}

/** 管理员登出（后端无状态 JWT，空实现；前端登出以清本地 token 为准）。 */
export function adminLogout(): Promise<void> {
  return request.post<void>('/admin/logout')
}
