<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { createTrip, getEntries, type PoiEntryItem } from '@/api/guide'
import { useTripStore } from '@/stores/trip'

const router = useRouter()
const tripStore = useTripStore()

const entries = ref<PoiEntryItem[]>([])
const selectedId = ref<number | null>(null)
const loading = ref(false)
const submitting = ref(false)
const extraOpen = ref(false)
const showNoneHelp = ref(false)
const geoHintId = ref<number | null>(null)

/** 定位命中半径（米）：只用于置顶推荐，不参与任何里程计算。 */
const GEO_FENCE_M = 300

const official = computed(() => entries.value.filter((item) => item.entryGroup === 'OFFICIAL'))
const extra = computed(() => entries.value.filter((item) => item.entryGroup === 'EXTRA'))

/** 命中的入口置顶，其余保持接口顺序（官方在前）。 */
const officialOrdered = computed(() => {
  const list = [...official.value]
  const index = list.findIndex((item) => item.id === geoHintId.value)
  if (index > 0) {
    const [hit] = list.splice(index, 1)
    list.unshift(hit)
  }
  return list
})

const canSubmit = computed(() => selectedId.value !== null && !submitting.value)

function select(item: PoiEntryItem): void {
  selectedId.value = item.id
}

async function loadEntries(): Promise<void> {
  loading.value = true
  try {
    entries.value = await getEntries()
  } catch {
    // 失败提示已由请求层统一处理
  } finally {
    loading.value = false
  }
}

function locate(): void {
  if (typeof navigator === 'undefined' || !navigator.geolocation) return
  navigator.geolocation.getCurrentPosition(
    (position) => {
      const { latitude, longitude } = position.coords
      let best: { id: number; distance: number } | null = null
      for (const item of entries.value) {
        if (item.lat == null || item.lng == null) continue
        const distance = haversine(latitude, longitude, item.lat, item.lng)
        if (distance <= GEO_FENCE_M && (best === null || distance < best.distance)) {
          best = { id: item.id, distance }
        }
      }
      geoHintId.value = best?.id ?? null
    },
    () => {
      // 拒绝授权或定位失败：功能完全可用，只是不置顶
      geoHintId.value = null
    },
    { timeout: 4000, maximumAge: 60_000 },
  )
}

function haversine(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const toRad = (value: number): number => (value * Math.PI) / 180
  const earthRadius = 6_371_000
  const dLat = toRad(lat2 - lat1)
  const dLng = toRad(lng2 - lng1)
  const a =
    Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2
  return 2 * earthRadius * Math.asin(Math.sqrt(a))
}

async function confirm(): Promise<void> {
  const entry = entries.value.find((item) => item.id === selectedId.value)
  if (!entry) return
  submitting.value = true
  try {
    const trip = await createTrip(entry.id)
    tripStore.setEntry(entry)
    tripStore.setTripId(trip.tripId)
    tripStore.setPlan(null)
    await router.push('/start/plans')
  } catch {
    // 失败提示已由请求层统一处理
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  await loadEntries()
  locate()
})
</script>

<template>
  <section class="page entry-page">
    <header class="entry-head">
      <button class="entry-back" type="button" aria-label="返回首页" @click="router.push('/home')">
        <svg viewBox="0 0 24 24"><path d="M15 5 8 12l7 7" /></svg>
        <span>返回</span>
      </button>
      <h1>先确认你从哪进来</h1>
      <p>整趟行程的里程、用时、剩余距离都从这个入口起算，只选一次。</p>
    </header>

    <div class="scroll entry-body">
      <p v-if="loading" class="entry-hint">正在读取入口…</p>

      <div class="entry-group">
        <div class="group-title">官方入口</div>
        <button
          v-for="item in officialOrdered"
          :key="item.id"
          class="entry-item"
          :class="{ on: selectedId === item.id }"
          type="button"
          @click="select(item)"
        >
          <span class="entry-main">
            <span class="entry-name">
              {{ item.name }}
              <span v-if="item.id === geoHintId" class="geo-badge">你可能在这里</span>
            </span>
            <span class="entry-feature">{{ item.feature || item.area }}</span>
            <span class="entry-transfer">{{ item.transfer }}</span>
          </span>
          <span class="entry-radio" aria-hidden="true"></span>
        </button>
      </div>

      <div class="entry-group">
        <button class="group-toggle" type="button" @click="extraOpen = !extraOpen">
          其他入口（{{ extra.length }}）
          <span class="chevron" :class="{ open: extraOpen }">▾</span>
        </button>
        <template v-if="extraOpen">
          <button
            v-for="item in extra"
            :key="item.id"
            class="entry-item"
            :class="{ on: selectedId === item.id }"
            type="button"
            @click="select(item)"
          >
            <span class="entry-main">
              <span class="entry-name">{{ item.name }}</span>
              <span class="entry-feature">{{ item.feature || item.area }}</span>
              <span class="entry-transfer">{{ item.transfer }}</span>
            </span>
            <span class="entry-radio" aria-hidden="true"></span>
          </button>
        </template>
      </div>

      <button class="none-link" type="button" @click="showNoneHelp = !showNoneHelp">
        都不在？看看入口怎么走
      </button>
      <div v-if="showNoneHelp" class="none-help">
        <p>五个官方入口分别在北门（望桐路）、南门（莲塘罗沙路）、登云道口（莲塘畔山）、秀桐道口（深外高中）、碧桐道口（盐田人民医院）。</p>
        <p>如果你不在其中任何一个，建议先按地铁 8 号线就近站出站，再回到对应入口——本应用不提供自由输入，避免定位不准带错路。</p>
      </div>
    </div>

    <footer class="entry-foot">
      <button class="btn primary entry-submit" type="button" :disabled="!canSubmit" @click="confirm">
        {{ submitting ? '正在生成方案…' : '从这里开始' }}
      </button>
      <p class="entry-tip">选错入口可在「账号设置」里重设，当前进度作废、历史记录保留。</p>
    </footer>
  </section>
</template>

<style scoped>
.entry-page {
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.entry-head {
  padding: 12px 18px 6px;
}

/* 手机端原来进了这页就只剩「选一个」，靠系统返回键才行；补一个明示的返回 */
.entry-back {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  border: 0;
  background: none;
  padding: 4px 6px 4px 0;
  margin-bottom: 4px;
  font-size: 12px;
  color: var(--muted);
  cursor: pointer;
}

.entry-back svg {
  width: 16px;
  height: 16px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.entry-head h1 {
  margin: 0 0 6px;
  font-size: 20px;
  color: var(--text);
}

.entry-head p {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-2);
}

.entry-body {
  flex: 1;
  padding: 4px 14px 12px;
  overflow-y: auto;
}

.entry-hint {
  color: var(--muted);
  font-size: 13px;
}

.entry-group {
  margin-bottom: 14px;
}

.group-title {
  font-size: 12px;
  color: var(--muted);
  margin: 8px 4px;
  letter-spacing: 0.04em;
}

.group-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  padding: 12px 14px;
  border: 1px dashed var(--line-strong);
  border-radius: var(--r-md);
  background: var(--bg);
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
}

.chevron {
  transition: transform var(--dur-2) var(--ease);
}

.chevron.open {
  transform: rotate(180deg);
}

.entry-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 100%;
  margin-bottom: 8px;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: var(--bg);
  text-align: left;
  cursor: pointer;
  transition: border-color var(--dur-1) var(--ease), box-shadow var(--dur-1) var(--ease);
}

.entry-item.on {
  border-color: var(--brand);
  box-shadow: var(--shadow-brand);
  background: var(--brand-soft);
}

.entry-main {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex: 1;
  min-width: 0;
}

.entry-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.geo-badge {
  padding: 1px 6px;
  border-radius: 999px;
  background: var(--accent-light);
  color: var(--accent);
  font-size: 11px;
  font-weight: 500;
}

.entry-feature {
  font-size: 12.5px;
  color: var(--text-2);
}

.entry-transfer {
  font-size: 11.5px;
  color: var(--muted);
  line-height: 1.5;
}

.entry-radio {
  flex: none;
  width: 18px;
  height: 18px;
  margin-top: 2px;
  border: 1.5px solid var(--line-strong);
  border-radius: 50%;
  position: relative;
}

.entry-item.on .entry-radio {
  border-color: var(--brand);
}

.entry-item.on .entry-radio::after {
  content: '';
  position: absolute;
  inset: 3px;
  border-radius: 50%;
  background: var(--brand);
}

.none-link {
  margin: 4px 4px 8px;
  padding: 0;
  border: none;
  background: none;
  color: var(--brand);
  font-size: 12.5px;
  text-decoration: underline;
  cursor: pointer;
}

.none-help {
  padding: 12px 14px;
  border-radius: var(--r-md);
  background: var(--brand-soft);
  color: var(--text-2);
  font-size: 12.5px;
  line-height: 1.7;
}

.none-help p {
  margin: 0 0 8px;
}

.none-help p:last-child {
  margin-bottom: 0;
}

.entry-foot {
  padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
  background: var(--bg);
}

.entry-submit {
  width: 100%;
}

.entry-submit:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  box-shadow: none;
}

.entry-tip {
  margin: 8px 0 0;
  font-size: 11.5px;
  color: var(--muted);
  text-align: center;
}

@media (min-width: 960px) {
  .entry-page {
    max-width: 680px;
    margin: 0 auto;
  }
}
</style>
