/**
 * 极简全局提示。
 *
 * 用途：请求层在未接入 UI 库时提供可用的兜底提示通道。
 * 约定：UI 库（如 Element Plus）接入后，通过 setRequestErrorHandler 注册回调即可整体替换，
 * 业务模块不直接调用本文件，避免与通用组件重复。
 * 样式全部内联，不引入任何全局样式，也不依赖任何三方库。
 */

export type ToastType = 'info' | 'success' | 'warning' | 'error'

const CONTAINER_ID = 'app-toast-container'
const DEFAULT_DURATION = 2000
const MAX_VISIBLE = 3

const COLORS: Record<ToastType, string> = {
  info: '#1f2d3d',
  success: '#1f7a4d',
  warning: '#8a5b00',
  error: '#b32222',
}

const timers = new WeakMap<HTMLElement, number>()

function ensureContainer(): HTMLElement | null {
  if (typeof document === 'undefined' || !document.body) return null
  let container = document.getElementById(CONTAINER_ID)
  if (!container) {
    container = document.createElement('div')
    container.id = CONTAINER_ID
    container.setAttribute('role', 'status')
    container.setAttribute('aria-live', 'polite')
    Object.assign(container.style, {
      position: 'fixed',
      top: '24px',
      left: '50%',
      transform: 'translateX(-50%)',
      zIndex: '9999',
      display: 'flex',
      flexDirection: 'column',
      alignItems: 'center',
      gap: '8px',
      pointerEvents: 'none',
    })
    document.body.appendChild(container)
  }
  return container
}

function removeToast(node: HTMLElement): void {
  const timer = timers.get(node)
  if (timer !== undefined) {
    window.clearTimeout(timer)
    timers.delete(node)
  }
  node.remove()
  const container = document.getElementById(CONTAINER_ID)
  if (container && container.childElementCount === 0) {
    container.remove()
  }
}

function scheduleRemoval(node: HTMLElement, duration: number): void {
  const timer = timers.get(node)
  if (timer !== undefined) window.clearTimeout(timer)
  timers.set(
    node,
    window.setTimeout(() => removeToast(node), duration),
  )
}

/**
 * 展示一条轻提示。
 * 相同文案并发出现时只保留一条并重置计时，避免批量请求失败刷屏。
 */
export function showToast(
  message: string,
  type: ToastType = 'info',
  duration = DEFAULT_DURATION,
): void {
  const container = ensureContainer()
  const text = typeof message === 'string' ? message.trim() : ''
  if (!container || !text) return

  const duplicated = Array.from(container.children).find(
    (child): child is HTMLElement => child instanceof HTMLElement && child.dataset.message === text,
  )
  if (duplicated) {
    scheduleRemoval(duplicated, duration)
    return
  }

  const node = document.createElement('div')
  node.dataset.message = text
  node.textContent = text
  Object.assign(node.style, {
    maxWidth: '420px',
    padding: '10px 16px',
    borderRadius: '6px',
    background: COLORS[type],
    color: '#ffffff',
    fontSize: '14px',
    lineHeight: '20px',
    textAlign: 'center',
    wordBreak: 'break-word',
    boxShadow: '0 4px 12px rgba(0, 0, 0, 0.16)',
  })
  container.appendChild(node)

  while (container.childElementCount > MAX_VISIBLE) {
    const oldest = container.firstElementChild
    if (!(oldest instanceof HTMLElement)) break
    removeToast(oldest)
  }

  scheduleRemoval(node, duration)
}

/** 清空当前所有提示，供路由切换等场景调用。 */
export function clearToasts(): void {
  const container = document.getElementById(CONTAINER_ID)
  if (!container) return
  Array.from(container.children).forEach((child) => {
    if (child instanceof HTMLElement) removeToast(child)
  })
}
