<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from '@/common'
import { routeDetails } from './routeData'

const route = useRoute()
const router = useRouter()

const data = computed(() => {
  const id = Number(route.params.id)
  return routeDetails[id] ?? routeDetails[1]
})
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/route')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <span class="title">路线详情</span>
      <span class="placeholder"></span>
    </div>
    <div class="scroll">
      <div class="route-cover">
        <svg viewBox="0 0 64 64">
          <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
          <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
        </svg>
      </div>
      <h2 style="font-size: 22px; font-weight: 800">{{ data.name }}</h2>
      <div class="detail-meta">
        <span>{{ data.duration }}</span>
        <span>{{ data.distance }}</span>
        <span>{{ data.count }}</span>
      </div>
      <div class="route-section-title">讲解重点</div>
      <div v-for="(spot, index) in data.spots" :key="spot.name" class="spot">
        <div class="spot-dot">{{ index + 1 }}</div>
        <div>
          <h4>{{ spot.name }}</h4>
          <p>{{ spot.desc }}</p>
        </div>
      </div>
    </div>
    <button class="btn primary" type="button" @click="router.push('/chat'); showToast('已开始导览', 'success')">开始导览</button>
  </section>
</template>
