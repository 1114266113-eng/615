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
 * - 采集任务进度轮询（与通知面板展开状态联动）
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
import { getProcess } from '@/api/DIConfig/fileinConfig'

/** 任务状态枚举 */
export type DownloadStatus = 'pending' | 'running' | 'success' | 'error' | 'cancelled'

/** 任务类型 */
export type DownloadType = 'download' | 'upload' | 'collect' | 'transfer'

/** 文件级进度条目（来自 GetProcess.json 接口的 fileInfoList） */
export interface ProcessFileItem {
  /** 文件名 */
  name: string
  /** 进度 0-100 */
  progress: number
  /** 文件大小（带单位的字符串，如 29.70MB） */
  size?: string
  /** 传输速度（带单位的字符串，如 107069.71kb/s） */
  speed?: string
  /** 状态描述（中文，如 "文件上传完成"） */
  statusName?: string
}

/** 任务级采集进度（来自 GetProcess.json 接口的 data[] 单条） */
export interface ProcessInfo {
  /** 采集配置 ID */
  in_file_config_id: string
  /** 采集配置名称 */
  in_file_config_name: string
  /** 文件级进度列表 */
  fileInfoList: ProcessFileItem[]
}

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
  /** 采集任务：用于轮询的真实进度（来自 GetProcess.json） */
  processInfo?: ProcessInfo
  /** 采集任务：关联的采集配置 ID（用于在轮询响应中匹配） */
  processConfigId?: string
}

const MAX_HISTORY = 50 // 最多保留的历史任务数
const ACTIVE_RETENTION = 3 * 24 * 60 * 60 * 1000 // 历史任务保留时长 (3天)
const POLL_INTERVAL = 1000 // 采集进度轮询间隔 1s
const POLL_MISSING_TOLERANCE = 3 // 接口未返回该 config 时，连续多少次后判定完成

/** 轮询条目信息 */
interface PollEntry {
  configId: string
  missingCount: number
}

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

  /** 通知面板是否展开（由 ArtNotification 同步） */
  const panelOpen = ref(false)

  /** 正在运行的任务数 */
  const activeCount = computed(
    () => tasks.value.filter((t) => t.status === 'pending' || t.status === 'running').length
  )

  /** 总任务数（用于徽标显示） */
  const totalCount = computed(() => tasks.value.length)

  /** 采集任务轮询注册表：taskId -> PollEntry */
  const pollingRegistry = new Map<string, PollEntry>()

  /**
   * 全局轮询 interval id：
   * 所有采集任务共用一个轮询，每 tick 调用一次 getProcess，
   * 然后遍历 pollingRegistry 把结果分发给每个 taskId。
   */
  let pollIntervalId: number | null = null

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
    // 任务完成后清理对应的轮询
    disableCollectPolling(id)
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
    disableCollectPolling(id)
  }

  /**
   * 取消任务
   */
  function cancelTask(id: string) {
    updateTask(id, {
      status: 'cancelled',
      finishedAt: Date.now()
    })
    disableCollectPolling(id)
  }

  /**
   * 移除单个任务
   */
  function removeTask(id: string) {
    disableCollectPolling(id)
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
    // 清理全部轮询
    for (const id of Array.from(pollingRegistry.keys())) {
      disableCollectPolling(id)
    }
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

  /**
   * 设置通知面板展开状态
   * 仅在面板从关闭 → 打开时启动已有轮询；面板从打开 → 关闭时停止所有轮询
   */
  function setPanelOpen(open: boolean) {
    const wasOpen = panelOpen.value
    panelOpen.value = open
    if (open && !wasOpen) {
      resumeAllPolling()
    } else if (!open && wasOpen) {
      pauseAllPolling()
    }
  }

  /**
   * 停止全局轮询（保留 pollingRegistry，以便面板重新展开时恢复）
   */
  function pauseAllPolling() {
    if (pollIntervalId !== null) {
      clearInterval(pollIntervalId)
      pollIntervalId = null
    }
  }

  /**
   * 恢复全局轮询（面板展开时被调用）
   * 若没有任何需要轮询的任务则不启动
   */
  function resumeAllPolling() {
    if (pollIntervalId !== null) return
    if (pollingRegistry.size === 0) return
    startPollingInterval()
  }

  /**
   * 启动全局轮询：
   * - 所有采集任务共用一个 setInterval
   * - 每 tick 调用一次 getProcess，把结果分发给 pollingRegistry 内所有任务
   * - 立即拉取一次，避免等 1s
   */
  function startPollingInterval() {
    if (pollIntervalId !== null) return
    pollIntervalId = window.setInterval(() => {
      tickAll()
    }, POLL_INTERVAL)
    tickAll()
  }

  /**
   * 单次轮询：拉取一次接口，遍历 pollingRegistry 内所有任务进行匹配
   * - 命中：回填 processInfo/标题/平均进度，必要时 completeTask
   * - 未命中：missingCount 累加，超过阈值时 completeTask
   * - 全部任务完成后自动停止全局轮询
   */
  async function tickAll() {
    let res: any
    try {
      res = await getProcess()
    } catch (err) {
      // 单次失败不打断轮询
      console.warn('[download] getProcess error:', err)
      return
    }
    if (!res || !Array.isArray(res)) return

    // 拷贝 entries，避免在迭代中修改 registry
    for (const [taskId, entry] of Array.from(pollingRegistry.entries())) {
      const task = getTask(taskId)
      if (!task || task.status === 'success' || task.status === 'error' || task.status === 'cancelled') {
        pollingRegistry.delete(taskId)
        continue
      }
      const matched = res.find((d: any) => d.in_file_config_id === entry.configId)
      if (matched) {
        entry.missingCount = 0
        // 用接口真实返回的 in_file_config_name 回填任务标题
        const polledName: string | undefined = matched.in_file_config_name
        const updates: Partial<DownloadTask> = { processInfo: matched }
        if (polledName && task.title !== `采集: ${polledName}`) {
          updates.title = `采集: ${polledName}`
        }
        updateTask(taskId, updates)
        const files: ProcessFileItem[] = matched.fileInfoList || []
        // fileInfoList 中所有 progress 的平均值 = 当前 in_file_config_id 任务的进度
        if (files.length > 0) {
          const avg = files.reduce((sum, f) => sum + (f.progress || 0), 0) / files.length
          setProgress(taskId, avg)
        }
        // 全部文件 100% 才算完成
        const allDone = files.length > 0 && files.every((f) => (f.progress || 0) >= 100)
        if (allDone) {
          completeTask(taskId, matched)
          pollingRegistry.delete(taskId)
        }
      } else {
        entry.missingCount += 1
        // 连续多次未返回该 config 时，认为已完成
        if (entry.missingCount >= POLL_MISSING_TOLERANCE) {
          completeTask(taskId)
          pollingRegistry.delete(taskId)
        }
      }
    }

    // 全部任务完成后停止轮询
    if (pollingRegistry.size === 0) {
      pauseAllPolling()
    }
  }

  /**
   * 注册采集任务轮询
   * - runApi 成功后由调用方触发
   * - 若面板已展开则确保全局轮询已启动；否则等面板展开后再启动
   * - 所有任务共用一个 setInterval
   */
  function enableCollectPolling(taskId: string, configId: string) {
    if (!configId) return
    updateTask(taskId, { processConfigId: configId })
    if (pollingRegistry.has(taskId)) {
      // 已存在，更新 configId
      const entry = pollingRegistry.get(taskId)!
      entry.configId = configId
      entry.missingCount = 0
      if (panelOpen.value) {
        startPollingInterval()
      }
      return
    }
    const entry: PollEntry = { configId, missingCount: 0 }
    pollingRegistry.set(taskId, entry)
    if (panelOpen.value) {
      startPollingInterval()
    }
  }

  /**
   * 关闭某个任务的轮询
   * - 仅从注册表中删除该 taskId
   * - 若删除后注册表为空则停止全局轮询
   */
  function disableCollectPolling(taskId: string) {
    if (!pollingRegistry.has(taskId)) return
    pollingRegistry.delete(taskId)
    if (pollingRegistry.size === 0) {
      pauseAllPolling()
    }
  }

  return {
    tasks,
    panelOpen,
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
    getTask,
    setPanelOpen,
    enableCollectPolling,
    disableCollectPolling
  }
})
