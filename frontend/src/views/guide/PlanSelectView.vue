<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { createPlan, listPlanOptions, type PlanOption } from '@/api/guide'
import { useTripStore } from '@/stores/trip'

const router = useRouter()
const tripStore = useTripStore()

const options = ref<PlanOption[]>([])
const selectedKey = ref<string | null>(null)
const loading = ref(false)
const submitting = ref(false)

/** 行前检查清单：数值口径来自 04-设施清单（水价随季节波动，只给区间不给单价承诺）。 */
const checklist = [
  '水 1.5–2L / 人；山上补水约 5–12 元 / 瓶，好汉坡广场 8 元、山顶 12 元',
  '防晒：帽檐 + 长袖，山脊段基本无遮阴',
  '护膝与登山杖，下台阶时保护膝盖',
  '充电宝：全程靠手机看剩余里程',
]

/** 现在的时刻只用于「来不来得及」判断，不参与里程计算。 */
const now = ref(Date.now())

/** 最晚折返时刻已过：仍可选（现场可能改期），但必须先提示。 */
function isLate(option: PlanOption): boolean {
  return option.available && new Date(option.latestRetreatAt).getTime() < now.value
}

const selected = computed(() => options.value.find((item) => item.optionKey === selectedKey.value) ?? null)
const canSubmit = computed(() => selected.value !== null && selected.value.available && !submitting.value)

/** 里程按公里给一位小数，不足 1km 用米。 */
function fmtDistance(meters: number): string {
  return meters >= 1000 ? `${(meters / 1000).toFixed(1)} km` : `${meters} m`
}

/** 耗时按「X 小时 Y 分」给，避免分钟数过大不好读。 */
function fmtDuration(minutes: number): string {
  if (minutes < 60) return `${minutes} 分钟`
  const hour = Math.floor(minutes / 60)
  const rest = minutes % 60
  return rest === 0 ? `${hour} 小时` : `${hour} 小时 ${rest} 分`
}

/** 时刻只显示 HH:mm，跨天与否在本场景无意义。 */
function fmtTime(value?: string | null): string {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

function select(option: PlanOption): void {
  if (!option.available) return
  selectedKey.value = option.optionKey
}

async function load(): Promise<void> {
  const tripId = tripStore.tripId
  if (!tripId) {
    await router.replace('/start')
    return
  }
  loading.value = true
  now.value = Date.now()
  try {
    options.value = await listPlanOptions(tripId)
  } catch {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

async function confirm(): Promise<void> {
  const tripId = tripStore.tripId
  const option = selected.value
  if (!tripId || !option) return
  submitting.value = true
  try {
    const plan = await createPlan(tripId, { optionKey: option.optionKey })
    tripStore.setPlan(plan)
    await router.push(`/guide/${tripId}`)
  } catch {
    // 请求层已统一提示
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="page plan-page">
    <header class="plan-head">
      <button class="back" type="button" @click="router.back()">‹ 换入口</button>
      <h1>选一条今天走得完的</h1>
      <p>三个数先看：总里程、预计耗时、累计爬升。走不完的路线会置灰，不会藏起来。</p>
    </header>

    <div class="scroll plan-body">
      <p v-if="loading" class="plan-hint">正在按你的入口算路线…</p>
      <p v-else-if="options.length === 0" class="plan-hint">当前入口没有可用方案，请换一个入口。</p>

      <button
        v-for="(option, index) in options"
        :key="option.optionKey"
        class="plan-card"
        :class="{ on: selectedKey === option.optionKey, off: !option.available }"
        type="button"
        :disabled="!option.available"
        @click="select(option)"
      >
        <span class="card-head">
          <span class="card-name">{{ option.name }}</span>
          <span v-if="option.available && index === 0" class="badge-rec">推荐</span>
          <span v-if="!option.available" class="badge-off">暂不可选</span>
        </span>

        <span class="metrics">
          <span class="metric">
            <b>{{ fmtDistance(option.totalDistanceM) }}</b>
            <i>总里程</i>
          </span>
          <span class="metric">
            <b>{{ fmtDuration(option.totalDurationMin) }}</b>
            <i>预计耗时</i>
          </span>
          <span class="metric">
            <b>{{ option.totalAscentM }} m</b>
            <i>累计爬升</i>
          </span>
        </span>

        <span v-if="!option.available && option.reason" class="off-reason">
          {{ option.reason }} · 到现场以公告为准
        </span>

        <template v-if="option.available">
          <span class="chips">
            <span v-for="tag in option.suitable" :key="tag" class="chip">{{ tag }}</span>
          </span>

          <span class="route-line">
            <span v-for="(node, i) in option.keyNodes" :key="node" class="route-node">
              <span class="dot"></span>
              <span class="node-name">{{ node }}</span>
              <span v-if="i < option.keyNodes.length - 1" class="link"></span>
            </span>
          </span>

          <span class="risks">
            <span v-for="risk in option.risks" :key="risk" class="risk">· {{ risk }}</span>
            <span v-if="option.risks.length === 0" class="risk calm">· 无特别风险提示</span>
          </span>

          <span v-if="isLate(option)" class="late-warn">
            按现在出发已经赶不上折返时刻，建议改期或换更短的方案
          </span>
          <span class="retreat">最晚 {{ fmtTime(option.latestRetreatAt) }} 前开始折返，才赶得上闭园</span>
        </template>

        <span class="radio" aria-hidden="true"></span>
      </button>

      <section class="checklist">
        <h2>出发前顺手检查</h2>
        <ul>
          <li v-for="item in checklist" :key="item">{{ item }}</li>
        </ul>
      </section>
    </div>

    <footer class="plan-foot">
      <button class="btn primary" type="button" :disabled="!canSubmit" @click="confirm">
        {{ submitting ? '正在生成路线条…' : '就这条，出发' }}
      </button>
      <p class="foot-tip">
        {{ selected ? `已选 ${selected.name}，选定后生成带时刻的路线条` : '先选一条方案' }}
      </p>
    </footer>
  </section>
</template>

<style scoped>
.plan-page {
  padding: 0;
}

.plan-head {
  padding: 14px 18px 6px;
}

.back {
  padding: 0;
  border: none;
  background: none;
  color: var(--text-2);
  font-size: 13px;
  cursor: pointer;
}

.plan-head h1 {
  margin: 8px 0 6px;
  font-size: 20px;
  color: var(--text);
}

.plan-head p {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-2);
}

.plan-body {
  flex: 1;
  padding: 4px 14px 12px;
  overflow-y: auto;
}

.plan-hint {
  color: var(--muted);
  font-size: 13px;
}

.plan-card {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
  margin-bottom: 10px;
  padding: 16px 16px 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: var(--bg);
  text-align: left;
  cursor: pointer;
  transition: border-color var(--dur-1) var(--ease), box-shadow var(--dur-1) var(--ease);
}

.plan-card.on {
  border-color: var(--brand);
  box-shadow: var(--shadow-brand);
  background: var(--brand-soft);
}

.plan-card.off {
  background: #f7f9f9;
  cursor: not-allowed;
}

.plan-card.off .card-name,
.plan-card.off .metric b {
  color: var(--muted);
}

.card-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.card-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text);
}

.badge-rec,
.badge-off {
  padding: 1px 7px;
  border-radius: 999px;
  font-size: 11px;
}

.badge-rec {
  background: var(--accent-light);
  color: var(--accent);
}

.badge-off {
  background: #ecefef;
  color: var(--muted);
}

.metrics {
  display: flex;
  gap: 18px;
  margin-top: 2px;
}

.metric {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.metric b {
  font-size: 17px;
  font-weight: 600;
  color: var(--text);
}

.metric i {
  font-size: 11px;
  font-style: normal;
  color: var(--muted);
}

.off-reason {
  font-size: 12.5px;
  color: var(--danger);
  line-height: 1.5;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.chip {
  padding: 2px 8px;
  border-radius: 999px;
  background: var(--brand-light);
  color: var(--brand-dark);
  font-size: 11.5px;
}

.route-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  color: var(--text-2);
}

.route-node {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--brand);
}

.link {
  display: inline-block;
  width: 10px;
  height: 1px;
  margin: 0 4px;
  background: var(--line-strong);
}

.risks {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12px;
  color: var(--text-2);
}

.risk.calm {
  color: var(--muted);
}

.retreat {
  font-size: 11.5px;
  color: var(--accent);
}

.late-warn {
  padding: 6px 10px;
  border-radius: var(--r-sm);
  background: #fdf0ee;
  color: var(--danger);
  font-size: 12px;
  line-height: 1.5;
}

.radio {
  position: absolute;
  top: 16px;
  right: 16px;
  width: 18px;
  height: 18px;
  border: 1.5px solid var(--line-strong);
  border-radius: 50%;
}

.plan-card.on .radio {
  border-color: var(--brand);
}

.plan-card.on .radio::after {
  content: '';
  position: absolute;
  inset: 3px;
  border-radius: 50%;
  background: var(--brand);
}

.checklist {
  margin: 6px 0 4px;
  padding: 14px 16px;
  border-radius: var(--r-md);
  background: var(--brand-soft);
}

.checklist h2 {
  margin: 0 0 8px;
  font-size: 13px;
  color: var(--text);
}

.checklist ul {
  margin: 0;
  padding-left: 16px;
  color: var(--text-2);
  font-size: 12.5px;
  line-height: 1.7;
}

.plan-foot {
  padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
  background: var(--bg);
}

.plan-foot .btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
  box-shadow: none;
}

.foot-tip {
  margin: 8px 0 0;
  font-size: 11.5px;
  color: var(--muted);
  text-align: center;
}

@media (min-width: 960px) {
  .plan-page {
    max-width: 680px;
    margin: 0 auto;
  }
}
</style>
