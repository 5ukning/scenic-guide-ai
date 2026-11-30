import type { RouteRecordRaw } from 'vue-router'

/** 角色取值来自 api.yaml LoginResponse.role 与角色设计（admin_user.role）。 */
export type AppRole = 'VISITOR' | 'ADMIN' | 'OPERATOR'

export const VISITOR_ROLES: readonly AppRole[] = ['VISITOR']
export const ADMIN_ROLES: readonly AppRole[] = ['ADMIN', 'OPERATOR']

export interface AppRouteMeta {
  title: string
  pageId?: string
  roles?: readonly AppRole[]
  hidden?: boolean
  public?: boolean
}

/** 路由片段类型（供 router/index.ts 合并参考；当前直接内联在 router 中）。 */
export type RouteWithChildren = RouteRecordRaw & { children?: RouteRecordRaw[] }
