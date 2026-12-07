<script setup lang="ts">
/**
 * V-15 变更确认页（F5）：先看差异与双轨路线，再决定要不要改。
 *
 * 三条硬规则：
 * 1. 不进确认页就**不落库**——预览走 `change-preview`（只算不写）；
 * 2. 没有差异就不出现「确认变更」，不制造无意义的操作；
 * 3. 原计划永远保留，`compare=1` 模式随时能切回。
 */
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  changePlan,
  getPlanDetail,
  getPlanDiff,
  getTripDetail,
  listPlanOptions,
  previewChange,
  restorePlan,
  type PlanDiff,
  type PlanDetail,
  type PlanOption,
  type TripDetail,
} from '@/api/guide'
import { showToast } from '@/common/toast'
import DualRouteBar from './components/DualRouteBar.vue'

const route = useRoute()
const router = useRouter()

const tripId = Number(route.params.tripId)
/** compare=1：从行进页「查看对比」进来，比的是当前生效版本与它上一版。 */
const compareMode = computed(() => route.query.compare === '1')

/** 只有这几个原因后端才收，决策卡传 BODY，其余缺省按 USER。 */
const ALLOWED_REASONS = ['USER', 'BODY', 'WEATHER', 'CLOSURE', 'TIME']

const loading = ref(false)
const previewing = ref(false)
const submitting = ref(false)
const restoring = ref(false)
const failed = ref('')

const trip = ref<TripDetail | null>(null)
/** 当前生效计划（变更的基准） */
const baseId = ref<number | null>(null)
const baseVersion = ref(0)
/** 灰虚线：原计划 */
const oldPlan = ref<PlanDetail | null>(null)
/** 实色：候选新计划 / 当前生效版本 */
const newPlan = ref<PlanDetail | null>(null)
const diff = ref<PlanDiff | null>(null)
const options = ref<PlanOption[]>([])
const chosenTargetId = ref<number | null>(null)

const reason = computed(() => {
  const value = String(route.query.reason ?? '')
  return ALLOWED_REASONS.includes(value) ? value : 'USER'
})

const oldEndName = computed(() => oldPlan.value?.legs.at(-1)?.toPoi ?? '入口')

/** 三项数值全为 0 且没放弃节点、出口也没变，就算「没变化」。 */
const hasChange = computed(() => {
  const d = diff.value
  if (!d) return false
  return (
    d.distanceDeltaM !== 0 ||
    d.durationDeltaMin !== 0 ||
    d.ascentDeltaM !== 0 ||
    d.droppedNodes.length > 0 ||
    d.exitChanged
  )
})

/** 改过 3 次以上先劝歇一会儿：反复改线本身也消耗体力。 */
const tooManyChanges = computed(() => (trip.value?.changeCount ?? 0) >= 3)

function fmtDeltaMeters(value: number): string {
  if (value === 0) return '不变'
  const abs = Math.abs(value)
  const text = abs >= 1000 ? `${(abs / 1000).toFixed(1)} km` : `${abs} m`
  return `${value > 0 ? '+' : '-'}${text}`
}

function fmtDeltaMinutes(value: number): string {
  return value === 0 ? '不变' : `${value > 0 ? '+' : '-'}${Math.abs(value)} 分钟`
}

/** 变短、变少是好事（品牌绿），变长、变多是提醒（暖金）。 */
function tone(value: number): string {
  if (value === 0) return 'flat'
  return value < 0 ? 'good' : 'warn'
}

async function preview(targetId: number): Promise<void> {
  if (!baseId.value) return
  chosenTargetId.value = targetId
  previewing.value = true
  try {
    const result = await previewChange(tripId, baseId.value, { targetId, reason: reason.value })
    newPlan.value = result.plan
    diff.value = result.diff
  } catch {
    // 请求层已统一提示
  } finally {
    previewing.value = false
  }
}

async function load(): Promise<void> {
  if (!Number.isFinite(tripId)) {
    await router.replace('/start')
    return
  }
  loading.value = true
  failed.value = ''
  try {
    const detail = await getTripDetail(tripId)
    trip.value = detail
    const wanted = Number(route.query.planId)
    const active =
      detail.plans.find((item) => item.planId === wanted) ??
      detail.plans.find((item) => item.status === 'ACTIVE')
    if (!active) {
      failed.value = '这个行程还没有生效的计划，先回行进页刷新一下。'
      return
    }
    baseId.value = active.planId
    baseVersion.value = active.version
    const base = await getPlanDetail(tripId, active.planId)

    if (compareMode.value) {
      // 对比模式：新线 = 当前生效版本，旧线 = 它的上一版（based_on_id）
      const versionDiff = await getPlanDiff(tripId, active.planId)
      diff.value = versionDiff
      newPlan.value = base
      oldPlan.value = versionDiff.fromPlanId
        ? await getPlanDetail(tripId, versionDiff.fromPlanId)
        : base
      return
    }

    oldPlan.value = base
    options.value = await listPlanOptions(tripId)
    const target = Number(route.query.targetId)
    if (Number.isFinite(target) && target > 0) {
      await preview(target)
      return
    }
    // 没带目标就从方案卡里挑一个「不是当前目标」的，直接给预览，少点一次
    const candidate = options.value.find(
      (option) => option.available && option.targetId && option.targetId !== base.targetId,
    )
    if (candidate?.targetId) {
      await preview(candidate.targetId)
    } else {
      failed.value = '当前入口没有别的可行路线可换。'
    }
  } catch {
    failed.value = '路线读不出来，检查一下网络再试。'
  } finally {
    loading.value = false
  }
}

async function confirm(): Promise<void> {
  if (!baseId.value || chosenTargetId.value === null) return
  submitting.value = true
  try {
    await changePlan(tripId, baseId.value, { targetId: chosenTargetId.value, reason: reason.value })
    showToast('已换成新路线，原计划保留')
    await router.replace(`/guide/${tripId}`)
  } catch {
    // 请求层已统一提示
  } finally {
    submitting.value = false
  }
}

async function restore(): Promise<void> {
  const from = diff.value?.fromPlanId
  if (!from) return
  restoring.value = true
  try {
    await restorePlan(tripId, from)
    showToast('已切回原计划')
    await router.replace(`/guide/${tripId}`)
  } catch {
    // 请求层已统一提示
  } finally {
    restoring.value = false
  }
}

function goBack(): void {
  void router.replace(`/guide/${tripId}`)
}

onMounted(load)
</script>

<template>
  <section class="page change-page">
    <header class="change-head">
      <button class="change-back" type="button" @click="goBack">‹ 返回行进</button>
      <h1>{{ compareMode ? '版本对比' : '改路线之前先看一眼' }}</h1>
      <p v-if="compareMode">当前生效的是 v{{ baseVersion }}，下面是它和原计划的差别。</p>
      <p v-else>改完变成什么样，先摆在这儿；不点确认，路线不会动。</p>
    </header>

    <div class="scroll change-body">
      <p v-if="loading" class="change-hint">正在算新路线…</p>
      <p v-else-if="failed" class="change-hint">{{ failed }}</p>

      <template v-else-if="oldPlan">
        <p class="keep-note">
          <b>原计划将保留</b>，随时可切回；改动只影响后半程，已走的路不会清零。
        </p>

        <!-- 换成哪条 -->
        <section v-if="!compareMode" class="pick-block">
          <h2>换成哪条</h2>
          <div class="target-row">
            <button
              v-for="option in options"
              :key="option.optionKey"
              class="target-chip"
              :class="{
                on: chosenTargetId !== null && chosenTargetId === option.targetId,
                off: !option.available,
              }"
              type="button"
              :disabled="!option.available || !option.targetId || option.targetId === oldPlan.targetId"
              @click="option.targetId && preview(option.targetId)"
            >
              {{ option.name }}
              <small v-if="option.targetId === oldPlan.targetId">当前</small>
            </button>
          </div>
        </section>

        <!-- 双轨路线条 -->
        <section v-if="newPlan" class="dual-block">
          <h2>路线对比</h2>
          <DualRouteBar :old-legs="oldPlan.legs" :new-legs="newPlan.legs" />
        </section>

        <!-- 差异摘要 -->
        <section v-if="diff" class="diff-block">
          <h2>变化摘要</h2>
          <div class="diff-grid">
            <div class="diff-item" :class="tone(diff.distanceDeltaM)">
              <b>{{ fmtDeltaMeters(diff.distanceDeltaM) }}</b>
              <i>里程</i>
            </div>
            <div class="diff-item" :class="tone(diff.durationDeltaMin)">
              <b>{{ fmtDeltaMinutes(diff.durationDeltaMin) }}</b>
              <i>预计耗时</i>
            </div>
            <div class="diff-item" :class="tone(diff.ascentDeltaM)">
              <b>{{ fmtDeltaMeters(diff.ascentDeltaM) }}</b>
              <i>累计爬升</i>
            </div>
          </div>

          <p class="diff-line">
            <span class="label">终点</span>
            <span>{{ oldEndName }}</span>
            <span class="arrow">→</span>
            <span class="new-end">{{ newPlan?.legs.at(-1)?.toPoi ?? '—' }}</span>
            <em v-if="diff.exitChanged">出口有变化</em>
            <em v-else class="flat">出口不变</em>
          </p>

          <div class="node-group">
            <p class="node-title">不再经过（{{ diff.droppedNodes.length }}）</p>
            <div v-if="diff.droppedNodes.length" class="chips">
              <span v-for="node in diff.droppedNodes" :key="node.poiId" class="chip drop">
                {{ node.name }}
              </span>
            </div>
            <p v-else class="node-empty">没有放弃的节点</p>
          </div>

          <div class="node-group">
            <p class="node-title">继续保留（{{ diff.keptNodes.length }}）</p>
            <div class="chips">
              <span v-for="node in diff.keptNodes" :key="node.poiId" class="chip">{{ node.name }}</span>
            </div>
          </div>
        </section>

        <p v-if="!compareMode && tooManyChanges" class="rest-tip">
          今天已经改了 {{ trip?.changeCount }} 次路线。先坐下喝口水歇 10 分钟再定，比反复改更省力。
        </p>
      </template>
    </div>

    <footer class="change-actions">
      <template v-if="compareMode">
        <button class="btn primary" type="button" :disabled="restoring" @click="restore">
          {{ restoring ? '正在切回…' : '切回原计划' }}
        </button>
        <button class="btn ghost sm" type="button" @click="goBack">留在当前路线</button>
      </template>

      <template v-else-if="hasChange">
        <button
          class="btn primary"
          type="button"
          :disabled="submitting || previewing"
          @click="confirm"
        >
          {{ submitting ? '正在改…' : '确认变更' }}
        </button>
        <button class="btn ghost sm" type="button" @click="goBack">取消</button>
      </template>

      <template v-else>
        <p class="no-change">这条线和现在的走法一样，没必要改。</p>
        <button class="btn ghost sm" type="button" @click="goBack">返回</button>
      </template>
    </footer>
  </section>
</template>

<style scoped>
.change-page {
  padding: 0;
}

.change-head {
  flex: none;
  padding: 14px 18px 12px;
  border-bottom: 1px solid var(--line);
  background: var(--brand-soft);
}

.change-back {
  padding: 0;
  border: none;
  background: none;
  color: var(--brand-dark);
  font-size: 12.5px;
  cursor: pointer;
}

.change-head h1 {
  margin: 6px 0 4px;
  font-size: 19px;
  font-weight: 600;
  color: var(--brand-deep);
}

.change-head p {
  margin: 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--text-2);
}

.change-body {
  padding: 12px 18px 16px;
  overflow-y: auto;
}

.change-hint {
  margin: 8px 0;
  font-size: 13px;
  color: var(--muted);
}

.keep-note {
  margin: 0 0 14px;
  padding: 10px 12px;
  border-left: 3px solid var(--brand);
  border-radius: 0 var(--r-sm) var(--r-sm) 0;
  background: var(--brand-light);
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-2);
}

.keep-note b {
  color: var(--brand-deep);
}

.change-body h2 {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text);
}

.pick-block,
.dual-block,
.diff-block {
  margin-bottom: 18px;
}

.target-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.target-chip {
  padding: 8px 12px;
  border: 1px solid var(--line-strong);
  border-radius: 18px;
  background: var(--bg);
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
}

.target-chip small {
  margin-left: 4px;
  font-size: 10.5px;
  color: var(--muted);
}

.target-chip.on {
  border-color: var(--brand);
  background: var(--brand-light);
  color: var(--brand-deep);
  font-weight: 600;
}

.target-chip.off,
.target-chip:disabled {
  border-style: dashed;
  color: var(--muted);
  cursor: not-allowed;
}

.diff-grid {
  display: flex;
  gap: 10px;
}

.diff-item {
  flex: 1;
  padding: 10px 8px;
  border: 1px solid var(--line);
  border-radius: var(--r-sm);
  text-align: center;
}

.diff-item b {
  display: block;
  font-size: 15px;
  font-weight: 600;
  color: var(--text);
}

.diff-item i {
  font-size: 10.5px;
  font-style: normal;
  color: var(--muted);
}

.diff-item.good b {
  color: var(--brand);
}

.diff-item.warn b {
  color: var(--accent);
}

.diff-item.flat b {
  color: var(--muted);
}

.diff-line {
  display: flex;
  align-items: center;
  gap: 6px;
  margin: 10px 0 0;
  font-size: 12.5px;
  color: var(--text-2);
}

.diff-line .label {
  color: var(--muted);
}

.diff-line .arrow {
  color: var(--muted);
}

.diff-line .new-end {
  color: var(--brand-deep);
  font-weight: 600;
}

.diff-line em {
  margin-left: auto;
  padding: 2px 7px;
  border-radius: 10px;
  background: var(--accent-light);
  color: var(--accent);
  font-size: 10.5px;
  font-style: normal;
}

.diff-line em.flat {
  background: #f3f6f5;
  color: var(--muted);
}

.node-group {
  margin-top: 12px;
}

.node-title {
  margin: 0 0 6px;
  font-size: 11.5px;
  color: var(--muted);
}

.node-empty {
  margin: 0;
  font-size: 11.5px;
  color: var(--muted);
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.chip {
  padding: 4px 9px;
  border-radius: 12px;
  background: #f3f6f5;
  color: var(--text-2);
  font-size: 11.5px;
}

.chip.drop {
  background: #fdf0ee;
  color: var(--danger);
  text-decoration: line-through;
}

.rest-tip {
  margin: 0 0 12px;
  padding: 9px 12px;
  border-radius: var(--r-sm);
  background: var(--accent-light);
  color: #8a5b00;
  font-size: 12px;
  line-height: 1.65;
}

.change-actions {
  flex: none;
  padding: 10px 16px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
  background: var(--bg);
}

.change-actions .btn.ghost {
  margin-top: 8px;
  height: 42px;
  border-radius: 21px;
  color: var(--text-2);
  font-size: 13.5px;
}

.no-change {
  margin: 0 0 6px;
  font-size: 12.5px;
  color: var(--muted);
  text-align: center;
}

@media (min-width: 960px) {
  .change-page {
    max-width: 680px;
    margin: 0 auto;
  }
}
</style>
