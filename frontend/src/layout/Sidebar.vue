<script setup lang="ts">
import Menu from '@/common/Menu.vue'
</script>

<template>
  <aside class="sidebar">
    <RouterLink class="sidebar__brand" to="/home">
      <span class="sidebar__logo">SG</span>
      <span class="sidebar__name">Scenic Guide AI</span>
    </RouterLink>
    <!-- 菜单项与角色过滤统一由 common/Menu.vue 提供，禁止在此硬编码菜单 -->
    <Menu class="sidebar__nav" />
    <div class="sidebar__footer">v0.1.0-SNAPSHOT</div>
  </aside>
</template>

<style scoped>
/* 折叠态只留图标标记；.layout--collapsed 由 MainLayout 按 store 状态切换 */
.layout--collapsed .sidebar__nav :deep(.role-menu__text),
.layout--collapsed .sidebar__nav :deep(.role-menu__submenu) {
  display: none;
}
</style>
