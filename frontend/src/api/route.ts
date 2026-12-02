/**
 * M3 路线接口封装。
 *
 * 字段与路径严格对齐仓库根目录 `api.yaml`：
 *  - `GET /api/route/recommendations`（按兴趣标签推荐，仅 ENABLED）
 *  - `GET /api/route/tags`（可选兴趣标签汇总）
 *  - `GET /api/route/{id}`（路线详情含站点）
 *  - `POST /api/route` / `PUT /api/route/{id}` / `DELETE /api/route/{id}`（M5 后台）
 * `request` 实例 baseURL 已含 `/api`，故此处路径省略 `/api` 前缀。
 */
import request from '@/common/request'
import type { PageResult } from '@/common/types'

/** api.yaml RouteItem。 */
export interface RouteItem {
  id: number
  name: string
  description?: string
  /** 兴趣标签，英文逗号分隔字符串。 */
  tags?: string
  status: 'ENABLED' | 'DISABLED'
}

/** api.yaml RouteSpot。 */
export interface RouteSpotItem {
  id?: number
  spotName: string
  sortOrder?: number
  highlight?: string
  sourceRef?: string
}

/** api.yaml RouteDetail = RouteItem + spots（sortOrder 升序）。 */
export interface RouteDetail extends RouteItem {
  spots: RouteSpotItem[]
}

/** api.yaml RouteSaveRequest。 */
export interface RouteSaveRequest {
  name: string
  description?: string
  tags?: string
  status?: 'ENABLED' | 'DISABLED'
  /** 传入则全量替换站点，不传保留原站点。 */
  spots?: RouteSpotItem[]
}

/** 按兴趣标签推荐路线；tags 逗号分隔多标签为 OR 语义。 */
export function listRouteRecommendations(params: {
  tags?: string
  current: number
  size: number
}): Promise<PageResult<RouteItem>> {
  return request.get<PageResult<RouteItem>>('/route/recommendations', { params })
}

/** 获取可选兴趣标签。 */
export function getRouteTags(): Promise<{ tags: string[] }> {
  return request.get<{ tags: string[] }>('/route/tags')
}

/** 路线详情（含站点列表）。 */
export function getRoute(id: number): Promise<RouteDetail> {
  return request.get<RouteDetail>(`/route/${id}`)
}

/** 新增路线（M5 后台）。 */
export function createRoute(data: RouteSaveRequest): Promise<RouteDetail> {
  return request.post<RouteDetail>('/route', data)
}

/** 编辑路线（M5 后台）；spots 传入则全量替换。 */
export function updateRoute(id: number, data: RouteSaveRequest): Promise<RouteDetail> {
  return request.put<RouteDetail>(`/route/${id}`, data)
}

/** 删除路线（M5 后台）。 */
export function deleteRoute(id: number): Promise<void> {
  return request.delete<void>(`/route/${id}`)
}
