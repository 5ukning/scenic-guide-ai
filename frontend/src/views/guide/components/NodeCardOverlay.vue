<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { getPoiDetail, getPoiNotes, type NodeCardData, type PoiDetail } from '@/api/guide'
import { readSnapshot, saveSnapshot, SNAPSHOT_KEYS } from '@/common/offline'

const props = defineProps<{
  card: NodeCardData
  poiId: number
  nextNodeName?: string
  nextDistanceM?: number
  nextDurationMin?: number
}>()

const emit = defineEmits<{ close: [] }>()

/** 三档：一句话 → 一段话 → 深度；深度档按需拉取，不预加载。 */
const level = ref<1 | 2 | 3>(1)
const deepText = ref<string>('')
const deepLoading = ref(false)
const detail = ref<PoiDetail | null>(null)

/** 后端缺档统一回「暂未收录」，这里换成带档位前缀的说法，游客才知道缺的是哪一档。 */
const MISSING_MARK = '暂未收录'

function usable(text: string | null | undefined): string {
  return text && text !== MISSING_MARK ? text : ''
}

const shownText = computed(() => {
  if (level.value === 3) return usable(deepText.value) || '深度档暂未收录'
  if (level.value === 2) return usable(props.card.notePara) || '一段话档暂未收录'
  return usable(props.card.noteLine) || '资料中未收录讲解'
})

/** 本段用时对比：超过计划即标红，只给分钟不给「+38%」这类假精度。 */
const segment = computed(() => {
  const planned = props.card.plannedSegmentMin ?? 0
  const actual = props.card.actualSegmentMin ?? 0
  return { planned, actual, over: planned > 0 && actual > planned, diff: actual - planned }
})

const facilities = computed(() => detail.value?.facilities ?? [])

async function loadDetail(): Promise<void> {
  if (!props.poiId) return
  try {
    detail.value = await getPoiDetail(props.poiId)
    // 讲解缓存下来：断网时节点卡仍能显示上次看过的三档文案
    saveSnapshot(SNAPSHOT_KEYS.poiDetail(props.poiId), detail.value)
  } catch {
    const cached = readSnapshot<PoiDetail>(SNAPSHOT_KEYS.poiDetail(props.poiId))
    if (cached) detail.value = cached.data
  }
}

async function loadDeep(): Promise<void> {
  if (deepText.value || deepLoading.value || !props.poiId) return
  deepLoading.value = true
  try {
    const data = await getPoiNotes(props.poiId, 3)
    deepText.value = data.notes.find((note) => note.level === 3)?.text ?? ''
  } catch {
    // 请求层已统一提示
  } finally {
    deepLoading.value = false
  }
}

function showLevel(next: 1 | 2 | 3): void {
  level.value = next
  if (next === 3) void loadDeep()
}

watch(
  () => props.poiId,
  () => {
    level.value = 1
    deepText.value = ''
    detail.value = null
    void loadDetail()
  },
  { immediate: true },
)
</script>

<template>
  <div class="card-mask" @click.self="emit('close')">
    <section class="card-sheet">
      <header class="card-head">
        <div class="card-title">
          <h2>{{ card.name }}</h2>
          <span v-if="card.elevM" class="elev">海拔 {{ Math.round(card.elevM) }} m</span>
        </div>
        <button class="close" type="button" aria-label="关闭" @click="emit('close')">×</button>
      </header>

      <div class="segment" :class="{ over: segment.over }">
        <span class="seg-label">本段用时</span>
        <span class="seg-value">
          实际 {{ segment.actual }} 分
          <template v-if="segment.planned > 0">
            / 计划 {{ segment.planned }} 分
            <b v-if="segment.over">+{{ segment.diff }}</b>
          </template>
        </span>
      </div>

      <p v-if="segment.over" class="seg-note">这段比计划慢了，后面留意节奏，必要时提前折返。</p>

      <div v-if="nextNodeName" class="next">
        <span class="next-label">下一段</span>
        <span class="next-value">
          去 {{ nextNodeName }}
          <template v-if="nextDistanceM">· {{ nextDistanceM }} m</template>
          <template v-if="nextDurationMin">· 约 {{ nextDurationMin }} 分钟</template>
        </span>
      </div>

      <div class="facilities">
        <span v-if="facilities.length === 0" class="fac-none">此节点无公厕、无补给，按需提前安排</span>
        <span v-for="item in facilities" :key="item.poiId" class="fac-chip">{{ item.name }}</span>
      </div>

      <div class="note">
        <p>{{ shownText }}</p>
        <div class="levels">
          <button type="button" :class="{ on: level === 1 }" @click="showLevel(1)">一句话</button>
          <button type="button" :class="{ on: level === 2 }" @click="showLevel(2)">展开</button>
          <button type="button" :class="{ on: level === 3 }" @click="showLevel(3)">
            {{ deepLoading ? '加载中…' : '深度' }}
          </button>
        </div>
      </div>

      <footer class="card-foot">
        <button class="btn primary sm" type="button" @click="emit('close')">继续走</button>
      </footer>
    </section>
  </div>
</template>

<style scoped>
.card-mask {
  position: fixed;
  inset: 0;
  z-index: 40;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: rgba(11, 32, 29, 0.32);
}

.card-sheet {
  width: 100%;
  max-width: 680px;
  max-height: 82vh;
  overflow-y: auto;
  padding: 18px 18px calc(16px + env(safe-area-inset-bottom));
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  background: var(--bg);
  box-shadow: var(--shadow-3);
  animation: sheet-in var(--dur-2) var(--ease);
}

@keyframes sheet-in {
  from {
    transform: translateY(24px);
    opacity: 0.6;
  }
  to {
    transform: none;
    opacity: 1;
  }
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.card-title h2 {
  margin: 0;
  font-size: 18px;
  color: var(--text);
}

.elev {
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

.segment {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: var(--r-sm);
  background: var(--brand-soft);
}

.segment.over {
  background: #fdf0ee;
}

.seg-label {
  font-size: 12px;
  color: var(--text-2);
}

.seg-value {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text);
}

.segment.over .seg-value b {
  margin-left: 4px;
  color: var(--danger);
}

.seg-note {
  margin: 8px 2px 0;
  font-size: 12px;
  color: var(--danger);
}

.next {
  display: flex;
  gap: 10px;
  align-items: baseline;
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: var(--r-sm);
  border: 1px dashed var(--line-strong);
}

.next-label {
  font-size: 12px;
  color: var(--muted);
}

.next-value {
  font-size: 13px;
  color: var(--text);
}

.facilities {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
}

.fac-chip {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--brand-light);
  color: var(--brand-dark);
  font-size: 11.5px;
}

.fac-none {
  font-size: 11.5px;
  color: var(--muted);
}

.note {
  margin-top: 14px;
}

.note p {
  margin: 0 0 12px;
  font-size: 14px;
  line-height: 1.8;
  color: var(--text);
}

.levels {
  display: flex;
  gap: 8px;
}

.levels button {
  padding: 6px 14px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--text-2);
  font-size: 12.5px;
  cursor: pointer;
}

.levels button.on {
  border-color: var(--brand);
  background: var(--brand-soft);
  color: var(--brand-dark);
}

.card-foot {
  margin-top: 18px;
}
</style>
