<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()
</script>

<template>
  <section class="page">
    <div class="logo sm welcome-logo">
      <svg viewBox="0 0 64 64">
        <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
        <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
      </svg>
    </div>
    <div class="welcome-title">欢迎使用<br />智游景区</div>
    <div class="intro">
      <h3>官方导览应用</h3>
      <p>体验景区智能讲解与路线推荐，跨设备同步游览记录，让每一次出行都有迹可循。</p>
    </div>
    <div class="intro">
      <h3>AI 回答仅供参考</h3>
      <p>导览内容由 AI 生成，开放时间、票价与路线以景区现场公告为准，请合理安排行程。</p>
    </div>
    <button class="btn primary welcome-btn" type="button" @click="router.push('/chat')">开启导览</button>
  </section>
</template>
