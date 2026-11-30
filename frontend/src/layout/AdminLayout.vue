<script setup lang="ts">
// 后台管理子路由容器：仅透传子路由出口。
// 后台整体外壳（侧边栏/顶栏）已由 MainLayout 提供，这里不再重复，
// 仅负责渲染 admin 下的子路由（概览/文档/FAQ/会话/统计/配置）。
</script>

<template>
  <RouterView />
</template>
