<script setup lang="ts">
import { computed } from 'vue'
import type { DecisionCard, DecisionOption } from '@/api/guide'

const props = defineProps<{ card: DecisionCard }>()
const emit = defineEmits<{ choose: [option: DecisionOption]; close: [] }>()

/** 剩余可下撤时间不足 30 分钟就高亮报警，不制造额外焦虑，只把事实说清。 */
const left = computed(() => props.card.remainingBeforeWarnMin ?? 99)
const urgent = computed(() => left.value < 30)
const overdue = computed(() => left.value <= 0)

/** H3 是最后一个像样的撤退点，措辞要更硬。 */
const isLastChance = computed(() => props.card.nodeCode === 'H3')

const ICON: Record<string, string> = {
  CONTINUE: '↑',
  BACK: '↓',
  CHANGE: '⇢',
}

function pick(option: DecisionOption): void {
  emit('choose', option)
}
</script>

<template>
  <div class="dec-mask" @click.self="emit('close')">
    <section class="dec-sheet">
      <header class="dec-head">
        <div>
          <h2>{{ card.title }}</h2>
          <p class="dec-node">{{ card.nodeCode }} · 前方没有更近的撤退点了</p>
        </div>
        <button class="close" type="button" aria-label="关闭" @click="emit('close')">×</button>
      </header>

      <p class="reason" :class="{ urgent }">{{ card.reason }}</p>

      <p v-if="isLastChance" class="last-chance">
        这是全线最后一个能轻松下撤的广场，再往上就是连续台阶到山顶。
      </p>

      <div class="options">
        <button
          v-for="option in card.options"
          :key="option.action"
          class="opt"
          :class="option.action.toLowerCase()"
          type="button"
          @click="pick(option)"
        >
          <span class="opt-icon">{{ ICON[option.action] ?? '·' }}</span>
          <span class="opt-body">
            <span class="opt-label">{{ option.label }}</span>
            <span class="opt-meta">
              <template v-if="option.distanceM">{{ option.distanceM }} m</template>
              <template v-if="option.durationMin"> · 约 {{ option.durationMin }} 分钟</template>
            </span>
            <span v-if="option.giveUp" class="opt-giveup">{{ option.giveUp }}</span>
          </span>
        </button>
      </div>

      <p class="warn" :class="{ urgent }">
        <template v-if="overdue">已过最晚折返时刻，优先选能最快到主路的那一项。</template>
        <template v-else-if="urgent">按现在的时间，折返已经贴着闭园线，请立刻决定。</template>
        <template v-else>这里决定不影响已走里程；原计划会保留，随时可以切回。</template>
      </p>
    </section>
  </div>
</template>

<style scoped>
.dec-mask {
  position: fixed;
  inset: 0;
  z-index: 45;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: rgba(11, 32, 29, 0.32);
}

.dec-sheet {
  width: 100%;
  max-width: 680px;
  max-height: 84vh;
  overflow-y: auto;
  padding: 18px 18px calc(16px + env(safe-area-inset-bottom));
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  background: var(--bg);
  box-shadow: var(--shadow-3);
  animation: dec-in var(--dur-2) var(--ease);
}

@keyframes dec-in {
  from {
    transform: translateY(24px);
    opacity: 0.6;
  }
  to {
    transform: none;
    opacity: 1;
  }
}

.dec-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.dec-head h2 {
  margin: 0;
  font-size: 19px;
  color: var(--text);
}

.dec-node {
  margin: 4px 0 0;
  font-size: 11.5px;
  color: var(--muted);
}

.close {
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 50%;
  background: #f3f6f5;
  color: var(--text-2);
  font-size: 18px;
  line-height: 1;
  cursor: pointer;
}

.reason {
  margin: 14px 0 0;
  padding: 10px 12px;
  border-radius: var(--r-sm);
  background: var(--brand-soft);
  font-size: 13px;
  line-height: 1.7;
  color: var(--text);
}

.reason.urgent {
  background: #fdf0ee;
  color: var(--danger);
}

.last-chance {
  margin: 8px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--accent);
}

.options {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 14px;
}

.opt {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 100%;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: var(--bg);
  text-align: left;
  cursor: pointer;
}

.opt:active {
  background: var(--brand-soft);
}

.opt.back {
  border-color: var(--line-strong);
}

.opt-icon {
  flex: none;
  width: 26px;
  height: 26px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background: var(--brand-light);
  color: var(--brand-dark);
  font-size: 14px;
}

.opt-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.opt-label {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--text);
}

.opt-meta {
  font-size: 12px;
  color: var(--text-2);
}

.opt-giveup {
  font-size: 11.5px;
  color: var(--muted);
  line-height: 1.5;
}

.warn {
  margin: 14px 0 0;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--muted);
}

.warn.urgent {
  color: var(--danger);
}
</style>
