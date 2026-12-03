<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from '@/common'
import { listConversationMessages, type StatsMessageItem } from '@/api/stats'

const route = useRoute()
const router = useRouter()

const messages = ref<StatsMessageItem[]>([])
const loading = ref(true)

const conversationId = Number(route.query.id)

onMounted(async () => {
  if (!conversationId) {
    showToast('缺少会话 ID', 'warning')
    router.replace('/admin/stats/sessions')
    return
  }
  try {
    const data = await listConversationMessages(conversationId)
    messages.value = data.records
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
})

function sourceText(message: StatsMessageItem): string {
  return (message.sources ?? []).map((source) => source.source).join('、')
}
</script>

<template>
  <section class="page narrow-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="router.push('/admin/stats/sessions')">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
      <div class="spacer"></div>
      <span class="title">消息详情</span>
      <div class="spacer"></div>
    </div>
    <div class="scroll detail-thread">
      <p v-if="loading" class="route-hint">加载中…</p>
      <p v-else-if="messages.length === 0" class="route-hint">该会话暂无消息。</p>
      <div
        v-for="message in messages"
        :key="message.id"
        class="msg-bubble"
        :class="message.role === 'VISITOR' ? 'user' : 'ai'"
      >
        {{ message.content }}
        <span v-if="sourceText(message)" class="msg-source">来源：{{ sourceText(message) }}</span>
      </div>
    </div>
  </section>
</template>
