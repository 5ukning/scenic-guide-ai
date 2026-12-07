<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { showToast } from '@/common'
import { looksLikeNetworkError } from '@/common/offline'
import { useAppStore } from '@/stores'
import {
  askChat,
  deleteConversation,
  getChatWelcome,
  listChatMessages,
  listConversations,
  submitFeedback,
  updateConversation,
  type SourceRef,
  type VisitorConversationItem,
} from '@/api/chat'

const router = useRouter()
const route = useRoute()
const app = useAppStore()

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

// 历史会话：真实数据，来自 GET /api/chat/conversations
const sessions = ref<VisitorConversationItem[]>([])
const sessionKeyword = ref('')
const sessionLoading = ref(false)
const menuId = ref<number | null>(null)

const activeSessions = computed(() => sessions.value.filter((item) => !item.archived))
const archivedSessions = computed(() => sessions.value.filter((item) => item.archived))

// 本轮对话是否已评价，避免同一会话重复弹出
const rated = ref(false)
const ratingSubmitting = ref(false)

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
  await loadSessions()
  // 桌面端侧栏用 ?c=<id> 打开会话，刷新后也能回到同一会话
  const queryId = toConversationId(route.query.c)
  if (queryId != null) await loadConversation(queryId)
})

/** 解析 query 中的会话 id，非法值返回 null。 */
function toConversationId(value: unknown): number | null {
  if (typeof value !== 'string') return null
  const id = Number(value)
  return Number.isFinite(id) && id > 0 ? id : null
}

// 桌面端侧栏点击会话 / 新建对话，均通过路由与 store 驱动，避免两套消息状态
watch(
  () => route.query.c,
  (value) => {
    const id = toConversationId(value)
    if (id != null) void loadConversation(id)
  },
)

watch(
  () => app.newChatTick,
  () => newChat(),
)

function scrollToBottom() {
  nextTick(() => {
    threadRef.value?.scrollTo({ top: threadRef.value.scrollHeight })
  })
}

/** 拉取当前游客的历史会话；keyword 为空时取全部。 */
async function loadSessions() {
  sessionLoading.value = true
  try {
    const keyword = sessionKeyword.value.trim()
    sessions.value = await listConversations(keyword ? { keyword } : undefined)
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    sessionLoading.value = false
  }
}

let searchTimer: ReturnType<typeof setTimeout> | undefined
function onKeywordInput() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(loadSessions, 300)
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
    const mode = searchMode.value ? 'SEARCH' : deepMode.value ? 'DEEP' : 'NORMAL'
    const data = await askChat({ conversationId: conversationId.value, question: text, mode })
    conversationId.value = data.conversationId
    messages.value.push({ role: 'ai', text: data.answer, sources: data.sources })
    rated.value = false
    // 同步地址栏，桌面端侧栏据此高亮当前会话
    if (route.query.c !== String(data.conversationId)) {
      await router.replace({ path: '/chat', query: { c: String(data.conversationId) } })
    }
    await loadSessions()
    app.bumpConversations()
  } catch (error) {
    // 离线时对话是第一个降级的：说清"暂不可用"和"还能看什么"，别只说网络异常
    messages.value.push({
      role: 'ai',
      text: looksLikeNetworkError(error)
        ? '现在没有网络，智能问答暂不可用。路线、节点与讲解可以离线查看；打卡与改线请等有信号后再操作。紧急情况请拨景区救援 0755-25708918 或 110。'
        : '网络异常，请稍后重试。',
    })
  } finally {
    sending.value = false
    scrollToBottom()
  }
}

function newChat() {
  messages.value = []
  conversationId.value = null
  rated.value = false
  drawerOpen.value = false
  menuId.value = null
  if (route.query.c) void router.replace({ path: '/chat' })
  showToast('已新建对话', 'success')
}

/** 拉取指定会话的消息并渲染；重复打开同一会话时直接复用已渲染结果。 */
async function loadConversation(id: number) {
  if (conversationId.value === id && messages.value.length) return
  try {
    const data = await listChatMessages(id)
    conversationId.value = id
    rated.value = false
    messages.value = data.records.map((record) => ({
      role: record.role === 'VISITOR' ? 'user' : 'ai',
      text: record.content,
      sources: record.sources ?? undefined,
    }))
    scrollToBottom()
  } catch {
    // 请求失败已由请求层统一提示
  }
}

/** 切换到历史会话：先取消息，再渲染气泡。 */
async function openSession(session: VisitorConversationItem) {
  drawerOpen.value = false
  menuId.value = null
  await loadConversation(session.id)
}

async function renameSession(session: VisitorConversationItem) {
  menuId.value = null
  try {
    const { value } = await ElMessageBox.prompt('请输入新的会话标题', '重命名会话', {
      inputValue: session.title,
      inputPattern: /\S+/,
      inputErrorMessage: '标题不能为空',
      confirmButtonText: '保存',
      cancelButtonText: '取消',
    })
    await updateConversation(session.id, { title: value.trim() })
    showToast('已重命名', 'success')
    await loadSessions()
    app.bumpConversations()
  } catch {
    // 用户取消或请求失败（失败提示由请求层统一处理）
  }
}

async function toggleArchive(session: VisitorConversationItem) {
  menuId.value = null
  try {
    await updateConversation(session.id, { archived: !session.archived })
    showToast(session.archived ? '已取消归档' : '已归档', 'success')
    await loadSessions()
    app.bumpConversations()
  } catch {
    // 请求失败已由请求层统一提示
  }
}

async function removeSession(session: VisitorConversationItem) {
  menuId.value = null
  try {
    await ElMessageBox.confirm(`确定删除「${session.title}」及其全部消息吗？`, '删除会话', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  try {
    await deleteConversation(session.id)
    if (conversationId.value === session.id) {
      messages.value = []
      conversationId.value = null
      rated.value = false
      if (route.query.c) await router.replace({ path: '/chat' })
    }
    showToast('已删除会话', 'success')
    await loadSessions()
    app.bumpConversations()
  } catch {
    // 请求失败已由请求层统一提示
  }
}

async function rate(rating: number) {
  if (conversationId.value == null || ratingSubmitting.value) return
  ratingSubmitting.value = true
  try {
    await submitFeedback({ conversationId: conversationId.value, rating })
    rated.value = true
    showToast('感谢你的评价', 'success')
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    ratingSubmitting.value = false
  }
}

function toggleDeep() {
  deepMode.value = !deepMode.value
  if (deepMode.value) searchMode.value = false
}

function toggleSearch() {
  searchMode.value = !searchMode.value
  if (searchMode.value) deepMode.value = false
}
</script>

<template>
  <section class="page">
    <div class="main-tabs">
      <button class="main-tab active" type="button">对话</button>
      <button class="main-tab" type="button" @click="router.push('/route')">查看推荐路线</button>
    </div>

    <div class="topbar">
      <button class="icon-btn history-btn" type="button" aria-label="历史对话" @click="drawerOpen = true">
        <svg viewBox="0 0 24 24"><path d="M4 7h16M4 12h16M4 17h16" /></svg>
      </button>
      <span class="topbar-title">智能问答</span>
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

      <!-- 满意度评价：一轮对话结束后可评分一次 -->
      <div v-if="conversationId != null && !rated && messages.length > 0" class="rating-bar">
        <span>本次导览有帮助吗？</span>
        <button
          v-for="score in 5"
          :key="score"
          class="rating-star"
          type="button"
          :disabled="ratingSubmitting"
          :aria-label="`${score} 分`"
          @click="rate(score)"
        >
          {{ score }}
        </button>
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
      <input v-model="sessionKeyword" placeholder="搜索对话内容..." @input="onKeywordInput" />
    </div>

    <div class="group-head"><span>最近会话</span></div>
    <div class="session-list">
      <p v-if="sessionLoading" class="session-empty">加载中…</p>
      <p v-else-if="activeSessions.length === 0" class="session-empty">暂无历史对话</p>
      <template v-for="session in activeSessions" :key="session.id">
        <div
          class="session"
          :class="{ active: conversationId === session.id }"
          @click="openSession(session)"
        >
          <span class="session-title">{{ session.title }}</span>
          <button class="more" type="button" @click.stop="menuId = menuId === session.id ? null : session.id">···</button>
        </div>
        <div v-if="menuId === session.id" class="session-actions">
          <button type="button" @click.stop="renameSession(session)">重命名</button>
          <button type="button" @click.stop="toggleArchive(session)">归档</button>
          <button type="button" class="danger" @click.stop="removeSession(session)">删除</button>
        </div>
      </template>
    </div>

    <template v-if="archivedSessions.length">
      <div class="group-head"><span>已归档</span></div>
      <div class="session-list">
        <template v-for="session in archivedSessions" :key="session.id">
          <div class="session archived" @click="openSession(session)">
            <span class="session-title">{{ session.title }}</span>
            <button class="more" type="button" @click.stop="menuId = menuId === session.id ? null : session.id">···</button>
          </div>
          <div v-if="menuId === session.id" class="session-actions">
            <button type="button" @click.stop="renameSession(session)">重命名</button>
            <button type="button" @click.stop="toggleArchive(session)">取消归档</button>
            <button type="button" class="danger" @click.stop="removeSession(session)">删除</button>
          </div>
        </template>
      </div>
    </template>

    <div class="drawer-footer" @click="router.push('/settings')">
      <div class="avatar">
        <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>
      </div>
      <div class="drawer-user">我的账户</div>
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
