<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { listConversations, type ConversationItem } from '@/api/stats'

const router = useRouter()

const PAGE_SIZE = 10

const sessions = ref<ConversationItem[]>([])
const current = ref(1)
const total = ref(0)
const loading = ref(false)

const hasMore = computed(() => sessions.value.length < total.value)

async function loadPage(page: number) {
  loading.value = true
  try {
    const data = await listConversations({ current: page, size: PAGE_SIZE })
    sessions.value = page === 1 ? data.records : [...sessions.value, ...data.records]
    total.value = data.total
    current.value = page
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
}

onMounted(() => loadPage(1))

function titleOf(session: ConversationItem): string {
  return session.title || `会话 #${session.id}`
}

function metaOf(session: ConversationItem): string {
  const visitor = session.visitorRef ? `${session.visitorRef} · ` : ''
  return `${visitor}${session.messageCount} 条消息`
}

function timeOf(session: ConversationItem): string {
  const raw = session.updatedAt || session.createdAt
  return raw ? raw.slice(5, 16).replace('T', ' ') : ''
}

function openDetail(session: ConversationItem) {
  router.push({ path: '/admin/stats/detail', query: { id: String(session.id) } })
}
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
      <p v-if="loading && sessions.length === 0" class="route-hint">加载中…</p>
      <p v-else-if="sessions.length === 0" class="route-hint">暂无会话记录，游客提问后会在这里出现。</p>
      <div class="conv-grid">
        <div
          v-for="session in sessions"
          :key="session.id"
          class="conv-item"
          @click="openDetail(session)"
        >
          <h4>{{ titleOf(session) }}</h4>
          <p><span>{{ metaOf(session) }}</span><span>{{ timeOf(session) }}</span></p>
        </div>
      </div>
      <button
        v-if="hasMore"
        class="btn outline sm"
        type="button"
        :disabled="loading"
        @click="loadPage(current + 1)"
      >
        {{ loading ? '加载中…' : '加载更多' }}
      </button>
    </div>
  </section>
</template>
