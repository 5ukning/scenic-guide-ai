/**
 * M1 知识库 / FAQ / 文档管理接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `GET /api/knowledge/faqs`（分页查询 FAQ）
 *  - `GET /api/knowledge/faqs/{id}`（查询单条）
 *  - `POST /api/knowledge/faqs`（新增）
 *  - `PUT /api/knowledge/faqs/{id}`（编辑）
 *  - `DELETE /api/knowledge/faqs/{id}`（删除）
 *  - `POST /api/knowledge/faqs/import`（批量导入 FAQ，txt 每行「问题<TAB>答案」）
 *  - `POST /api/knowledge/documents`（上传文档，multipart 字段名 file）
 *  - `GET /api/knowledge/documents`（分页查询文档）
 *  - `GET /api/knowledge/documents/{id}`（文档详情含切片）
 *  - `PUT /api/knowledge/documents/{id}`（编辑元信息）
 *  - `DELETE /api/knowledge/documents/{id}`（删除文档及切片）
 *  - `POST /api/knowledge/documents/{id}/reupload`（FAILED 重传）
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

/** 批量导入结果：失败明细格式「第N行: 原因」。 */
export interface FaqImportResult {
  successCount: number
  failCount: number
  errors: string[]
}

/** 批量导入 FAQ（txt 文件，每行「问题<TAB>答案」，空行与 # 注释跳过）。 */
export function importFaqs(file: File): Promise<FaqImportResult> {
  const form = new FormData()
  form.append('file', file)
  return request.post<FaqImportResult>('/knowledge/faqs/import', form)
}

// ---------- M1 文档管理 ----------

/** api.yaml DocumentCategory。 */
export type DocumentCategory =
  | '景区介绍'
  | '游览路线'
  | '历史文化'
  | '服务设施'
  | '常见问题'

/** api.yaml DocumentItem；chunkCount 为派生字段。 */
export type DocumentItem = {
  id: number
  title: string
  category?: DocumentCategory
  fileName: string
  fileType: string
  status: 'PENDING' | 'READY' | 'FAILED'
  uploaderId?: number
  chunkCount: number
  createdAt: string
  updatedAt: string
}

/** api.yaml DocumentChunk。 */
export interface DocumentChunkItem {
  id: number
  chunkIndex: number
  content: string
  source: string
  createdAt: string
}

/** api.yaml DocumentDetailResponse.data = DocumentItem + chunks。 */
export interface DocumentDetail extends DocumentItem {
  chunks: DocumentChunkItem[]
}

/** api.yaml DocumentUpdateRequest；状态流转受后端校验。 */
export interface DocumentUpdateRequest {
  title?: string
  category?: DocumentCategory
  status?: 'PENDING' | 'READY' | 'FAILED'
}

/** 分页查询知识库文档；category 可选筛选。 */
export function listDocuments(params: {
  category?: DocumentCategory
  current: number
  size: number
}): Promise<PageResult<DocumentItem>> {
  return request.get<PageResult<DocumentItem>>('/knowledge/documents', { params })
}

/** 文档详情（含切片列表）。 */
export function getDocument(id: number): Promise<DocumentDetail> {
  return request.get<DocumentDetail>(`/knowledge/documents/${id}`)
}

/** 上传知识库文档（txt/md/pdf，单文件 ≤10MB），自动切片建索引。 */
export function uploadDocument(data: {
  file: File
  title?: string
  source?: string
  category?: DocumentCategory
}): Promise<{ id: number; chunkCount: number }> {
  const form = new FormData()
  form.append('file', data.file)
  if (data.title) form.append('title', data.title)
  if (data.source) form.append('source', data.source)
  if (data.category) form.append('category', data.category)
  return request.post<{ id: number; chunkCount: number }>('/knowledge/documents', form)
}

/** 编辑文档元信息（不重建切片）。 */
export function updateDocument(
  id: number,
  data: DocumentUpdateRequest,
): Promise<DocumentItem> {
  return request.put<DocumentItem>(`/knowledge/documents/${id}`, data)
}

/** 删除文档及其切片。 */
export function deleteDocument(id: number): Promise<void> {
  return request.delete<void>(`/knowledge/documents/${id}`)
}

/** 重新上传文档（仅 FAILED 状态）。 */
export function reuploadDocument(
  id: number,
  data: { file: File; title?: string; source?: string; category?: DocumentCategory },
): Promise<{ id: number; chunkCount: number }> {
  const form = new FormData()
  form.append('file', data.file)
  if (data.title) form.append('title', data.title)
  if (data.source) form.append('source', data.source)
  if (data.category) form.append('category', data.category)
  return request.post<{ id: number; chunkCount: number }>(
    `/knowledge/documents/${id}/reupload`,
    form,
  )
}
