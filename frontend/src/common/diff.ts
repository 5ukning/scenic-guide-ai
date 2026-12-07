import type { PlanDiff } from '@/api/guide'

/**
 * 变更差异的展示口径（T-V2-25 收口时从 ChangeConfirmView 抽出，便于单测）。
 *
 * 只做「差值 → 文案 / 色调」这一件事：数字本身由后端算，前端不重算、不四舍五入到假精度。
 */

/** 里程/爬升差值：0 显示「不变」，≥1 km 用一位小数 km，其余用 m。 */
export function fmtDeltaMeters(value: number): string {
  if (value === 0) return '不变'
  const abs = Math.abs(value)
  const text = abs >= 1000 ? `${(abs / 1000).toFixed(1)} km` : `${abs} m`
  return `${value > 0 ? '+' : '-'}${text}`
}

/** 耗时差值：只给分钟，不给「+38%」这类假精度。 */
export function fmtDeltaMinutes(value: number): string {
  return value === 0 ? '不变' : `${value > 0 ? '+' : '-'}${Math.abs(value)} 分钟`
}

/**
 * 色调：变短、变少是好事（品牌绿），变长、变多是提醒（暖金），不变为中性。
 *
 * 注意不能用「涨红跌绿」的股票口径——这里是体力消耗，省力是好消息。
 */
export function deltaTone(value: number): 'flat' | 'good' | 'warn' {
  if (value === 0) return 'flat'
  return value < 0 ? 'good' : 'warn'
}

/**
 * 是否真的发生了变化：三项数值全为 0 且没放弃节点、出口也没变，就算没变化。
 *
 * 没有变化时不出现「确认变更」按钮——不制造无意义的操作。
 */
export function diffHasChange(diff: PlanDiff | null | undefined): boolean {
  if (!diff) return false
  return (
    diff.distanceDeltaM !== 0 ||
    diff.durationDeltaMin !== 0 ||
    diff.ascentDeltaM !== 0 ||
    (diff.droppedNodes?.length ?? 0) > 0 ||
    diff.exitChanged
  )
}
