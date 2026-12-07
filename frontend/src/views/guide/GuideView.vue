<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  checkin,
  finishTrip,
  getGuidance,
  getTripDetail,
  type DecisionCard,
  type DecisionOption,
  type GuidanceData,
  type NoticeAction,
  type NoticeItem,
  type ProgressData,
  type RouteNodeItem,
  type TripDetail,
} from '@/api/guide'
import { stepsCaption, stepsText } from '@/common/display'
import { readSnapshot, saveSnapshot, SNAPSHOT_KEYS } from '@/common/offline'
import { useTripStore } from '@/stores/trip'
import { showToast } from '@/common/toast'
import ChatPanel from './components/ChatPanel.vue'
import DecisionCardOverlay from './components/DecisionCardOverlay.vue'
import HelpPanel from './components/HelpPanel.vue'
import NodeCardOverlay from './components/NodeCardOverlay.vue'
import RealtimeBanner from './components/RealtimeBanner.vue'

const route = useRoute()
const router = useRouter()
const tripStore = useTripStore()

const tripId = Number(route.params.tripId)

/**
 * 分队后有两支并行计划，必须指定看哪一队：
 * 地址栏 planId 优先（分享/刷新可复原），其次是选方案时存下的计划。
 */
const pinnedPlanId = computed(() => {
  const wanted = Number(route.query.planId)
  if (Number.isFinite(wanted) && wanted > 0) return wanted
  return tripStore.plan?.planId ?? undefined
})

const data = ref<GuidanceData | null>(null)
/** 版本链只用来判断「原计划是否还留着」，不参与引导计算。 */
const trip = ref<TripDetail | null>(null)
const loading = ref(false)
const pickerOpen = ref(false)
const tiredOpen = ref(false)
const helpOpen = ref(false)
const rescheduleOpen = ref(false)
const chatOpen = ref(false)
const finishOpen = ref(false)
const finishing = ref(false)
const checked = ref<ProgressData | null>(null)
const decision = ref<DecisionCard | null>(null)
/** 节点卡与决策卡不同时弹：先看节点卡，关掉再出决策卡，避免两层浮层叠在一起。 */
const pendingDecision = ref<DecisionCard | null>(null)
const submitting = ref(false)

/** 里程与剩余按 60 秒刷新：后端进度只在打卡/校正时推进，秒级轮询没有新数据。 */
const REFRESH_MS = 60_000
let timer: number | undefined

const bar = computed(() => data.value?.dataBar ?? null)
const nodes = computed(() => data.value?.nodes ?? [])

/** 下一段：当前节点之后第一个 FUTURE 节点。 */
const nextNode = computed<RouteNodeItem | null>(() => {
  const list = nodes.value
  const index = list.findIndex((node) => node.status === 'CURRENT')
  if (index < 0) return null
  return list.slice(index + 1).find((node) => node.status === 'FUTURE') ?? null
})

/** 下撤点：优先脚下这个节点（就地折返），否则退到刚走过的最后一个节点。 */
const retreatNode = computed<RouteNodeItem | null>(() => {
  const current = nodes.value.find((node) => node.status === 'CURRENT')
  if (current) return current
  const done = nodes.value.filter((node) => node.status === 'DONE')
  return done.length > 0 ? done[done.length - 1] : null
})

/** 计划终点预计到达时刻；晚于当天 19:00 闭园说明这条线现在出发走不完。 */
const plannedEta = computed(() => {
  const last = nodes.value[nodes.value.length - 1]
  return last?.arriveAt ? new Date(last.arriveAt) : null
})

const etaOverClosing = computed(() => {
  const eta = plannedEta.value
  if (!eta || Number.isNaN(eta.getTime())) return false
  const closing = new Date(eta)
  closing.setHours(19, 0, 0, 0)
  return eta.getTime() > closing.getTime()
})

const checkinAction = computed(() => data.value?.actions.find((item) => item.action === 'CHECKIN') ?? null)
const changeAction = computed(() => data.value?.actions.find((item) => item.action === 'CHANGE') ?? null)

/** 分队后的汇合信息：本队视角，不显示对方进度。 */
const splitInfo = computed(() => data.value?.split ?? null)

/** 汇合倒计时文案：已到汇合点 / 还剩几分钟 / 已过几分钟。 */
const splitCountdown = computed(() => {
  const split = splitInfo.value
  if (!split) return ''
  if (split.arrivedAtMeet) return '已到汇合点'
  if (split.minutesToMeet > 0) return `还有 ${split.minutesToMeet} 分钟`
  return `已过 ${-split.minutesToMeet} 分钟`
})

/** 改过线才有「原计划已保留」这条常驻提示。 */
const hasPreserved = computed(() => (trip.value?.plans.length ?? 0) > 1)

/** 提示条里已经有「超时未下撤」，数据条就不再重复报警。 */
const hasOverdueNotice = computed(() => (data.value?.notices ?? []).some((item) => item.kind === 'OVERDUE'))

/** 离线标记：接口挂了但有缓存，页面照常显示，只是标一句「离线」。 */
const offline = ref(false)
/** 上次已提醒过的 OVERDUE 窗口，避免每轮轮询都弹一次。 */
let remindedOverdueAt: string | null = null
/** 首屏只靠提示条告知，不弹浮层——浮层会正好盖住提示条。 */
let overduePrimed = false

/**
 * 提示条 = 后端 notices + 本地离线提示。
 * 离线提示永远排第一：用户得先知道"现在看到的是缓存"。
 */
const notices = computed<NoticeItem[]>(() => {
  const list: NoticeItem[] = []
  if (offline.value) {
    list.push({
      kind: 'OFFLINE',
      level: 'INFO',
      title: '当前离线，显示的是上次缓存',
      detail: '路线、节点与讲解可继续看；打卡与改线要等有信号再操作。',
      actions: [],
    })
  }
  return [...list, ...(data.value?.notices ?? [])]
})

/** 主文案只给相对量：剩多少公里、约多少分钟，不用百分比。 */
const headline = computed(() => {
  if (!bar.value) return '正在读取进度…'
  const km = bar.value.remainingM >= 1000
    ? `${(bar.value.remainingM / 1000).toFixed(1)} km`
    : `${bar.value.remainingM} m`
  return `还剩 ${km} · 约 ${bar.value.remainingMin} 分钟`
})

function fmtKm(meters: number): string {
  return meters >= 1000 ? `${(meters / 1000).toFixed(1)} km` : `${meters} m`
}

function fmtElapsed(seconds: number): string {
  const hour = Math.floor(seconds / 3600)
  const minute = Math.floor((seconds % 3600) / 60)
  return hour > 0 ? `${hour} 时 ${minute} 分` : `${minute} 分`
}

function fmtClock(value?: string | null): string {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function fmtTime(value?: string | null): string {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

async function load(silent = false): Promise<void> {
  if (!silent) loading.value = true
  try {
    // 版本链只取一次：之后每次轮询只刷引导数据
    const [guidance, detail] = await Promise.all([
      getGuidance(tripId, pinnedPlanId.value),
      trip.value ? Promise.resolve(trip.value) : getTripDetail(tripId),
    ])
    data.value = guidance
    trip.value = detail
    offline.value = false
    saveSnapshot(SNAPSHOT_KEYS.guidance(tripId), guidance)
    checkOverdueReminder()
  } catch {
    // 拿不到就退回缓存：山上断网是常态，不能一白屏就什么都看不到
    const cached = readSnapshot<GuidanceData>(SNAPSHOT_KEYS.guidance(tripId))
    if (cached) {
      data.value = cached.data
      offline.value = true
    } else if (!silent) {
      offline.value = true
    }
  } finally {
    loading.value = false
  }
}

/**
 * 超时未下撤每 30 分钟提醒一次。
 *
 * 首屏不弹：提示条已经把这件事摆在最上面，浮层只会把它盖住。
 * 之后每跨过一个 30 分钟窗口再弹一次，用来提醒"还停在山上没动"的人。
 */
function checkOverdueReminder(): void {
  const overdue = notices.value.find((item) => item.kind === 'OVERDUE')
  if (!overdue?.remindAt) return
  if (!overduePrimed) {
    overduePrimed = true
    remindedOverdueAt = overdue.remindAt
    return
  }
  if (overdue.remindAt === remindedOverdueAt) return
  remindedOverdueAt = overdue.remindAt
  showToast(overdue.title, 'error', 6000)
}

async function submitCheckin(node: RouteNodeItem): Promise<void> {
  submitting.value = true
  try {
    const result = await checkin(tripId, { nodeCode: node.nodeCode, planId: data.value?.planId })
    checked.value = result
    pendingDecision.value = result.decisionCard ?? null
    pickerOpen.value = false
    await load(true)
  } catch {
    // 请求层已统一提示
  } finally {
    submitting.value = false
  }
}

/** 关掉节点卡后，如果这次打卡弹出了决策卡，接着弹。 */
function closeNodeCard(): void {
  checked.value = null
  if (pendingDecision.value) {
    decision.value = pendingDecision.value
    pendingDecision.value = null
  }
}

function closeDecision(): void {
  decision.value = null
}

/** 决策卡三选：继续与折返只改行进意图；换线进变更确认页（V-15），确认后才落库。 */
function chooseDecision(option: DecisionOption): void {
  decision.value = null
  if (option.action === 'CONTINUE') {
    showToast('继续，按路线条往前走')
    return
  }
  if (option.action === 'BACK') {
    showToast('折返：沿原路回到入口，注意闭园时间')
    return
  }
  openChange({ targetId: option.targetId ?? undefined, reason: 'BODY' })
}

function openPicker(): void {
  if (!checkinAction.value?.enabled) {
    showToast(checkinAction.value?.reason || '当前不可打卡')
    return
  }
  pickerOpen.value = true
}

/** 问一句：开半屏面板，不带任何写操作能力。 */
function askOneQuestion(): void {
  chatOpen.value = true
}

/** 面板顶部那行上下文：当前位置 + 剩余里程，让用户知道问的是哪一段。 */
const chatContext = computed(() => {
  const bar = data.value?.dataBar
  const current = data.value?.nodes.find((item) => item.status === 'CURRENT')
  const parts: string[] = []
  if (current) parts.push(current.name)
  if (bar) parts.push(`剩 ${fmtKm(bar.remainingM)}`)
  return parts.length ? `${parts.join(' · ')}（已带上当前行程）` : ''
})

/** 结束行程：不要求到顶，结算页会标注「未完成」并保留已走数据。 */
async function confirmFinish(): Promise<void> {
  if (!data.value) return
  finishing.value = true
  try {
    await finishTrip(tripId, data.value.planId)
    finishOpen.value = false
    await router.replace(`/guide/${tripId}/summary`)
  } catch {
    // 请求层已统一提示
  } finally {
    finishing.value = false
  }
}

/** 进变更确认页：不在这里改数据，一切等用户点了「确认变更」才落库。 */
function openChange(params: { targetId?: number; reason?: string } = {}): void {
  const query: Record<string, string> = {}
  if (data.value?.planId) query.planId = String(data.value.planId)
  if (params.targetId) query.targetId = String(params.targetId)
  if (params.reason) query.reason = params.reason
  void router.push({ name: 'guide-change', params: { tripId }, query })
}

function tryChange(): void {
  if (changeAction.value && !changeAction.value.enabled) {
    showToast(changeAction.value.reason || '现在还不能改路线')
    return
  }
  void openChange()
}

/** 「原计划已保留 · 查看对比」：进对比模式，可一键切回。 */
/** 提示条动作：只做跳转与弹层，不在这里改任何数据。 */
function onNoticeAction(action: NoticeAction): void {
  switch (action.action) {
    case 'CHANGE':
      openChange()
      return
    case 'RESCHEDULE':
      rescheduleOpen.value = true
      return
    case 'HELP':
      helpOpen.value = true
      return
    case 'FINISH':
      finishOpen.value = true
      return
    default:
      return
  }
}

function openCompare(): void {
  const query: Record<string, string> = { compare: '1' }
  if (data.value?.planId) query.planId = String(data.value.planId)
  void router.push({ name: 'guide-change', params: { tripId }, query })
}

/** 长按数据条 700ms 出「我走不动了」。 */
let pressTimer: number | undefined

function onPressStart(): void {
  pressTimer = window.setTimeout(() => {
    tiredOpen.value = true
  }, 700)
}

function onPressEnd(): void {
  if (pressTimer) window.clearTimeout(pressTimer)
  pressTimer = undefined
}

function onVisible(): void {
  if (document.visibilityState === 'visible') void load(true)
}

onMounted(async () => {
  if (!Number.isFinite(tripId)) {
    await router.replace('/start')
    return
  }
  await load()
  timer = window.setInterval(() => void load(true), REFRESH_MS)
  document.addEventListener('visibilitychange', onVisible)
})

onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
  if (pressTimer) window.clearTimeout(pressTimer)
  document.removeEventListener('visibilitychange', onVisible)
})
</script>

<template>
  <section class="page guide-page">
    <!-- 顶部提示条：优先级高于数据条，封闭/超时先看到 -->
    <RealtimeBanner :notices="notices" @act="onNoticeAction" />

    <!-- 数据条：长按出「我走不动了」 -->
    <header
      class="data-bar"
      @pointerdown="onPressStart"
      @pointerup="onPressEnd"
      @pointerleave="onPressEnd"
      @pointercancel="onPressEnd"
    >
      <p class="headline">{{ headline }}</p>
      <div class="stats">
        <span class="stat"><b>{{ bar ? fmtKm(bar.walkedM) : '—' }}</b><i>已走</i></span>
        <span class="stat"><b>{{ bar ? fmtElapsed(bar.elapsedS) : '—' }}</b><i>用时</i></span>
        <span class="stat">
          <b>{{ stepsText(bar?.steps) }}</b>
          <i>{{ stepsCaption(bar?.stepsSource) }}</i>
        </span>
        <span class="stat"><b>{{ bar?.currentElevM ? `${Math.round(bar.currentElevM)} m` : '—' }}</b><i>海拔</i></span>
        <span class="stat"><b>{{ bar ? `${bar.totalAscentM} m` : '—' }}</b><i>爬升</i></span>
      </div>
      <p v-if="data && !data.retreatAvailable && !hasOverdueNotice" class="retreat-warn">
        已过最晚折返时间，建议就近下撤并联系工作人员
      </p>
      <p v-else-if="etaOverClosing" class="retreat-warn">
        按现在出发，预计 {{ fmtTime(plannedEta?.toISOString()) }} 才到终点，已过 19:00 闭园；建议改走更短的方案或现在折返
      </p>
      <p v-else-if="bar" class="retreat-tip">长按此条可呼出「我走不动了」</p>
    </header>

    <!-- 分队：本队标识 + 汇合倒计时 -->
    <div v-if="splitInfo" class="split-bar" :class="{ late: splitInfo.minutesToMeet <= 0 }">
      <span class="split-tag">{{ splitInfo.groupTag }} 队</span>
      <span class="split-meet">汇合 {{ splitInfo.meetName }} · {{ fmtClock(splitInfo.meetAt) }}</span>
      <span class="split-left">{{ splitCountdown }}</span>
    </div>
    <p v-if="splitInfo?.waitingAdvice" class="split-advice">{{ splitInfo.waitingAdvice }}</p>

    <!-- 顶部常驻：原计划已保留（改过线才出现） -->
    <div v-if="hasPreserved" class="keep-bar">
      <span class="keep-text">原计划已保留</span>
      <button class="keep-link" type="button" @click="openCompare">查看对比</button>
    </div>

    <!-- 竖向路线条 -->
    <div class="scroll route-scroll">
      <p v-if="loading" class="hint">正在读取路线…</p>
      <ol v-else class="route-line">
        <li v-for="node in nodes" :key="node.nodeCode" class="route-item" :class="node.status.toLowerCase()">
          <span class="marker">
            <span v-if="node.status === 'DONE'" class="check">✓</span>
          </span>
          <span class="node-body">
            <span class="node-row">
              <span class="node-name">{{ node.name }}</span>
              <span class="node-elev">{{ node.elevM ? `${Math.round(node.elevM)} m` : '' }}</span>
            </span>
            <span class="node-meta">
              <span>{{ fmtKm(node.distanceFromStartM) }}</span>
              <span v-if="node.status === 'DONE'">已过</span>
              <span v-else-if="node.status === 'CURRENT'">当前所在</span>
              <span v-else-if="node.arriveAt">预计 {{ fmtTime(node.arriveAt) }}</span>
            </span>
          </span>
        </li>
      </ol>
    </div>

    <!-- 操作区 -->
    <footer class="guide-actions">
      <button class="btn primary" type="button" :disabled="submitting" @click="openPicker">
        {{ submitting ? '正在打卡…' : '我到了' }}
      </button>
      <div class="secondary">
        <button class="btn ghost" type="button" @click="askOneQuestion">问一句</button>
        <button class="btn ghost" type="button" @click="tryChange">改路线</button>
        <button class="btn ghost help" type="button" @click="helpOpen = true">求助</button>
      </div>
      <button class="finish-link" type="button" @click="finishOpen = true">结束行程并结算</button>
    </footer>

    <!-- 打卡节点选择 -->
    <div v-if="pickerOpen" class="guide-mask" @click.self="pickerOpen = false">
      <section class="guide-sheet">
        <header class="sheet-head">
          <h2>你到哪了</h2>
          <button class="close" type="button" @click="pickerOpen = false">×</button>
        </header>
        <p class="sheet-tip">选你实际站着的节点，中间漏掉的会一并补上。</p>
        <button
          v-for="node in nodes.filter((item) => item.status === 'FUTURE')"
          :key="node.nodeCode"
          class="pick-item"
          type="button"
          :disabled="submitting"
          @click="submitCheckin(node)"
        >
          <span class="pick-name">{{ node.name }}</span>
          <span class="pick-meta">{{ fmtKm(node.distanceFromStartM) }}</span>
        </button>
      </section>
    </div>

    <!-- 结束行程确认 -->
    <div v-if="finishOpen" class="guide-mask" @click.self="finishOpen = false">
      <section class="guide-sheet">
        <header class="sheet-head">
          <h2>结束这次行程？</h2>
          <button class="close" type="button" @click="finishOpen = false">×</button>
        </header>
        <p class="sheet-tip">
          结束后会生成成绩单：已走里程、累计爬升、用时、步数都会保留，没到顶也可以结算。
        </p>
        <button class="btn primary sm" type="button" :disabled="finishing" @click="confirmFinish">
          {{ finishing ? '正在结算…' : '结束并看成绩单' }}
        </button>
        <button class="btn sm ghost" type="button" @click="finishOpen = false">还没走完，继续</button>
      </section>
    </div>

    <!-- 我走不动了 -->
    <div v-if="tiredOpen" class="guide-mask" @click.self="tiredOpen = false">
      <section class="guide-sheet">
        <header class="sheet-head">
          <h2>我走不动了</h2>
          <button class="close" type="button" @click="tiredOpen = false">×</button>
        </header>
        <p class="sheet-tip">
          你已走 {{ bar ? fmtKm(bar.walkedM) : '—' }}，还剩 {{ bar ? fmtKm(bar.remainingM) : '—' }}。
          <template v-if="retreatNode">下撤点就是脚下的「{{ retreatNode.name }}」，原路返回最省力。</template>
        </p>
        <p v-if="bar" class="sheet-tip">
          最晚下撤时刻以此前方案卡为准；闭园 19:00，天黑前请务必下山。
        </p>
        <a class="btn sm" href="tel:075525708918">打景区电话 0755-25708918</a>
        <a class="btn sm danger" href="tel:110">紧急情况拨 110</a>
        <button class="btn sm ghost" type="button" @click="tiredOpen = false">还能走，继续</button>
      </section>
    </div>

    <!-- 改期（天气风险时给的两个动作之一） -->
    <div v-if="rescheduleOpen" class="guide-mask" @click.self="rescheduleOpen = false">
      <section class="guide-sheet">
        <header class="sheet-head">
          <h2>今天先别上山</h2>
          <button class="close" type="button" @click="rescheduleOpen = false">×</button>
        </header>
        <p class="sheet-tip">
          遇到恶劣天气，最稳的选择是改期。这次行程与方案都会保留，天好了从入口页重新开始即可；
          已经走过的记录也算数，不影响下次。
        </p>
        <p class="sheet-tip">
          如果已经在山上，请不要按原计划继续往上，改走下撤线并告知同行人。
        </p>
        <button class="btn sm ghost" type="button" @click="rescheduleOpen = false">知道了</button>
      </section>
    </div>

    <NodeCardOverlay
      v-if="checked && checked.nodeCard"
      :card="checked.nodeCard"
      :poi-id="checked.currentPoiId"
      :next-node-name="nextNode?.name"
      :next-distance-m="nextNode ? Math.max(0, nextNode.distanceFromStartM - checked.walkedM) : undefined"
      @close="closeNodeCard"
    />

    <ChatPanel
      v-if="chatOpen && data"
      :trip-id="tripId"
      :plan-id="data.planId"
      :context-line="chatContext"
      @close="chatOpen = false"
      @open-change="chatOpen = false; openChange()"
    />

    <DecisionCardOverlay v-if="decision" :card="decision" @choose="chooseDecision" @close="closeDecision" />

    <HelpPanel
      v-if="helpOpen"
      :trip-id="tripId"
      :plan-id="data?.planId"
      @close="helpOpen = false"
    />
  </section>
</template>

<style scoped>
.guide-page {
  padding: 0;
}

.data-bar {
  flex: none;
  padding: 14px 18px 12px;
  border-bottom: 1px solid var(--line);
  background: var(--brand-soft);
  user-select: none;
  cursor: pointer;
}

.headline {
  margin: 0 0 10px;
  font-size: 21px;
  font-weight: 600;
  color: var(--brand-deep);
}

.stats {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.stat b {
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
}

.stat i {
  font-size: 10.5px;
  font-style: normal;
  color: var(--muted);
}

.retreat-tip {
  margin: 10px 0 0;
  font-size: 11px;
  color: var(--muted);
}

.retreat-warn {
  margin: 10px 0 0;
  padding: 6px 10px;
  border-radius: var(--r-sm);
  background: #fdf0ee;
  color: var(--danger);
  font-size: 12px;
}

.split-bar {
  flex: none;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 7px 18px;
  border-bottom: 1px solid var(--line);
  background: var(--brand-soft);
}

.split-bar.late {
  background: #fdf0ee;
}

.split-tag {
  padding: 1px 7px;
  border-radius: 9px;
  background: var(--brand);
  color: #fff;
  font-size: 10.5px;
  font-weight: 600;
}

.split-meet {
  font-size: 11.5px;
  color: var(--text-2);
}

.split-left {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--brand-deep);
}

.split-bar.late .split-left {
  color: var(--danger);
  font-weight: 600;
}

.split-advice {
  flex: none;
  margin: 0;
  padding: 8px 18px;
  border-bottom: 1px solid var(--line);
  background: #fdf0ee;
  color: var(--danger);
  font-size: 11.5px;
  line-height: 1.65;
}

.keep-bar {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 7px 18px;
  border-bottom: 1px solid var(--line);
  background: #f7fbfa;
}

.keep-text {
  font-size: 11.5px;
  color: var(--text-2);
}

.keep-link {
  padding: 0;
  border: none;
  background: none;
  color: var(--brand-dark);
  font-size: 11.5px;
  text-decoration: underline;
  cursor: pointer;
}

.route-scroll {
  flex: 1;
  padding: 10px 18px 16px;
  overflow-y: auto;
}

.hint {
  color: var(--muted);
  font-size: 13px;
}

.route-line {
  margin: 0;
  padding: 0;
  list-style: none;
}

.route-item {
  position: relative;
  display: flex;
  gap: 12px;
  padding: 0 0 20px;
}

.route-item::before {
  content: '';
  position: absolute;
  left: 7px;
  top: 18px;
  bottom: 0;
  width: 2px;
  background: var(--line);
}

.route-item:last-child::before {
  display: none;
}

.marker {
  position: relative;
  z-index: 1;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  margin-top: 3px;
  border: 2px solid var(--line-strong);
  border-radius: 50%;
  background: var(--bg);
  font-size: 10px;
  color: #fff;
}

.route-item.done .marker {
  border-color: var(--brand);
  background: var(--brand);
}

.route-item.current .marker {
  border-color: var(--brand);
  box-shadow: 0 0 0 4px var(--brand-ring);
}

.route-item.current .marker::after {
  content: '';
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--brand);
}

.node-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.node-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.node-name {
  font-size: 14.5px;
  color: var(--text);
}

.route-item.current .node-name {
  font-weight: 600;
  color: var(--brand-deep);
}

.route-item.future .node-name {
  color: var(--text-2);
}

.node-elev {
  font-size: 11px;
  color: var(--muted);
}

.node-meta {
  display: flex;
  gap: 10px;
  font-size: 11.5px;
  color: var(--muted);
}

.guide-actions {
  flex: none;
  padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
  background: var(--bg);
}

.secondary {
  display: flex;
  gap: 10px;
  margin-top: 10px;
}

/* 求助要在任何状态下都能点到，给一点颜色但要低于主按钮 */
.btn.ghost.help {
  color: var(--brand-dark);
  border-color: var(--brand-ring);
}

.finish-link {
  width: 100%;
  margin-top: 8px;
  padding: 4px 0 0;
  border: none;
  background: none;
  color: var(--muted);
  font-size: 11.5px;
  text-decoration: underline;
  cursor: pointer;
}

.btn.ghost {
  height: 44px;
  border-radius: 22px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-2);
}

.btn.ghost:active {
  background: #f5f8f7;
}

.guide-mask {
  position: fixed;
  inset: 0;
  z-index: 30;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: rgba(11, 32, 29, 0.32);
}

.guide-sheet {
  width: 100%;
  max-width: 680px;
  max-height: 80vh;
  overflow-y: auto;
  padding: 18px 18px calc(16px + env(safe-area-inset-bottom));
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  background: var(--bg);
  box-shadow: var(--shadow-3);
}

.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sheet-head h2 {
  margin: 0;
  font-size: 17px;
  color: var(--text);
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

.sheet-tip {
  margin: 10px 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-2);
}

.pick-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  margin-bottom: 8px;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-sm);
  background: var(--bg);
  cursor: pointer;
}

.pick-item:active {
  background: var(--brand-soft);
}

.pick-name {
  font-size: 14.5px;
  color: var(--text);
}

.pick-meta {
  font-size: 12px;
  color: var(--muted);
}

.sheet .btn.sm {
  margin-top: 8px;
  width: 100%;
  text-decoration: none;
}

@media (min-width: 960px) {
  .guide-page {
    max-width: 680px;
    margin: 0 auto;
  }
}
</style>
