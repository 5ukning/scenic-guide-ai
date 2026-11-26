import type { RouteRecordRaw } from 'vue-router'
import PlaceholderView from '@/views/PlaceholderView.vue'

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

export interface MenuItem {
  id: string
  title: string
  path: string
  roles: readonly AppRole[]
  pageId?: string
  icon?: string
  children?: MenuItem[]
}

/**
 * 路由注册片段：只导出，不在此注册 router。
 * 合并方式：由框架负责人替换全局路由中的同名记录，并将 adminRouteFragment.children 并入 /admin。
 */
export const visitorRouteFragments: RouteRecordRaw[] = [
  {
    path: '/home',
    name: 'home',
    component: PlaceholderView,
    meta: { title: '首页', pageId: 'V-00', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/chat',
    name: 'chat',
    component: PlaceholderView,
    meta: { title: '智能问答', pageId: 'V-01', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/route',
    name: 'route',
    component: PlaceholderView,
    meta: { title: '路线推荐', pageId: 'V-02', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/route/:id',
    name: 'route-detail',
    component: PlaceholderView,
    meta: { title: '路线详情', pageId: 'V-03', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
]

export const adminRouteFragment: RouteRecordRaw = {
  path: '/admin',
  name: 'admin',
  component: PlaceholderView,
  meta: { title: '后台首页', pageId: 'A-02', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  children: [
    {
      path: '',
      name: 'admin-home',
      component: PlaceholderView,
      meta: { title: '概览', pageId: 'A-02', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
    {
      path: 'documents',
      name: 'admin-documents',
      component: PlaceholderView,
      meta: { title: '文档管理', pageId: 'A-03', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
    {
      path: 'faqs',
      name: 'admin-faqs',
      component: PlaceholderView,
      meta: { title: 'FAQ 管理', pageId: 'A-04', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
    {
      path: 'conversations',
      name: 'admin-conversations',
      component: PlaceholderView,
      meta: { title: '会话列表', pageId: 'A-05', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
    {
      path: 'conversations/:id',
      name: 'admin-message-detail',
      component: PlaceholderView,
      meta: { title: '消息详情', pageId: 'A-06', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
    {
      path: 'stats',
      name: 'admin-stats',
      component: PlaceholderView,
      meta: { title: '运营统计', pageId: 'A-07', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
    {
      path: 'config',
      name: 'admin-config',
      component: PlaceholderView,
      meta: { title: '系统配置', pageId: 'A-08', roles: ADMIN_ROLES } satisfies AppRouteMeta,
    },
  ],
}

export const routeFragments: RouteRecordRaw[] = [...visitorRouteFragments, adminRouteFragment]

/** 菜单元数据：后台登录返回 role 后，由 filterMenuByRole 按角色过滤生成可见菜单。 */
export const menuItems: MenuItem[] = [
  { id: 'home', title: '首页', path: '/home', roles: VISITOR_ROLES, pageId: 'V-00', icon: '首' },
  { id: 'chat', title: '智能问答', path: '/chat', roles: VISITOR_ROLES, pageId: 'V-01', icon: '问' },
  { id: 'route', title: '路线推荐', path: '/route', roles: VISITOR_ROLES, pageId: 'V-02', icon: '线' },
  {
    id: 'admin',
    title: '后台管理',
    path: '/admin',
    roles: ADMIN_ROLES,
    pageId: 'A-02',
    icon: '管',
    children: [
      { id: 'admin-documents', title: '文档管理', path: '/admin/documents', roles: ADMIN_ROLES, pageId: 'A-03' },
      { id: 'admin-faqs', title: 'FAQ 管理', path: '/admin/faqs', roles: ADMIN_ROLES, pageId: 'A-04' },
      { id: 'admin-conversations', title: '会话列表', path: '/admin/conversations', roles: ADMIN_ROLES, pageId: 'A-05' },
      { id: 'admin-stats', title: '运营统计', path: '/admin/stats', roles: ADMIN_ROLES, pageId: 'A-07' },
      { id: 'admin-config', title: '系统配置', path: '/admin/config', roles: ADMIN_ROLES, pageId: 'A-08' },
    ],
  },
]

type RouteWithChildren = RouteRecordRaw & { children?: RouteRecordRaw[] }

export function filterRoutesByRole(
  routes: readonly RouteRecordRaw[],
  role: AppRole | null,
): RouteRecordRaw[] {
  const result: RouteRecordRaw[] = []
  for (const route of routes) {
    const source = route as RouteWithChildren
    const meta = source.meta as AppRouteMeta | undefined
    if (meta?.public !== true && (!role || !meta?.roles?.includes(role))) continue
    if (source.children?.length) {
      result.push({
        ...source,
        children: filterRoutesByRole(source.children, role),
      } as RouteRecordRaw)
    } else {
      result.push(route)
    }
  }
  return result
}

export function filterMenuByRole(items: readonly MenuItem[], role: AppRole | null): MenuItem[] {
  if (!role) return []
  const result: MenuItem[] = []
  for (const item of items) {
    if (!item.roles.includes(role)) continue
    const children = item.children ? filterMenuByRole(item.children, role) : undefined
    result.push({ ...item, ...(children?.length ? { children } : {}) })
  }
  return result
}
