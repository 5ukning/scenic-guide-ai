<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getStatsOverview, type StatsOverviewData } from '@/api/stats'

const router = useRouter()

const periods = ['今日', '近 7 天', '近 30 天']
const activePeriod = ref(0)
const loading = ref(false)
const overview = ref<StatsOverviewData | null>(null)

const stats = computed(() => {
  const data = overview.value
  if (!data) return [
    { value: '-', label: '服务人次' },
    { value: '-', label: '提问数' },
    { value: '-', label: '满意度' },
  ]
  const questionCount = data.popularQuestions.reduce((sum, item) => sum + item.count, 0)
  return [
    { value: String(data.serviceCount), label: '服务人次' },
    { value: String(questionCount), label: '提问数' },
    {
      value: data.satisfactionAvg == null ? '暂无' : `${data.satisfactionAvg}`,
      label: '满意度',
    },
  ]
})

const hotQuestions = computed(() => {
  const items = overview.value?.popularQuestions ?? []
  const max = items.length ? Math.max(...items.map((item) => item.count)) : 1
  return items.map((item) => ({
    label: item.question,
    count: item.count,
    width: `${Math.max(8, Math.round((item.count / max) * 100))}%`,
  }))
})

function rangeFrom(): string | undefined {
  const now = new Date()
  if (activePeriod.value === 0) {
    const start = new Date(now.getFullYear(), now.getMonth(), now.getDate())
    return start.toISOString()
  }
  const days = activePeriod.value === 1 ? 7 : 30
  return new Date(now.getTime() - days * 24 * 3600 * 1000).toISOString()
}

async function loadOverview() {
  loading.value = true
  try {
    overview.value = await getStatsOverview({ from: rangeFrom() })
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)
watch(activePeriod, loadOverview)
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">运营统计</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <div class="period-tabs">
        <button
          v-for="(period, index) in periods"
          :key="period"
          class="period-tab"
          type="button"
          :class="{ on: activePeriod === index }"
          @click="activePeriod = index"
        >
          {{ period }}
        </button>
      </div>
      <div class="stat-cards">
        <div v-for="item in stats" :key="item.label" class="stat-card">
          <strong>{{ item.value }}</strong>
          <span>{{ item.label }}</span>
        </div>
      </div>
      <div class="route-section-title" style="margin-top: 0">热门问题</div>
      <div v-for="item in hotQuestions" :key="item.label" class="bar-row">
        <div class="label"><span>{{ item.label }}</span><span>{{ item.count }}</span></div>
        <div class="bar-track"><div class="bar-fill" :style="{ width: item.width }"></div></div>
      </div>
      <button class="btn outline sm" type="button" @click="router.push('/admin/stats/sessions')">查看会话记录</button>
    </div>
  </section>
</template>
