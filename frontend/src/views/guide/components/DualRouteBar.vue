<script setup lang="ts">
/**
 * 双轨路线条（V-15）：原计划灰虚线、新计划实色，**分叉点之前两线完全重合**。
 *
 * 坐标只按里程比例排布（不引地图库），因此同一段路在两条线上 x 相同，
 * 用户一眼就能看出「哪一段没变、从哪个节点开始分开」。
 */
import { computed } from 'vue'
import type { PlanLegItem } from '@/api/guide'

const props = defineProps<{
  /** 原计划分段（灰虚线，已保留） */
  oldLegs: PlanLegItem[]
  /** 新计划分段（实色，待确认/已生效） */
  newLegs: PlanLegItem[]
}>()

interface RouteNode {
  poiId: number
  name: string
  cum: number
}

const VIEW_W = 340
const VIEW_H = 104
const PAD_X = 18
/** 重合段所在的中线 */
const Y_SHARED = 56
/** 分叉后原计划上抬 */
const Y_OLD = 30
/** 分叉后新计划下压 */
const Y_NEW = 82

function chainOf(legs: PlanLegItem[]): RouteNode[] {
  if (legs.length === 0) return []
  const nodes: RouteNode[] = [{ poiId: legs[0].fromPoiId, name: legs[0].fromPoi ?? '起点', cum: 0 }]
  let cum = 0
  for (const leg of legs) {
    cum += leg.distanceM ?? 0
    nodes.push({ poiId: leg.toPoiId, name: leg.toPoi ?? '', cum })
  }
  return nodes
}

const oldChain = computed(() => chainOf(props.oldLegs))
const newChain = computed(() => chainOf(props.newLegs))

/** 共同前缀长度 k：下标 < k 的节点两线重合，k-1 就是分叉点。 */
const sharedCount = computed(() => {
  const a = oldChain.value
  const b = newChain.value
  let k = 0
  while (k < a.length && k < b.length && a[k].poiId === b[k].poiId) k += 1
  return k
})

const totalM = computed(() => {
  const olds = oldChain.value.at(-1)?.cum ?? 0
  const news = newChain.value.at(-1)?.cum ?? 0
  return Math.max(olds, news, 1)
})

function xOf(cum: number): number {
  return PAD_X + (cum / totalM.value) * (VIEW_W - PAD_X * 2)
}

function lane(index: number, isNew: boolean): number {
  if (index < sharedCount.value) return Y_SHARED
  return isNew ? Y_NEW : Y_OLD
}

function polyline(chain: RouteNode[], isNew: boolean): string {
  return chain
    .map((node, index) => `${xOf(node.cum).toFixed(1)},${lane(index, isNew).toFixed(1)}`)
    .join(' ')
}

/** 分叉点：两线最后一个重合节点。 */
const branch = computed(() => {
  const k = sharedCount.value
  if (k === 0) return null
  const node = oldChain.value[k - 1]
  return { x: xOf(node.cum), name: node.name }
})

/** 分叉点靠右时标签改右对齐，避免文字被 viewBox 裁掉。 */
const branchAnchor = computed(() => ((branch.value?.x ?? 0) > VIEW_W - 90 ? 'end' : 'middle'))

/** 两条线是否真的分开了（完全一致时只画一条，避免误导「有变化」）。 */
const diverged = computed(() => sharedCount.value < Math.max(oldChain.value.length, newChain.value.length))

const oldEnd = computed(() => oldChain.value.at(-1) ?? null)
const newEnd = computed(() => newChain.value.at(-1) ?? null)
/** 终点不同才分别标注，否则标一次就够。 */
const sameEnd = computed(() => oldEnd.value != null && newEnd.value != null && oldEnd.value.poiId === newEnd.value.poiId)

/** 新计划在分叉点就结束了（改短）：标签贴着分叉点写，别飘到空处。 */
const newEndsAtBranch = computed(
  () => newEnd.value != null && newChain.value.length === sharedCount.value,
)

/** 原计划在分叉点就结束（改长）：同理不重复标「原·」。 */
const oldEndsAtBranch = computed(
  () => oldEnd.value != null && oldChain.value.length === sharedCount.value,
)

/** 节点圆点只在真正的拐点处画，避免密集成串。 */
function dotsOf(chain: RouteNode[], isNew: boolean): { key: string; x: number; y: number; shared: boolean }[] {
  return chain.map((node, index) => ({
    key: `${isNew ? 'n' : 'o'}-${node.poiId}-${index}`,
    x: xOf(node.cum),
    y: lane(index, isNew),
    shared: index < sharedCount.value,
  }))
}

const oldDots = computed(() => dotsOf(oldChain.value, false))
const newDots = computed(() => dotsOf(newChain.value, true))

function shortName(name?: string | null): string {
  if (!name) return ''
  return name.length > 8 ? `${name.slice(0, 8)}…` : name
}
</script>

<template>
  <div class="dual-bar">
    <svg class="dual-svg" :viewBox="`0 0 ${VIEW_W} ${VIEW_H}`" role="img" aria-label="原计划与新计划双轨对比">
      <!-- 分叉处竖向虚线：告诉用户「从这里开始不一样」 -->
      <line
        v-if="diverged && branch"
        :x1="branch.x"
        :y1="Y_OLD - 6"
        :x2="branch.x"
        :y2="Y_NEW + 6"
        stroke="var(--line-strong)"
        stroke-width="0.8"
        stroke-dasharray="2 3"
      />

      <!-- 原计划：灰虚线 -->
      <polyline
        :points="polyline(oldChain, false)"
        fill="none"
        stroke="var(--muted)"
        stroke-width="1.8"
        stroke-dasharray="4 3"
        stroke-linejoin="round"
        stroke-linecap="round"
      />

      <!-- 新计划：实色，压在虚线上，重合段看起来是一条 -->
      <polyline
        :points="polyline(newChain, true)"
        fill="none"
        stroke="var(--brand)"
        stroke-width="2.6"
        stroke-linejoin="round"
        stroke-linecap="round"
      />

      <circle
        v-for="dot in oldDots"
        :key="dot.key"
        :cx="dot.x"
        :cy="dot.y"
        :r="dot.shared ? 1.6 : 2"
        fill="var(--muted)"
      />
      <circle
        v-for="dot in newDots"
        :key="dot.key"
        :cx="dot.x"
        :cy="dot.y"
        :r="2.4"
        fill="var(--bg)"
        stroke="var(--brand)"
        stroke-width="1.6"
      />

      <!-- 分叉点标记 -->
      <circle
        v-if="diverged && branch"
        :cx="branch.x"
        :cy="Y_SHARED"
        r="4"
        fill="var(--bg)"
        stroke="var(--brand-deep)"
        stroke-width="1.4"
      />
      <text
        v-if="diverged && branch"
        :x="branch.x"
        :y="Y_SHARED - 9"
        :text-anchor="branchAnchor"
        class="svg-label strong"
      >
        分叉 · {{ shortName(branch.name) }}
      </text>

      <!-- 终点标注：上为原计划，下为新计划 -->
      <!-- 两线完全一致时没有分叉标签，这里标一次终点 -->
      <text
        v-if="oldEnd && (!oldEndsAtBranch || !diverged)"
        :x="xOf(oldEnd.cum)"
        :y="sameEnd ? Y_SHARED - 9 : Y_OLD - 8"
        text-anchor="end"
        class="svg-label"
      >
        原 · {{ shortName(oldEnd.name) }}
      </text>
      <!-- 分叉点就在新计划终点时，分叉标签已经点了名，不再重复标「新·」 -->
      <text
        v-if="newEnd && !sameEnd && !newEndsAtBranch"
        :x="xOf(newEnd.cum)"
        :y="Y_NEW + 15"
        text-anchor="end"
        class="svg-label new"
      >
        新 · {{ shortName(newEnd.name) }}
      </text>
    </svg>

    <ul class="legend">
      <li><i class="swatch old" />原计划 · 已保留</li>
      <li><i class="swatch new" />新计划</li>
      <li v-if="diverged && branch" class="legend-note">分叉前两线重合</li>
    </ul>
  </div>
</template>

<style scoped>
.dual-bar {
  padding: 6px 0 0;
}

.dual-svg {
  display: block;
  width: 100%;
  height: auto;
}

.svg-label {
  font-size: 9px;
  fill: var(--muted);
  /* 描边垫白底，虚线从标签下方穿过时也不会咬字 */
  paint-order: stroke;
  stroke: var(--bg);
  stroke-width: 2.6px;
  stroke-linejoin: round;
}

.svg-label.strong {
  fill: var(--brand-deep);
  font-weight: 600;
}

.svg-label.new {
  fill: var(--brand);
  font-weight: 600;
}

.legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  margin: 2px 0 0;
  padding: 0;
  list-style: none;
  font-size: 11px;
  color: var(--muted);
}

.legend li {
  display: flex;
  align-items: center;
  gap: 5px;
}

.swatch {
  display: inline-block;
  width: 18px;
  height: 0;
  border-top-width: 2px;
}

.swatch.old {
  border-top-style: dashed;
  border-top-color: var(--muted);
}

.swatch.new {
  border-top-style: solid;
  border-top-color: var(--brand);
}

.legend-note {
  margin-left: auto;
  color: var(--muted);
}
</style>
