import { describe, expect, it } from 'vitest'
import { deltaTone, diffHasChange, fmtDeltaMeters, fmtDeltaMinutes } from '@/common/diff'
import type { PlanDiff } from '@/api/guide'

/**
 * 差分展示单测（T-V2-25）：数字格式、色调、以及「没变化就不出现确认按钮」的判定。
 */

function diffFixture(overrides: Partial<PlanDiff> = {}): PlanDiff {
  return {
    fromPlanId: 27,
    toPlanId: 31,
    distanceDeltaM: 0,
    durationDeltaMin: 0,
    ascentDeltaM: 0,
    droppedNodes: [],
    addedNodes: [],
    exitChanged: false,
    ...overrides,
  } as PlanDiff
}

describe('fmtDeltaMeters', () => {
  it('0 显示「不变」而不是 +0 m', () => {
    expect(fmtDeltaMeters(0)).toBe('不变')
  })

  it('小于 1 km 用米、带正负号', () => {
    expect(fmtDeltaMeters(320)).toBe('+320 m')
    expect(fmtDeltaMeters(-450)).toBe('-450 m')
  })

  it('达到 1 km 换单位并保留一位小数', () => {
    expect(fmtDeltaMeters(1180)).toBe('+1.2 km')
    expect(fmtDeltaMeters(-2600)).toBe('-2.6 km')
    expect(fmtDeltaMeters(1000)).toBe('+1.0 km')
  })
})

describe('fmtDeltaMinutes', () => {
  it('0 显示「不变」', () => {
    expect(fmtDeltaMinutes(0)).toBe('不变')
  })

  it('只给分钟，不折算成小时也不给百分比', () => {
    expect(fmtDeltaMinutes(35)).toBe('+35 分钟')
    expect(fmtDeltaMinutes(-8)).toBe('-8 分钟')
  })
})

describe('deltaTone', () => {
  it('省力是好事（good），费劲是提醒（warn），不变为中性', () => {
    expect(deltaTone(-120)).toBe('good')
    expect(deltaTone(0)).toBe('flat')
    expect(deltaTone(15)).toBe('warn')
  })
})

describe('diffHasChange', () => {
  it('无差异时不出现确认变更', () => {
    expect(diffHasChange(diffFixture())).toBe(false)
    expect(diffHasChange(null)).toBe(false)
  })

  it('任一数值变化即算有差异', () => {
    expect(diffHasChange(diffFixture({ distanceDeltaM: -300 }))).toBe(true)
    expect(diffHasChange(diffFixture({ durationDeltaMin: 5 }))).toBe(true)
    expect(diffHasChange(diffFixture({ ascentDeltaM: 120 }))).toBe(true)
  })

  it('数值没变但放弃节点或换了出口，也算有差异', () => {
    const dropped: PlanDiff['droppedNodes'] = [{ poiId: 14, name: '大梧桐顶' }]
    expect(diffHasChange(diffFixture({ droppedNodes: dropped }))).toBe(true)
    expect(diffHasChange(diffFixture({ exitChanged: true }))).toBe(true)
  })
})
