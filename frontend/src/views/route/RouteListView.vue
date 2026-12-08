<script setup lang="ts">
/**
 * 路线库（/route）—— 三条主路线的公开说明。
 *
 * 这里原来接的是 v1 的「兴趣标签推荐」（亲子 / 历史 / 夜游古城），标签与内容都属于上一座山，
 * v2 已没有「选主题生成路线」这条链路，改为三条固定线路的说明 + 出发入口。
 * 里程是北大门口径的概览值，选定入口后由 /start 后端按图重算。
 */
import { useRouter } from 'vue-router'
import { TRAILS } from '@/common/trails'

const router = useRouter()
</script>

<template>
  <section class="page route-page">
    <div class="topbar">
      <span class="topbar-title">路线</span>
    </div>

    <div class="scroll">
      <p class="lead">梧桐山常走的三条路，按体力和时间挑一条。</p>

      <article v-for="trail in TRAILS" :key="trail.key" class="trail">
        <header>
          <h3>{{ trail.name }}</h3>
          <span class="level">{{ trail.level }}</span>
        </header>
        <p class="meta">{{ trail.meta }}</p>
        <p class="fit">{{ trail.fit }}</p>
        <p class="desc">{{ trail.desc }}</p>
        <button class="go" type="button" @click="router.push('/start')">从入口开始走这条</button>
      </article>

      <p class="footnote">
        里程与用时按北大门起算。实际走哪条、多少公里，取决于你选的入口与当天封闭情况，选定后会重新计算。
      </p>
    </div>
  </section>
</template>

<style scoped>
.route-page {
  padding: 0;
}

.scroll {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 8px 20px 28px;
}

.lead {
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.6;
  margin: 6px 0 16px;
}

.trail {
  border: 1px solid var(--line);
  border-radius: var(--r-lg);
  background: #fff;
  padding: 16px;
  margin-bottom: 12px;
}

.trail header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.trail h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--text);
  margin: 0;
}

.level {
  flex: none;
  font-size: 11px;
  color: var(--brand-dark);
  background: var(--brand-light);
  border-radius: 999px;
  padding: 3px 9px;
}

.meta {
  font-size: 13px;
  color: var(--brand-dark);
  font-weight: 600;
  margin: 8px 0 4px;
}

.fit {
  font-size: 12px;
  color: var(--accent);
  margin: 0 0 8px;
}

.desc {
  font-size: 13px;
  color: var(--text-2);
  line-height: 1.7;
  margin: 0 0 12px;
}

.go {
  width: 100%;
  height: 40px;
  border: 1px solid var(--brand);
  border-radius: var(--r-sm);
  background: var(--brand-soft);
  color: var(--brand-dark);
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.go:active {
  background: var(--brand-light);
}

.footnote {
  font-size: 11px;
  color: var(--muted);
  line-height: 1.6;
  margin: 4px 0 0;
}

@media (min-width: 960px) {
  .scroll {
    padding: 8px 40px 40px;
  }

  .trail,
  .lead,
  .footnote {
    max-width: 760px;
    margin-left: auto;
    margin-right: auto;
  }
}
</style>
