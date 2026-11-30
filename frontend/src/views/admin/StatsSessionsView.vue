<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

// 展示数据；正式会话列表见 M4 会话记录接口
const sessions = [
  { id: 1, title: '游客 A · 游览咨询', meta: '12 条消息', time: '今天 09:32' },
  { id: 2, title: '游客 B · 路线咨询', meta: '8 条消息', time: '今天 10:15' },
  { id: 3, title: '游客 C · 门票咨询', meta: '5 条消息', time: '今天 11:08' },
  { id: 4, title: '游客 D · 讲解咨询', meta: '19 条消息', time: '今天 14:20' },
]
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin/stats')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">会话记录</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll">
      <div v-for="session in sessions" :key="session.id" class="conv-item" @click="router.push('/admin/stats/detail')">
        <h4>{{ session.title }}</h4>
        <p><span>{{ session.meta }}</span><span>{{ session.time }}</span></p>
      </div>
    </div>
  </section>
</template>
