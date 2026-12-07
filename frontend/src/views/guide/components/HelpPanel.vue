<script setup lang="ts">
/**
 * 求助面板（F12 / T-V2-19）：一点就出电话与最近下撤点。
 *
 * 三条约束：不依赖对话、不推断用户位置、不发任何"你在某处"的判断——
 * 下撤点是按 progress 的当前节点在图上的最短路算出来的。
 */
import { onMounted, ref } from 'vue'
import { getHelp, type HelpData } from '@/api/guide'

const props = defineProps<{ tripId?: number; planId?: number }>()
const emit = defineEmits<{ close: [] }>()

const data = ref<HelpData | null>(null)
const loading = ref(true)

function fmtKm(meters: number): string {
  return meters >= 1000 ? `${(meters / 1000).toFixed(1)} km` : `${meters} m`
}

async function load(): Promise<void> {
  loading.value = true
  try {
    data.value = await getHelp(props.tripId, props.planId)
  } catch {
    // 请求层已统一提示；面板仍要能打 110
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="help-mask" @click.self="emit('close')">
    <section class="help-sheet">
      <header class="help-head">
        <div>
          <h2>需要帮助</h2>
          <p class="help-sub">先打电话，再往下撤点走；不要凭感觉找路。</p>
        </div>
        <button class="close" type="button" aria-label="关闭" @click="emit('close')">×</button>
      </header>

      <a class="call primary" :href="`tel:${(data?.hotline ?? '075525708918').replace(/-/g, '')}`">
        <span class="call-label">景区救援</span>
        <span class="call-num">{{ data?.hotline ?? '0755-25708918' }}</span>
      </a>
      <a class="call danger" :href="`tel:${data?.police ?? '110'}`">
        <span class="call-label">紧急情况</span>
        <span class="call-num">{{ data?.police ?? '110' }}</span>
      </a>

      <section class="exit-block">
        <h3>最近下撤点</h3>
        <p v-if="loading" class="exit-hint">正在按你当前所在节点算…</p>
        <template v-else-if="data?.nearestExit">
          <div class="exit-card">
            <div class="exit-row">
              <span class="exit-name">{{ data.nearestExit.name }}</span>
              <span class="exit-code">{{ data.nearestExit.nodeCode }}</span>
            </div>
            <p class="exit-meta">
              {{ fmtKm(data.nearestExit.distanceM) }} · 约 {{ data.nearestExit.durationMin }} 分钟（下行为主）
            </p>
            <p class="exit-dir">{{ data.nearestExit.direction }}</p>
          </div>
        </template>
        <p v-else class="exit-hint">
          还没开始打卡，算不出下撤点。以现场指示牌与工作人员指引为准。
        </p>
      </section>

      <p class="help-note">{{ data?.note ?? '无信号时以现场公告与工作人员指引为准。' }}</p>
      <button class="btn ghost sm" type="button" @click="emit('close')">关闭</button>
    </section>
  </div>
</template>

<style scoped>
.help-mask {
  position: fixed;
  inset: 0;
  z-index: 40;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  background: rgba(11, 32, 29, 0.34);
}

.help-sheet {
  width: 100%;
  max-width: 680px;
  max-height: 86vh;
  overflow-y: auto;
  padding: 18px 18px calc(16px + env(safe-area-inset-bottom));
  border-radius: var(--r-xl) var(--r-xl) 0 0;
  background: var(--bg);
  box-shadow: var(--shadow-3);
}

.help-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.help-head h2 {
  margin: 0;
  font-size: 18px;
  color: var(--text);
}

.help-sub {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: var(--muted);
}

.close {
  flex: none;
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

.call {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 12px;
  padding: 14px 16px;
  border: 1px solid var(--line);
  border-radius: var(--r-md);
  text-decoration: none;
}

.call.primary {
  border-color: var(--brand);
  background: var(--brand);
}

.call.primary .call-label,
.call.primary .call-num {
  color: #fff;
}

.call.danger {
  border-color: var(--danger-line);
  background: #fdf0ee;
}

.call.danger .call-label,
.call.danger .call-num {
  color: var(--danger);
}

.call-label {
  font-size: 13px;
  color: var(--text-2);
}

.call-num {
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 0.4px;
}

.exit-block {
  margin-top: 18px;
}

.exit-block h3 {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--text);
}

.exit-hint {
  margin: 0;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--muted);
}

.exit-card {
  padding: 12px 14px;
  border: 1px solid var(--line);
  border-radius: var(--r-sm);
  background: var(--brand-soft);
}

.exit-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.exit-name {
  font-size: 15px;
  font-weight: 600;
  color: var(--brand-deep);
}

.exit-code {
  font-size: 11px;
  color: var(--muted);
}

.exit-meta {
  margin: 5px 0 0;
  font-size: 12.5px;
  color: var(--text-2);
}

.exit-dir {
  margin: 6px 0 0;
  font-size: 12px;
  line-height: 1.65;
  color: var(--muted);
}

.help-note {
  margin: 14px 0 8px;
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--muted);
}

.help-sheet .btn.ghost {
  height: 42px;
  border-radius: 21px;
  color: var(--text-2);
  font-size: 13.5px;
}
</style>
