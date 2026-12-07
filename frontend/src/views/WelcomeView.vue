<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getChatWelcome } from '@/api/chat'

const router = useRouter()

// 欢迎页文案后台可配：首次提示与免责声明来自 GET /api/chat/welcome
const firstTip = ref('选择感兴趣的主题，为你生成专属游览路线。')
const disclaimer = ref('AI 回答仅供参考，游玩信息以景区现场公告为准。')

onMounted(async () => {
  try {
    const data = await getChatWelcome()
    if (data.firstTip) firstTip.value = data.firstTip
    if (data.disclaimer) disclaimer.value = data.disclaimer
  } catch {
    // 拉取失败保持默认文案
  }
})
</script>

<template>
  <section class="page welcome-page">
    <div class="logo sm welcome-logo">
      <svg viewBox="0 0 64 64">
        <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
        <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
      </svg>
    </div>
    <div class="welcome-title">欢迎使用<br />智游景区</div>
    <div class="intro">
      <h3>官方导览应用</h3>
      <p>{{ firstTip }}</p>
    </div>
    <div class="intro">
      <h3>AI 回答仅供参考</h3>
      <p>{{ disclaimer }}</p>
    </div>
    <button class="btn primary welcome-btn" type="button" @click="router.push('/start')">开始导览</button>
    <p class="demo-note">该网站仅用于演示</p>
  </section>
</template>
