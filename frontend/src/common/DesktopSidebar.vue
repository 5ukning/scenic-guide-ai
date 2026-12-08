<script setup lang="ts">
/**
 * 桌面端左侧导航栏（≥960px 才可见，详见 styles/desktop.css）。
 *
 * 存在意义：手机端靠底部/顶部入口跳转，宽屏上这些入口既占地方又不直观；
 * 桌面端改为「左侧常驻导航 + 右侧内容」的客户端布局，一屏内可切换全部功能。
 *
 * 与 ChatView 的关系：
 * - 会话列表与操作在这里有一份（桌面端 ChatView 的抽屉已被隐藏）；
 * - 通过 `?c=<id>` 打开会话，ChatView 监听 query 加载消息，避免两处各自维护消息状态；
 * - 数据变更通过 store 的 tick 互相通知，避免侧栏列表与对话页数据不同步。
 */
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { clearRole, clearToken, getCurrentRole, showToast } from '@/common'
import {
  deleteConversation,
  listConversations,
  updateConversation,
  type VisitorConversationItem,
} from '@/api/chat'
import { useAppStore } from '@/stores'

interface NavItem {
  to: string
  label: string
  paths: string[]
}

const router = useRouter()
const route = useRoute()
const app = useAppStore()

const role = getCurrentRole()
const isVisitor = role === 'VISITOR'

const visitorNav: NavItem[] = [
  {
    to: '/home',
    label: '探索首页',
    paths: ['M3 10.5 12 3l9 7.5', 'M5.5 9.5V20h13V9.5'],
  },
  {
    to: '/route',
    label: '推荐路线',
    paths: ['M9 4 3 6.5v13L9 17l6 2.5 6-2.5v-13L15 6.5 9 4z', 'M9 4v13', 'M15 6.5v13'],
  },
  { to: '/chat', label: '对话', paths: ['M4 6a3 3 0 0 1 3-3h10a3 3 0 0 1 3 3v6a3 3 0 0 1-3 3H9l-5 4V6z'] },
  {
    to: '/trips',
    label: '我的行程',
    paths: ['M5 4h9l5 5v11H5V4z', 'M14 4v5h5', 'M8.5 13h7', 'M8.5 16.5h4.5'],
  },
  {
    to: '/settings',
    label: '账号设置',
    paths: [
      'M12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z',
      'M12 3v2.5M12 18.5V21M4.2 7.5l2.2 1.3M17.6 15.2l2.2 1.3M19.8 7.5l-2.2 1.3M6.4 15.2l-2.2 1.3',
    ],
  },
]

const adminNav: NavItem[] = [
  { to: '/admin', label: '管理后台', paths: ['M4 10.5 12 4l8 6.5V20H4v-9.5z', 'M9.5 20v-6h5v6'] },
  {
    to: '/admin/kb',
    label: '知识库',
    paths: ['M5 4h11a3 3 0 0 1 3 3v13H8a3 3 0 0 1-3-3V4z', 'M5 17a3 3 0 0 1 3-3h11'],
  },
  {
    to: '/admin/route-config',
    label: '路线配置',
    paths: ['M4 8h16', 'M4 16h16', 'M9 5v6', 'M15 13v6'],
  },
  {
    to: '/admin/poi',
    label: '节点与路段',
    paths: ['M12 3.5 4 8v8l8 4.5 8-4.5V8l-8-4.5z', 'M4 8l8 4.5L20 8', 'M12 12.5V21'],
  },
  {
    to: '/admin/realtime',
    label: '实时状态',
    paths: ['M12 4v3', 'M12 17v3', 'M4 12h3', 'M17 12h3', 'M12 8.5a3.5 3.5 0 1 0 0 7 3.5 3.5 0 0 0 0-7z'],
  },
  {
    to: '/admin/welcome-config',
    label: '欢迎语配置',
    paths: ['M4 5h16v11H9l-5 4V5z', 'M9 10h6'],
  },
  {
    to: '/admin/stats',
    label: '运营统计',
    paths: ['M4 20V10', 'M10 20V4', 'M16 20v-7', 'M2 20h20'],
  },
]

const navItems = computed(() => (isVisitor ? visitorNav : adminNav))

const roleLabel = computed(() => {
  if (role === 'ADMIN') return '管理员'
  if (role === 'OPERATOR') return '运营人员'
  return '游客'
})

/* ---------------- 最近会话（仅游客） ---------------- */

const sessions = ref<VisitorConversationItem[]>([])
const keyword = ref('')
const searchOpen = ref(false)
const searchInput = ref<HTMLInputElement | null>(null)
const loading = ref(false)
const menuId = ref<number | null>(null)
/** 桌面断点内才拉取会话，手机端侧栏不可见，没必要发请求 */
const desktop = ref(false)

const activeId = computed(() => {
  const value = route.query.c
  if (typeof value !== 'string') return null
  const id = Number(value)
  return Number.isFinite(id) ? id : null
})

const activeSessions = computed(() => sessions.value.filter((item) => !item.archived))
const archivedSessions = computed(() => sessions.value.filter((item) => item.archived))

async function loadSessions() {
  if (!isVisitor || !desktop.value) return
  loading.value = true
  try {
    const text = keyword.value.trim()
    sessions.value = await listConversations(text ? { keyword: text } : undefined)
  } catch {
    // 请求失败已由请求层统一提示
  } finally {
    loading.value = false
  }
}

let searchTimer: ReturnType<typeof setTimeout> | undefined
function onKeywordInput() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(loadSessions, 300)
}

/** 搜索框按需展开；收起时清空关键词并恢复完整列表 */
function toggleSearch() {
  searchOpen.value = !searchOpen.value
  if (searchOpen.value) {
    void nextTick(() => searchInput.value?.focus())
    return
  }
  if (keyword.value) {
    keyword.value = ''
    void loadSessions()
  }
}

/** 对话页产生新会话 / 新消息后，侧栏列表需要跟着刷新 */
watch(
  () => app.conversationsTick,
  () => loadSessions(),
)

function isActive(item: NavItem) {
  if (item.to === '/chat') return route.path === '/chat'
  if (item.to === '/admin') return route.path === '/admin'
  return route.path.startsWith(item.to)
}

function startNewChat() {
  if (route.path === '/chat') {
    app.requestNewChat()
    router.replace({ path: '/chat' })
  } else {
    router.push('/chat')
  }
}

function openSession(session: VisitorConversationItem) {
  menuId.value = null
  if (route.path === '/chat' && activeId.value === session.id) return
  router.push({ path: '/chat', query: { c: String(session.id) } })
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
    if (activeId.value === session.id) {
      app.requestNewChat()
      router.replace({ path: '/chat' })
    }
    showToast('已删除会话', 'success')
    await loadSessions()
    app.bumpConversations()
  } catch {
    // 请求失败已由请求层统一提示
  }
}

function logout() {
  clearToken()
  clearRole()
  showToast('已退出登录', 'success')
  router.replace('/login')
}

/* ---------------- 断点监听 ---------------- */

let media: MediaQueryList | undefined

function onMediaChange(event: MediaQueryListEvent) {
  desktop.value = event.matches
  if (event.matches) void loadSessions()
}

onMounted(() => {
  if (typeof window.matchMedia !== 'function') return
  media = window.matchMedia('(min-width: 960px)')
  desktop.value = media.matches
  media.addEventListener('change', onMediaChange)
  if (desktop.value) void loadSessions()
})

onBeforeUnmount(() => {
  media?.removeEventListener('change', onMediaChange)
})
</script>

<template>
  <aside class="dnav">
    <!-- 品牌 -->
    <div class="dnav-brand">
      <span class="dnav-logo">
        <svg viewBox="0 0 64 64" aria-hidden="true">
          <path d="M6 46 24 18l10 16 8-11 16 23z" fill="currentColor" />
          <path d="M8 51h48" stroke="currentColor" stroke-width="3" stroke-linecap="round" />
        </svg>
      </span>
      <span class="dnav-name">景区导览</span>
      <span class="dnav-badge">AI</span>
    </div>

    <button v-if="isVisitor" class="dnav-new" type="button" @click="startNewChat">
      <svg viewBox="0 0 24 24"><path d="M12 5v14M5 12h14" /></svg>
      新建对话
    </button>

    <!-- 功能导航 -->
    <nav class="dnav-group">
      <p v-if="!isVisitor" class="dnav-label">管理</p>
      <RouterLink
        v-for="item in navItems"
        :key="item.to"
        :to="item.to"
        class="dnav-item"
        :class="{ active: isActive(item) }"
      >
        <svg viewBox="0 0 24 24">
          <path v-for="(d, i) in item.paths" :key="i" :d="d" />
        </svg>
        {{ item.label }}
      </RouterLink>
    </nav>

    <!-- 最近会话 -->
    <section v-if="isVisitor" class="dnav-recent">
      <div class="dnav-label-row">
        <p class="dnav-label">最近会话</p>
        <div class="dnav-tools">
          <button
            class="dnav-refresh"
            type="button"
            :aria-label="searchOpen ? '收起搜索' : '搜索会话'"
            @click="toggleSearch"
          >
            <svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="7" /><path d="M16 16l5 5" /></svg>
          </button>
          <button class="dnav-refresh" type="button" aria-label="刷新会话" @click="loadSessions">
            <svg viewBox="0 0 24 24"><path d="M20 11a8 8 0 1 0-2.3 5.7" /><path d="M20 5v6h-6" /></svg>
          </button>
        </div>
      </div>

      <!-- 搜索框延迟渲染：页面存在密码输入框时，浏览器会把用户名自动填进常驻文本框 -->
      <div v-if="searchOpen" class="dnav-search">
        <svg viewBox="0 0 24 24"><circle cx="11" cy="11" r="7" /><path d="M16 16l5 5" /></svg>
        <input
          ref="searchInput"
          v-model="keyword"
          type="search"
          name="conversation-search"
          autocomplete="off"
          spellcheck="false"
          placeholder="搜索对话标题或内容"
          @input="onKeywordInput"
        />
      </div>

      <div class="dnav-list">
        <p v-if="loading" class="dnav-empty">加载中…</p>
        <p v-else-if="activeSessions.length === 0" class="dnav-empty">还没有对话，点上方「新建对话」开始</p>

        <template v-for="session in activeSessions" :key="session.id">
          <div
            class="dnav-session"
            :class="{ active: activeId === session.id }"
            @click="openSession(session)"
          >
            <span class="dnav-session-title">{{ session.title }}</span>
            <button
              class="dnav-more"
              type="button"
              aria-label="会话操作"
              @click.stop="menuId = menuId === session.id ? null : session.id"
            >
              ···
            </button>
          </div>
          <div v-if="menuId === session.id" class="dnav-actions">
            <button type="button" @click.stop="renameSession(session)">重命名</button>
            <button type="button" @click.stop="toggleArchive(session)">归档</button>
            <button type="button" class="danger" @click.stop="removeSession(session)">删除</button>
          </div>
        </template>

        <template v-if="archivedSessions.length">
          <p class="dnav-label sub">已归档</p>
          <template v-for="session in archivedSessions" :key="session.id">
            <div class="dnav-session archived" @click="openSession(session)">
              <span class="dnav-session-title">{{ session.title }}</span>
              <button
                class="dnav-more"
                type="button"
                aria-label="会话操作"
                @click.stop="menuId = menuId === session.id ? null : session.id"
              >
                ···
              </button>
            </div>
            <div v-if="menuId === session.id" class="dnav-actions">
              <button type="button" @click.stop="renameSession(session)">重命名</button>
              <button type="button" @click.stop="toggleArchive(session)">取消归档</button>
              <button type="button" class="danger" @click.stop="removeSession(session)">删除</button>
            </div>
          </template>
        </template>
      </div>
    </section>

    <!-- 账户 -->
    <div class="dnav-foot">
      <div class="dnav-user" @click="router.push('/settings')">
        <span class="dnav-avatar">
          <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></svg>
        </span>
        <span class="dnav-user-text">
          <strong>{{ roleLabel }}</strong>
          <small>账号设置</small>
        </span>
      </div>
      <button class="dnav-logout" type="button" aria-label="退出登录" @click="logout">
        <svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7" /></svg>
      </button>
    </div>
  </aside>
</template>
