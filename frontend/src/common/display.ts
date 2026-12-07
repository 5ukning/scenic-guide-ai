/**
 * 步数与数值的展示口径（T-V2-25 收口时抽出，便于单测）。
 *
 * 步数由后端给：ESTIMATE 是按里程推算的约数，SENSOR / WECHAT 是设备实采。
 * 三处页面（行进页 / 成绩单 / 分享卡）必须用同一套说法，否则同一份行程会出现
 * 「约 8000 步」和「8000 步」两种口径。
 */

/** 步数标注：只有估算值才标「（估算）」，实采值不加修饰。 */
export function stepsCaption(source?: string | null): string {
  return source === 'ESTIMATE' ? '步数（估算）' : '步数'
}

/** 步数文本：无数据给「—」，有数据带「约」前缀（里程换算的步数本身就是约数）。 */
export function stepsText(steps?: number | null): string {
  if (steps === null || steps === undefined || !Number.isFinite(steps) || steps <= 0) {
    return '—'
  }
  return `约 ${Math.round(steps)}`
}
