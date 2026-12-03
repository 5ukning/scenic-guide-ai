/**
 * 账号资料与修改密码接口封装。
 *
 *  - `GET /api/account/profile`（当前登录账号资料，游客 / 管理员共用）
 *  - `PUT /api/account/password`（修改密码）
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'

/** 当前账号资料。 */
export interface ProfileData {
  username: string
  role: 'VISITOR' | 'ADMIN' | 'OPERATOR'
  createdAt?: string
}

/** 修改密码请求。 */
export interface PasswordChangeRequest {
  oldPassword: string
  newPassword: string
}

/** 读取当前登录账号资料。 */
export function getProfile(): Promise<ProfileData> {
  return request.get<ProfileData>('/account/profile')
}

/** 修改当前账号密码。 */
export function changePassword(data: PasswordChangeRequest): Promise<void> {
  return request.put<void>('/account/password', data)
}
