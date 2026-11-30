<script setup lang="ts">
import { useRouter } from 'vue-router'

const router = useRouter()

// 展示数据；正式消息详情见 M4 会话消息接口
const messages = [
  { role: 'user', text: '景区几点开门？' },
  { role: 'ai', text: '景区今日开放时间为 08:30–17:00，建议提前 30 分钟入园。' },
  { role: 'user', text: '索道运营吗？' },
  { role: 'ai', text: '索道正常运营，末班 16:30。来源：《景区游览须知.pdf》' },
  { role: 'user', text: '有亲子路线推荐吗？' },
  { role: 'ai', text: '推荐「亲子探秘一日游」，可在路线推荐页查看详情。' },
]
</script>

<template>
  <section class="page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin/stats/sessions')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">消息详情</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll" style="display: flex; flex-direction: column; padding-top: 16px">
      <div v-for="(msg, index) in messages" :key="index" class="msg-bubble" :class="msg.role">
        {{ msg.text }}
      </div>
    </div>
  </section>
</template>
