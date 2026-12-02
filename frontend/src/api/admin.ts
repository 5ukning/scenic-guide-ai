/**
 * M5 后台配置接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `GET /api/admin/permissions` / `PUT /api/admin/permissions`（文档权限维护）
 *  - `GET /api/admin/config/welcome` / `PUT /api/admin/config/welcome`（欢迎语读写）
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'

/** api.yaml SystemConfigItem。 */
export interface SystemConfigItem {
  configKey: string
  configValue: string
  updatedAt?: string
}

/** api.yaml DocumentPermissionItem。 */
export interface DocumentPermissionItem {
  id: number
  documentId: number
  role: string
  permission: 'VIEW' | 'EDIT'
  createdAt: string
}

/** api.yaml DocumentPermissionUpdateRequest；按文档全量替换权限规则。 */
export interface DocumentPermissionUpdateRequest {
  documentId: number
  permissions: Array<{ role: string; permission: 'VIEW' | 'EDIT' }>
}

/** 查询知识库文档权限列表。 */
export function listDocumentPermissions(): Promise<{ records: DocumentPermissionItem[] }> {
  return request.get<{ records: DocumentPermissionItem[] }>('/admin/permissions')
}

/** 按文档批量维护权限规则，返回全量权限列表。 */
export function updateDocumentPermissions(
  data: DocumentPermissionUpdateRequest,
): Promise<{ records: DocumentPermissionItem[] }> {
  return request.put<{ records: DocumentPermissionItem[] }>('/admin/permissions', data)
}

/** 读取欢迎语配置。 */
export function getWelcomeConfig(): Promise<SystemConfigItem> {
  return request.get<SystemConfigItem>('/admin/config/welcome')
}

/** 保存欢迎语配置。 */
export function updateWelcomeConfig(configValue: string): Promise<SystemConfigItem> {
  return request.put<SystemConfigItem>('/admin/config/welcome', { configValue })
}

/** 欢迎页三项文案（欢迎语 / 首次提示 / 免责声明）。 */
export interface WelcomeDetailData {
  welcomeMessage: string
  firstTip: string
  disclaimer: string
}

/** 读取欢迎页三项文案。 */
export function getWelcomeDetail(): Promise<WelcomeDetailData> {
  return request.get<WelcomeDetailData>('/admin/config/welcome-detail')
}

/** 保存欢迎页三项文案。 */
export function updateWelcomeDetail(data: WelcomeDetailData): Promise<WelcomeDetailData> {
  return request.put<WelcomeDetailData>('/admin/config/welcome-detail', data)
}
