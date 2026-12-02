<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from '@/common'
import { getRoute, type RouteDetail } from '@/api/route'

const route = useRoute()
const router = useRouter()

const data = ref<RouteDetail | null>(null)
const loading = ref(true)

onMounted(async () => {
  try {
    data.value = await getRoute(Number(route.params.id))
  } catch {
    showToast('路线不存在或已下线')
    router.replace('/route')
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <section class="page route-detail-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/route')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <span class="title">路线详情</span>
      <span class="placeholder"></span>
    </div>
    <div v-if="data" class="scroll">
      <div class="route-cover">
        <svg viewBox="0 0 64 64">
          <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
          <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
        </svg>
      </div>
      <h2 style="font-size: 22px; font-weight: 800">{{ data.name }}</h2>
      <div class="detail-meta">
        <span v-if="data.tags">{{ data.tags }}</span>
        <span>{{ data.spots.length }} 个讲解点</span>
      </div>
      <p v-if="data.description" class="route-hint">{{ data.description }}</p>
      <div class="route-section-title">讲解重点</div>
      <div v-for="(spot, index) in data.spots" :key="spot.id ?? index" class="spot">
        <div class="spot-dot">{{ index + 1 }}</div>
        <div>
          <h4>{{ spot.spotName }}</h4>
          <p>{{ spot.highlight }}</p>
        </div>
      </div>
    </div>
    <button
      class="btn primary"
      type="button"
      @click="router.push('/chat'); showToast('已开始导览', 'success')"
    >
      开始导览
    </button>
  </section>
</template>
