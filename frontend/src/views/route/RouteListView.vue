<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getRouteTags, listRouteRecommendations, type RouteItem } from '@/api/route'

const router = useRouter()

const selected = ref<string[]>([])
const routeTags = ref<string[]>([])
const routes = ref<RouteItem[]>([])
const loading = ref(false)

async function loadRoutes() {
  loading.value = true
  try {
    const tags = selected.value.length ? selected.value.join(',') : undefined
    const page = await listRouteRecommendations({ tags, current: 1, size: 20 })
    routes.value = page.records
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadRoutes()
  try {
    const data = await getRouteTags()
    routeTags.value = data.tags
  } catch {
    // 标签拉取失败保持空列表
  }
})

watch(selected, loadRoutes, { deep: true })

function toggleTag(tag: string) {
  const index = selected.value.indexOf(tag)
  if (index >= 0) selected.value.splice(index, 1)
  else selected.value.push(tag)
}
</script>

<template>
  <section class="page">
    <div class="main-tabs">
      <button class="main-tab" type="button" @click="router.push('/chat')">对话</button>
      <button class="main-tab active" type="button">查看推荐路线</button>
    </div>
    <div class="scroll">
      <p class="route-hint">选择你感兴趣的主题，为你生成专属游览路线与讲解重点。</p>
      <div class="interest-row">
        <button
          v-for="tag in routeTags"
          :key="tag"
          class="interest"
          type="button"
          :class="{ on: selected.includes(tag) }"
          @click="toggleTag(tag)"
        >
          <svg viewBox="0 0 24 24"><path d="M12 3v3M12 18v3M3 12h3M18 12h3" /><circle cx="12" cy="12" r="4" /></svg>
          {{ tag }}
        </button>
      </div>
      <div class="route-section-title">为你推荐</div>
      <div class="route-grid">
        <div
          v-for="item in routes"
          :key="item.id"
          class="route-card"
          @click="router.push(`/route/${item.id}`)"
        >
          <h3>{{ item.name }}</h3>
          <div class="meta">
            <span v-if="item.tags">{{ item.tags }}</span>
          </div>
          <p>{{ item.description }}</p>
        </div>
      </div>
      <p v-if="!loading && routes.length === 0" class="route-hint">暂无符合条件的路线，换个标签试试。</p>
    </div>
  </section>
</template>
