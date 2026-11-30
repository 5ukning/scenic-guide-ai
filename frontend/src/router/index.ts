import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import MainLayout from '@/layout/MainLayout.vue'
import AdminLayout from '@/layout/AdminLayout.vue'
import { permissionGuard } from '@/common/permission'
import { ADMIN_ROLES, VISITOR_ROLES, type AppRouteMeta } from '@/common'

/**
 * 路由合并自 common/routes.ts 的 visitorRouteFragments / adminRouteFragment。
 * 约定：
 * - 游客端片段为绝对路径，并入 MainLayout children 时去掉前导斜杠；
 * - '/home' 保留 HomeView（首页为真实页面，不用片段内的占位组件）；
 * - admin 以子路由形式挂载，FAQ 管理指向真实页面 FaqList，其余仍为占位。
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: MainLayout,
    children: [
      { path: '', redirect: '/home' },
      {
        path: 'home',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '首页', pageId: 'V-00', roles: VISITOR_ROLES } satisfies AppRouteMeta,
      },
      {
        path: 'chat',
        name: 'chat',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '智能问答', pageId: 'V-01', roles: VISITOR_ROLES } satisfies AppRouteMeta,
      },
      {
        path: 'route',
        name: 'route',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '路线推荐', pageId: 'V-02', roles: VISITOR_ROLES } satisfies AppRouteMeta,
      },
      {
        path: 'route/:id',
        name: 'route-detail',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '路线详情', pageId: 'V-03', roles: VISITOR_ROLES } satisfies AppRouteMeta,
      },
      {
        path: 'admin',
        name: 'admin',
        component: AdminLayout,
        meta: { title: '后台管理', pageId: 'A-02', roles: ADMIN_ROLES } satisfies AppRouteMeta,
        children: [
          {
            path: '',
            name: 'admin-home',
            component: () => import('@/views/PlaceholderView.vue'),
            meta: { title: '概览', pageId: 'A-02', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
          {
            path: 'documents',
            name: 'admin-documents',
            component: () => import('@/views/PlaceholderView.vue'),
            meta: { title: '文档管理', pageId: 'A-03', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
          {
            path: 'faqs',
            name: 'admin-faqs',
            component: () => import('@/views/knowledge/FaqList.vue'),
            meta: { title: 'FAQ 管理', pageId: 'A-04', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
          {
            path: 'conversations',
            name: 'admin-conversations',
            component: () => import('@/views/PlaceholderView.vue'),
            meta: { title: '会话列表', pageId: 'A-05', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
          {
            path: 'conversations/:id',
            name: 'admin-message-detail',
            component: () => import('@/views/PlaceholderView.vue'),
            meta: { title: '消息详情', pageId: 'A-06', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
          {
            path: 'stats',
            name: 'admin-stats',
            component: () => import('@/views/PlaceholderView.vue'),
            meta: { title: '运营统计', pageId: 'A-07', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
          {
            path: 'config',
            name: 'admin-config',
            component: () => import('@/views/PlaceholderView.vue'),
            meta: { title: '系统配置', pageId: 'A-08', roles: ADMIN_ROLES } satisfies AppRouteMeta,
          },
        ],
      },
    ],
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
