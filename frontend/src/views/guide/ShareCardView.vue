<script setup lang="ts">
/**
 * 分享卡 V-17（T-V2-21）。
 *
 * 一张卡只讲四件事：爬到哪、走了多远、爬了多少、用了多久，加一条路线形状。
 * 三条约束：
 * 1. **不含坐标**——接口只给归一化到 0–100 的形状点，页面上也没有任何经纬度文本；
 *    「在某处」这种精确位置信息不该出现在会外传的图片里。
 * 2. **自己画 canvas 导出 PNG**，不引新库：同一份数字在页面与图片上必须一致，
 *    用 DOM 截图会带上滚动条与字体差异。
 * 3. 形状图只是示意——标注写清「不含真实坐标」，别让人拿它当导航图用。
 */
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getShare, type ShareData } from '@/api/guide'
import { showToast } from '@/common/toast'

const route = useRoute()
const router = useRouter()
const tripId = Number(route.params.tripId)

const data = ref<ShareData | null>(null)
const loading = ref(true)
const exporting = ref(false)

function fmtKm(meters: number): string {
  return (meters / 1000).toFixed(1)
}

function fmtElapsed(seconds: number): string {
  const min = Math.round(seconds / 60)
  if (min < 60) return `${min} 分`
  const hour = Math.floor(min / 60)
  const rest = min % 60
  return rest === 0 ? `${hour} 小时` : `${hour} 小时 ${rest} 分`
}

function fmtDate(value?: string | null): string {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const pad = (num: number) => String(num).padStart(2, '0')
  return `${date.getFullYear()}.${pad(date.getMonth() + 1)}.${pad(date.getDate())}`
}

const stats = computed(() => data.value?.stats ?? null)

/** 形状点归一化到 svg 视口；没有海拔的节点后端已剔除，这里只负责映射。 */
const shapePath = computed(() => {
  const points = data.value?.routeShape ?? []
  if (points.length < 2) return ''
  const w = 300
  const h = 96
  return points
    .map((point, index) => {
      const x = (point.x / 100) * w
      // y 是海拔归一化（0 低 100 高），画的时候要翻转
      const y = h - (point.y / 100) * h
      return `${index === 0 ? 'M' : 'L'}${x.toFixed(1)},${y.toFixed(1)}`
    })
    .join(' ')
})

const shapeFill = computed(() => (shapePath.value ? `${shapePath.value} L300,96 L0,96 Z` : ''))

async function load(): Promise<void> {
  loading.value = true
  try {
    data.value = await getShare(tripId)
  } catch {
    // 请求层已统一提示
  } finally {
    loading.value = false
  }
}

onMounted(load)

/** 四组数字：页面与导出图共用同一份，避免两处口径不一致。 */
function statRows(): { label: string; value: string }[] {
  if (!stats.value) return []
  return [
    { label: '总里程', value: `${fmtKm(stats.value.totalDistanceM)} km` },
    { label: '累计爬升', value: `${stats.value.totalAscentM} m` },
    { label: '总用时', value: fmtElapsed(stats.value.totalElapsedS) },
    { label: '步数（约）', value: String(stats.value.steps) },
  ]
}

/** 用 canvas 重画一遍，导出 960×1344 的 PNG。 */
function exportPng(): void {
  if (!data.value || !stats.value || exporting.value) return
  exporting.value = true
  try {
    const scale = 2
    const w = 640
    const h = 780
    const canvas = document.createElement('canvas')
    canvas.width = w * scale
    canvas.height = h * scale
    const ctx = canvas.getContext('2d')
    if (!ctx) {
      showToast('当前浏览器不支持导出图片', 'error')
      return
    }
    ctx.scale(scale, scale)

    // 背景
    const bg = ctx.createLinearGradient(0, 0, 0, h)
    bg.addColorStop(0, '#f1faf7')
    bg.addColorStop(1, '#e8f6f1')
    ctx.fillStyle = bg
    ctx.fillRect(0, 0, w, h)

    // 卡片
    const cardX = 40
    const cardY = 56
    const cardW = w - 80
    const cardH = h - 112
    ctx.fillStyle = '#ffffff'
    roundRect(ctx, cardX, cardY, cardW, cardH, 24)
    ctx.fill()

    // 顶部小标
    ctx.fillStyle = '#17927c'
    ctx.font = '600 16px "PingFang SC", "Microsoft YaHei", sans-serif'
    ctx.fillText('智游 · 深圳梧桐山', cardX + 32, cardY + 52)

    // 标题（过长时缩到两行）
    ctx.fillStyle = '#14231f'
    ctx.font = '700 34px "PingFang SC", "Microsoft YaHei", sans-serif'
    wrapText(ctx, data.value.title, cardX + 32, cardY + 104, cardW - 64, 42)

    // 日期
    ctx.fillStyle = '#6b7c77'
    ctx.font = '400 16px "PingFang SC", "Microsoft YaHei", sans-serif'
    ctx.fillText(fmtDate(data.value.startAt), cardX + 32, cardY + 184)

    // 路线形状
    const shapeX = cardX + 32
    const shapeY = cardY + 212
    const shapeW = cardW - 64
    const shapeH = 110
    ctx.strokeStyle = '#e3efe9'
    ctx.lineWidth = 1
    ctx.beginPath()
    ctx.moveTo(shapeX, shapeY + shapeH)
    ctx.lineTo(shapeX + shapeW, shapeY + shapeH)
    ctx.stroke()

    const points = data.value.routeShape ?? []
    if (points.length >= 2) {
      const toX = (x: number) => shapeX + (x / 100) * shapeW
      const toY = (y: number) => shapeY + shapeH - (y / 100) * shapeH

      // 线下淡绿渐变
      const fill = ctx.createLinearGradient(0, shapeY, 0, shapeY + shapeH)
      fill.addColorStop(0, 'rgba(23, 146, 124, 0.24)')
      fill.addColorStop(1, 'rgba(23, 146, 124, 0.02)')
      ctx.beginPath()
      ctx.moveTo(toX(points[0].x), toY(points[0].y))
      for (const point of points.slice(1)) ctx.lineTo(toX(point.x), toY(point.y))
      ctx.lineTo(toX(points[points.length - 1].x), shapeY + shapeH)
      ctx.lineTo(toX(points[0].x), shapeY + shapeH)
      ctx.closePath()
      ctx.fillStyle = fill
      ctx.fill()

      ctx.beginPath()
      ctx.moveTo(toX(points[0].x), toY(points[0].y))
      for (const point of points.slice(1)) ctx.lineTo(toX(point.x), toY(point.y))
      ctx.strokeStyle = '#17927c'
      ctx.lineWidth = 3
      ctx.lineJoin = 'round'
      ctx.stroke()
    }

    // 四组数字
    const rows = statRows()
    const gridY = shapeY + shapeH + 40
    const cellW = (cardW - 64) / 2
    rows.forEach((row, index) => {
      const col = index % 2
      const line = Math.floor(index / 2)
      const x = cardX + 32 + col * cellW
      const y = gridY + line * 96
      ctx.fillStyle = '#0a4f43'
      ctx.font = '700 32px "PingFang SC", "Microsoft YaHei", sans-serif'
      ctx.fillText(row.value, x, y)
      ctx.fillStyle = '#6b7c77'
      ctx.font = '400 14px "PingFang SC", "Microsoft YaHei", sans-serif'
      ctx.fillText(row.label, x, y + 24)
    })

    // 到达节点与登顶情况：右下角补一行，避免数字下方留一大片空白
    ctx.fillStyle = '#6b7c77'
    ctx.font = '400 15px "PingFang SC", "Microsoft YaHei", sans-serif'
    ctx.fillText(
      `到达 ${data.value.nodeCount} 个节点 · ${data.value.completed ? '已登顶' : '未登顶'}`,
      cardX + 32,
      gridY + 2 * 96 + 10,
    )

    // 底部说明
    ctx.fillStyle = '#8a9a95'
    ctx.font = '400 13px "PingFang SC", "Microsoft YaHei", sans-serif'
    wrapText(ctx, data.value.dataNote ?? '', cardX + 32, cardY + cardH - 52, cardW - 64, 20)

    canvas.toBlob((blob) => {
      if (!blob) {
        showToast('导出失败，请重试', 'error')
        return
      }
      const url = URL.createObjectURL(blob)
      const link = document.createElement('a')
      link.href = url
      link.download = `wutongshan-${data.value?.tripId ?? tripId}.png`
      link.click()
      URL.revokeObjectURL(url)
      showToast('已导出 PNG，可存到相册后分享', 'success')
    }, 'image/png')
  } finally {
    exporting.value = false
  }
}

function roundRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  width: number,
  height: number,
  radius: number,
): void {
  ctx.beginPath()
  ctx.moveTo(x + radius, y)
  ctx.arcTo(x + width, y, x + width, y + height, radius)
  ctx.arcTo(x + width, y + height, x, y + height, radius)
  ctx.arcTo(x, y + height, x, y, radius)
  ctx.arcTo(x, y, x + width, y, radius)
  ctx.closePath()
}

/** 按宽度折行；中文没有空格，逐字累加判断。 */
function wrapText(
  ctx: CanvasRenderingContext2D,
  text: string,
  x: number,
  y: number,
  maxWidth: number,
  lineHeight: number,
): void {
  const chars = Array.from(text)
  let line = ''
  let cursorY = y
  for (const char of chars) {
    if (ctx.measureText(line + char).width > maxWidth && line) {
      ctx.fillText(line, x, cursorY)
      line = char
      cursorY += lineHeight
    } else {
      line += char
    }
  }
  if (line) ctx.fillText(line, x, cursorY)
}
</script>

<template>
  <section class="page share-page">
    <header class="share-head">
      <button class="back" type="button" @click="router.push(`/guide/${tripId}/summary`)">
        ‹ 返回成绩单
      </button>
      <h1>分享卡</h1>
      <p class="share-tip">只含成绩与路线形状，不含坐标与精确位置；导出后可自行发到社交平台。</p>
    </header>

    <div class="scroll share-body">
      <p v-if="loading" class="hint">正在生成…</p>
      <p v-else-if="!data" class="hint">这张卡暂时生成不了，请回成绩单页重试。</p>

      <template v-else-if="data && stats">
        <!-- 卡片本体：与导出图一致的结构 -->
        <article class="card">
          <p class="brand">智游 · 深圳梧桐山</p>
          <h2 class="card-title">{{ data.title }}</h2>
          <p class="card-date">{{ fmtDate(data.startAt) }}</p>

          <svg class="shape" viewBox="0 0 300 96" preserveAspectRatio="none" aria-hidden="true">
            <path v-if="shapeFill" :d="shapeFill" class="shape-fill" />
            <path v-if="shapePath" :d="shapePath" class="shape-line" />
          </svg>
          <p class="shape-note">路线形状为归一化示意，不含真实坐标</p>

          <div class="grid">
            <div v-for="row in statRows()" :key="row.label" class="cell">
              <b>{{ row.value }}</b>
              <i>{{ row.label }}</i>
            </div>
          </div>

          <p class="card-note">{{ data.dataNote }}</p>
        </article>

        <p class="meta">到达节点 {{ data.nodeCount }} 个 · {{ data.completed ? '已登顶' : '未登顶' }}</p>
      </template>
    </div>

    <footer class="share-foot">
      <button class="btn primary sm" type="button" :disabled="!data || exporting" @click="exportPng">
        {{ exporting ? '正在导出…' : '保存为图片（PNG）' }}
      </button>
    </footer>
  </section>
</template>

<style scoped>
.share-page {
  padding: 0;
}

.share-head {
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

.share-head h1 {
  margin: 8px 0 6px;
  font-size: 20px;
  color: var(--text);
}

.share-tip {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--text-2);
}

.share-body {
  flex: 1;
  padding: 10px 16px 12px;
  overflow-y: auto;
}

.hint {
  color: var(--muted);
  font-size: 13px;
}

.card {
  padding: 18px 16px 16px;
  border-radius: 18px;
  background: linear-gradient(180deg, #ffffff 0%, #f7fcfa 100%);
  box-shadow: 0 6px 20px rgba(16, 40, 33, 0.08);
}

.brand {
  margin: 0 0 10px;
  font-size: 11px;
  letter-spacing: 0.5px;
  color: var(--brand);
}

.card-title {
  margin: 0;
  font-size: 21px;
  line-height: 1.35;
  color: var(--text);
}

.card-date {
  margin: 6px 0 0;
  font-size: 12px;
  color: var(--muted);
}

.shape {
  display: block;
  width: 100%;
  height: 96px;
  margin: 14px 0 2px;
}

.shape-line {
  fill: none;
  stroke: var(--brand);
  stroke-width: 2;
  stroke-linejoin: round;
}

.shape-fill {
  fill: rgba(23, 146, 124, 0.16);
}

.shape-note {
  margin: 0 0 14px;
  font-size: 10.5px;
  color: var(--muted);
  text-align: right;
}

.grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 12px 10px;
}

.cell b {
  display: block;
  font-size: 20px;
  font-weight: 700;
  color: var(--brand-deep);
}

.cell i {
  font-size: 11px;
  font-style: normal;
  color: var(--muted);
}

.card-note {
  margin: 14px 0 0;
  padding-top: 12px;
  border-top: 1px dashed var(--line);
  font-size: 10.5px;
  line-height: 1.7;
  color: var(--muted);
}

.meta {
  margin: 10px 0 0;
  font-size: 11.5px;
  color: var(--muted);
  text-align: center;
}

.share-foot {
  flex: none;
  padding: 8px 16px calc(14px + env(safe-area-inset-bottom));
}
</style>
