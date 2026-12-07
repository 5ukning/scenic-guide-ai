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
  planId: number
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

/** api.yaml GuidanceData（行进主屏）。 */
export interface GuidanceData {
  tripId: number
  planId: number
  dataBar: DataBar
  nodes: RouteNodeItem[]
  actions: GuidanceAction[]
  retreatAvailable: boolean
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

/** 手动校正里程与步数（仅允许前进）。 */
export function updateProgress(tripId: number, body: { planId?: number; walkedM?: number; steps?: number }) {
  return request.put<ProgressData>(`/trip/${tripId}/progress`, body)
}
