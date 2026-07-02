/**
 * 下载任务辅助工具
 *
 * 提供将任意 Promise 包装为带进度通知的下载任务的能力
 *
 * ## 主要功能
 *
 * - wrapTaskPromise: 将一个 Promise 包装为可追踪进度的任务
 * - simulateProgress: 在等待 Promise 期间模拟平滑的进度增长
 *
 * @module utils/download
 */
import mittBus from '@/utils/sys/mittBus'
import { useDownloadStore } from '@/store/modules/download'

export interface WrapTaskOptions<T> {
  /** 任务标题 */
  title: string
  /** 任务描述 */
  description?: string
  /** 任务类型，默认 'download' */
  type?: 'download' | 'upload' | 'collect' | 'transfer'
  /** 任务来源 */
  source?: string
  /** 启动后是否自动跳转通知面板 */
  openNoticeOnStart?: boolean
  /** 进度模拟步长，默认 200ms */
  tickInterval?: number
  /** 进度模拟每次增量（0-100），默认自适应 */
  tickStep?: number
  /** 任务负载（成功后透传） */
  payload?: any
  /** 实际执行业务逻辑 */
  task: () => Promise<T>
}

/**
 * 将一个 Promise 包装成可追踪进度的下载任务
 *
 * - 注册任务到全局 download store
 * - 在等待 Promise 完成期间模拟进度增长
 * - Promise 完成后根据结果标记成功或失败
 *
 * @returns 任务ID
 */
export function wrapTaskPromise<T = any>(options: WrapTaskOptions<T>): string {
  const store = useDownloadStore()
  const {
    title,
    description,
    type = 'download',
    source,
    openNoticeOnStart = false,
    tickInterval = 200,
    tickStep,
    payload,
    task
  } = options

  const taskId = store.addTask({
    title,
    description,
    type,
    source,
    status: 'running',
    progress: 0,
    payload
  })

  if (openNoticeOnStart) {
    mittBus.emit('openNotice')
  }

  // 自适应步长：让模拟在合理时间内接近 95%
  const step = tickStep ?? Math.max(1, Math.min(8, 95 / (30 * (1000 / tickInterval))))

  const timer = setInterval(() => {
    const t = store.getTask(taskId)
    if (!t) {
      clearInterval(timer)
      return
    }
    if (t.status === 'success' || t.status === 'error' || t.status === 'cancelled') {
      clearInterval(timer)
      return
    }
    // 距离 100% 越近步长越小
    const remaining = 95 - t.progress
    const next = remaining > 0
      ? Math.min(95, t.progress + Math.min(step, remaining * 0.4))
      : t.progress
    store.setProgress(taskId, next)
  }, tickInterval)

  task()
    .then((result) => {
      clearInterval(timer)
      store.completeTask(taskId, result)
    })
    .catch((err: any) => {
      clearInterval(timer)
      const message = err?.message || err?.msg || (typeof err === 'string' ? err : '任务执行失败')
      store.failTask(taskId, message)
    })

  return taskId
}
