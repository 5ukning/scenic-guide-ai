<script setup lang="ts">
/**
 * 节点讲解详情（/spot/:id）—— 不依赖行程。
 *
 * 为什么单独做一页：三档讲解原来只挂在行进页的节点卡里，必须先生成计划才看得到，
 * 等于把「在家想了解这座山」的人挡在门外。这页直接读 poi 详情与三档讲解，
 * 没有 tripId 也能看，是首页「必看」卡片的落地页。
 */
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getPoiDetail, type PoiDetail } from '@/api/guide'
import { showToast } from '@/common/toast'

const route = useRoute()
const router = useRouter()

const detail = ref<PoiDetail | null>(null)
const loading = ref(true)
const failed = ref(false)
/** 默认停在「一段话」：一句话太短、深度太长，中间档最适合第一次看的人。 */
const level = ref<1 | 2 | 3>(2)

const LEVEL_TABS = [
  { level: 1 as const, label: '一句话' },
  { level: 2 as const, label: '一段话' },
  { level: 3 as const, label: '深度' },
]

const currentNote = computed(() => {
  const notes = detail.value?.notes ?? []
  return notes.find((item) => item.level === level.value) ?? null
})

const isMissing = computed(() => currentNote.value?.source === '资料未收录')

const subtitle = computed(() => {
  if (!detail.value) return ''
  const parts = [detail.value.type]
  if (detail.value.elevM != null) parts.push(`海拔 ${detail.value.elevM} m`)
  if (detail.value.trail) parts.push(detail.value.trail)
  return parts.join(' · ')
})

async function load(id: number) {
  loading.value = true
  failed.value = false
  try {
    detail.value = await getPoiDetail(id)
  } catch {
    failed.value = true
    detail.value = null
    showToast('讲解加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

function goBack() {
  if (window.history.state?.back) router.back()
  else router.push('/home')
}

onMounted(() => load(Number(route.params.id)))
watch(
  () => route.params.id,
  (id) => {
    if (id) load(Number(id))
  },
)
</script>

<template>
  <section class="page spot-page">
    <div class="topbar">
      <button class="icon-btn" type="button" aria-label="返回" @click="goBack">
        <svg viewBox="0 0 24 24"><path d="M15 5 8 12l7 7" /></svg>
      </button>
      <span class="topbar-title">节点讲解</span>
      <div class="spacer"></div>
    </div>

    <div class="spot-scroll">
      <p v-if="loading" class="hint">加载中…</p>
      <p v-else-if="failed" class="hint">没取到讲解，检查网络后再试。</p>

      <template v-else-if="detail">
        <header class="head">
          <h1>{{ detail.name }}</h1>
          <p class="sub">{{ subtitle }}</p>
          <p v-if="detail.noteLine" class="line">{{ detail.noteLine }}</p>
        </header>

        <div class="level-tabs" role="tablist">
          <button
            v-for="tab in LEVEL_TABS"
            :key="tab.level"
            class="level-tab"
            type="button"
            role="tab"
            :aria-selected="level === tab.level"
            :class="{ on: level === tab.level }"
            @click="level = tab.level"
          >
            {{ tab.label }}
          </button>
        </div>

        <article class="note" :class="{ missing: isMissing }">
          <p v-if="currentNote">{{ currentNote.text }}</p>
          <p v-else>该档暂未收录。</p>
          <footer v-if="currentNote && !isMissing" class="note-src">
            来源：{{ currentNote.source || '景区资料' }}
          </footer>
        </article>

        <p v-if="isMissing" class="missing-tip">
          这一档资料里没有收录，不是加载失败。{{ level === 3 ? '深度讲解只覆盖核心节点。' : '' }}
        </p>

        <section v-if="detail.facilities?.length" class="block">
          <h2>附近设施</h2>
          <ul class="facility">
            <li v-for="item in detail.facilities" :key="item.poiId">
              <span class="facility-name">{{ item.name }}</span>
              <span v-if="item.noteLine" class="facility-note">{{ item.noteLine }}</span>
            </li>
          </ul>
        </section>

        <button class="btn" type="button" @click="router.push('/start')">从某个入口开始走这条线</button>
      </template>
    </div>
  </section>
</template>

<style scoped>
.spot-page {
  padding: 0;
}

.spot-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 20px 28px;
}

.hint {
  font-size: 13px;
  color: var(--muted);
  padding: 24px 0;
}

.head {
  margin: 6px 0 16px;
}

.head h1 {
  font-size: 22px;
  font-weight: 700;
  color: var(--text);
  margin: 0 0 6px;
}

.sub {
  font-size: 12px;
  color: var(--muted);
  margin: 0 0 10px;
}

.line {
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.6;
  margin: 0;
  padding-left: 10px;
  border-left: 3px solid var(--brand-light);
}

.level-tabs {
  display: flex;
  gap: 6px;
  background: #f4f6f6;
  border-radius: 999px;
  padding: 4px;
  margin-bottom: 14px;
}

.level-tab {
  flex: 1;
  border: 0;
  background: none;
  border-radius: 999px;
  padding: 8px 0;
  font-size: 12px;
  color: var(--text-2);
  cursor: pointer;
  transition: background var(--dur-1) var(--ease), color var(--dur-1) var(--ease);
}

.level-tab.on {
  background: #fff;
  color: var(--brand-dark);
  font-weight: 600;
  box-shadow: var(--shadow-1);
}

.note {
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  padding: 14px 15px;
  background: #fff;
}

.note p {
  font-size: 14px;
  line-height: 1.85;
  color: var(--text);
  margin: 0;
  white-space: pre-wrap;
}

.note.missing p {
  color: var(--muted);
  font-size: 13px;
}

.note-src {
  font-size: 11px;
  color: var(--muted);
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid var(--line);
}

.missing-tip {
  font-size: 12px;
  color: var(--muted);
  line-height: 1.6;
  margin: 8px 0 0;
}

.block {
  margin-top: 20px;
}

.block h2 {
  font-size: 14px;
  font-weight: 700;
  color: var(--text);
  margin: 0 0 8px;
}

.facility {
  list-style: none;
  margin: 0;
  padding: 0;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  overflow: hidden;
}

.facility li {
  padding: 10px 14px;
  border-bottom: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.facility li:last-child {
  border-bottom: 0;
}

.facility-name {
  font-size: 13px;
  color: var(--text);
}

.facility-note {
  font-size: 11px;
  color: var(--muted);
  line-height: 1.5;
}

.btn {
  width: 100%;
  height: 44px;
  margin-top: 22px;
}
</style>
