<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

// 标签与路线为展示数据；正式取值见 api.yaml 的 GET /api/route/tags 与 /api/route/recommendations
const tags = ['自然风光', '人文古迹', '亲子休闲', '深度探秘']
const selected = ref<string[]>(['自然风光'])

interface RouteItem {
  id: number
  name: string
  duration: string
  distance: string
  level: string
  desc: string
}

const routes: RouteItem[] = [
  {
    id: 1,
    name: '湖畔揽胜半日游',
    duration: '约 3 小时',
    distance: '4.2 km',
    level: '轻松',
    desc: '沿湖漫步，串联观景台、湿地栈道与日落打卡点，适合初次到访。',
  },
  {
    id: 2,
    name: '古城文化深度游',
    duration: '约 5 小时',
    distance: '6.8 km',
    level: '中等',
    desc: '穿越城门、古街与博物馆，一路聆听历史故事与建筑讲解。',
  },
  {
    id: 3,
    name: '亲子探秘一日游',
    duration: '约 6 小时',
    distance: '3.5 km',
    level: '轻松',
    desc: '自然课堂与互动体验结合，让孩子在游玩中认识动植物。',
  },
]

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
          v-for="tag in tags"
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
      <div
        v-for="item in routes"
        :key="item.id"
        class="route-card"
        @click="router.push(`/route/${item.id}`)"
      >
        <h3>{{ item.name }}</h3>
        <div class="meta">
          <span>{{ item.duration }}</span>
          <span>{{ item.distance }}</span>
          <span>{{ item.level }}</span>
        </div>
        <p>{{ item.desc }}</p>
      </div>
    </div>
  </section>
</template>
