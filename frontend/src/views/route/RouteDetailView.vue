<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from '@/common'

const route = useRoute()
const router = useRouter()

interface Spot {
  name: string
  desc: string
}

// 展示数据；正式讲解重点见 api.yaml 路线详情相关字段
const routeMap: Record<number, { name: string; duration: string; distance: string; count: string; spots: Spot[] }> = {
  1: {
    name: '湖畔揽胜半日游',
    duration: '约 3 小时',
    distance: '4.2 km',
    count: '4 个讲解点',
    spots: [
      { name: '湖畔入口 · 景区概览', desc: '了解景区历史、游览须知与今日推荐路线。' },
      { name: '观景台 · 山水揽胜', desc: '最佳拍摄点，讲解周边山体与湖泊的形成。' },
      { name: '湿地栈道 · 生态观察', desc: '认识常见水鸟与湿地植物，亲子讲解重点。' },
      { name: '日落码头 · 游览收尾', desc: '当日游览总结与返程提示。' },
    ],
  },
  2: {
    name: '古城文化深度游',
    duration: '约 5 小时',
    distance: '6.8 km',
    count: '5 个讲解点',
    spots: [
      { name: '南城门 · 古城入口', desc: '讲解城门形制与古城建城史。' },
      { name: '文庙 · 儒家文化', desc: '介绍文庙布局与科举典故。' },
      { name: '古街 · 市井生活', desc: '沿街商铺与老字号的历史沿革。' },
      { name: '博物馆 · 文物展陈', desc: '馆藏文物与景区考古发现。' },
      { name: '北城楼 · 全景收尾', desc: '登高俯瞰古城，讲解城市格局。' },
    ],
  },
  3: {
    name: '亲子探秘一日游',
    duration: '约 6 小时',
    distance: '3.5 km',
    count: '4 个讲解点',
    spots: [
      { name: '自然课堂 · 开场互动', desc: '通过游戏认识景区动植物分布。' },
      { name: '植物园 · 认识花草', desc: '常见植物辨认与趣味冷知识。' },
      { name: '观鸟点 · 湿地观察', desc: '使用望远镜观察水鸟栖息。' },
      { name: '手工坊 · 收尾创作', desc: '制作植物标本，带走专属纪念。' },
    ],
  },
}

const data = computed(() => {
  const id = Number(route.params.id)
  return routeMap[id] ?? routeMap[1]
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
