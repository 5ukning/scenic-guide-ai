/**
 * 契约示例数据（Mock）。
 *
 * 用途：T-A01「契约定版与 mock」交付物，供前端在后端接口就绪前并行开发 / 联调参考。
 * 约束：
 *  - 字段名、类型、枚举严格对齐仓库根目录 `api.yaml`（components.schemas），禁止另起别名；
 *  - 本文件只是「示例响应数据」，不是接口契约副本，契约唯一来源仍是根目录 `api.yaml`；
 *  - 统一返回体 { code, message, data } 与分页 { records, total, current, size } 已在
 *    `@/common/request`、`@/common/types` 中定义，此处只提供各接口 `data` 的示例值。
 */
import type { PageResult } from '@/common/types'

/** 登录响应 data（api.yaml LoginResponse）。 */
export const loginData = {
  token: 'mock-jwt-token',
  expiresIn: 7200,
  role: 'ADMIN',
}

/** 欢迎语响应 data（api.yaml WelcomeResponse）。 */
export const welcomeData = {
  configValue: '您好，欢迎来到青岚山景区智能导览，请问有什么可以帮您？',
}

/** 文档分类（api.yaml DocumentCategory）。 */
export const documentCategories = ['景区介绍', '游览路线', '历史文化', '服务设施', '常见问题'] as const

/** 文档摘要（api.yaml DocumentItem）。 */
export const documentItem = {
  id: 1,
  title: '青岚山景区概览',
  category: '景区介绍',
  fileName: 'qinglan-overview.txt',
  fileType: 'txt',
  status: 'READY',
  uploaderId: 1,
  chunkCount: 3,
  createdAt: '2026-11-18 10:00:00',
  updatedAt: '2026-11-18 10:05:00',
}

/** 文档切片（api.yaml DocumentChunk）。 */
export const documentChunk = {
  id: 1,
  chunkIndex: 0,
  content: '青岚山景区位于城南，占地约 3 平方公里，湖畔步道全长 2 公里，适合散步与摄影。',
  source: '景区概览',
  createdAt: '2026-11-18 11:00:00',
}

/** 文档列表响应 data（api.yaml DocumentListResponse）。 */
export const documentListData: PageResult = {
  records: [documentItem],
  total: 5,
  current: 1,
  size: 10,
}

/** 文档详情响应 data（api.yaml DocumentDetailResponse）。 */
export const documentDetailData = {
  ...documentItem,
  chunks: [documentChunk],
}

/** 上传/重新上传响应 data（api.yaml DocumentUploadResponse）。 */
export const documentUploadData = { id: 1, chunkCount: 3 }

/** FAQ 条目（api.yaml FaqItem）。 */
export const faqItem = {
  id: 1,
  question: '景区每天几点开放？',
  answer: '景区每日 08:30—17:00 开放，节假日延长至 18:00。',
  enabled: true,
  createdAt: '2026-11-19 09:00:00',
  updatedAt: '2026-11-19 09:00:00',
}

/** FAQ 列表响应 data（api.yaml FaqListResponse）。 */
export const faqListData: PageResult = {
  records: [faqItem],
  total: 10,
  current: 1,
  size: 10,
}

/** FAQ 批量导入响应 data（api.yaml FaqImportResponse）。 */
export const faqImportData = {
  successCount: 8,
  failCount: 1,
  errors: ['第3行: 缺少答案'],
}

/** 来源片段（api.yaml SourceRef）。 */
export const sourceRef = {
  chunkId: 7,
  documentTitle: '游览路线指南',
  source: '亲子路线章节',
  snippet: '亲子路线建议从东门进入，先游览湖畔步道，再参观自然博物馆，全程约 2 小时。',
}

/** 提问响应 data（api.yaml ChatResponse）。 */
export const chatData = {
  conversationId: 1,
  answer: '推荐亲子路线：东门 → 湖畔步道 → 自然博物馆，全程约 2 小时。',
  sources: [sourceRef],
}

/** 会话消息（api.yaml MessageItem）。 */
export const messageItem = {
  id: 2,
  conversationId: 1,
  role: 'ASSISTANT',
  content: '景区每日 08:30—17:00 开放，节假日延长至 18:00。',
  sources: [sourceRef],
  createdAt: '2026-11-20 09:15:12',
}

/** 消息列表响应 data（api.yaml MessageListResponse）。 */
export const messageListData = {
  conversationId: 1,
  records: [messageItem],
}

/** 满意度提交响应 data（api.yaml FeedbackResponse）。 */
export const feedbackData = { id: 1 }

/** 路线标签响应 data（api.yaml RouteTagsResponse）。 */
export const routeTagsData = {
  tags: ['历史', '文化', '自然风光', '摄影', '亲子', '科普', '夜游'],
}

/** 路线摘要（api.yaml RouteItem）。 */
export const routeItem = {
  id: 1,
  name: '亲子轻松游',
  description: '适合家庭带儿童游览，节奏舒缓。',
  tags: '亲子,科普',
  status: 'ENABLED',
}

/** 路线站点（api.yaml RouteSpot）。 */
export const routeSpot = {
  id: 1,
  spotName: '东门入口',
  sortOrder: 1,
  highlight: '集合与购票，领取导览图。',
  sourceRef: 'kb_chunk:7',
}

/** 路线详情（api.yaml RouteDetail）。 */
export const routeDetailData = {
  ...routeItem,
  spots: [routeSpot],
}

/** 路线列表响应 data（api.yaml RouteListResponse）。 */
export const routeListData: PageResult = {
  records: [routeItem],
  total: 4,
  current: 1,
  size: 10,
}

/** 运营统计概览响应 data（api.yaml StatsResponse）。 */
export const statsOverviewData = {
  serviceCount: 3,
  popularQuestions: [{ question: '景区每天几点开放？', count: 2 }],
  satisfactionAvg: 4.7,
}

/** 会话摘要（api.yaml ConversationItem）。 */
export const conversationItem = {
  id: 1,
  visitorRef: 'visitor01',
  title: '景区开放时间咨询',
  messageCount: 2,
  createdAt: '2026-11-20 09:15:00',
  updatedAt: '2026-11-20 09:15:12',
}

/** 会话列表响应 data（api.yaml ConversationListResponse）。 */
export const conversationListData: PageResult = {
  records: [conversationItem],
  total: 3,
  current: 1,
  size: 10,
}

/** 热门问题响应 data（api.yaml HotQuestionsResponse）。 */
export const hotQuestionsData = {
  popularQuestions: [{ question: '景区每天几点开放？', count: 2 }],
}

/** 满意度统计响应 data（api.yaml SatisfactionResponse）。 */
export const satisfactionData = { satisfactionAvg: 4.7, count: 3 }

/** 文档权限规则（api.yaml DocumentPermissionItem）。 */
export const documentPermissionItem = {
  id: 1,
  documentId: 1,
  role: 'ADMIN',
  permission: 'EDIT',
  createdAt: '2026-11-20 08:00:00',
}

/** 文档权限列表响应 data（api.yaml DocumentPermissionListResponse）。 */
export const documentPermissionListData = {
  records: [documentPermissionItem],
}

/** 系统配置项（api.yaml SystemConfigItem）。 */
export const systemConfigItem = {
  configKey: 'welcome_message',
  configValue: '您好，欢迎来到青岚山景区智能导览，请问有什么可以帮您？',
  updatedAt: '2026-11-18 09:00:00',
}
