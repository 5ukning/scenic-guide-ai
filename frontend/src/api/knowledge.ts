/**
 * M1 知识库 / FAQ 接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `GET /api/knowledge/faqs`（分页查询 FAQ）
 *  - `GET /api/knowledge/faqs/{id}`（查询单条）
 *  - `POST /api/knowledge/faqs`（新增）
 *  - `PUT /api/knowledge/faqs/{id}`（编辑）
 *  - `DELETE /api/knowledge/faqs/{id}`（删除）
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'
import type { PageResult } from '@/common/types'

/** api.yaml FaqItem。使用 type 别名以兼容 TablePage 泛型 Row 约束（Record<string, unknown>）。 */
export type FaqItem = {
  id: number
  question: string
  answer: string
  enabled: boolean
  createdAt: string
  updatedAt: string
}

/** api.yaml FaqSaveRequest。 */
export interface FaqSaveRequest {
  question: string
  answer: string
  enabled?: boolean
}

/** 分页查询 FAQ。 */
export function listFaqs(params: { current: number; size: number }): Promise<PageResult<FaqItem>> {
  return request.get<PageResult<FaqItem>>('/knowledge/faqs', { params })
}

/** 查询单条 FAQ。 */
export function getFaq(id: number): Promise<FaqItem> {
  return request.get<FaqItem>(`/knowledge/faqs/${id}`)
}

/** 新增 FAQ。 */
export function createFaq(data: FaqSaveRequest): Promise<FaqItem> {
  return request.post<FaqItem>('/knowledge/faqs', data)
}

/** 编辑 FAQ。 */
export function updateFaq(id: number, data: FaqSaveRequest): Promise<FaqItem> {
  return request.put<FaqItem>(`/knowledge/faqs/${id}`, data)
}

/** 删除 FAQ。 */
export function deleteFaq(id: number): Promise<void> {
  return request.delete<void>(`/knowledge/faqs/${id}`)
}
