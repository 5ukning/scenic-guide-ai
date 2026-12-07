<script setup lang="ts">
/**
 * V-18 我的行程：行程列表 + 版本时间轴 + 下次清单。
 *
 * 三条原则：
 * 1. 只能看到自己的行程（接口按 visitor 过滤，前端不做额外筛选）；
 * 2. 版本链是**只读历史**：恢复旧版本 = 派生一个新版本，中间记录一条都不删；
 * 3. 下次清单跨行程，删了就是删了，不做二次确认弹窗轰炸。
 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  getTripDetail,
  getTripHistory,
  getWishlist,
  removeWishlist,
  restorePlan,
  type TripDetail,
  type TripItem,
  type TripPlanVersion,
  type WishlistItem,
} from '@/api/guide'
import { showToast } from '@/common/toast'

const router = useRouter()

const tab = ref<'trips' | 'wishlist'>('trips')
const stateFilter = ref<'ALL' | 'ACTIVE' | 'FINISHED' | 'ABANDONED'>('ALL')
const trips = ref<TripItem[]>([])
const wishlist = ref<WishlistItem[]>([])
const loading = ref(false)
const loadingWishlist = ref(false)
const expandedId = ref<number | null>(null)
const detail = ref<TripDetail | null>(null)
const detailLoading = ref(false)
const restoring = ref(false)

/** 变更/恢复原因的白话标签：后端存的是枚举，用户看不懂 USER/RESTORE。 */
const REASON_LABEL: Record<string, string> = {
  USER: '自己改的',
  BODY: '体力不够',
  WEATHER: '天气原因',
  CLOSURE: '路段封闭',
  TIME: '时间不够',
  RESTORE: '恢复旧计划',
  SPLIT: '分队',
}

const STATE_LABEL: Record<string, string> = {
  ACTIVE: '进行中',
  FINISHED: '已结束',
  ABANDONED: '已放弃',
}

const VERSION_STATE_LABEL: Record<string, string> = {
  ACTIVE: '当前生效',
  SUPERSEDED: '已被替换',
  COMPLETED: '已完成',
  ABANDONED: '已作废',
}

const filters = [
  { key: 'ALL', label: '全部' },
  { key: 'ACTIVE', label: '进行中' },
  { key: 'FINISHED', label: '已结束' },
  { key: 'ABANDONED', label: '已放弃' },
] as const

const emptyTrips = computed(() => !loading.value && trips.value.length === 0)
const emptyWishlist = computed(() => !loadingWishlist.value && wishlist.value.length === 0)

function fmtDateTime(value?: string | null): string {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${date.getMonth() + 1}月${date.getDate()}日 ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function fmtKm(meters?: number | null): string {
  if (meters == null) return '—'
  return meters >= 1000 ? `${(meters / 1000).toFixed(1)} km` : `${meters} m`
}

function fmtDuration(minutes?: number | null): string {
  if (minutes == null) return '—'
  if (minutes < 60) return `${minutes} 分`
  const hour = Math.floor(minutes / 60)
  const rest = minutes % 60
  return rest === 0 ? `${hour} 小时` : `${hour} 小时 ${rest} 分`
}

function reasonLabel(reason?: string | null): string {
  if (!reason) return ''
  return REASON_LABEL[reason] ?? reason
}

async function loadTrips(): Promise<void> {
  loading.value = true
  try {
    const page = await getTripHistory({
      state: stateFilter.value === 'ALL' ? undefined : stateFilter.value,
      current: 1,
      size: 20,
    })
    trips.value = page.records
  } catch {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

async function loadWishlist(): Promise<void> {
  loadingWishlist.value = true
  try {
    wishlist.value = await getWishlist()
  } catch {
    // 请求层已统一提示
  } finally {
    loadingWishlist.value = false
  }
}

function setFilter(key: (typeof filters)[number]['key']): void {
  if (stateFilter.value === key) return
  stateFilter.value = key
  expandedId.value = null
  detail.value = null
  void loadTrips()
}

/** 展开某条行程的版本链；再点一次收起。 */
async function toggle(trip: TripItem): Promise<void> {
  if (expandedId.value === trip.tripId) {
    expandedId.value = null
    detail.value = null
    return
  }
  expandedId.value = trip.tripId
  detail.value = null
  detailLoading.value = true
  try {
    detail.value = await getTripDetail(trip.tripId)
  } catch {
    // 请求层已统一提示
  } finally {
    detailLoading.value = false
  }
}

/** 版本链按 version 倒序展示：最近一次改动在最上面。 */
const versions = computed<TripPlanVersion[]>(() => {
  const list = detail.value?.plans ?? []
  return [...list].sort((a, b) => b.version - a.version)
})

/** 恢复旧版本：后端派生新版本，旧记录不复活也不删除。 */
async function restore(version: TripPlanVersion): Promise<void> {
  if (expandedId.value === null) return
  restoring.value = true
  try {
    await restorePlan(expandedId.value, version.planId)
    showToast(`已按 v${version.version} 恢复，生成新版本`, 'success')
    detail.value = await getTripDetail(expandedId.value)
    await loadTrips()
  } catch {
    // 请求层已统一提示
  } finally {
    restoring.value = false
  }
}

function resume(tripId: number): void {
  void router.push(`/guide/${tripId}`)
}

async function dropFromWishlist(item: WishlistItem): Promise<void> {
  try {
    await removeWishlist(item.poiId)
    wishlist.value = wishlist.value.filter((row) => row.poiId !== item.poiId)
    showToast(`已从下次清单移除「${item.name}」`)
  } catch {
    // 请求层已统一提示
  }
}

function switchTab(next: 'trips' | 'wishlist'): void {
  if (tab.value === next) return
  tab.value = next
  if (next === 'wishlist' && wishlist.value.length === 0) void loadWishlist()
}

onMounted(loadTrips)
</script>

<template>
  <section class="page trips-page">
    <header class="trips-head">
      <h1>我的行程</h1>
      <p>走过的路、改过的线都留在这里；换回旧计划也只是多一个新版本，历史不删。</p>
      <div class="tabs">
        <button class="tab" :class="{ on: tab === 'trips' }" type="button" @click="switchTab('trips')">
          行程
        </button>
        <button class="tab" :class="{ on: tab === 'wishlist' }" type="button" @click="switchTab('wishlist')">
          下次清单
        </button>
      </div>
    </header>

    <div class="scroll trips-body">
      <!-- 行程 -->
      <template v-if="tab === 'trips'">
        <div class="filters">
          <button
            v-for="item in filters"
            :key="item.key"
            class="chip"
            :class="{ on: stateFilter === item.key }"
            type="button"
            @click="setFilter(item.key)"
          >
            {{ item.label }}
          </button>
        </div>

        <p v-if="loading" class="trips-hint">正在读取…</p>
        <p v-else-if="emptyTrips" class="trips-hint">
          还没有行程记录。从「开始导览」选一个入口，走完一次就会出现在这里。
        </p>

        <article
          v-for="trip in trips"
          :key="trip.tripId"
          class="trip-card"
          :class="{ open: expandedId === trip.tripId }"
        >
          <button class="trip-main" type="button" @click="toggle(trip)">
            <span class="trip-row">
              <span class="trip-entry">{{ trip.entryName ?? '入口' }}</span>
              <span class="state-badge" :class="trip.state.toLowerCase()">
                {{ STATE_LABEL[trip.state] ?? trip.state }}
              </span>
            </span>
            <span class="trip-meta">
              <span>{{ fmtDateTime(trip.startAt) }}</span>
              <span v-if="trip.latestPlanName">· {{ trip.latestPlanName }}</span>
              <span v-if="trip.planCount">· {{ trip.planCount }} 个版本</span>
            </span>
            <span class="trip-meta">
              <span>{{ fmtKm(trip.latestTotalDistanceM) }}</span>
              <span>· {{ fmtDuration(trip.latestTotalDurationMin) }}</span>
              <span v-if="trip.changeCount">· 改线 {{ trip.changeCount }} 次</span>
            </span>
          </button>

          <div v-if="expandedId === trip.tripId" class="trip-detail">
            <p v-if="detailLoading" class="trips-hint">正在读取版本链…</p>
            <template v-else-if="detail">
              <p class="detail-title">版本时间轴</p>
              <ol class="timeline">
                <li v-for="version in versions" :key="version.planId" class="tl-item">
                  <span class="tl-dot" :class="version.status.toLowerCase()" />
                  <span class="tl-body">
                    <span class="tl-head">
                      <b>v{{ version.version }}</b>
                      <span>{{ version.name }}</span>
                      <em v-if="version.reason">{{ reasonLabel(version.reason) }}</em>
                    </span>
                    <span class="tl-meta">
                      <span>{{ fmtKm(version.totalDistanceM) }}</span>
                      <span>· {{ fmtDuration(version.totalDurationMin) }}</span>
                      <span class="tl-state">{{ VERSION_STATE_LABEL[version.status] ?? version.status }}</span>
                    </span>
                    <button
                      v-if="version.status === 'SUPERSEDED'"
                      class="tl-restore"
                      type="button"
                      :disabled="restoring"
                      @click="restore(version)"
                    >
                      恢复这一版
                    </button>
                  </span>
                </li>
              </ol>
              <button
                v-if="trip.state === 'ACTIVE'"
                class="btn primary sm"
                type="button"
                @click="resume(trip.tripId)"
              >
                继续这次导览
              </button>
            </template>
          </div>
        </article>
      </template>

      <!-- 下次清单 -->
      <template v-else>
        <p v-if="loadingWishlist" class="trips-hint">正在读取…</p>
        <p v-else-if="emptyWishlist" class="trips-hint">
          清单还是空的。结束行程时在成绩单里点「加入下次清单」，没走到的点会记在这里。
        </p>
        <article v-for="item in wishlist" :key="item.id" class="wish-card">
          <div class="wish-body">
            <p class="wish-name">{{ item.name }}<span class="wish-code">{{ item.nodeCode }}</span></p>
            <p v-if="item.oneLine" class="wish-line">{{ item.oneLine }}</p>
            <p class="wish-meta">加入于 {{ fmtDateTime(item.createdAt) }}</p>
          </div>
          <button class="wish-drop" type="button" @click="dropFromWishlist(item)">删除</button>
        </article>
      </template>
    </div>
  </section>
</template>

<style scoped>
.trips-page {
  padding: 0;
}

.trips-head {
  flex: none;
  padding: 14px 18px 10px;
  border-bottom: 1px solid var(--line);
  background: var(--brand-soft);
}

.trips-head h1 {
  margin: 0 0 4px;
  font-size: 19px;
  font-weight: 600;
  color: var(--brand-deep);
}

.trips-head p {
  margin: 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--text-2);
}

.tabs {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.tab {
  padding: 6px 14px;
  border: 1px solid var(--line-strong);
  border-radius: 16px;
  background: var(--bg);
  color: var(--text-2);
  font-size: 12.5px;
  cursor: pointer;
}

.tab.on {
  border-color: var(--brand);
  background: var(--brand);
  color: #fff;
  font-weight: 600;
}

.trips-body {
  padding: 12px 18px 20px;
  overflow-y: auto;
}

.filters {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.chip {
  padding: 5px 12px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: var(--bg);
  color: var(--text-2);
  font-size: 12px;
  cursor: pointer;
}

.chip.on {
  border-color: var(--brand);
  background: var(--brand-light);
  color: var(--brand-deep);
  font-weight: 600;
}

.trips-hint {
  margin: 10px 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--muted);
}

.trip-card {
  margin-bottom: 10px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: var(--bg);
  overflow: hidden;
}

.trip-card.open {
  border-color: var(--brand-ring);
}

.trip-main {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
  padding: 12px 14px;
  border: none;
  background: none;
  text-align: left;
  cursor: pointer;
}

.trip-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.trip-entry {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--text);
}

.state-badge {
  padding: 1px 7px;
  border-radius: 9px;
  background: #f3f6f5;
  color: var(--muted);
  font-size: 10.5px;
}

.state-badge.active {
  background: var(--brand-light);
  color: var(--brand-deep);
}

.state-badge.finished {
  background: #f3f6f5;
  color: var(--text-2);
}

.trip-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  font-size: 11.5px;
  color: var(--muted);
}

.trip-detail {
  padding: 0 14px 14px;
}

.detail-title {
  margin: 6px 0 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-2);
}

.timeline {
  margin: 0 0 10px;
  padding: 0;
  list-style: none;
}

.tl-item {
  position: relative;
  padding: 0 0 12px 16px;
  border-left: 2px solid var(--line);
}

.tl-item:last-child {
  padding-bottom: 0;
  border-left-color: transparent;
}

.tl-dot {
  position: absolute;
  left: -5px;
  top: 3px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--line-strong);
}

.tl-dot.active {
  background: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

.tl-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.tl-head {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-size: 13px;
  color: var(--text);
}

.tl-head b {
  color: var(--brand-deep);
}

.tl-head em {
  padding: 0 6px;
  border-radius: 8px;
  background: var(--accent-light);
  color: #8a5b00;
  font-size: 10px;
  font-style: normal;
}

.tl-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  font-size: 11px;
  color: var(--muted);
}

.tl-state {
  color: var(--text-2);
}

.tl-restore {
  align-self: flex-start;
  margin-top: 2px;
  padding: 4px 10px;
  border: 1px solid var(--line-strong);
  border-radius: 12px;
  background: var(--bg);
  color: var(--brand-dark);
  font-size: 11.5px;
  cursor: pointer;
}

.tl-restore:disabled {
  color: var(--muted);
  cursor: not-allowed;
}

.trip-detail .btn.sm {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: auto;
  min-width: 132px;
  margin-top: 4px;
  padding: 0 20px;
  height: 38px;
  border-radius: 19px;
  font-size: 13px;
}

.wish-card {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin-bottom: 10px;
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: var(--bg);
}

.wish-body {
  min-width: 0;
  flex: 1;
}

.wish-name {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
}

.wish-code {
  font-size: 10.5px;
  font-weight: 400;
  color: var(--muted);
}

.wish-line {
  margin: 3px 0 0;
  font-size: 11.5px;
  line-height: 1.6;
  color: var(--text-2);
}

.wish-meta {
  margin: 4px 0 0;
  font-size: 11px;
  color: var(--muted);
}

.wish-drop {
  flex: none;
  padding: 5px 10px;
  border: 1px solid var(--danger-line);
  border-radius: 12px;
  background: var(--bg);
  color: var(--danger);
  font-size: 11.5px;
  cursor: pointer;
}

@media (min-width: 960px) {
  .trips-page {
    max-width: 680px;
    margin: 0 auto;
  }
}
</style>
