import type { RouteRecordRaw } from 'vue-router'
import PlaceholderView from '@/views/PlaceholderView.vue'
import FaqList from '@/views/knowledge/FaqList.vue'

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
 *
 * 合并清单（框架负责人按此并入 router/index.ts）：
 * 1. 下列 path 为绝对路径，并入 MainLayout 的 children 时需去掉前缀斜杠：
 *    '/home' → 'home'、'/chat' → 'chat'、'/route' → 'route'、'/route/:id' → 'route/:id'；
 *    adminRouteFragment 同理改为 'admin'，其 children 改为 'admin/documents' 等相对路径。
 * 2. name 与全局既有记录重名（home / chat / route / admin），须替换原记录而非追加，
 *    避免 vue-router 重复 name 告警。
 * 3. '/home' 在全局指向 HomeView.vue，片段内是占位组件，合并时保留 HomeView，不要覆盖。
 * 4. 合并后在 router 实例上注册 `router.beforeEach(permissionGuard)`（见 ./permission.ts）。
 * 5. Sidebar 侧的硬编码菜单需替换为 `<Menu />`（见 ./Menu.vue），否则菜单不随角色变化。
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
      component: FaqList,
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
  {
    id: 'chat',
    title: '智能问答',
    path: '/chat',
    roles: VISITOR_ROLES,
    pageId: 'V-01',
    icon: '问',
  },
  {
    id: 'route',
    title: '路线推荐',
    path: '/route',
    roles: VISITOR_ROLES,
    pageId: 'V-02',
    icon: '线',
  },
  {
    id: 'admin',
    title: '后台管理',
    path: '/admin',
    roles: ADMIN_ROLES,
    pageId: 'A-02',
    icon: '管',
    children: [
      {
        id: 'admin-documents',
        title: '文档管理',
        path: '/admin/documents',
        roles: ADMIN_ROLES,
        pageId: 'A-03',
      },
      {
        id: 'admin-faqs',
        title: 'FAQ 管理',
        path: '/admin/faqs',
        roles: ADMIN_ROLES,
        pageId: 'A-04',
      },
      {
        id: 'admin-conversations',
        title: '会话列表',
        path: '/admin/conversations',
        roles: ADMIN_ROLES,
        pageId: 'A-05',
      },
      {
        id: 'admin-stats',
        title: '运营统计',
        path: '/admin/stats',
        roles: ADMIN_ROLES,
        pageId: 'A-07',
      },
      {
        id: 'admin-config',
        title: '系统配置',
        path: '/admin/config',
        roles: ADMIN_ROLES,
        pageId: 'A-08',
      },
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
      const children = filterRoutesByRole(source.children, role)
      // 子路由全部被裁剪时，父路由不再保留，避免生成只能进入空白页的入口
      if (children.length === 0) continue
      result.push({
        ...source,
        children,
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
