/**
 * M4 统计接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `GET /api/stats/overview`（运营概览：会话数/热门问题/满意度）
 *  - `GET /api/stats/conversations`（会话列表分页）
 *  - `GET /api/stats/conversations/{id}/messages`（会话消息明细）
 *  - `GET /api/stats/hot-questions` / `GET /api/stats/satisfaction`
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'
import type { PageResult } from '@/common/types'
import type { SourceRef } from '@/api/chat'

/** api.yaml popularQuestions 数组元素。 */
export interface PopularQuestion {
  question: string
  count: number
}

/** api.yaml StatsResponse.data。 */
export interface StatsOverviewData {
  serviceCount: number
  popularQuestions: PopularQuestion[]
  /** 平均满意度，无评价时为 null。 */
  satisfactionAvg: number | null
}

/** api.yaml ConversationItem；messageCount 为派生字段。 */
export interface ConversationItem {
  id: number
  visitorRef?: string
  title?: string
  messageCount: number
  createdAt: string
  updatedAt: string
}

/** api.yaml MessageItem（管理端会话明细）。 */
export interface StatsMessageItem {
  id: number
  conversationId: number
  role: 'VISITOR' | 'ASSISTANT'
  content: string
  sources?: SourceRef[] | null
  createdAt: string
}

/** api.yaml SatisfactionResponse.data。 */
export interface SatisfactionData {
  satisfactionAvg: number | null
  count: number
}

/** 时间范围参数：ISO 8601 datetime。 */
export interface TimeRange {
  from?: string
  to?: string
}

/** 运营统计概览。 */
export function getStatsOverview(params?: TimeRange): Promise<StatsOverviewData> {
  return request.get<StatsOverviewData>('/stats/overview', { params })
}

/** 分页查询会话列表。 */
export function listConversations(params: TimeRange & { current: number; size: number }): Promise<PageResult<ConversationItem>> {
  return request.get<PageResult<ConversationItem>>('/stats/conversations', { params })
}

/** 会话消息明细（管理端视角，时间正序）。 */
export function listConversationMessages(id: number): Promise<{ conversationId: number; records: StatsMessageItem[] }> {
  return request.get<{ conversationId: number; records: StatsMessageItem[] }>(`/stats/conversations/${id}/messages`)
}

/** 热门问题统计。 */
export function getHotQuestions(params?: TimeRange & { limit?: number }): Promise<PageResult<PopularQuestion>> {
  return request.get<PageResult<PopularQuestion>>('/stats/hot-questions', { params })
}

/** 满意度统计。 */
export function getSatisfaction(params?: TimeRange): Promise<SatisfactionData> {
  return request.get<SatisfactionData>('/stats/satisfaction', { params })
}
