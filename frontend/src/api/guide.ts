/**
 * v2.0 导览主链路接口封装（F1 入口 / F2 方案 / F3 行进 / F8 结算）。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml` 的 poi / trip 分组；
 * `request` 实例 baseURL 已含 `/api`，此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'

/** api.yaml PoiEntryItem。 */
export interface PoiEntryItem {
  id: number
  nodeCode: string
  name: string
  type: string
  entryGroup: 'OFFICIAL' | 'EXTRA' | null
  area?: string
  trail?: string
  elevM?: number | null
  lat?: number | null
  lng?: number | null
  coordStatus: string
  transfer?: string
  feature?: string
  sortNo?: number
}

/** api.yaml PoiNoteItem。 */
export interface PoiNoteItem {
  id?: number
  poiId?: number
  level: 1 | 2 | 3
  text: string
  source: string
  createdAt?: string
}

/** api.yaml PoiDetail。 */
export interface PoiDetail {
  id: number
  nodeCode: string
  name: string
  type: string
  trail?: string
  area?: string
  elevM?: number | null
  lat?: number | null
  lng?: number | null
  coordStatus: string
  confidence?: string
  sourceNote?: string
  entryGroup?: string | null
  transfer?: string
  feature?: string
  noteLine?: string | null
  notePara?: string | null
  noteDeep?: string | null
  notes: PoiNoteItem[]
  /** 同处设施（公厕 / 补给 / 停车场），按名称包含关系归属。 */
  facilities?: { poiId: number; nodeCode: string; name: string; noteLine?: string | null }[]
}

/** api.yaml PlanOption（方案卡）。 */
export interface PlanOption {
  optionKey: 'SUMMIT' | 'HALF' | 'LEISURE'
  name: string
  totalDistanceM: number
  totalDurationMin: number
  totalAscentM: number
  suitable: string[]
  keyNodes: string[]
  risks: string[]
  available: boolean
  reason?: string | null
  targetId: number | null
  exitId?: number | null
  latestRetreatAt: string
}

/** api.yaml PlanLegItem。 */
export interface PlanLegItem {
  seq: number
  fromPoiId: number
  fromPoi?: string
  fromCode?: string
  toPoiId: number
  toPoi?: string
  toCode?: string
  distanceM: number
  ascentM?: number
  durationMin: number
  arriveAt?: string | null
}

/** api.yaml PlanDetail。 */
export interface PlanDetail {
  planId: number | null
  tripId: number
  version: number
  status: 'ACTIVE' | 'SUPERSEDED' | 'COMPLETED' | 'ABANDONED'
  name: string
  reason?: string
  targetId: number
  exitId?: number | null
  branchPoiId?: number | null
  basedOnId?: number | null
  groupTag?: 'A' | 'B' | null
  meetPoiId?: number | null
  meetAt?: string | null
  totalDistanceM: number
  totalAscentM: number
  totalDurationMin: number
  plannedStartAt?: string | null
  etaAt?: string | null
  latestRetreatAt?: string | null
  legs: PlanLegItem[]
}

/** api.yaml TripPlanVersion。 */
export interface TripPlanVersion {
  planId: number
  version: number
  basedOnId?: number | null
  name: string
  status: string
  reason?: string
  groupTag?: string | null
  totalDistanceM: number
  totalAscentM: number
  totalDurationMin: number
  createdAt?: string
}

/** api.yaml TripDetail。 */
export interface TripDetail {
  tripId: number
  visitorId?: number
  entryPoiId: number
  entryNodeCode?: string
  entryName?: string
  startAt: string
  endAt?: string | null
  state: 'ACTIVE' | 'FINISHED' | 'ABANDONED'
  changeCount: number
  decisionCount: number
  planCount: number
  plans: TripPlanVersion[]
}

/** F1 入口列表：官方 5 个在前，编外 3 个在后。 */
export function getEntries(params?: { entryGroup?: 'OFFICIAL' | 'EXTRA'; area?: string }) {
  return request.get<PoiEntryItem[]>('/poi/entries', { params })
}

/** 首页必看 8 处（服务端定顺序，前端不重排）。 */
export function getPoiHighlights() {
  return request.get<PoiHighlightItem[]>('/poi/highlights')
}

/** 首页「必看」位：固定 8 处核心节点的摘要（名称 / 类型 / 一句话 / 海拔）。 */
export interface PoiHighlightItem {
  id: number
  nodeCode: string
  name: string
  type: string
  noteLine?: string | null
  elevM?: number | null
}

/** 节点详情：三档讲解 + 前后路段 + 同处设施。 */
export function getPoiDetail(id: number) {
  return request.get<PoiDetail>(`/poi/${id}`)
}

/** 单档或三档讲解。 */
export function getPoiNotes(id: number, level?: 1 | 2 | 3) {
  return request.get<{ poiId: number; nodeCode: string; name: string; notes: PoiNoteItem[] }>(
    `/poi/${id}/notes`,
    { params: level ? { level } : undefined },
  )
}

/** 创建行程（锚定入口，此后不变）。 */
export function createTrip(entryId: number) {
  return request.post<TripDetail>('/trip', { entryId })
}

/** 行程详情与版本链（刷新恢复上下文用）。 */
export function getTripDetail(tripId: number) {
  return request.get<TripDetail>(`/trip/${tripId}`)
}

/** 方案卡（2–3 张）。 */
export function listPlanOptions(tripId: number) {
  return request.get<PlanOption[]>(`/trip/${tripId}/plan-options`)
}

/** 按方案卡生成计划 v1。 */
export function createPlan(tripId: number, body: { optionKey: string; targetId?: number; exitId?: number }) {
  return request.post<PlanDetail>(`/trip/${tripId}/plans`, body)
}

/** 计划详情（路线条）。 */
export function getPlanDetail(tripId: number, planId: number) {
  return request.get<PlanDetail>(`/trip/${tripId}/plans/${planId}`)
}

/** api.yaml NodeBrief（差异摘要里的节点）。 */
export interface NodeBrief {
  poiId: number
  nodeCode?: string
  name?: string
}

/** api.yaml PlanDiff：只描述增减，不含确认动作。 */
export interface PlanDiff {
  fromPlanId: number | null
  toPlanId: number | null
  distanceDeltaM: number
  durationDeltaMin: number
  ascentDeltaM: number
  droppedNodes: NodeBrief[]
  keptNodes: NodeBrief[]
  exitChanged: boolean
}

/** api.yaml PlanChangeRequest。 */
export interface PlanChangeBody {
  targetId?: number
  exitId?: number | null
  branchPoiId?: number
  reason?: string
}

/** api.yaml PlanChangeResult（确认后落库的新版本）。 */
export interface PlanChangeResult {
  plan: PlanDetail
  diff: PlanDiff
}

/** api.yaml PlanChangePreview：只算不落库，plan.planId 与 diff.toPlanId 均为 null。 */
export interface PlanChangePreview {
  plan: PlanDetail
  diff: PlanDiff
}

/** 变更预览（V-15）：先看差异与双轨路线，点确认前不写库。 */
export function previewChange(tripId: number, planId: number, body: PlanChangeBody) {
  return request.get<PlanChangePreview>(`/trip/${tripId}/plans/${planId}/change-preview`, {
    params: body,
  })
}

/** 确认变更：派生新版本，旧版本置 SUPERSEDED 但保留，可随时切回。 */
export function changePlan(tripId: number, planId: number, body: PlanChangeBody) {
  return request.post<PlanChangeResult>(`/trip/${tripId}/plans/${planId}/change`, body)
}

/** 版本差异摘要（不传 againstId 时与上一版比较）。 */
export function getPlanDiff(tripId: number, planId: number, againstId?: number) {
  return request.get<PlanDiff>(`/trip/${tripId}/plans/${planId}/diff`, {
    params: againstId ? { againstId } : undefined,
  })
}

/** 恢复旧版本：派生新版本，不复活旧记录。 */
export function restorePlan(tripId: number, planId: number) {
  return request.post<PlanDetail>(`/trip/${tripId}/plans/${planId}/restore`)
}

/** 分队请求（api.yaml PlanSplitRequest）。 */
export interface PlanSplitBody {
  targetA: number
  targetB: number
  meetPoiId: number
  meetAt: string
}

/** api.yaml TripSplitResult：两条计划 + 汇合信息。 */
export interface TripSplitResult {
  plans: PlanDetail[]
  meetPoiId: number
  meetAt: string
}

/** 分队（F6）；不计入 changeCount。 */
export function splitTrip(tripId: number, body: PlanSplitBody) {
  return request.post<TripSplitResult>(`/trip/${tripId}/split`, body)
}

/** api.yaml DataBar（行进页数据条）。 */
export interface DataBar {
  walkedM: number
  elapsedS: number
  steps: number
  stepsSource: 'ESTIMATE' | 'SENSOR' | 'WECHAT'
  approx: boolean
  currentElevM?: number | null
  totalAscentM: number
  remainingM: number
  remainingMin: number
}

/** api.yaml RouteNodeItem（路线条节点）。 */
export interface RouteNodeItem {
  nodeCode: string
  name: string
  elevM?: number | null
  status: 'DONE' | 'CURRENT' | 'FUTURE'
  arriveAt?: string | null
  distanceFromStartM: number
}

/** api.yaml GuidanceData.actions。 */
export interface GuidanceAction {
  action: 'CHECKIN' | 'CHANGE' | 'DECISION' | 'SPLIT' | 'FINISH' | 'HELP'
  label: string
  enabled: boolean
  reason?: string | null
}

/** api.yaml NoticeItem.actions。 */
export interface NoticeAction {
  action: 'CHANGE' | 'RESCHEDULE' | 'HELP' | 'FINISH'
  label: string
}

/** api.yaml NoticeItem（顶部提示条）：封闭 > 超时未下撤 > 风险与天气。 */
export interface NoticeItem {
  kind: 'CLOSURE' | 'RISK' | 'OVERDUE' | 'OFFLINE'
  level: 'DANGER' | 'WARN' | 'INFO'
  title: string
  detail?: string | null
  targetCode?: string | null
  remindAt?: string | null
  actions: NoticeAction[]
}

/** api.yaml SplitContext（分队上下文）：只描述本队视角。 */
export interface SplitContext {
  groupTag: 'A' | 'B'
  meetPoiId?: number | null
  meetName?: string | null
  meetAt: string
  /** 距汇合时刻的分钟数；负数表示已过 */
  minutesToMeet: number
  arrivedAtMeet: boolean
  reminders: NoticeItem[]
  waitingAdvice?: string | null
}

/** api.yaml GuidanceData（行进主屏）。 */
export interface GuidanceData {
  tripId: number
  planId: number
  dataBar: DataBar
  nodes: RouteNodeItem[]
  actions: GuidanceAction[]
  retreatAvailable: boolean
  notices?: NoticeItem[]
  /** 分队上下文；没分队时为 null */
  split?: SplitContext | null
}

/** api.yaml ProgressData.nodeCard（节点卡）。 */
export interface NodeCardData {
  nodeCode: string
  name: string
  elevM?: number | null
  noteLine?: string | null
  notePara?: string | null
  noteDeep?: string | null
  plannedSegmentMin?: number
  actualSegmentMin?: number
}

/** api.yaml DecisionCard.options。 */
export interface DecisionOption {
  action: 'CONTINUE' | 'BACK' | 'CHANGE'
  label: string
  distanceM?: number
  durationMin?: number
  giveUp?: string | null
  targetId?: number | null
}

/** api.yaml DecisionCard（F4）：只在枢纽弹出，单次游览最多 3 张。 */
export interface DecisionCard {
  poiId: number
  nodeCode: string
  title: string
  reason: string
  options: DecisionOption[]
  latestRetreatAt: string
  remainingBeforeWarnMin?: number
}

/** api.yaml ProgressData。 */
export interface ProgressData {
  planId: number
  currentPoiId: number
  currentNodeCode: string
  currentNodeName: string
  checkedCodes: string[]
  walkedM: number
  elapsedS: number
  steps: number
  stepsSource: string
  updatedAt?: string
  nodeCard?: NodeCardData | null
  decisionCard?: DecisionCard | null
}

/** 行进主屏数据（不传 planId 时取当前 ACTIVE 计划）。 */
export function getGuidance(tripId: number, planId?: number) {
  return request.get<GuidanceData>(`/trip/${tripId}/guidance`, {
    params: planId ? { planId } : undefined,
  })
}

/** 节点打卡，返回节点卡数据。 */
export function checkin(tripId: number, body: { poiId?: number; nodeCode?: string; planId?: number }) {
  return request.post<ProgressData>(`/trip/${tripId}/progress/checkin`, body)
}

/** 查询某个节点的决策卡（不消耗次数；不传 poiId 恒为 null）。 */
export function getDecisionCard(tripId: number, poiId: number, planId?: number) {
  return request.get<DecisionCard | null>(`/trip/${tripId}/decision`, {
    params: planId ? { poiId, planId } : { poiId },
  })
}

/** 手动校正里程与步数（仅允许前进）。 */
export function updateProgress(tripId: number, body: { planId?: number; walkedM?: number; steps?: number }) {
  return request.put<ProgressData>(`/trip/${tripId}/progress`, body)
}

/** api.yaml SummaryStat（成绩单四数字）。 */
export interface SummaryStat {
  totalDistanceM: number
  totalAscentM: number
  totalElapsedS: number
  steps: number
  stepsSource: string
}

/** api.yaml ProfilePoint（剖面点）。 */
export interface ProfilePoint {
  nodeCode: string
  name: string
  elevM?: number | null
  cumDistanceM: number
  visited: boolean
  segmentMinutes?: number | null
}

/** api.yaml LegCompareItem（计划 vs 实际）。 */
export interface LegCompareItem {
  seq: number
  fromName?: string
  toName?: string
  plannedMin: number
  actualMin?: number | null
  over: boolean
}

/** api.yaml PlanChangeItem（变更记录）。 */
export interface PlanChangeItem {
  version: number
  reason: string
  name?: string
  createdAt?: string
}

/** api.yaml MissedItem（遗漏节点）。 */
export interface MissedItem {
  poiId: number
  nodeCode: string
  name: string
  oneLine?: string | null
}

/** api.yaml SummaryData（成绩单）。 */
export interface SummaryData {
  tripId: number
  completed: boolean
  stats: SummaryStat
  profile: ProfilePoint[]
  legCompare: LegCompareItem[]
  changes: PlanChangeItem[]
  missed: MissedItem[]
  nextSuggestion: string
  dataNote: string
}

/** api.yaml ShareData（分享卡）。 */
export interface ShareData {
  tripId: number
  title: string
  startAt?: string
  endAt?: string | null
  completed: boolean
  stats: SummaryStat
  nodeCount: number
  routeShape: { x: number; y: number }[]
  dataNote?: string
}

/** 结束行程并结算（未完成也可）。 */
export function finishTrip(tripId: number, planId: number) {
  return request.post<TripDetail>(`/trip/${tripId}/finish`, { planId })
}

/** 成绩单。 */
export function getSummary(tripId: number) {
  return request.get<SummaryData>(`/trip/${tripId}/summary`)
}

/** 分享卡数据（不含坐标）。 */
export function getShare(tripId: number) {
  return request.get<ShareData>(`/trip/${tripId}/share`)
}

/** 加入下次清单（幂等）。 */
export function addWishlist(tripId: number, poiId: number) {
  return request.post<WishlistItem>(`/trip/${tripId}/wishlist`, { poiId })
}

/** api.yaml PageResult。 */
export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

/** api.yaml TripItem（我的行程列表项）。 */
export interface TripItem {
  tripId: number
  visitorId?: number
  entryPoiId: number
  entryNodeCode?: string
  entryName?: string
  startAt: string
  endAt?: string | null
  state: 'ACTIVE' | 'FINISHED' | 'ABANDONED'
  changeCount?: number
  decisionCount?: number
  planCount?: number
  latestPlanName?: string | null
  latestVersion?: number | null
  latestPlanStatus?: string | null
  latestTotalDistanceM?: number | null
  latestTotalDurationMin?: number | null
}

/** 我的行程（分页，仅本人）。 */
export function getTripHistory(params?: { state?: string; current?: number; size?: number }) {
  return request.get<PageResult<TripItem>>('/trip/history', { params })
}

/** 下次清单（跨行程）。 */
export function getWishlist() {
  return request.get<WishlistItem[]>('/trip/wishlist')
}

/** 从下次清单删除（幂等）。 */
export function removeWishlist(poiId: number) {
  return request.delete<void>(`/trip/wishlist/${poiId}`)
}

/** api.yaml WishlistItem。 */
export interface WishlistItem {
  id: number
  poiId: number
  nodeCode: string
  name: string
  oneLine?: string | null
  sourceTripId?: number
  createdAt?: string
}

/** api.yaml HelpData.nearestExit：按当前节点在图上的最短路径算出，不是 GPS。 */
export interface HelpExit {
  poiId: number
  nodeCode: string
  name: string
  distanceM: number
  durationMin: number
  direction: string
}

/** api.yaml HelpData。 */
export interface HelpData {
  hotline: string
  police: string
  nearestExit?: HelpExit | null
  note?: string
}

/** api.yaml RealtimeItem：只含生效中的记录。 */
export interface RealtimeItem {
  id: number
  targetType: 'POI' | 'EDGE' | 'TRAIL' | 'ENTRY'
  targetCode?: string | null
  status: 'NORMAL' | 'CLOSED' | 'RISK'
  title: string
  detail?: string | null
  effectiveFrom: string
  effectiveTo?: string | null
  operator?: string | null
  createdAt?: string
}

/** 生效中的实时状态（封闭 / 风险 / 临时管制）。 */
export function getRealtimeStatus(params?: { targetType?: string; targetCode?: string }) {
  return request.get<RealtimeItem[]>('/realtime/status', { params })
}

/** 求助信息：只给电话与最近下撤点；不传 tripId 时只有电话。 */
export function getHelp(tripId?: number, planId?: number) {
  const params: Record<string, number> = {}
  if (tripId) params.tripId = tripId
  if (planId) params.planId = planId
  return request.get<HelpData>('/help', { params })
}

// ==================== 管理端（A-10 / A-11，需 ADMIN / OPERATOR） ====================

/** api.yaml PoiType 取值；节点类型不新增虚构类型。 */
export const POI_TYPES = [
  '入口',
  '枢纽',
  '山峰',
  '观景',
  '水景',
  '路段',
  '设施',
  '交通',
  '岔口',
  '地标',
  '打卡点',
  '终点',
] as const

/** api.yaml PoiItem（管理端列表项）。 */
export interface PoiAdminItem {
  id: number
  nodeCode: string
  name: string
  type: string
  trail?: string | null
  area?: string | null
  elevM?: number | null
  lat?: number | null
  lng?: number | null
  coordStatus?: string | null
  confidence?: string | null
  sourceNote?: string | null
  entryGroup?: 'OFFICIAL' | 'EXTRA' | null
  transfer?: string | null
  feature?: string | null
  status?: 'ENABLED' | 'DISABLED' | null
}

/** api.yaml PoiSaveRequest：三档讲解在服务层落到 poi_note。 */
export interface PoiSaveBody {
  nodeCode: string
  name: string
  type: string
  trail?: string | null
  area?: string | null
  elevM?: number | null
  lat?: number | null
  lng?: number | null
  coordStatus?: string | null
  confidence?: string | null
  entryGroup?: 'OFFICIAL' | 'EXTRA' | null
  transfer?: string | null
  feature?: string | null
  noteLine?: string | null
  notePara?: string | null
  noteDeep?: string | null
  sortNo?: number
  status?: 'ENABLED' | 'DISABLED'
}

/** api.yaml EdgeItem（路段，带派生节点编号与名称）。 */
export interface EdgeAdminItem {
  id: number
  fromPoiId: number
  fromCode?: string
  fromName?: string
  toPoiId: number
  toCode?: string
  toName?: string
  name?: string | null
  distanceM: number
  ascentM?: number
  descentM?: number
  durationMin: number
  surface?: 'PAVED' | 'STEP' | 'DIRT' | 'MIXED' | null
  difficulty?: number
  seasonal?: boolean
  closed?: boolean
  closeReason?: string | null
  bidirectional?: boolean
  sourceNote?: string | null
}

/** api.yaml EdgeSaveRequest。 */
export interface EdgeSaveBody {
  fromPoiId: number
  toPoiId: number
  name?: string | null
  distanceM: number
  ascentM?: number
  descentM?: number
  durationMin: number
  surface?: 'PAVED' | 'STEP' | 'DIRT' | 'MIXED'
  difficulty?: number
  seasonal?: boolean
  closed?: boolean
  closeReason?: string | null
  bidirectional?: boolean
  sourceNote: string
}

/** api.yaml RealtimeSaveRequest。 */
export interface RealtimeSaveBody {
  targetType: 'POI' | 'EDGE' | 'TRAIL' | 'ENTRY'
  targetCode?: string | null
  status: 'NORMAL' | 'CLOSED' | 'RISK'
  title: string
  detail?: string | null
  effectiveFrom: string
  effectiveTo?: string | null
}

export interface PoiAdminQuery {
  keyword?: string
  type?: string
  status?: string
  current?: number
  size?: number
}

export interface EdgeAdminQuery {
  fromPoiId?: number
  toPoiId?: number
  keyword?: string
  current?: number
  size?: number
}

export interface RealtimeAdminQuery {
  targetType?: string
  status?: string
  current?: number
  size?: number
}

/** 管理端节点分页（含 DISABLED）。 */
export function listAdminPoi(params: PoiAdminQuery) {
  return request.get<PageResult<PoiAdminItem>>('/admin/poi', { params })
}

/** 新增节点，返回落库后的节点。 */
export function createAdminPoi(body: PoiSaveBody) {
  return request.post<PoiAdminItem>('/admin/poi', body)
}

/** 编辑节点。 */
export function updateAdminPoi(id: number, body: PoiSaveBody) {
  return request.put<PoiAdminItem>(`/admin/poi/${id}`, body)
}

/** 删除节点；被路段或历史行程引用时后端返回 400。 */
export function deleteAdminPoi(id: number) {
  return request.delete<void>(`/admin/poi/${id}`)
}

/** 管理端路段分页。 */
export function listAdminEdge(params: EdgeAdminQuery) {
  return request.get<PageResult<EdgeAdminItem>>('/admin/edge', { params })
}

/** 新增路段。 */
export function createAdminEdge(body: EdgeSaveBody) {
  return request.post<EdgeAdminItem>('/admin/edge', body)
}

/** 编辑路段。 */
export function updateAdminEdge(id: number, body: EdgeSaveBody) {
  return request.put<EdgeAdminItem>(`/admin/edge/${id}`, body)
}

/** 删除路段；被历史行程引用时后端返回 400。 */
export function deleteAdminEdge(id: number) {
  return request.delete<void>(`/admin/edge/${id}`)
}

/** 管理端实时状态分页（含已失效记录）。 */
export function listAdminRealtime(params: RealtimeAdminQuery) {
  return request.get<PageResult<RealtimeItem>>('/admin/realtime', { params })
}

/** 新增实时状态；写入即失效图缓存。 */
export function createAdminRealtime(body: RealtimeSaveBody) {
  return request.post<RealtimeItem>('/admin/realtime', body)
}

/** 编辑实时状态；status 置 NORMAL 即解除封闭。 */
export function updateAdminRealtime(id: number, body: RealtimeSaveBody) {
  return request.put<RealtimeItem>(`/admin/realtime/${id}`, body)
}

/** 删除实时状态。 */
export function deleteAdminRealtime(id: number) {
  return request.delete<void>(`/admin/realtime/${id}`)
}
