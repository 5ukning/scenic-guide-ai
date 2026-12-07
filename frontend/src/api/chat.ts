/**
 * M2 问答 / 评价接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `POST /api/chat/ask`（提问）
 *  - `GET /api/chat/welcome`（欢迎语）
 *  - `GET /api/chat/conversations/{id}/messages`（游客自身会话消息）
 *  - `POST /api/feedback`（满意度评价）
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'

/** api.yaml SourceRef：知识库命中时 chunkId / documentTitle 有值，FAQ 命中时为空。 */
export interface SourceRef {
  chunkId?: number
  documentTitle?: string
  source: string
  snippet: string
}

/** api.yaml ChatRequest。 */
export interface ChatRequest {
  conversationId?: number | null
  question: string
  /** 问答模式：NORMAL 常速 / DEEP 深度讲解 / SEARCH 知识库检索。 */
  mode?: 'NORMAL' | 'DEEP' | 'SEARCH'
  /** 可选：行进页「问一句」带上当前行程，后端据此注入行程上下文。 */
  tripId?: number
  /** 可选：分队后指明问的是哪一队。 */
  planId?: number
}

/** 游客端历史会话摘要（GET /api/chat/conversations）。 */
export interface VisitorConversationItem {
  id: number
  title: string
  lastMessage?: string | null
  messageCount: number
  archived: boolean
  createdAt: string
  updatedAt: string
}

/** 会话更新请求：标题与归档标记均可选。 */
export interface ConversationUpdateRequest {
  title?: string
  archived?: boolean
}

/** api.yaml ChatResponse.data。 */
export interface ChatAnswerData {
  conversationId: number
  answer: string
  sources: SourceRef[]
}

/** api.yaml WelcomeResponse.data。 */
export interface WelcomeData {
  configValue: string
  /** 欢迎页「首次使用提示」，后台可配置。 */
  firstTip?: string
  /** 欢迎页免责声明，后台可配置。 */
  disclaimer?: string
}

/** api.yaml MessageItem。 */
export interface ChatMessageItem {
  id: number
  conversationId: number
  role: 'VISITOR' | 'ASSISTANT'
  content: string
  sources?: SourceRef[] | null
  createdAt: string
}

/** api.yaml MessageListResponse.data。 */
export interface MessageListData {
  conversationId: number
  records: ChatMessageItem[]
}

/** api.yaml FeedbackRequest。 */
export interface FeedbackRequest {
  conversationId: number
  rating: number
}

/** 提问并获取带来源标注的回答。 */
export function askChat(data: ChatRequest): Promise<ChatAnswerData> {
  return request.post<ChatAnswerData>('/chat/ask', data)
}

/** 获取问答入口欢迎语。 */
export function getChatWelcome(): Promise<WelcomeData> {
  return request.get<WelcomeData>('/chat/welcome')
}

/** 游客查看自身会话消息（时间正序）。 */
export function listChatMessages(conversationId: number): Promise<MessageListData> {
  return request.get<MessageListData>(`/chat/conversations/${conversationId}/messages`)
}

/** 提交会话满意度评价（1~5 分）。 */
export function submitFeedback(data: FeedbackRequest): Promise<{ id: number }> {
  return request.post<{ id: number }>('/feedback', data)
}

/** 当前游客的历史会话列表；keyword 匹配标题或消息正文。 */
export function listConversations(params?: {
  keyword?: string
  archived?: boolean
}): Promise<VisitorConversationItem[]> {
  return request.get<VisitorConversationItem[]>('/chat/conversations', { params })
}

/** 重命名 / 归档 / 取消归档会话。 */
export function updateConversation(
  id: number,
  data: ConversationUpdateRequest,
): Promise<VisitorConversationItem> {
  return request.put<VisitorConversationItem>(`/chat/conversations/${id}`, data)
}

/** 删除会话及其全部消息。 */
export function deleteConversation(id: number): Promise<void> {
  return request.delete<void>(`/chat/conversations/${id}`)
}
