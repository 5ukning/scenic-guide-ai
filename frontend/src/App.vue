<script setup lang="ts">
/**
 * 应用外壳。
 *
 * 手机端：单列全屏 + 底部常驻导航（MobileTabBar），常见功能一屏可达。
 * 桌面端（≥960px）：左侧常驻导航（含历史会话管理）+ 右侧内容，底部导航隐藏。
 * 登录、账号登录是全屏引导页，不挂任何导航。
 */
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import DesktopSidebar from '@/common/DesktopSidebar.vue'
import MobileTabBar from '@/common/MobileTabBar.vue'
import { getCurrentRole } from '@/common'

const route = useRoute()

/** 侧栏折叠状态：刷新后保留，隐私模式下降级为不持久化 */
const sidebarCollapsed = ref(false)
try {
  sidebarCollapsed.value = localStorage.getItem('sidebar-collapsed') === '1'
} catch {
  // 忽略
}
watch(sidebarCollapsed, (value) => {
  try {
    localStorage.setItem('sidebar-collapsed', value ? '1' : '0')
  } catch {
    // 忽略
  }
})

/** 引导类页面独占整屏，不显示导航 */
const NO_NAV = new Set(['login', 'account'])
const showNav = computed(() => !NO_NAV.has(String(route.name ?? '')))

/**
 * 底部导航仅游客端。管理员进来看到「首页 / 路线 / 对话」没有意义，直接用侧栏。
 * 依赖 route 重新求值：登录成功后是路由跳转，不会重挂 App，只在 setup 读一次会一直是旧角色。
 */
const showTabs = computed(() => {
  void route.fullPath
  return showNav.value && getCurrentRole() === 'VISITOR'
})
</script>

<template>
  <div class="app" :class="{ 'has-nav': showNav, 'sidebar-collapsed': showNav && sidebarCollapsed }">
    <DesktopSidebar v-if="showNav" :collapsed="sidebarCollapsed" @toggle="sidebarCollapsed = !sidebarCollapsed" />
    <RouterView />
    <MobileTabBar v-if="showTabs" />
  </div>
</template>
