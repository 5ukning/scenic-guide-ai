<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from '@/common'
import { listRouteRecommendations, type RouteItem } from '@/api/route'

const router = useRouter()

const routes = ref<RouteItem[]>([])

onMounted(async () => {
  try {
    const page = await listRouteRecommendations({ current: 1, size: 50 })
    routes.value = page.records
  } catch {
    // 请求失败已由请求层统一提示
  }
})

function metaOf(item: RouteItem): string {
  const status = item.status === 'ENABLED' ? '已启用' : '已停用'
  const tags = item.tags ? ` · ${item.tags}` : ''
  return `${status}${tags}`
}
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">路线配置</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <p class="route-hint">配置游客端展示的推荐路线与讲解重点。</p>
      <div v-for="(item, index) in routes" :key="item.id" class="kb-doc" @click="showToast('编辑路线')">
        <div class="kb-icon">{{ String(index + 1).padStart(2, '0') }}</div>
        <div class="kb-info">
          <h4>{{ item.name }}</h4>
          <p>{{ metaOf(item) }}</p>
        </div>
        <span style="color: #a0a6ad">›</span>
      </div>
      <p v-if="routes.length === 0" class="route-hint">暂无路线，点击下方新增。</p>
      <button class="btn outline sm" type="button" @click="showToast('新增路线')">新增路线</button>
    </div>
  </section>
</template>
