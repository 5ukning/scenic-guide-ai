import { beforeEach, describe, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useTripStore } from '@/stores/trip'
import type { PoiEntryItem, PlanDetail } from '@/api/guide'

/**
 * trip store 单测（T-V2-25）：入口锚定、tripId 落 sessionStorage 与刷新恢复、脏值/隐私模式容错。
 *
 * 环境是 node（项目未装 jsdom），这里用内存 Storage 替身，只覆盖 store 真正用到的那几个方法。
 */

const STORAGE_KEY = 'guide.tripId'

class MemoryStorage {
  private map = new Map<string, string>()
  /** 置 true 模拟隐私模式：读写都抛错 */
  throwOnAccess = false

  getItem(key: string): string | null {
    if (this.throwOnAccess) throw new Error('SecurityError')
    return this.map.has(key) ? this.map.get(key)! : null
  }

  setItem(key: string, value: string): void {
    if (this.throwOnAccess) throw new Error('SecurityError')
    this.map.set(key, String(value))
  }

  removeItem(key: string): void {
    if (this.throwOnAccess) throw new Error('SecurityError')
    this.map.delete(key)
  }

  clear(): void {
    this.map.clear()
  }

  raw(key: string): string | null {
    return this.map.has(key) ? this.map.get(key)! : null
  }
}

let storage: MemoryStorage

function installStorage(): void {
  Object.defineProperty(globalThis, 'sessionStorage', {
    value: storage,
    configurable: true,
    writable: true,
  })
}

function entryFixture(): PoiEntryItem {
  return {
    poiId: 1,
    nodeCode: 'E1',
    name: '北大门牌坊',
    entryGroup: 'OFFICIAL',
    trail: '梧桐山北路',
    area: '凤谷鸣琴景区',
  } as PoiEntryItem
}

describe('useTripStore', () => {
  beforeEach(() => {
    storage = new MemoryStorage()
    installStorage()
    setActivePinia(createPinia())
  })

  it('未锚定时 tripId 为空且 anchored=false', () => {
    const trip = useTripStore()

    expect(trip.tripId).toBeNull()
    expect(trip.anchored).toBe(false)
  })

  it('刷新后从 sessionStorage 恢复 tripId', () => {
    storage.setItem(STORAGE_KEY, '12')

    const trip = useTripStore()

    expect(trip.tripId).toBe(12)
    expect(trip.anchored).toBe(true)
  })

  it('脏值一律当没存，不把页面带到不存在的行程上', () => {
    storage.setItem(STORAGE_KEY, 'abc')

    expect(useTripStore().tripId).toBeNull()

    setActivePinia(createPinia())
    storage.setItem(STORAGE_KEY, '-1')

    expect(useTripStore().tripId).toBeNull()
  })

  it('setTripId 写库，reset 清库并清空入口与计划', () => {
    const trip = useTripStore()
    trip.setEntry(entryFixture())
    trip.setPlan({ planId: 27 } as PlanDetail)

    trip.setTripId(7)

    expect(storage.raw(STORAGE_KEY)).toBe('7')
    expect(trip.anchored).toBe(true)

    trip.reset()

    expect(storage.raw(STORAGE_KEY)).toBeNull()
    expect(trip.tripId).toBeNull()
    expect(trip.entry).toBeNull()
    expect(trip.plan).toBeNull()
  })

  it('只锚定了入口也算已锚定', () => {
    const trip = useTripStore()

    trip.setEntry(entryFixture())

    expect(trip.anchored).toBe(true)
  })

  it('隐私模式读写抛错时降级为「本次会话有效」而不是崩掉', () => {
    storage.throwOnAccess = true

    const trip = useTripStore()

    expect(trip.tripId).toBeNull()
    // 写失败不影响内存状态：当前会话内仍能正常走流程，只是刷新会丢
    expect(() => trip.setTripId(7)).not.toThrow()
    expect(trip.tripId).toBe(7)
    expect(() => trip.reset()).not.toThrow()
    expect(trip.tripId).toBeNull()
  })
})
