import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { PoiEntryItem, PlanDetail } from '@/api/guide'

const TRIP_STORAGE_KEY = 'guide.tripId'

/**
 * 导览主链路的前端状态：入口锚定 → 行程 → 计划。
 *
 * 入口一经确认不再变更（改动等于重锚定，需新开行程）；
 * tripId 落 sessionStorage，刷新行进页后可恢复上下文。
 */
export const useTripStore = defineStore('trip', () => {
  const entry = ref<PoiEntryItem | null>(null)
  const tripId = ref<number | null>(readTripId())
  const plan = ref<PlanDetail | null>(null)

  const anchored = computed(() => entry.value !== null || tripId.value !== null)

  function readTripId(): number | null {
    try {
      const raw = sessionStorage.getItem(TRIP_STORAGE_KEY)
      return raw ? Number(raw) : null
    } catch {
      return null
    }
  }

  function setEntry(value: PoiEntryItem | null): void {
    entry.value = value
  }

  function setTripId(value: number | null): void {
    tripId.value = value
    try {
      if (value === null) sessionStorage.removeItem(TRIP_STORAGE_KEY)
      else sessionStorage.setItem(TRIP_STORAGE_KEY, String(value))
    } catch {
      // 隐私模式不可写，仅影响刷新恢复
    }
  }

  function setPlan(value: PlanDetail | null): void {
    plan.value = value
  }

  /** 结束后清空，回到入口选择。 */
  function reset(): void {
    entry.value = null
    plan.value = null
    setTripId(null)
  }

  return { entry, tripId, plan, anchored, setEntry, setTripId, setPlan, reset }
})
