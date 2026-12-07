<script setup lang="ts">
/**
 * 半屏对话面板（F10 / T-V2-20）：行进页「问一句」。
 *
 * 三条硬约束，决定了这个组件的形状：
 * 1. **对话只能回答，不能代办**——它不调改路线、结束行程、选入口、打卡中的任何一个接口。
 *    所以这里除了 `askChat` 之外没有任何写操作，连"确认"按钮都不提供。
 * 2. **带得上行程上下文**——请求带 tripId / planId，后端据此在 prompt 里塞一段当前行程，
 *    回答"还有多远"才不会又算一遍。
 * 3. **答案里提到改路线时只跳转**——识别到 hint 就出一个小按钮，点了才切到变更确认页
 *    （而且变更页本身还要用户二次确认）。
 */
import { computed, nextTick, ref } from 'vue'
import { askChat, type SourceRef } from '@/api/chat'
import { looksLikeNetworkError } from '@/common/offline'

const props = defineProps<{
  tripId: number
  planId?: number
  /** 面板顶部的一行上下文，如「万花屏 · 剩 3.1 km」，让用户知道问的是哪一段 */
  contextLine?: string
}>()

const emit = defineEmits<{
  close: []
  /** 答案里指明了要改路线：只通知父组件跳转，面板自己不动数据 */
  'open-change': []
}>()

interface Msg {
  role: 'user' | 'ai'
  text: string
  sources?: SourceRef[]
  /** 这条回答是否该给「去改路线」的入口 */
  suggestChange?: boolean
}

const messages = ref<Msg[]>([])
const input = ref('')
const sending = ref(false)
const conversationId = ref<number | null>(null)
const threadRef = ref<HTMLElement | null>(null)

/** 三类快捷语：微调 / 解说 / 求助。都用大白话，避免用户不知道能问什么。 */
const QUICK_GROUPS = [
  {
    title: '微调',
    items: ['还有多久能到？', '现在折返来得及吗？'],
  },
  {
    title: '解说',
    items: ['讲讲我现在站的这个地方', '前面路上还有什么值得看的？'],
  },
  {
    title: '求助',
    items: ['我有点走不动了怎么办？', '天快黑了还没下山怎么办？'],
  },
]

/** 只在回答里出现这些说法时才给跳转入口，避免每句都挂个按钮。 */
const CHANGE_HINTS = ['改路线', '改道', '换一条路线', '换条路', '变更路线', '改从']

const hasAnswer = computed(() => messages.value.some((item) => item.role === 'ai'))

function scrollToBottom(): void {
  void nextTick(() => {
    const el = threadRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

function ask(question: string): void {
  input.value = question
  void send()
}

async function send(): Promise<void> {
  const text = input.value.trim()
  if (!text || sending.value) return
  messages.value.push({ role: 'user', text })
  input.value = ''
  sending.value = true
  scrollToBottom()
  try {
    const data = await askChat({
      conversationId: conversationId.value,
      question: text,
      mode: 'NORMAL',
      tripId: props.tripId,
      planId: props.planId,
    })
    conversationId.value = data.conversationId
    const suggestChange = CHANGE_HINTS.some((hint) => data.answer.includes(hint))
    messages.value.push({
      role: 'ai',
      text: data.answer,
      sources: data.sources,
      suggestChange,
    })
  } catch (error) {
    messages.value.push({
      role: 'ai',
      text: looksLikeNetworkError(error)
        ? '现在没有网络，问一句暂不可用。路线与讲解仍可离线查看；紧急情况请拨景区救援 0755-25708918 或 110。'
        : '网络异常，请稍后再问。',
    })
  } finally {
    sending.value = false
    scrollToBottom()
  }
}
</script>

<template>
  <div class="chat-mask" @click.self="emit('close')">
    <section class="chat-sheet">
      <header class="chat-head">
        <div>
          <h2>问一句</h2>
          <p class="chat-sub">{{ contextLine || '只回答，不改路线' }}</p>
        </div>
        <button class="close" type="button" aria-label="关闭" @click="emit('close')">×</button>
      </header>

      <div ref="threadRef" class="chat-thread">
        <p v-if="!messages.length" class="chat-intro">
          边走边问，答案会带上你当前的位置与剩余里程。想问什么点下面的快捷语，或者直接打字。
        </p>

        <div v-for="(msg, index) in messages" :key="index" class="chat-row" :class="msg.role">
          <p class="chat-bubble">{{ msg.text }}</p>
          <p v-if="msg.sources?.length" class="chat-src">
            来源：{{ msg.sources.map((item) => item.documentTitle || item.source).join('、') }}
          </p>
          <button
            v-if="msg.suggestChange"
            class="chat-jump"
            type="button"
            @click="emit('open-change')"
          >
            去改路线（需要你确认）
          </button>
        </div>

        <p v-if="sending" class="chat-thinking">正在想…</p>
      </div>

      <div v-if="!hasAnswer" class="chat-quick">
        <div v-for="group in QUICK_GROUPS" :key="group.title" class="quick-group">
          <span class="quick-label">{{ group.title }}</span>
          <div class="quick-items">
            <button
              v-for="item in group.items"
              :key="item"
              class="quick-chip"
              type="button"
              :disabled="sending"
              @click="ask(item)"
            >
              {{ item }}
            </button>
          </div>
        </div>
      </div>

      <div class="chat-input">
        <input
          v-model="input"
          type="text"
          maxlength="120"
          placeholder="问一句，比如「前面还要走多久」"
          @keyup.enter="send"
        />
        <button class="send" type="button" :disabled="sending || !input.trim()" @click="send">
          {{ sending ? '…' : '发送' }}
        </button>
      </div>

      <p class="chat-note">
        问一句只回答，不会替你改路线、结束行程或打卡；这些动作都在页面按钮上，需要你确认。
      </p>
    </section>
  </div>
</template>

<style scoped>
/* 桌面端也保持手机面板的宽度，否则 1440px 宽的一条「问一句」看着像横幅 */
@media (min-width: 960px) {
  .chat-mask {
    justify-content: center;
  }

  .chat-sheet {
    max-width: 520px;
  }
}

.chat-mask {
  position: fixed;
  inset: 0;
  z-index: 60;
  display: flex;
  align-items: flex-end;
  background: rgba(16, 24, 20, 0.42);
}

.chat-sheet {
  display: flex;
  flex-direction: column;
  width: 100%;
  max-height: 82vh;
  padding: 14px 16px calc(14px + env(safe-area-inset-bottom));
  border-radius: 18px 18px 0 0;
  background: var(--bg);
  box-shadow: 0 -8px 30px rgba(0, 0, 0, 0.16);
}

.chat-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  flex: none;
}

.chat-head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.chat-sub {
  margin: 2px 0 0;
  font-size: 11.5px;
  color: var(--muted);
}

.close {
  border: 0;
  background: none;
  color: var(--muted);
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
}

.chat-thread {
  flex: 1;
  min-height: 120px;
  max-height: 44vh;
  margin: 10px 0 8px;
  padding-right: 4px;
  overflow-y: auto;
}

.chat-intro {
  margin: 6px 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--muted);
}

.chat-row {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-bottom: 10px;
}

.chat-row.user {
  align-items: flex-end;
}

.chat-bubble {
  max-width: 86%;
  margin: 0;
  padding: 9px 12px;
  border-radius: 12px;
  background: #fff;
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.chat-row.user .chat-bubble {
  background: var(--brand);
  color: #fff;
}

.chat-src {
  margin: 0;
  padding-left: 4px;
  font-size: 10.5px;
  color: var(--muted);
}

.chat-jump {
  align-self: flex-start;
  padding: 5px 12px;
  border: 1px solid var(--brand);
  border-radius: 14px;
  background: var(--brand-soft);
  color: var(--brand-deep);
  font-size: 11.5px;
  cursor: pointer;
}

.chat-thinking {
  margin: 0 0 8px;
  font-size: 12px;
  color: var(--muted);
}

.chat-quick {
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 8px 0;
  border-top: 1px solid var(--line);
}

.quick-group {
  display: flex;
  align-items: center;
  gap: 8px;
}

.quick-label {
  flex: none;
  width: 28px;
  font-size: 11px;
  color: var(--muted);
}

.quick-items {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.quick-chip {
  padding: 5px 10px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
  color: var(--text-2);
  font-size: 11.5px;
  cursor: pointer;
}

.quick-chip:active {
  background: var(--brand-soft);
}

.chat-input {
  flex: none;
  display: flex;
  gap: 8px;
  align-items: center;
}

.chat-input input {
  flex: 1;
  height: 40px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 20px;
  background: #fff;
  font-size: 13px;
  color: var(--text);
}

.send {
  flex: none;
  height: 40px;
  padding: 0 18px;
  border: 0;
  border-radius: 20px;
  background: var(--brand);
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.send:disabled {
  background: var(--line);
  color: var(--muted);
}

.chat-note {
  flex: none;
  margin: 8px 0 0;
  font-size: 10.5px;
  line-height: 1.6;
  color: var(--muted);
}
</style>
