/**
 * 离线兜底缓存（F11 ⑥）。
 *
 * 只缓存「看」的数据：路线节点、进度、节点讲解。不缓存任何写操作结果，
 * 也不在离线时伪造成功——宁可少一个动作，也不能让人以为打卡成功了。
 *
 * 用 localStorage 而不是内存：山上切后台、页面被回收后回来，内存缓存就没了。
 */

const PREFIX = 'sga.offline.'

export interface CachedSnapshot<T> {
  savedAt: number
  data: T
}

/** 缓存一份快照；超时或写失败都静默放弃，缓存不是关键路径。 */
export function saveSnapshot<T>(key: string, data: T): void {
  try {
    const payload: CachedSnapshot<T> = { savedAt: Date.now(), data }
    localStorage.setItem(PREFIX + key, JSON.stringify(payload))
  } catch {
    // 隐私模式 / 配额满：忽略
  }
}

/** 读取快照；过期（默认 6 小时）视为没有，免得拿昨天的路线当今天。 */
export function readSnapshot<T>(key: string, maxAgeMs = 6 * 60 * 60 * 1000): CachedSnapshot<T> | null {
  try {
    const raw = localStorage.getItem(PREFIX + key)
    if (!raw) return null
    const payload = JSON.parse(raw) as CachedSnapshot<T>
    if (!payload || typeof payload.savedAt !== 'number') return null
    if (Date.now() - payload.savedAt > maxAgeMs) return null
    return payload
  } catch {
    return null
  }
}

export function clearSnapshot(key: string): void {
  try {
    localStorage.removeItem(PREFIX + key)
  } catch {
    // 忽略
  }
}

/** 断网判定：navigator.onLine 只能说“没网卡”，真实失败仍以请求异常为准。 */
export function isOffline(): boolean {
  return typeof navigator !== 'undefined' && navigator.onLine === false
}

/** 请求失败的常见信号：axios 网络错误没有 status。 */
export function looksLikeNetworkError(error: unknown): boolean {
  if (!error || typeof error !== 'object') return false
  const candidate = error as { code?: string; status?: number; response?: unknown }
  return candidate.code === 'ERR_NETWORK' || candidate.response === undefined
}

export const SNAPSHOT_KEYS = {
  guidance: (tripId: number) => `guidance.${tripId}`,
  poiDetail: (poiId: number) => `poi.${poiId}`,
} as const
