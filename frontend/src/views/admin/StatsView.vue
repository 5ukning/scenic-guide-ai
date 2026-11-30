<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const periods = ['今日', '近 7 天', '近 30 天']
const activePeriod = ref(0)

// 展示数据；正式统计见 M4 运营统计接口
const stats = [
  { value: '1,284', label: '服务人次' },
  { value: '3,672', label: '提问数' },
  { value: '96%', label: '满意度' },
]

const hotQuestions = [
  { label: '景区开放时间', count: 826, width: '90%' },
  { label: '门票与预约', count: 634, width: '70%' },
  { label: '索道运营', count: 451, width: '50%' },
  { label: '停车场位置', count: 298, width: '34%' },
]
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
