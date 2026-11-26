<script setup lang="ts">
const menus = [
  { path: '/home', label: '首页', mark: '首' },
  { path: '/chat', label: '智能问答', mark: '问' },
  { path: '/route', label: '路线推荐', mark: '线' },
  { path: '/admin', label: '后台管理', mark: '管' },
]
</script>

<template>
  <aside class="sidebar">
    <RouterLink class="sidebar__brand" to="/home">
      <span class="sidebar__logo">SG</span>
      <span class="sidebar__name">Scenic Guide AI</span>
    </RouterLink>
    <nav class="sidebar__nav">
      <RouterLink
        v-for="menu in menus"
        :key="menu.path"
        class="sidebar__link"
        :to="menu.path"
      >
        <span class="sidebar__mark">{{ menu.mark }}</span>
        <span class="sidebar__label">{{ menu.label }}</span>
      </RouterLink>
    </nav>
    <div class="sidebar__footer">v0.1.0-SNAPSHOT</div>
  </aside>
</template>
