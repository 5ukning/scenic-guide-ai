<script setup lang="ts">
/**
 * 手机端底部导航（< 960px 可见）。
 *
 * 为什么要有：原来手机端没有常驻导航，首页之外的功能全靠页面内的零散入口，
 * 进了「选择入口」就回不来。常见功能固定成四个 Tab 后，任何页面一屏内都能跳回去。
 *
 * 桌面端不显示：导航交给 DesktopSidebar（含历史会话管理），避免同一功能两套入口。
 */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'

interface TabItem {
  to: string
  label: string
  match: string
  paths: string[]
}

const TABS: TabItem[] = [
  {
    to: '/home',
    label: '首页',
    match: '/home',
    paths: ['M3 10.5 12 3l9 7.5', 'M5.5 9.5V20h13V9.5'],
  },
  {
    to: '/route',
    label: '路线',
    match: '/route',
    paths: ['M9 4 3 6.5v13L9 17l6 2.5 6-2.5v-13L15 6.5 9 4z', 'M9 4v13', 'M15 6.5v13'],
  },
  {
    to: '/chat',
    label: '对话',
    match: '/chat',
    paths: ['M4 6a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3H9l-5 4V6z'],
  },
  {
    to: '/settings',
    label: '我的',
    match: '/settings',
    paths: ['M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z', 'M4.5 20a7.5 7.5 0 0 1 15 0'],
  },
]

const route = useRoute()
const router = useRouter()

/** 行程内的子页面（行进页 / 成绩单 / 我的行程）也归到「路线」Tab，避免高亮丢失。 */
function isActive(tab: TabItem): boolean {
  const path = route.path
  if (tab.match === '/route') {
    return (
      path.startsWith('/route') ||
      path.startsWith('/guide') ||
      path.startsWith('/trips') ||
      path.startsWith('/spot') ||
      path.startsWith('/start')
    )
  }
  return path.startsWith(tab.match)
}

const current = computed(() => TABS.find(isActive)?.to ?? '')
</script>

<template>
  <nav class="mobile-tabbar" aria-label="主导航">
    <button
      v-for="tab in TABS"
      :key="tab.to"
      class="tab"
      type="button"
      :class="{ on: current === tab.to }"
      :aria-current="current === tab.to ? 'page' : undefined"
      @click="router.push(tab.to)"
    >
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path v-for="(d, i) in tab.paths" :key="i" :d="d" />
      </svg>
      <span>{{ tab.label }}</span>
    </button>
  </nav>
</template>

<style scoped>
.mobile-tabbar {
  position: sticky;
  bottom: 0;
  z-index: 40;
  flex: none;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 2px;
  padding: 6px 8px calc(6px + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1px solid var(--line);
}

.tab {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  border: 0;
  background: none;
  padding: 4px 0 2px;
  cursor: pointer;
  color: var(--muted);
  transition: color var(--dur-1) var(--ease);
}

.tab svg {
  width: 22px;
  height: 22px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.tab span {
  font-size: 11px;
  line-height: 1;
}

.tab.on {
  color: var(--brand);
}

.tab.on span {
  font-weight: 600;
}

/*
 * 宽屏隐藏写在这里而不是 desktop.css：scoped 会把类编译成 .mobile-tabbar[data-v-x]，
 * 特异性高于全局的 .mobile-tabbar，外部规则压不住，必须就近声明。
 */
@media (min-width: 960px) {
  .mobile-tabbar {
    display: none;
  }
}
</style>
