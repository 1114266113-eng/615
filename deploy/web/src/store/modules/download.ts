/**
 * 下载任务全局状态管理
 *
 * 提供文件下载/采集任务的全局状态管理
 *
 * ## 主要功能
 *
 * - 添加下载任务（仅 download/upload/transfer 类型）并返回任务ID
 * - 添加采集任务占位（addCollectPlaceholder），由轮询结果回填真实进度
 * - 更新任务进度（支持按 ID 精确更新）
 * - 标记任务为成功/失败/取消
 * - 通过 mittBus 跨组件广播进度更新
 * - 采集任务完成后 3s 自动清理；其他类型历史任务按时间窗口清理
 * - 采集任务进度轮询（与通知面板展开状态联动；res 派生任务，无预注册）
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
import { ref, computed, onScopeDispose } from 'vue'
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
  /** 任务唯一ID（采集任务：= in_file_config_id；其他类型：自动生成） */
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
}

const MAX_HISTORY = 50 // 最多保留的历史任务数
const ACTIVE_RETENTION = 3 * 24 * 60 * 60 * 1000 // 历史任务保留时长 (3天)
const POLL_INTERVAL = 1000 // 采集进度轮询间隔 1s
const POLL_MISSING_TOLERANCE = 2 // 采集任务连续多少次未在 res 中出现后判定完成（容错窗口 ≈ 2s）
const COLLECT_AUTO_CLEANUP_DELAY = 3000 // 采集任务达到终态后自动清理的延迟 (ms)，给用户短暂时间看到完成状态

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

  /**
   * 全局轮询 interval id：
   * 所有采集任务共用一个轮询，每 tick 调用一次 getProcess，
   * 然后遍历 tasks 中 type === 'collect' 的项进行匹配与更新。
   */
  let pollIntervalId: ReturnType<typeof setInterval> | null = null

  /**
   * 采集任务缺失计数：taskId(=in_file_config_id) -> 连续未在 res 中出现的次数
   * - 达到 POLL_MISSING_TOLERANCE 时将任务标记为 success
   * - 任务被任何路径移除时（removeTask / clearAll）统一清掉
   */
  const missingCountMap = new Map<string, number>()

  /**
   * 采集任务自动清理 timer 注册表：taskId -> timerId
   * - 防止多次状态转换连续触发时产生悬空 setTimeout
   * - 任务被任何路径移除时（removeTask / clearAll）统一清掉
   */
  const collectCleanupTimers = new Map<string, ReturnType<typeof setTimeout>>()

  /**
   * 通知总线触发进度更新事件
   * - 内部按任务维度派发，外部不消费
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
   * 任务进终态时同步文件级快照
   * 按终态补齐，避免面板显示与任务状态矛盾
   */
  function settleSnapshot(id: string, statusName: string, progress?: number) {
    const task = tasks.value.find((t) => t.id === id)
    const files = task?.processInfo?.fileInfoList
    if (!task || !files || files.length === 0) return
    task.processInfo!.fileInfoList = files.map((file) => ({
      ...file,
      progress: progress === undefined ? file.progress : progress,
      statusName
    }))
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
    // 文件级快照同步为完成
    settleSnapshot(id, '完成', 100)
    // 清理采集任务的缺失计数
    missingCountMap.delete(id)
    // 采集任务完成后自动清理
    scheduleCollectTaskAutoCleanup(id)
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
    // 文件级快照同步为失败原因，避免残留「正在传输」
    settleSnapshot(id, errorMessage || '采集失败')
    missingCountMap.delete(id)
    // 采集任务完成后自动清理
    scheduleCollectTaskAutoCleanup(id)
  }

  /**
   * 取消任务
   */
  function cancelTask(id: string) {
    updateTask(id, {
      status: 'cancelled',
      finishedAt: Date.now()
    })
    missingCountMap.delete(id)
    // 采集任务完成后自动清理
    scheduleCollectTaskAutoCleanup(id)
  }

  /**
   * 移除单个任务
   */
  function removeTask(id: string) {
    // 无论任务是否存在，都清掉对应的清理 timer（防悬空回调）
    const pendingTimer = collectCleanupTimers.get(id)
    if (pendingTimer !== undefined) {
      clearTimeout(pendingTimer)
      collectCleanupTimers.delete(id)
    }
    missingCountMap.delete(id)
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
    // slice() 快照防止 removeTask 内 splice 影响遍历
    for (const t of tasks.value.slice()) {
      if (t.status !== 'pending' && t.status !== 'running') {
        removeTask(t.id)
      }
    }
  }

  /**
   * 清空全部任务
   */
  function clearAll() {
    // 清理全部未触发的清理 timer
    clearAllCollectCleanupTimers()
    // 清理全部缺失计数
    missingCountMap.clear()
    // 停止轮询
    pauseAllPolling()
    tasks.value = []
  }

  /**
   * 自动清理过期的历史任务
   * - 采集任务自管理（达到终态后 3s 自动清理），不进 pruneExpired
   */
  function pruneExpired() {
    const now = Date.now()
    const keptIds = new Set<string>()
    tasks.value = tasks.value.filter((t) => {
      // 采集任务由 scheduleCollectTaskAutoCleanup 负责清理，此处跳过
      if (t.type === 'collect') {
        keptIds.add(t.id)
        return true
      }
      const isActive = t.status === 'pending' || t.status === 'running'
      if (isActive) {
        keptIds.add(t.id)
        return true
      }
      const finishedAt = t.finishedAt ?? t.createdAt
      const keep = now - finishedAt < ACTIVE_RETENTION
      if (keep) keptIds.add(t.id)
      return keep
    })
    if (tasks.value.length > MAX_HISTORY) {
      tasks.value = tasks.value.slice(0, MAX_HISTORY)
      // 重建 keptIds（被 MAX_HISTORY 裁掉的不算"保留"）
      keptIds.clear()
      for (const t of tasks.value) keptIds.add(t.id)
    }
    // 清理指向已不存在任务的孤儿 timer
    for (const id of Array.from(collectCleanupTimers.keys())) {
      if (!keptIds.has(id)) {
        const t = collectCleanupTimers.get(id)
        if (t !== undefined) clearTimeout(t)
        collectCleanupTimers.delete(id)
      }
    }
    // 清理指向已不存在任务的缺失计数
    for (const id of Array.from(missingCountMap.keys())) {
      if (!keptIds.has(id)) missingCountMap.delete(id)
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
   * 停止全局轮询（保持 missingCountMap，resumeAllPolling 时仍可继续累计）
   */
  function pauseAllPolling() {
    if (pollIntervalId !== null) {
      clearInterval(pollIntervalId)
      pollIntervalId = null
    }
  }

  /**
   * 恢复全局轮询（面板展开时被调用）
   * 若没有任何采集任务（占位 / 运行中）则不启动
   */
  function resumeAllPolling() {
    if (pollIntervalId !== null) return
    // const hasCollectTask = tasks.value.some((t) => t.type === 'collect')
    // if (!hasCollectTask) return
    startPollingInterval()
  }

  /**
   * 启动全局轮询：
   * - 所有采集任务共用一个 setInterval
   * - 每 tick 调用一次 getProcess，根据 res 直接维护 tasks 中 type==='collect' 的项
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
   * 单次轮询：拉取一次接口，根据 res 直接维护 tasks 中的 collect 任务
   * - res 中出现的 configId：新建或更新对应任务（id === configId）
   *   - 重置 missingCount
   *   - 用 fileInfoList 平均进度回填
   *   - 全部文件 100% → completeTask
   * - res 中未出现的 collect 任务：missingCount 累加，达到阈值时 completeTask
   * - 没有任何"非终态"的 collect 任务时停止轮询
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

    const now = Date.now()
    const currentConfigIds = new Set<string>()

    // 行/任务结果判定（与后端约定：文件状态名为 正在传输 / 完成 / N条失败 / 采集失败 等）：
    // - 失败行：状态名包含“失败”（如“3条失败”“采集失败”）；
    // - 完成行：状态名包含“完成”，或所有文件进度 ≥100；
    // - 终态行 = 失败行 ∪ 完成行，其余（如“正在传输”）视为仍在传输。
    // 同一 in_file_config_id 可能因历史重复采集在接口中出现多行，先把同配置的行聚合：
    // 存在任意一行未到终态就取该行作为当前进度并保持 running；全部到终态时取最后一行
    //（最近一次采集）判定成功/失败，避免残留行互相干扰并让失败任务正确进入 error 态。
    const rowStatusText = (row: any): string =>
      (row?.fileInfoList || []).map((f: any) => f?.statusName || '').join('')
    const isFailedRow = (row: any): boolean => rowStatusText(row).indexOf('失败') > -1
    const isDoneRow = (row: any): boolean => {
      const rowFiles: ProcessFileItem[] = row?.fileInfoList || []
      return (
        rowStatusText(row).indexOf('完成') > -1 ||
        (rowFiles.length > 0 && rowFiles.every((f) => (f.progress || 0) >= 100))
      )
    }
    const isTerminalRow = (row: any): boolean => isFailedRow(row) || isDoneRow(row)
    const resGroups = new Map<string, any[]>()
    for (const item of res) {
      const configId = item?.in_file_config_id != null ? String(item.in_file_config_id) : ''
      if (!configId) continue
      currentConfigIds.add(configId)
      const group = resGroups.get(configId)
      if (group) group.push(item)
      else resGroups.set(configId, [item])
    }

    // 第一遍：按配置处理 res 中出现的每一项（同 id 多行折叠为一条任务）
    for (const [configId, rows] of resGroups) {
      // 存在仍在传输的行 → 任务处于进行中，取该行展示当前进度；
      // 全部为终态行 → 取最后一行（最近一次采集）判定成功/失败
      const activeRow = rows.find((r) => !isTerminalRow(r))
      const item = activeRow || rows[rows.length - 1]
      const isActive = !!activeRow
      const isFailed = !isActive && isFailedRow(item)
      const isDone = !isActive && isDoneRow(item)
      const files: ProcessFileItem[] = item.fileInfoList || []
      const avg = files.length > 0
        ? files.reduce((sum, f) => sum + (f.progress || 0), 0) / files.length
        : 0
      const polledName: string | undefined = item.in_file_config_name
      const title = polledName ? `采集: ${polledName}` : '采集中...'
      const failMessage = isFailed ? (rowStatusText(item) || '采集失败') : ''

      // 采集任务 id === in_file_config_id
      const task = tasks.value.find((t) => t.id === configId)
      if (task) {
        // 已存在（含占位 / 升级中），重置 missingCount
        missingCountMap.delete(configId)
        const updates: Partial<DownloadTask> = { processInfo: item }
        if (task.title !== title) updates.title = title
        Object.assign(task, updates)
        setProgress(configId, avg)
        if (isActive) {
          // 仍在传输：若此前被残留行/旧结果误判为成功或失败，恢复为进行中继续跟踪
          if (task.status === 'success' || task.status === 'error') {
            updateTask(configId, { status: 'running' })
          }
        } else if (isFailed) {
          // 行状态名含“失败”（如 N条失败 / 采集失败）→ 任务进入 error 终态
          if (task.status !== 'error') {
            failTask(configId, failMessage)
          }
        } else if (isDone) {
          if (task.status !== 'success') {
            completeTask(configId, item)
          }
        }
      } else {
        // 新建任务：按行结果直接落到终态，失败不再显示为“采集中”
        const newTask: DownloadTask = {
          id: configId,
          title,
          type: 'collect',
          status: isFailed ? 'error' : isActive ? 'running' : 'success',
          progress: avg,
          createdAt: now,
          errorMessage: isFailed ? failMessage : undefined,
          finishedAt: !isActive ? now : undefined,
          processInfo: item
        }
        tasks.value.unshift(newTask)
        missingCountMap.delete(configId)
      }
    }

    // 第二遍：处理 res 中未出现的 collect 任务（缺失容错）
    for (const task of tasks.value.slice()) {
      if (task.type !== 'collect') continue
      if (
        task.status === 'success' ||
        task.status === 'error' ||
        task.status === 'cancelled'
      ) {
        missingCountMap.delete(task.id)
        continue
      }
      if (currentConfigIds.has(task.id)) continue

      const count = (missingCountMap.get(task.id) || 0) + 1
      missingCountMap.set(task.id, count)
      if (count >= POLL_MISSING_TOLERANCE) {
        completeTask(task.id)
        missingCountMap.delete(task.id)
      }
    }

    // 没有任何"非终态"的 collect 任务时停止轮询（节流）
    const hasActiveCollect = tasks.value.some(
      (t) => t.type === 'collect' && (t.status === 'pending' || t.status === 'running')
    )
    if (!hasActiveCollect) {
      pauseAllPolling()
    }

    emitProgress('')
  }

  /**
   * 为采集任务创建一个 pending 占位任务
   * - 业务方在 runApi 成功后立即调用，给用户 0ms 反馈
   * - store 内部在 tickAll 命中相同 configId 时升级为 running / success
   * - 若已存在同 id 任务则直接返回该 id（幂等）
   * - 若面板已展开则立即触发一次轮询以便快速升级
   */
  function addCollectPlaceholder(configId: string | number, name?: string): string | null {
    // if (configId == null) return null
    // const id = String(configId)
    // if (!id) return null
    // const existing = tasks.value.find((t) => t.id === id)
    // if (existing) return existing.id
    // const task: DownloadTask = {
    //   id,
    //   title: name ? `采集: ${name}` : '采集中...',
    //   type: 'collect',
    //   status: 'pending',
    //   progress: 0,
    //   createdAt: Date.now()
    // }
    // tasks.value.unshift(task)
    // emitProgress(id)
    if (panelOpen.value) {
      // 面板已展开，立即起一次轮询
      startPollingInterval()
    }
    // return id
  }

  /**
   * 立即同步一次轮询（公开入口）
   * - 业务方在某些场景下可主动调用以尽快刷新进度
   */
  async function refreshNow() {
    await tickAll()
  }

  /**
   * 为采集任务安排延迟自动清理
   * - 仅作用于 type === 'collect' 的任务
   * - 任务达到终态 (success/error/cancelled) 后延迟一段时间再移除
   *   给用户短暂时间看到完成状态
   * - 若该 taskId 已存在未触发的 timer，先 clear 避免悬空回调
   * - 触发时再次校验状态，防止与用户手动操作冲突
   */
  function scheduleCollectTaskAutoCleanup(taskId: string) {
    // 禁用前端自动清理
    return
    const task = getTask(taskId)
    if (!task || task.type !== 'collect') return
    const existing = collectCleanupTimers.get(taskId)
    if (existing !== undefined) {
      clearTimeout(existing)
    }
    const timerId = window.setTimeout(() => {
      collectCleanupTimers.delete(taskId)
      const t = getTask(taskId)
      if (
        t &&
        t.type === 'collect' &&
        (t.status === 'success' || t.status === 'error' || t.status === 'cancelled')
      ) {
        removeTask(taskId)
      }
    }, COLLECT_AUTO_CLEANUP_DELAY)
    collectCleanupTimers.set(taskId, timerId)
  }

  /**
   * 清空所有未触发的采集任务清理 timer
   * - 在 store 销毁时调用，防止对已卸载 store 调用 removeTask
   */
  function clearAllCollectCleanupTimers() {
    for (const id of Array.from(collectCleanupTimers.keys())) {
      const t = collectCleanupTimers.get(id)
      if (t !== undefined) clearTimeout(t)
      collectCleanupTimers.delete(id)
    }
  }

  // store 销毁时统一清理所有未触发的 timer 和轮询
  onScopeDispose(() => {
    clearAllCollectCleanupTimers()
    pauseAllPolling()
  })

  return {
    tasks,
    panelOpen,
    activeCount,
    totalCount,
    /** 仅供非 collect 类型（download/upload/transfer）使用 */
    addTask,
    /** 采集任务占位入口（业务方在 runApi 成功后调用） */
    addCollectPlaceholder,
    /** 立即同步一次轮询 */
    refreshNow,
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
    setPanelOpen
  }
})
