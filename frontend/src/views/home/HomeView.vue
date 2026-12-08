<script setup lang="ts">
/**
 * 首页（探索页）—— 游客登录后的落地页。
 *
 * 为什么不是「欢迎页 + 强制选入口」：用户不一定站在山门口才打开，可能在家、在地铁上先看看有什么。
 * 所以首屏先给能读的内容（主路线、必看 8 处、实用信息），「规划我的行程」只是一颗按钮，
 * 不做成必经的一步。入口选择退到 /start，且那边已给默认值。
 *
 * 数据三块各自独立请求：任何一块失败只是少一个区块，不会把首页变成白屏或错误页。
 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { getPoiHighlights, getRealtimeStatus, type PoiHighlightItem } from '@/api/guide'
import { TRAILS } from '@/common/trails'

const router = useRouter()

/** 景区固定信息：来自 07 功能描述文档与实测算路（北大门 E1 → 大梧桐顶 P1）。 */
const FACTS = [
  { value: '5.8 km', label: '北门到顶' },
  { value: '133 分钟', label: '上山用时' },
  { value: '3 条', label: '主路线' },
]

const highlights = ref<PoiHighlightItem[]>([])
const closureTitle = ref('')

/** 有生效封闭就换成提醒态，文案取第一条标题（多条时只提示「多路段」）。 */
const closedCount = ref(0)
const openText = computed(() => (closedCount.value > 0 ? '部分路段封闭' : '今日开放'))
const openTone = computed(() => (closedCount.value > 0 ? 'warn' : 'ok'))

onMounted(async () => {
  const [spotRes, realtimeRes] = await Promise.allSettled([
    getPoiHighlights(),
    getRealtimeStatus(),
  ])

  if (spotRes.status === 'fulfilled') highlights.value = spotRes.value ?? []
  if (realtimeRes.status === 'fulfilled') {
    const closed = (realtimeRes.value ?? []).filter((item) => item.status === 'CLOSED')
    closedCount.value = closed.length
    closureTitle.value = closed[0]?.title ?? ''
  }
})

function elevText(value?: number | null): string {
  return value == null ? '' : `${Math.round(value)} m`
}
</script>

<template>
  <section class="page home-page">
    <div class="home-scroll">
      <header class="hero">
        <div class="hero-top">
          <div>
            <p class="kicker">梧桐山国家森林公园</p>
            <h1>大梧桐 <b>943.7</b><span>m</span></h1>
          </div>
          <span class="status" :class="openTone">{{ openText }}</span>
        </div>
        <p class="hero-sub">深圳第一峰 · 免费开放 · 6:00–19:00</p>
        <div class="facts">
          <div v-for="fact in FACTS" :key="fact.label" class="fact">
            <b>{{ fact.value }}</b>
            <i>{{ fact.label }}</i>
          </div>
        </div>
      </header>

      <p v-if="closedCount > 0" class="notice">
        {{ closureTitle || `${closedCount} 处路段临时封闭` }}，规划时会自动绕开
      </p>

      <div class="cta-row">
        <button class="btn primary" type="button" @click="router.push('/start')">规划我的行程</button>
        <button class="btn" type="button" @click="router.push('/chat')">问一句</button>
      </div>

      <section class="block">
        <div class="block-head">
          <h2>三条主路线</h2>
          <span class="block-note">北大门口径</span>
        </div>
        <div class="route-list">
          <button
            v-for="trail in TRAILS"
            :key="trail.key"
            class="route-row"
            type="button"
            @click="router.push('/start')"
          >
            <div class="route-main">
              <h3>{{ trail.name }}</h3>
              <p>{{ trail.meta }}</p>
              <p class="route-fit">{{ trail.fit }}</p>
            </div>
            <span class="route-tag">{{ trail.level }}</span>
          </button>
        </div>
      </section>

      <section class="block">
        <div class="block-head">
          <h2>必看 8 处</h2>
          <span class="block-note">点开看讲解</span>
        </div>
        <div v-if="highlights.length" class="spot-grid">
          <button
            v-for="spot in highlights"
            :key="spot.id"
            class="spot"
            type="button"
            @click="router.push(`/spot/${spot.id}`)"
          >
            <div class="spot-top">
              <span class="spot-type">{{ spot.type }}</span>
              <span v-if="spot.elevM != null" class="spot-elev">{{ elevText(spot.elevM) }}</span>
            </div>
            <h3>{{ spot.name }}</h3>
            <p v-if="spot.noteLine">{{ spot.noteLine }}</p>
          </button>
        </div>
        <p v-else class="block-empty">讲解还在加载，稍后刷新看看。</p>
      </section>

      <section class="block">
        <div class="block-head">
          <h2>实用信息</h2>
        </div>
        <dl class="info">
          <div><dt>开放时间</dt><dd>6:00–19:00，19:00 后禁止上山</dd></div>
          <div><dt>门票</dt><dd>免费，无需预约</dd></div>
          <div><dt>交通</dt><dd>地铁 8 号线梧桐山南站，转公交至北大门</dd></div>
          <div><dt>装备</dt><dd>登山鞋、1.5 L 饮水、防晒；山顶温差约 4 ℃</dd></div>
        </dl>
      </section>

      <button class="ask-card" type="button" @click="router.push('/chat')">
        <span class="ask-title">有问题直接问</span>
        <span class="ask-sub">花期、厕所、几点下山不赶——AI 按景区资料回答</span>
      </button>
    </div>
  </section>
</template>

<style scoped>
.home-page {
  padding: 0;
}

.home-scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 20px 20px 24px;
}

.hero {
  margin-bottom: 16px;
}

.hero-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.kicker {
  font-size: 12px;
  color: var(--muted);
  letter-spacing: 0.04em;
  margin: 0 0 6px;
}

.hero h1 {
  font-size: 26px;
  font-weight: 700;
  color: var(--text);
  margin: 0;
  letter-spacing: -0.01em;
}

.hero h1 b {
  color: var(--brand);
  font-weight: 700;
}

.hero h1 span {
  font-size: 14px;
  color: var(--muted);
  margin-left: 3px;
}

.status {
  flex: none;
  font-size: 12px;
  padding: 5px 10px;
  border-radius: 999px;
  white-space: nowrap;
}

.status.ok {
  background: var(--brand-light);
  color: var(--brand-dark);
}

.status.warn {
  background: var(--accent-light);
  color: #9a6212;
}

.hero-sub {
  font-size: 13px;
  color: var(--text-2);
  margin: 8px 0 14px;
}

.facts {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.fact {
  background: var(--brand-soft);
  border-radius: var(--r-md);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.fact b {
  font-size: 15px;
  font-weight: 700;
  color: var(--brand-dark);
}

.fact i {
  font-size: 11px;
  font-style: normal;
  color: var(--muted);
}

.notice {
  font-size: 12px;
  color: #9a6212;
  background: var(--accent-light);
  border-radius: var(--r-sm);
  padding: 9px 12px;
  margin: 0 0 12px;
  line-height: 1.5;
}

.cta-row {
  display: flex;
  gap: 10px;
  margin-bottom: 22px;
}

.cta-row .btn {
  flex: 1;
  height: 44px;
}

.block {
  margin-bottom: 22px;
}

.block-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 10px;
}

.block-head h2 {
  font-size: 15px;
  font-weight: 700;
  color: var(--text);
  margin: 0;
}

.block-note {
  font-size: 12px;
  color: var(--muted);
}

.more {
  border: 0;
  background: none;
  font-size: 12px;
  color: var(--brand);
  padding: 0;
  cursor: pointer;
}

.block-empty {
  font-size: 13px;
  color: var(--muted);
  margin: 0;
  padding: 12px 0;
}

.route-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.route-row {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  text-align: left;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: #fff;
  padding: 12px 14px;
  cursor: pointer;
  transition: background var(--dur-1) var(--ease);
}

.route-row:active {
  background: #f7f8fa;
}

.route-main {
  flex: 1;
  min-width: 0;
}

.route-main h3 {
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
  margin: 0 0 3px;
}

.route-main p {
  font-size: 12px;
  color: var(--muted);
  margin: 0;
  line-height: 1.5;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  line-clamp: 2;
  -webkit-box-orient: vertical;
}

.route-main p.route-fit {
  font-size: 11px;
  margin-top: 3px;
  -webkit-line-clamp: 1;
  line-clamp: 1;
}

.route-tag {
  flex: none;
  font-size: 11px;
  color: var(--brand-dark);
  background: var(--brand-light);
  border-radius: 999px;
  padding: 3px 8px;
}

.spot-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.spot {
  text-align: left;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  background: #fff;
  padding: 11px 12px;
  cursor: pointer;
  min-height: 96px;
  display: flex;
  flex-direction: column;
  transition: background var(--dur-1) var(--ease);
}

.spot:active {
  background: #f7f8fa;
}

.spot-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: 6px;
}

.spot-type {
  font-size: 10px;
  color: var(--muted);
  background: #f4f6f6;
  border-radius: 4px;
  padding: 2px 5px;
}

.spot-elev {
  font-size: 10px;
  color: var(--muted);
}

.spot h3 {
  font-size: 13px;
  font-weight: 600;
  color: var(--text);
  margin: 0 0 4px;
}

.spot p {
  font-size: 11px;
  color: var(--muted);
  line-height: 1.5;
  margin: 0;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  line-clamp: 3;
  -webkit-box-orient: vertical;
}

.info {
  margin: 0;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  overflow: hidden;
}

.info > div {
  display: flex;
  gap: 12px;
  padding: 10px 14px;
  border-bottom: 1px solid var(--line);
}

.info > div:last-child {
  border-bottom: 0;
}

.info dt {
  flex: none;
  width: 60px;
  font-size: 12px;
  color: var(--muted);
}

.info dd {
  flex: 1;
  font-size: 12px;
  color: var(--text-2);
  margin: 0;
  line-height: 1.5;
}

.ask-card {
  width: 100%;
  text-align: left;
  border: 1px dashed var(--line-strong);
  border-radius: var(--r-md);
  background: transparent;
  padding: 12px 14px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.ask-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--brand-dark);
}

.ask-sub {
  font-size: 11px;
  color: var(--muted);
  line-height: 1.5;
}

@media (min-width: 520px) {
  .spot-grid {
    grid-template-columns: repeat(4, minmax(0, 1fr));
  }
}

/* 宽屏：路线卡三列并排，按钮不跟着拉成一米宽 */
@media (min-width: 960px) {
  .home-scroll {
    padding: 28px 40px 48px;
  }

  .cta-row {
    max-width: 440px;
  }

  .route-list {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .hero h1 {
    font-size: 30px;
  }
}
</style>
