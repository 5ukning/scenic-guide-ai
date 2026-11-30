<script setup lang="ts">
import { computed } from 'vue'
import { ADMIN_ROLES, getCurrentRole } from '@/common'

const isAdmin = computed(() => {
  const role = getCurrentRole()
  return role != null && ADMIN_ROLES.includes(role)
})

const cards = computed(() => {
  const items = [
    { path: '/chat', title: '智能问答', desc: '基于知识库的讲解问答与多轮对话' },
    { path: '/route', title: '路线推荐', desc: '按兴趣标签获取个性化游览路线' },
  ]
  if (isAdmin.value) {
    items.push({ path: '/admin', title: '后台管理', desc: '文档、FAQ、会话与运营统计管理' })
  }
  return items
})
</script>

<template>
  <section class="page">
    <div class="hero">
      <p class="hero__eyebrow">Scenic Guide AI</p>
      <h1 class="hero__title">景区智能导览客服系统</h1>
      <p class="hero__desc">前后端骨架已就绪。使用左侧菜单切换页面，顶栏会同步显示当前页面标题。</p>
    </div>
    <div class="card-grid">
      <RouterLink v-for="card in cards" :key="card.path" class="card" :to="card.path">
        <span class="card__title">{{ card.title }}</span>
        <span class="card__desc">{{ card.desc }}</span>
        <span class="card__more">进入页面 →</span>
      </RouterLink>
    </div>
  </section>
</template>
