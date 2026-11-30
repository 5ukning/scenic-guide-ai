import type { NavigationGuardWithThis, RouteLocationNormalized, RouteRecordRaw } from 'vue-router'
import { LOGIN_PATH, TOKEN_STORAGE_KEY } from './request'
import { showToast } from './toast'
import {
  ADMIN_ROLES,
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

/** 角色不匹配时的回退页：管理员回后台，游客回首页，避免 next(false) 造成白屏。 */
function fallbackPathForRole(role: AppRole | null): string {
  return role && ADMIN_ROLES.includes(role) ? '/admin' : '/home'
}

/**
 * 路由守卫片段：供框架负责人在全局 router 上 beforeEach 注册。
 *
 * 注意：本守卫只做交互层兜底，role 存于 localStorage 可被篡改，
 * 真实权限一律以后端返回的 403（ErrorCode.FORBIDDEN）为准。
 */
export const permissionGuard: NavigationGuardWithThis<undefined> = (to, _from, next) => {
  // 登录页必须无条件放行：全局 /login 路由不带 meta.public，
  // 若在此拦截，未登录时会形成「跳登录 → 又被拦截 → 再跳登录」的死循环。
  if (to.path === LOGIN_PATH) {
    next()
    return
  }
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
    next({ path: fallbackPathForRole(role) })
    return
  }
  next()
}

/** 按当前角色裁剪路由片段，供框架负责人合并时参考。 */
export function getAccessibleRoutes(): RouteRecordRaw[] {
  return filterRoutesByRole(routeFragments, getCurrentRole())
}
