/**
 * 下载任务全局状态管理
 *
 * 提供文件下载/采集任务的全局状态管理
 *
 * ## 主要功能
 *
 * - 添加下载任务并返回任务ID
 * - 更新任务进度（支持按 ID 精确更新）
 * - 标记任务为成功/失败/取消
 * - 通过 mittBus 跨组件广播进度更新
 * - 自动清理已完成的历史任务
 *
 * ## 使用场景
 *
 * - 文件下载/上传实时进度展示
 * - 后台批量数据采集进度通知
 * - 跨页面保持任务状态一致
 *
 * @module store/modules/download
 */
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import mittBus from '@/utils/sys/mittBus'

/** 任务状态枚举 */
export type DownloadStatus = 'pending' | 'running' | 'success' | 'error' | 'cancelled'

/** 任务类型 */
export type DownloadType = 'download' | 'upload' | 'collect' | 'transfer'

/** 任务条目 */
export interface DownloadTask {
  /** 任务唯一ID */
  id: string
  /** 任务标题 */
  title: string
  /** 任务描述（可包含文件名等） */
  description?: string
  /** 任务类型 */
  type: DownloadType
  /** 任务状态 */
  status: DownloadStatus
  /** 进度百分比 0-100 */
  progress: number
  /** 已处理量（字节） */
  loaded?: number
  /** 总量（字节） */
  total?: number
  /** 任务创建时间戳 */
  createdAt: number
  /** 任务完成时间戳 */
  finishedAt?: number
  /** 错误信息 */
  errorMessage?: string
  /** 发起任务的来源页面 */
  source?: string
  /** 原始业务数据 */
  payload?: any
}

const MAX_HISTORY = 50 // 最多保留的历史任务数
const ACTIVE_RETENTION = 3 * 24 * 60 * 60 * 1000 // 历史任务保留时长 (3天)

/**
 * 生成任务ID
 */
function genTaskId(): string {
  return `task_${Date.now()}_${Math.random().toString(36).slice(2, 8)}`
}

/**
 * 下载任务 store
 */
export const useDownloadStore = defineStore('download', () => {
  /** 全部任务列表 */
  const tasks = ref<DownloadTask[]>([])

  /** 正在运行的任务数 */
  const activeCount = computed(
    () => tasks.value.filter((t) => t.status === 'pending' || t.status === 'running').length
  )

  /** 总任务数（用于徽标显示） */
  const totalCount = computed(() => tasks.value.length)

  /**
   * 通知总线触发进度更新事件
   */
  function emitProgress(taskId: string) {
    mittBus.emit('downloadProgress', taskId)
  }

  /**
   * 添加一个新任务并返回任务ID
   */
  function addTask(task: Omit<DownloadTask, 'id' | 'createdAt' | 'status' | 'progress'> & {
    status?: DownloadStatus
    progress?: number
  }): string {
    const id = task.id || genTaskId()
    const newTask: DownloadTask = {
      ...task,
      id,
      status: task.status ?? 'pending',
      progress: task.progress ?? 0,
      createdAt: Date.now()
    }
    tasks.value.unshift(newTask)
    emitProgress(id)
    return id
  }

  /**
   * 按ID更新任务
   */
  function updateTask(id: string, patch: Partial<DownloadTask>) {
    const task = tasks.value.find((t) => t.id === id)
    if (!task) return
    Object.assign(task, patch)
    emitProgress(id)
  }

  /**
   * 设置任务进度
   */
  function setProgress(id: string, progress: number, loaded?: number, total?: number) {
    updateTask(id, {
      progress: Math.max(0, Math.min(100, Number(progress.toFixed(2)))),
      loaded,
      total
    })
  }

  /**
   * 标记任务开始执行
   */
  function startTask(id: string) {
    updateTask(id, { status: 'running' })
  }

  /**
   * 标记任务成功完成
   */
  function completeTask(id: string, payload?: any) {
    updateTask(id, {
      status: 'success',
      progress: 100,
      finishedAt: Date.now(),
      payload
    })
  }

  /**
   * 标记任务失败
   */
  function failTask(id: string, errorMessage: string) {
    updateTask(id, {
      status: 'error',
      finishedAt: Date.now(),
      errorMessage
    })
  }

  /**
   * 取消任务
   */
  function cancelTask(id: string) {
    updateTask(id, {
      status: 'cancelled',
      finishedAt: Date.now()
    })
  }

  /**
   * 移除单个任务
   */
  function removeTask(id: string) {
    const idx = tasks.value.findIndex((t) => t.id === id)
    if (idx >= 0) {
      tasks.value.splice(idx, 1)
      emitProgress(id)
    }
  }

  /**
   * 清空已完成任务
   */
  function clearFinished() {
    tasks.value = tasks.value.filter(
      (t) => t.status === 'pending' || t.status === 'running'
    )
  }

  /**
   * 清空全部任务
   */
  function clearAll() {
    tasks.value = []
  }

  /**
   * 自动清理过期的历史任务
   */
  function pruneExpired() {
    const now = Date.now()
    tasks.value = tasks.value.filter((t) => {
      const isActive = t.status === 'pending' || t.status === 'running'
      if (isActive) return true
      const finishedAt = t.finishedAt ?? t.createdAt
      return now - finishedAt < ACTIVE_RETENTION
    })
    if (tasks.value.length > MAX_HISTORY) {
      tasks.value = tasks.value.slice(0, MAX_HISTORY)
    }
  }

  /**
   * 根据ID获取任务
   */
  function getTask(id: string): DownloadTask | undefined {
    return tasks.value.find((t) => t.id === id)
  }

  return {
    tasks,
    activeCount,
    totalCount,
    addTask,
    updateTask,
    setProgress,
    startTask,
    completeTask,
    failTask,
    cancelTask,
    removeTask,
    clearFinished,
    clearAll,
    pruneExpired,
    getTask
  }
})
