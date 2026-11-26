import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import MainLayout from '@/layout/MainLayout.vue'
import { permissionGuard } from '@/common/permission'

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
        meta: { title: '首页' },
      },
      {
        path: 'chat',
        name: 'chat',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '智能问答' },
      },
      {
        path: 'route',
        name: 'route',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '路线推荐' },
      },
      {
        path: 'admin',
        name: 'admin',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '后台管理' },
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
