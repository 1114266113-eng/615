<!-- 采集任务进度列表 -->
<template>
  <ul v-if="taskList.length" class="download-list">
    <li
      v-for="task in taskList"
      :key="task.id"
      class="download-item"
      :class="[`status-${task.status}`]"
    >
      <div class="download-item__head">
        <div class="download-item__icon">
          <ArtSvgIcon :icon="getIcon(task.type, task.status)" class="text-base" />
        </div>
        <div class="download-item__main">
          <div class="download-item__title-row">
            <h4 class="download-item__title" :title="task.title">{{ task.title }}</h4>
            <span class="download-item__status">{{ getStatusLabel(task.status) }}</span>
          </div>
          <p v-if="task.description" class="download-item__desc" :title="task.description">
            {{ task.description }}
          </p>
          <div class="download-item__progress">
            <ElProgress
              :percentage="task.progress"
              :stroke-width="6"
              :status="getProgressStatus(task.status)"
              :show-text="false"
            />
            <div class="download-item__meta">
              <span class="download-item__percent">{{ formatPercent(task.progress) }}</span>
              <span v-if="task.processInfo?.fileInfoList?.length" class="download-item__files">
                {{ completedFileCount(task) }} / {{ task.processInfo.fileInfoList.length }} 文件
              </span>
              <span v-else-if="task.loaded && task.total" class="download-item__size">
                {{ formatSize(task.loaded) }} / {{ formatSize(task.total) }}
              </span>
              <span v-else-if="task.errorMessage" class="download-item__error">
                {{ task.errorMessage }}
              </span>
            </div>
          </div>

          <!-- 文件级进度（采集任务有 processInfo 时显示） -->
          <ul
            v-if="task.processInfo?.fileInfoList?.length"
            class="download-item__file-list"
          >
            <li
              v-for="(file, idx) in task.processInfo.fileInfoList"
              :key="`${task.id}-file-${idx}`"
              class="download-item__file"
            >
              <div class="download-item__file-row">
                <ArtSvgIcon icon="ri:file-3-line" class="text-xs text-g-500" />
                <span class="download-item__file-name" :title="file.name">{{ file.name }}</span>
                <span class="download-item__file-percent">{{ Math.floor(file.progress || 0) }}%</span>
              </div>
              <ElProgress
                :percentage="file.progress || 0"
                :stroke-width="3"
                :status="(file.progress || 0) >= 100 ? 'success' : undefined"
                :show-text="false"
              />
              <div class="download-item__file-meta">
                <span v-if="file.size">{{ file.size }}</span>
                <span v-if="file.speed"> · {{ file.speed }}</span>
                <span v-if="file.statusName" class="download-item__file-status">
                  · {{ file.statusName }}
                </span>
              </div>
            </li>
          </ul>

          <div class="download-item__actions">
            <span class="download-item__time">{{ formatTime(task.createdAt) }}</span>
            <div class="download-item__btns">
              <ElButton
                v-if="task.status === 'pending' || task.status === 'running'"
                link
                size="small"
                type="danger"
                @click="handleCancel(task.id)"
              >
                取消
              </ElButton>
              <ElButton
                v-else
                link
                size="small"
                type="primary"
                @click="handleRemove(task.id)"
              >
                移除
              </ElButton>
            </div>
          </div>
        </div>
      </div>
    </li>
  </ul>
</template>

<script setup lang="ts">
  import { computed } from 'vue'
  import { storeToRefs } from 'pinia'
  import {
    useDownloadStore,
    type DownloadTask,
    type DownloadType,
    type DownloadStatus
  } from '@/store/modules/download'

  const downloadStore = useDownloadStore()
  const { tasks } = storeToRefs(downloadStore)

  /** 列表数据：最多展示 30 条 */
  const taskList = computed(() => tasks.value.slice(0, 30))

  function getIcon(type: DownloadType, status: DownloadStatus): string {
    if (status === 'success') return 'ri:check-line'
    if (status === 'error') return 'ri:error-warning-line'
    if (status === 'cancelled') return 'ri:close-line'
    if (type === 'upload') return 'ri:upload-cloud-2-line'
    if (type === 'collect') return 'ri:database-2-line'
    if (type === 'transfer') return 'ri:swap-box-line'
    return 'ri:download-cloud-2-line'
  }

  function getStatusLabel(status: DownloadStatus): string {
    const map: Record<DownloadStatus, string> = {
      pending: '等待中',
      running: '进行中',
      success: '已完成',
      error: '失败',
      cancelled: '已取消'
    }
    return map[status] || ''
  }

  function getProgressStatus(status: DownloadStatus) {
    if (status === 'success') return 'success'
    if (status === 'error') return 'exception'
    return undefined
  }

  function formatPercent(value: number): string {
    if (value >= 100) return '100%'
    if (value <= 0) return '0%'
    return `${value.toFixed(1)}%`
  }

  function formatSize(bytes: number): string {
    if (!bytes && bytes !== 0) return ''
    const units = ['B', 'KB', 'MB', 'GB', 'TB']
    let size = bytes
    let i = 0
    while (size >= 1024 && i < units.length - 1) {
      size /= 1024
      i++
    }
    return `${size.toFixed(size >= 10 || i === 0 ? 0 : 1)} ${units[i]}`
  }

  function formatTime(ts: number): string {
    const d = new Date(ts)
    const pad = (n: number) => (n < 10 ? `0${n}` : `${n}`)
    return `${d.getMonth() + 1}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
  }

  function completedFileCount(task: DownloadTask): number {
    const files = task.processInfo?.fileInfoList
    if (!files?.length) return 0
    return files.filter((f) => (f.progress || 0) >= 100).length
  }

  function handleCancel(id: string) {
    downloadStore.cancelTask(id)
  }

  function handleRemove(id: string) {
    downloadStore.removeTask(id)
  }
</script>

<style scoped lang="scss">
  .download-list {
    @apply flex flex-col gap-1.5 px-2 py-2 box-border;
  }

  .download-item {
    @apply rounded-md px-2.5 py-2.5 transition-colors;
    background-color: var(--default-bg-color);

    &:hover {
      background-color: var(--el-fill-color-light);
    }

    &.status-success {
      .download-item__icon {
        @apply bg-success/12 text-success;
      }
    }
    &.status-error {
      .download-item__icon {
        @apply bg-danger/12 text-danger;
      }
    }
    &.status-running {
      .download-item__icon {
        @apply bg-primary/12 text-primary;
      }
    }
    &.status-cancelled {
      .download-item__icon {
        @apply bg-g-200 text-g-500;
      }
    }
  }

  .download-item__head {
    @apply flex gap-2.5;
  }

  .download-item__icon {
    @apply size-8 rounded-md flex-cc flex-shrink-0;
    background-color: var(--el-fill-color);
  }

  .download-item__main {
    @apply flex-1 min-w-0 flex flex-col gap-1.5;
  }

  .download-item__title-row {
    @apply flex-cb gap-2;
  }

  .download-item__title {
    @apply text-[13px] font-medium text-g-900 truncate flex-1;
    line-height: 1.4;
  }

  .download-item__status {
    @apply text-[11px] text-g-500 flex-shrink-0;
  }

  .download-item__desc {
    @apply text-[11px] text-g-500 truncate;
    line-height: 1.3;
  }

  .download-item__progress {
    @apply flex flex-col gap-1;
  }

  .download-item__meta {
    @apply flex-cb text-[11px] text-g-500;
  }

  .download-item__percent {
    @apply font-medium text-g-700;
  }

  .download-item__files {
    @apply text-g-500;
  }

  .download-item__size {
    @apply text-g-500;
  }

  .download-item__error {
    @apply text-danger truncate;
  }

  .download-item__file-list {
    @apply flex flex-col gap-1.5 mt-1 pl-2 border-l-2 border-[var(--el-border-color-lighter)];
  }

  .download-item__file {
    @apply flex flex-col gap-1;
  }

  .download-item__file-row {
    @apply flex-cb gap-1.5;
  }

  .download-item__file-name {
    @apply text-[11px] text-g-700 truncate flex-1;
  }

  .download-item__file-percent {
    @apply text-[11px] text-g-500 flex-shrink-0 font-medium;
  }

  .download-item__file-meta {
    @apply text-[10px] text-g-500 truncate;
  }

  .download-item__file-status {
    @apply text-success;
  }

  .download-item__actions {
    @apply flex-cb text-[11px] text-g-400;
  }

  .download-item__btns {
    @apply flex gap-1;
  }

  .download-empty {
    @apply flex flex-col items-center justify-center py-12;
  }
</style>
