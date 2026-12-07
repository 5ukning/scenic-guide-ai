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
