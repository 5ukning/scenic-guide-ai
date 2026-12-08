import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { permissionGuard } from '@/common/permission'
import { ADMIN_ROLES, VISITOR_ROLES, type AppRouteMeta } from '@/common'

/**
 * 路由对齐 doc/03-前端设计/assets/prototype.html 的跳转关系：
 * - 游客端：/login → /account → /home（首页/探索）→ /chat、/route、/trips、/settings
 *   行进链路从首页的「规划我的行程」进入：/start → /start/plans → /guide/:tripId
 * - 管理端：/login → /account → /admin（知识库 / 路线配置 / 欢迎语配置 / 运营统计）
 * 未登录跳 /login，越权按角色回退（见 permissionGuard）。
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/',
    redirect: () => {
      try {
        const role = localStorage.getItem('role')
        if (role === 'ADMIN' || role === 'OPERATOR') return '/admin'
        if (role === 'VISITOR') return '/home'
      } catch {
        // 隐私模式 localStorage 不可用，回登录页
      }
      return '/login'
    },
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { title: '登录' },
  },
  {
    path: '/account',
    name: 'account',
    component: () => import('@/views/AccountView.vue'),
    meta: { title: '账号登录' },
  },
  {
    path: '/home',
    name: 'home',
    component: () => import('@/views/home/HomeView.vue'),
    meta: { title: '首页', pageId: 'V-00', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    // 旧链接兜底：v2.0 早期把「欢迎页」当落地页，现在落地页是 /home，保留跳转避免书签失效
    path: '/welcome',
    redirect: '/home',
  },
  {
    path: '/spot/:id(\\d+)',
    name: 'spot-detail',
    component: () => import('@/views/guide/SpotDetailView.vue'),
    meta: { title: '节点讲解', pageId: 'V-04', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/chat',
    name: 'chat',
    component: () => import('@/views/chat/ChatView.vue'),
    meta: { title: '对话', pageId: 'V-01', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/start',
    name: 'guide-start',
    component: () => import('@/views/guide/EntrySelectView.vue'),
    meta: { title: '选择入口', pageId: 'V-10', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/start/plans',
    name: 'guide-plans',
    component: () => import('@/views/guide/PlanSelectView.vue'),
    meta: { title: '选择方案', pageId: 'V-11', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/guide/:tripId(\\d+)',
    name: 'guide-run',
    component: () => import('@/views/guide/GuideView.vue'),
    meta: { title: '行进引导', pageId: 'V-12', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/guide/:tripId(\\d+)/change',
    name: 'guide-change',
    component: () => import('@/views/guide/ChangeConfirmView.vue'),
    meta: { title: '变更确认', pageId: 'V-15', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/guide/:tripId(\\d+)/summary',
    name: 'guide-summary',
    component: () => import('@/views/guide/SummaryView.vue'),
    meta: { title: '成绩单', pageId: 'V-16', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/guide/:tripId(\\d+)/share',
    name: 'guide-share',
    component: () => import('@/views/guide/ShareCardView.vue'),
    meta: { title: '分享卡', pageId: 'V-17', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/trips',
    name: 'guide-trips',
    component: () => import('@/views/guide/TripHistoryView.vue'),
    meta: { title: '我的行程', pageId: 'V-18', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/route',
    name: 'route',
    component: () => import('@/views/route/RouteListView.vue'),
    meta: { title: '路线推荐', pageId: 'V-02', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/route/:id',
    name: 'route-detail',
    component: () => import('@/views/route/RouteDetailView.vue'),
    meta: { title: '路线详情', pageId: 'V-03', roles: VISITOR_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/settings',
    name: 'settings',
    component: () => import('@/views/SettingsView.vue'),
    meta: { title: '账号设置', pageId: 'V-01', roles: [...VISITOR_ROLES, ...ADMIN_ROLES] } satisfies AppRouteMeta,
  },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('@/views/admin/AdminHomeView.vue'),
    meta: { title: '管理后台', pageId: 'A-02', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/kb',
    name: 'admin-kb',
    component: () => import('@/views/admin/KbView.vue'),
    meta: { title: '知识库管理', pageId: 'A-03', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/kb/edit',
    name: 'admin-kb-edit',
    component: () => import('@/views/admin/KbEditView.vue'),
    meta: { title: '编辑文档', pageId: 'A-03', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/route-config',
    name: 'admin-route-config',
    component: () => import('@/views/admin/RouteConfigView.vue'),
    meta: { title: '路线配置', pageId: 'A-08', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/poi',
    name: 'admin-poi',
    component: () => import('@/views/admin/PoiAdminView.vue'),
    meta: { title: '节点与路段维护', pageId: 'A-10', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/realtime',
    name: 'admin-realtime',
    component: () => import('@/views/admin/RealtimeAdminView.vue'),
    meta: { title: '实时状态维护', pageId: 'A-11', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/welcome-config',
    name: 'admin-welcome-config',
    component: () => import('@/views/admin/WelcomeConfigView.vue'),
    meta: { title: '欢迎语配置', pageId: 'A-08', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/stats',
    name: 'admin-stats',
    component: () => import('@/views/admin/StatsView.vue'),
    meta: { title: '运营统计', pageId: 'A-07', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/stats/sessions',
    name: 'admin-stats-sessions',
    component: () => import('@/views/admin/StatsSessionsView.vue'),
    meta: { title: '会话记录', pageId: 'A-05', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
  {
    path: '/admin/stats/detail',
    name: 'admin-stats-detail',
    component: () => import('@/views/admin/StatsDetailView.vue'),
    meta: { title: '消息详情', pageId: 'A-06', roles: ADMIN_ROLES } satisfies AppRouteMeta,
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach(permissionGuard)

export default router
