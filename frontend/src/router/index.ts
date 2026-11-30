import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import MainLayout from '@/layout/MainLayout.vue'
import { permissionGuard } from '@/common/permission'
import { adminRouteFragment, visitorRouteFragments } from '@/common/routes'
import HomeView from '@/views/HomeView.vue'
import AdminHome from '@/views/admin/AdminHome.vue'

/**
 * 合并 routes.ts 的路由片段（见 common/routes.ts 顶部「合并清单」）：
 *  - 片段 path 为绝对路径，并入 MainLayout children 时去掉前缀斜杠；
 *  - home 保留 HomeView（片段内为占位组件）；
 *  - admin 概览（admin-home）替换为 AdminHome；
 *  - 其余沿用片段（含 roles meta，供 permissionGuard 按角色拦截）。
 */
function toChild(route: RouteRecordRaw): RouteRecordRaw {
  return { ...route, path: route.path.replace(/^\//, '') } as RouteRecordRaw
}

const adminChildren: RouteRecordRaw[] = (adminRouteFragment.children ?? []).map((child) =>
  child.name === 'admin-home' ? ({ ...child, component: AdminHome } as RouteRecordRaw) : child,
)

const mainChildren: RouteRecordRaw[] = [
  { path: '', redirect: '/home' },
  ...visitorRouteFragments.map((fragment) =>
    fragment.name === 'home'
      ? toChild({ ...fragment, component: HomeView } as RouteRecordRaw)
      : toChild(fragment),
  ),
  { ...adminRouteFragment, path: 'admin', children: adminChildren } as RouteRecordRaw,
]

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: MainLayout,
    children: mainChildren,
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// 全局登录与角色守卫：未登录跳 /login，角色不匹配的页面直接拦截
router.beforeEach(permissionGuard)

export default router
