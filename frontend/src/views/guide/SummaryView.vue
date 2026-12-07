<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts/core'
import { LineChart, ScatterChart } from 'echarts/charts'
import { GridComponent, TooltipComponent } from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import { addWishlist, getSummary, type MissedItem, type ProfilePoint, type SummaryData } from '@/api/guide'
import { stepsCaption, stepsText } from '@/common/display'
import { showToast } from '@/common/toast'

echarts.use([LineChart, ScatterChart, GridComponent, TooltipComponent, CanvasRenderer])

const route = useRoute()
const router = useRouter()
const tripId = Number(route.params.tripId)

const data = ref<SummaryData | null>(null)
const loading = ref(false)
const added = ref<number[]>([])
const chartEl = ref<HTMLDivElement | null>(null)
let chart: echarts.ECharts | null = null

/** 变更原因用中文直说，不曝光枚举名。 */
const REASON_TEXT: Record<string, string> = {
  USER: '主动调整',
  BODY: '体力原因',
  WEATHER: '天气原因',
  CLOSURE: '路段封闭',
  TIME: '时间不够',
  SPLIT: '分队',
  RESTORE: '恢复原计划',
}

const stats = computed(() => data.value?.stats ?? null)

function fmtKm(meters: number): string {
  return meters >= 1000 ? `${(meters / 1000).toFixed(1)} km` : `${meters} m`
}

function fmtElapsed(seconds: number): string {
  if (seconds < 60) return `${Math.max(0, Math.round(seconds))} 秒`
  const hour = Math.floor(seconds / 3600)
  const minute = Math.floor((seconds % 3600) / 60)
  return hour > 0 ? `${hour} 时 ${minute} 分` : `${minute} 分`
}

/** 剖面图：横轴累计里程、纵轴海拔；实心=到过，空心=路过未进。 */
function renderChart(): void {
  const summary = data.value
  if (!summary || !chartEl.value) return
  const points = summary.profile
  if (points.length === 0) return

  const km = (meters: number): number => Number((meters / 1000).toFixed(2))
  const line = points.map((point) => [km(point.cumDistanceM), point.elevM ?? null])
  const visited = points.filter((point) => point.visited && point.elevM != null)
  const skipped = points.filter((point) => !point.visited && point.elevM != null)

  chart = chart ?? echarts.init(chartEl.value)
  chart.setOption({
    grid: { left: 8, right: 12, top: 16, bottom: 6, containLabel: true },
    tooltip: {
      trigger: 'axis',
      formatter: (params: unknown): string => {
        const list = params as { value: [number, number | null]; dataIndex: number }[]
        if (!list.length) return ''
        const index = list[0].dataIndex
        const point = points[index]
        if (!point) return ''
        const elev = point.elevM == null ? '海拔未收录' : `${Math.round(point.elevM)} m`
        const seg = point.segmentMinutes == null ? '' : ` · 本段 ${point.segmentMinutes} 分`
        return `${point.name}<br/>${km(point.cumDistanceM)} km · ${elev}${seg}`
      },
    },
    xAxis: {
      type: 'value',
      name: 'km',
      nameTextStyle: { fontSize: 10, color: '#8c9a9c' },
      axisLabel: { fontSize: 10, color: '#8c9a9c' },
      axisLine: { lineStyle: { color: '#e4ecea' } },
      splitLine: { show: false },
    },
    yAxis: {
      type: 'value',
      name: 'm',
      nameTextStyle: { fontSize: 10, color: '#8c9a9c' },
      axisLabel: { fontSize: 10, color: '#8c9a9c' },
      splitLine: { lineStyle: { color: '#f0f4f3' } },
    },
    series: [
      {
        type: 'line',
        data: line,
        connectNulls: true,
        symbol: 'none',
        smooth: false,
        lineStyle: { color: '#17927c', width: 2 },
        areaStyle: { color: 'rgba(23,146,124,0.08)' },
        silent: true,
        z: 1,
      },
      {
        type: 'scatter',
        data: visited.map((point) => [km(point.cumDistanceM), point.elevM]),
        symbolSize: 7,
        itemStyle: { color: '#17927c' },
        z: 3,
      },
      {
        type: 'scatter',
        data: skipped.map((point) => [km(point.cumDistanceM), point.elevM]),
        symbolSize: 7,
        itemStyle: { color: '#fff', borderColor: '#17927c', borderWidth: 1.5 },
        z: 3,
      },
    ],
  })
}

function onResize(): void {
  chart?.resize()
}

async function load(): Promise<void> {
  loading.value = true
  try {
    data.value = await getSummary(tripId)
    await nextTick()
    renderChart()
  } catch {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

async function addToWishlist(item: MissedItem): Promise<void> {
  try {
    await addWishlist(tripId, item.poiId)
    added.value = [...added.value, item.poiId]
    showToast(`已加入下次清单：${item.name}`, 'success')
  } catch {
    // 请求层已统一提示
  }
}

function backToGuide(): void {
  void router.push(`/guide/${tripId}`)
}

onMounted(async () => {
  await load()
  window.addEventListener('resize', onResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  chart?.dispose()
  chart = null
})

defineExpose({ profile: computed<ProfilePoint[]>(() => data.value?.profile ?? []) })
</script>

<template>
  <section class="page summary-page">
    <header class="sum-head">
      <button class="back" type="button" @click="backToGuide">‹ 返回行进</button>
      <h1>{{ data?.completed ? '梧桐山 · 登顶成功' : '梧桐山 · 本次未完成' }}</h1>
      <p v-if="data && !data.completed" class="unfinished">
        没到顶也算一次行程，下面的数字都是你实际走过的。
      </p>
      <p v-else class="finished">按节点表分段累加，时刻取系统时钟。</p>
    </header>

    <div class="scroll sum-body">
      <p v-if="loading" class="hint">正在结算…</p>

      <template v-if="data && stats">
        <!-- 四个大数字 -->
        <section class="numbers">
          <div class="num">
            <b>{{ fmtKm(stats.totalDistanceM) }}</b>
            <i>总里程</i>
          </div>
          <div class="num">
            <b>{{ stats.totalAscentM }} m</b>
            <i>累计爬升</i>
          </div>
          <div class="num">
            <b>{{ fmtElapsed(stats.totalElapsedS) }}</b>
            <i>总用时</i>
          </div>
          <div class="num">
            <b>{{ stepsText(stats.steps) }}</b>
            <i>{{ stepsCaption(stats.stepsSource) }}</i>
          </div>
        </section>

        <!-- 海拔剖面 -->
        <section class="block">
          <h2>海拔剖面</h2>
          <p class="block-tip">实心点=到过，空心点=路过未进；无海拔数据的节点按相邻点连线。</p>
          <div ref="chartEl" class="chart"></div>
        </section>

        <!-- 计划 vs 实际 -->
        <section class="block">
          <h2>计划 vs 实际</h2>
          <p v-if="data.legCompare.length === 0" class="block-tip">这次没有分段记录。</p>
          <table v-else class="compare">
            <thead>
              <tr>
                <th>段</th>
                <th class="left">行程</th>
                <th>计划</th>
                <th>实际</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="leg in data.legCompare" :key="leg.seq" :class="{ over: leg.over }">
                <td>{{ leg.seq }}</td>
                <td class="left">{{ leg.fromName }} → {{ leg.toName }}</td>
                <td>{{ leg.plannedMin }} 分</td>
                <td>{{ leg.actualMin == null ? '—' : `${leg.actualMin} 分` }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <!-- 变更记录 -->
        <section class="block">
          <h2>变更记录</h2>
          <ul class="changes">
            <li v-for="change in data.changes" :key="change.version">
              <span class="ver">v{{ change.version }}</span>
              <span class="reason">{{ REASON_TEXT[change.reason] ?? change.reason }}</span>
              <span class="cname">{{ change.name }}</span>
            </li>
          </ul>
        </section>

        <!-- 遗漏清单 -->
        <section class="block">
          <h2>漏掉的节点</h2>
          <p v-if="data.missed.length === 0" class="block-tip">这次一个都没漏，按计划走完了。</p>
          <div v-for="item in data.missed" :key="item.poiId" class="missed">
            <div class="missed-main">
              <span class="missed-name">{{ item.name }}</span>
              <span class="missed-line">{{ item.oneLine || '资料暂未收录讲解' }}</span>
            </div>
            <button
              class="btn sm ghost"
              type="button"
              :disabled="added.includes(item.poiId)"
              @click="addToWishlist(item)"
            >
              {{ added.includes(item.poiId) ? '已加入' : '下次去' }}
            </button>
          </div>
        </section>

        <!-- 下次推荐 -->
        <section class="block suggestion">
          <h2>下次怎么走</h2>
          <p>{{ data.nextSuggestion }}</p>
        </section>
      </template>
    </div>

    <footer class="sum-foot">
      <button
        v-if="data"
        class="btn primary sm share-btn"
        type="button"
        @click="router.push(`/guide/${tripId}/share`)"
      >
        生成分享卡
      </button>
      <p class="data-note">{{ data?.dataNote || '里程来自节点表分段累加；步数为估算约数；用时来自系统时钟。' }}</p>
    </footer>
  </section>
</template>

<style scoped>
.summary-page {
  padding: 0;
}

.sum-head {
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

.sum-head h1 {
  margin: 8px 0 6px;
  font-size: 20px;
  color: var(--text);
}

.sum-head p {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.6;
  color: var(--text-2);
}

.unfinished {
  padding: 6px 10px;
  border-radius: var(--r-sm);
  background: var(--accent-light);
  color: var(--accent);
}

.sum-body {
  flex: 1;
  padding: 6px 16px 12px;
  overflow-y: auto;
}

.hint {
  color: var(--muted);
  font-size: 13px;
}

.numbers {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-bottom: 14px;
}

.num {
  padding: 14px;
  border-radius: var(--r-md);
  background: var(--brand-soft);
}

.num b {
  display: block;
  font-size: 20px;
  font-weight: 600;
  color: var(--brand-deep);
}

.num i {
  font-size: 11px;
  font-style: normal;
  color: var(--muted);
}

.block {
  margin-bottom: 16px;
}

.block h2 {
  margin: 0 0 6px;
  font-size: 14px;
  color: var(--text);
}

.block-tip {
  margin: 0 0 8px;
  font-size: 11.5px;
  color: var(--muted);
}

.chart {
  width: 100%;
  height: 180px;
}

.compare {
  width: 100%;
  border-collapse: collapse;
  font-size: 12px;
  color: var(--text-2);
}

.compare th {
  padding: 6px 4px;
  border-bottom: 1px solid var(--line);
  font-weight: 500;
  color: var(--muted);
  text-align: right;
}

.compare td {
  padding: 7px 4px;
  border-bottom: 1px solid var(--line);
  text-align: right;
}

.compare .left {
  text-align: left;
}

.compare tr.over td {
  color: var(--danger);
}

.changes {
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: 12.5px;
  color: var(--text-2);
}

.changes li {
  display: flex;
  gap: 10px;
  padding: 6px 0;
  border-bottom: 1px solid var(--line);
}

.ver {
  color: var(--brand-dark);
  font-weight: 600;
}

.missed {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  border-bottom: 1px solid var(--line);
}

.missed-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.missed-name {
  font-size: 13.5px;
  color: var(--text);
}

.missed-line {
  font-size: 11.5px;
  color: var(--muted);
  line-height: 1.5;
}

.btn.sm.ghost {
  flex: none;
  width: auto;
  height: 32px;
  padding: 0 14px;
  border-radius: 16px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--brand-dark);
  border-color: var(--brand);
}

.btn.sm.ghost:disabled {
  color: var(--muted);
  border-color: var(--line);
  cursor: default;
}

.suggestion p {
  margin: 0;
  padding: 12px 14px;
  border-radius: var(--r-md);
  background: var(--brand-soft);
  font-size: 13px;
  line-height: 1.7;
  color: var(--text);
}

.sum-foot {
  flex: none;
  padding: 10px 18px calc(10px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
  background: var(--bg);
}

.share-btn {
  margin-bottom: 8px;
}

.data-note {
  margin: 0;
  font-size: 10.5px;
  line-height: 1.6;
  color: var(--muted);
  text-align: center;
}

@media (min-width: 960px) {
  .summary-page {
    max-width: 680px;
    margin: 0 auto;
  }
}
</style>
