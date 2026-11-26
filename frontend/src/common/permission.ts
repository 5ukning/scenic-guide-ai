import type {
  NavigationGuardWithThis,
  RouteLocationNormalized,
  RouteRecordRaw,
} from 'vue-router'
import { LOGIN_PATH, TOKEN_STORAGE_KEY } from './request'
import { showToast } from './toast'
import {
  type AppRole,
  type AppRouteMeta,
  filterRoutesByRole,
  routeFragments,
} from './routes'

export const ROLE_STORAGE_KEY = 'role'

function isAppRole(value: string | null): value is AppRole {
  return value === 'VISITOR' || value === 'ADMIN' || value === 'OPERATOR'
}

function hasToken(): boolean {
  try {
    return Boolean(localStorage.getItem(TOKEN_STORAGE_KEY))
  } catch {
    return false
  }
}

/** 登录接口返回 Result.data 后调用，token 与 role 的字段均来自 api.yaml。 */
export function applyLoginData(data: { token?: string; role?: string }): AppRole | null {
  if (data.token) {
    try {
      localStorage.setItem(TOKEN_STORAGE_KEY, data.token)
    } catch {
      // 隐私模式下 localStorage 不可用时，不阻断登录流程
    }
  }
  if (data.role) {
    try {
      localStorage.setItem(ROLE_STORAGE_KEY, data.role)
    } catch {
      // 同上
    }
  }
  return getCurrentRole()
}

export function getCurrentRole(): AppRole | null {
  if (!hasToken()) return null
  try {
    const role = localStorage.getItem(ROLE_STORAGE_KEY)
    return isAppRole(role) ? role : null
  } catch {
    return null
  }
}

export function clearRole(): void {
  try {
    localStorage.removeItem(ROLE_STORAGE_KEY)
  } catch {
    // 忽略存储不可用
  }
}

function metaOf(to: RouteLocationNormalized): AppRouteMeta {
  return (to.meta ?? {}) as unknown as AppRouteMeta
}

/** 路由守卫片段：供框架负责人在全局 router 上 beforeEach 注册。 */
export const permissionGuard: NavigationGuardWithThis<undefined> = (to, _from, next) => {
  const meta = metaOf(to)
  if (meta.public === true) {
    next()
    return
  }
  if (!hasToken()) {
    next({ path: LOGIN_PATH, query: { redirect: to.fullPath } })
    return
  }
  const role = getCurrentRole()
  const allowed = meta.roles
  if (allowed && allowed.length > 0 && (!role || !allowed.includes(role))) {
    showToast('没有权限访问该页面', 'warning')
    next(false)
    return
  }
  next()
}

/** 按当前角色裁剪路由片段，供框架负责人合并时参考。 */
export function getAccessibleRoutes(): RouteRecordRaw[] {
  return filterRoutesByRole(routeFragments, getCurrentRole())
}
