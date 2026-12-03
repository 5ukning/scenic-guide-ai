<script setup lang="ts">
import { nextTick, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from '@/common'
import { askChat, getChatWelcome, type SourceRef } from '@/api/chat'

const router = useRouter()

interface Msg {
  role: 'user' | 'ai'
  text: string
  sources?: SourceRef[]
}

const messages = ref<Msg[]>([])
const input = ref('')
const deepMode = ref(false)
const searchMode = ref(false)
const drawerOpen = ref(false)
const threadRef = ref<HTMLElement | null>(null)
const conversationId = ref<number | null>(null)
const sending = ref(false)

// 历史会话为展示数据；正式历史列表见 M2 会话接口
const sessions = [
  { title: '景区开放时间', archived: false },
  { title: '索道购票咨询', archived: false },
  { title: '亲子游览路线', archived: true },
]

// 空态示例问题：点击即发送，降低首次使用门槛
const quickQuestions = ['景区几点开放？', '有什么推荐路线？', '门票怎么预约？']

const welcomeText = ref('你好，让我带你逛景区吧')

onMounted(async () => {
  try {
    const data = await getChatWelcome()
    if (data.configValue) welcomeText.value = data.configValue
  } catch {
    // 欢迎语拉取失败保持默认文案
  }
})

function scrollToBottom() {
  nextTick(() => {
    threadRef.value?.scrollTo({ top: threadRef.value.scrollHeight })
  })
}

function askQuestion(question: string) {
  input.value = question
  sendMsg()
}

async function sendMsg() {
  const text = input.value.trim()
  if (!text || sending.value) return
  messages.value.push({ role: 'user', text })
  input.value = ''
  sending.value = true
  scrollToBottom()
  try {
    const data = await askChat({ conversationId: conversationId.value, question: text })
    conversationId.value = data.conversationId
    messages.value.push({ role: 'ai', text: data.answer, sources: data.sources })
  } catch {
    messages.value.push({ role: 'ai', text: '网络异常，请稍后重试。' })
  } finally {
    sending.value = false
    scrollToBottom()
  }
}

function newChat() {
  messages.value = []
  conversationId.value = null
  showToast('已新建对话', 'success')
}

function toggleDeep() {
  deepMode.value = !deepMode.value
}

function toggleSearch() {
  searchMode.value = !searchMode.value
}
</script>

<template>
  <section class="page">
    <div class="main-tabs">
      <button class="main-tab active" type="button">对话</button>
      <button class="main-tab" type="button" @click="router.push('/route')">查看推荐路线</button>
    </div>

    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="历史对话" @click="drawerOpen = true">
        <svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16" /></svg>
      </button>
      <div class="spacer"></div>
      <button class="icon-btn" type="button" aria-label="声音开关" @click="showToast('声音开关已切换')">
        <svg viewBox="0 0 24 24"><path d="M4 9h4l5-4v14l-5-4H4z" /><path d="M17 9l5 6M22 9l-5 6" /></svg>
      </button>
      <button class="icon-btn" type="button" aria-label="新建对话" @click="newChat">
        <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9" /><path d="M12 8v8M8 12h8" /></svg>
      </button>
    </div>

    <div ref="threadRef" class="chat-thread" :class="{ 'has-msg': messages.length > 0 }">
      <div v-if="messages.length === 0" class="empty">
        <div class="logo tiny">
          <svg viewBox="0 0 64 64" aria-hidden="true">
            <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
            <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
          </svg>
        </div>
        <p>{{ welcomeText }}</p>
        <div class="quick-questions">
          <button
            v-for="question in quickQuestions"
            :key="question"
            class="quick-question"
            type="button"
            @click="askQuestion(question)"
          >
            {{ question }}
          </button>
        </div>
      </div>
      <div
        v-for="(msg, index) in messages"
        :key="index"
        class="bubble"
        :class="msg.role"
      >
        {{ msg.text }}
        <div v-if="msg.sources && msg.sources.length" class="sources">
          <button
            v-for="(source, sIndex) in msg.sources"
            :key="sIndex"
            class="tag"
            type="button"
            @click="showToast(source.source)"
          >
            {{ sIndex + 1 }}. {{ source.source }}
          </button>
        </div>
      </div>
    </div>

    <div class="composer">
      <input
        v-model="input"
        placeholder="发消息或按住说话"
        @keydown.enter="sendMsg"
      />
      <div class="composer-tools">
        <button class="tag" type="button" :class="{ on: deepMode }" @click="toggleDeep">
          <svg viewBox="0 0 24 24">
            <path d="M12 3v3M12 18v3M3 12h3M18 12h3M6 6l2 2M16 16l2 2M18 6l-2 2M8 16l-2 2" />
            <circle cx="12" cy="12" r="3" />
          </svg>
          深度讲解
        </button>
        <button class="tag" type="button" :class="{ on: searchMode }" @click="toggleSearch">
          <svg viewBox="0 0 24 24">
            <circle cx="12" cy="12" r="9" />
            <path d="M3 12h18M12 3a15 15 0 0 1 0 18M12 3a15 15 0 0 0 0 18" />
          </svg>
          知识库检索
        </button>
        <div class="spacer"></div>
        <button class="round-btn" type="button" aria-label="更多功能" @click="showToast('更多功能')">
          <svg viewBox="0 0 24 24"><path d="M12 6v12M6 12h12" /></svg>
        </button>
        <button class="round-btn" type="button" aria-label="语音输入" @click="showToast('语音输入')">
          <svg viewBox="0 0 24 24"><path d="M5 10v4M9 7v10M13 5v14M17 8v8M21 11v2" /></svg>
        </button>
      </div>
    </div>
  </section>

  <!-- 历史对话抽屉 -->
  <div class="mask" :class="{ show: drawerOpen }" @click="drawerOpen = false"></div>
  <aside class="drawer" :class="{ open: drawerOpen }">
    <div class="search">
      <svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="7" /><path d="M16 16l5 5" /></svg>
      <input placeholder="搜索对话内容..." />
    </div>
    <div class="group-head"><span>今天</span></div>
    <div class="session-list">
      <div
        v-for="(session, index) in sessions"
        :key="session.title"
        class="session"
        :class="{ active: index === 0, archived: session.archived }"
        @click="drawerOpen = false"
      >
        {{ session.title }}
        <button class="more" type="button" @click.stop="showToast('会话操作')">···</button>
      </div>
    </div>
    <div class="drawer-footer" @click="router.push('/settings')">
      <div class="avatar">
        <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>
      </div>
      <div style="flex: 1"></div>
      <div class="footer-gear">
        <svg viewBox="0 0 24 24">
          <circle cx="12" cy="12" r="3" />
          <path
            d="M19.4 15a1.7 1.7 0 0 0 .34 1.87l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.7 1.7 0 0 0-1.87-.34 1.7 1.7 0 0 0-1.04 1.56V21a2 2 0 1 1-4 0v-.09a1.7 1.7 0 0 0-1.04-1.56 1.7 1.7 0 0 0-1.87.34l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.7 1.7 0 0 0 .34-1.87 1.7 1.7 0 0 0-1.56-1.04H3a2 2 0 1 1 0-4h.09A1.7 1.7 0 0 0 4.65 9a1.7 1.7 0 0 0-.34-1.87l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.7 1.7 0 0 0 1.87.34h.09A1.7 1.7 0 0 0 10.1 3.65V3a2 2 0 1 1 4 0v.09a1.7 1.7 0 0 0 1.04 1.56 1.7 1.7 0 0 0 1.87-.34l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.7 1.7 0 0 0-.34 1.87v.09a1.7 1.7 0 0 0 1.56 1.04H21a2 2 0 1 1 0 4h-.09a1.7 1.7 0 0 0-1.51 1z"
          />
        </svg>
      </div>
    </div>
  </aside>
</template>
