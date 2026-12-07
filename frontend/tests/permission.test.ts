import { beforeEach, describe, expect, it, vi } from 'vitest'
import type { RouteLocationNormalized } from 'vue-router'
import { applyLoginData, clearRole, getCurrentRole, permissionGuard } from '@/common/permission'
import { LOGIN_PATH } from '@/common/request'

/**
 * 路由守卫与角色存储单测（T-V2-25）。
 *
 * 原 `routes.test.ts` 测的 `filterMenuByRole` 已随侧边栏改造移除，属于失效测试；
 * 这里改为覆盖真正生效的守卫逻辑：公共页放行、未登录跳登录、越权按角色回退。
 */

const ROLE_KEY = 'role'
const TOKEN_KEY = 'token'

class MemoryStorage {
  private map = new Map<string, string>()
  throwOnAccess = false

  getItem(key: string): string | null {
    if (this.throwOnAccess) throw new Error('SecurityError')
    return this.map.has(key) ? this.map.get(key)! : null
  }

  setItem(key: string, value: string): void {
    if (this.throwOnAccess) throw new Error('SecurityError')
    this.map.set(key, String(value))
  }

  removeItem(key: string): void {
    if (this.throwOnAccess) throw new Error('SecurityError')
    this.map.delete(key)
  }
}

let storage: MemoryStorage

function route(path: string, meta: Record<string, unknown> = {}): RouteLocationNormalized {
  return { path, fullPath: path, meta } as unknown as RouteLocationNormalized
}

describe('角色存储', () => {
  beforeEach(() => {
    storage = new MemoryStorage()
    Object.defineProperty(globalThis, 'localStorage', {
      value: storage,
      configurable: true,
      writable: true,
    })
  })

  it('没 token 时角色为空，即使 localStorage 里写着 ADMIN', () => {
    storage.setItem(ROLE_KEY, 'ADMIN')

    expect(getCurrentRole()).toBeNull()
  })

  it('登录后写入 token 与角色', () => {
    const role = applyLoginData({ token: 'jwt-token', role: 'ADMIN' })

    expect(role).toBe('ADMIN')
    expect(storage.getItem(TOKEN_KEY)).toBe('jwt-token')
    expect(storage.getItem(ROLE_KEY)).toBe('ADMIN')
  })

  it('非法角色值按游客处理（不猜成管理员）', () => {
    storage.setItem(TOKEN_KEY, 'jwt-token')
    storage.setItem(ROLE_KEY, 'SUPER_ADMIN')

    expect(getCurrentRole()).toBeNull()
  })

  it('clearRole 只清角色，不影响 token', () => {
    storage.setItem(TOKEN_KEY, 'jwt-token')
    storage.setItem(ROLE_KEY, 'ADMIN')

    clearRole()

    expect(storage.getItem(ROLE_KEY)).toBeNull()
    expect(storage.getItem(TOKEN_KEY)).toBe('jwt-token')
  })

  it('隐私模式（存储抛错）不阻断登录流程', () => {
    storage.throwOnAccess = true

    expect(() => applyLoginData({ token: 't', role: 'VISITOR' })).not.toThrow()
    expect(getCurrentRole()).toBeNull()
  })
})

describe('permissionGuard', () => {
  let next: ReturnType<typeof vi.fn>

  beforeEach(() => {
    storage = new MemoryStorage()
    Object.defineProperty(globalThis, 'localStorage', {
      value: storage,
      configurable: true,
      writable: true,
    })
    next = vi.fn()
  })

  it('登录页与账户页无条件放行（否则会与登录流程死锁）', () => {
    permissionGuard(route(LOGIN_PATH), route('/'), next)

    expect(next).toHaveBeenCalledWith()
  })

  it('标记 public 的页面未登录也放行', () => {
    permissionGuard(route('/welcome', { public: true }), route('/'), next)

    expect(next).toHaveBeenCalledWith()
  })

  it('未登录访问受限页跳登录并带上回跳地址', () => {
    permissionGuard(route('/trips'), route('/'), next)

    expect(next).toHaveBeenCalledWith({ path: LOGIN_PATH, query: { redirect: '/trips' } })
  })

  it('角色不匹配回退到欢迎页（游客访问后台）', () => {
    storage.setItem(TOKEN_KEY, 'jwt-token')
    storage.setItem(ROLE_KEY, 'VISITOR')

    permissionGuard(route('/admin', { roles: ['ADMIN', 'OPERATOR'] }), route('/'), next)

    expect(next).toHaveBeenCalledWith({ path: '/welcome' })
  })

  it('管理员越权时回退到后台首页而不是白屏', () => {
    storage.setItem(TOKEN_KEY, 'jwt-token')
    storage.setItem(ROLE_KEY, 'ADMIN')

    permissionGuard(route('/admin/stats', { roles: ['OPERATOR'] }), route('/'), next)

    expect(next).toHaveBeenCalledWith({ path: '/admin' })
  })

  it('角色命中即放行', () => {
    storage.setItem(TOKEN_KEY, 'jwt-token')
    storage.setItem(ROLE_KEY, 'OPERATOR')

    permissionGuard(route('/admin/realtime', { roles: ['ADMIN', 'OPERATOR'] }), route('/'), next)

    expect(next).toHaveBeenCalledWith()
  })

  it('页面没声明 roles 时不按角色拦截（只拦未登录）', () => {
    storage.setItem(TOKEN_KEY, 'jwt-token')
    storage.setItem(ROLE_KEY, 'VISITOR')

    permissionGuard(route('/welcome'), route('/'), next)

    expect(next).toHaveBeenCalledWith()
  })
})
