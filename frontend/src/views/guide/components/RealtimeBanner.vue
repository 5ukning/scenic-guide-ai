<script setup lang="ts">
/**
 * 顶部提示条（F11）：封闭 / 超时未下撤 / 风险天气 / 离线。
 *
 * 优先级最高，所以放在数据条**上面**：先看到"今天这条路走不了"，
 * 再看还剩多少公里，顺序反了就是浪费用户注意力。
 */
import { computed } from 'vue'
import type { NoticeItem } from '@/api/guide'

const props = defineProps<{ notices: NoticeItem[] }>()
const emit = defineEmits<{ act: [action: NoticeItem['actions'][number], notice: NoticeItem] }>()

/** 只把第一条摊开，其余折叠成一行小字，避免整屏都在报警。 */
const primary = computed<NoticeItem | null>(() => props.notices[0] ?? null)
const rest = computed(() => props.notices.slice(1))

const ICON: Record<NoticeItem['kind'], string> = {
  CLOSURE: '⛔',
  OVERDUE: '⏰',
  RISK: '⚠',
  OFFLINE: '⌁',
}

const LEVEL_CLASS: Record<NoticeItem['level'], string> = {
  DANGER: 'danger',
  WARN: 'warn',
  INFO: 'info',
}

function fmtClock(value: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}
</script>

<template>
  <div v-if="primary" class="notice-stack">
    <section class="notice" :class="LEVEL_CLASS[primary.level]">
      <span class="notice-icon">{{ ICON[primary.kind] }}</span>
      <div class="notice-body">
        <p class="notice-title">{{ primary.title }}</p>
        <p v-if="primary.detail" class="notice-detail">{{ primary.detail }}</p>
        <p v-if="primary.kind === 'OVERDUE' && primary.remindAt" class="notice-detail">
          下次提醒 {{ fmtClock(primary.remindAt) }}；在此之前请先往下撤点走。
        </p>
        <div v-if="primary.actions.length" class="notice-actions">
          <button
            v-for="action in primary.actions"
            :key="action.action"
            class="notice-btn"
            type="button"
            @click="emit('act', action, primary)"
          >
            {{ action.label }}
          </button>
        </div>
      </div>
    </section>

    <p v-if="rest.length" class="notice-more">
      另有 {{ rest.length }} 条提示：{{ rest.map((item) => item.title).join('；') }}
    </p>
  </div>
</template>

<style scoped>
.notice-stack {
  flex: none;
}

.notice {
  display: flex;
  gap: 10px;
  padding: 10px 18px;
  border-bottom: 1px solid var(--line);
}

.notice.danger {
  background: #fdf0ee;
}

.notice.warn {
  background: var(--accent-light);
}

.notice.info {
  background: var(--brand-soft);
}

.notice-icon {
  flex: none;
  font-size: 14px;
  line-height: 1.5;
}

.notice-body {
  min-width: 0;
}

.notice-title {
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.5;
  color: var(--text);
}

.notice.danger .notice-title {
  color: var(--danger);
}

.notice.warn .notice-title {
  color: #8a5b00;
}

.notice-detail {
  margin: 3px 0 0;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--text-2);
}

.notice-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
}

.notice-btn {
  padding: 6px 12px;
  border: 1px solid var(--line-strong);
  border-radius: 14px;
  background: var(--bg);
  color: var(--text-2);
  font-size: 12px;
  cursor: pointer;
}

.notice.danger .notice-btn {
  border-color: var(--danger-line);
  color: var(--danger);
}

.notice.warn .notice-btn {
  color: #8a5b00;
}

.notice-more {
  margin: 0;
  padding: 6px 18px;
  border-bottom: 1px solid var(--line);
  background: #f7fbfa;
  font-size: 11px;
  line-height: 1.6;
  color: var(--muted);
}
</style>
