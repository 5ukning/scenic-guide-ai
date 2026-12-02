<script setup lang="ts">
/**
 * 应用外壳。
 *
 * 手机端：单列全屏，导航入口在页面内部（底栏 / 顶栏 / 抽屉）。
 * 桌面端（≥960px）：左侧常驻导航 + 右侧内容，见 styles/desktop.css。
 * 登录、账号登录、欢迎页是全屏引导页，不挂侧栏。
 */
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import DesktopSidebar from '@/common/DesktopSidebar.vue'

const route = useRoute()

/** 引导类页面独占整屏，不显示导航侧栏 */
const NO_NAV = new Set(['login', 'account', 'welcome'])
const showNav = computed(() => !NO_NAV.has(String(route.name ?? '')))
</script>

<template>
  <div class="app" :class="{ 'has-nav': showNav }">
    <DesktopSidebar v-if="showNav" />
    <RouterView />
  </div>
</template>
