<!-- 顶部下载任务迷你指示器 -->
<template>
  <ElPopover
    :visible="popoverVisible"
    placement="bottom-start"
    :width="420"
    :offset="8"
    popper-class="art-download-indicator-popper"
    @show="handleShow"
    @hide="handleHide"
  >
    <template #reference>
      <div
        class="art-download-indicator"
        :class="{ 'is-active': hasActive }"
        @click="togglePopover"
      >
        <ArtIconButton
          :icon="hasActive ? 'ri:download-cloud-2-fill' : 'ri:download-cloud-2-line'"
          :class="['art-download-indicator__btn', { 'is-spinning': hasActive }]"
        />
        <span
          v-if="hasActive"
          class="art-download-indicator__badge"
        >{{ activeCount > 99 ? '99+' : activeCount }}</span>
        <div v-if="hasActive" class="art-download-indicator__ring" :style="ringStyle"></div>
      </div>
    </template>

    <div class="art-download-indicator__panel">
      <header class="art-download-indicator__header">
        <div class="flex-c gap-1.5">
          <ArtSvgIcon icon="ri:download-cloud-2-line" class="text-base text-primary" />
          <span class="text-sm font-medium text-g-800">采集任务</span>
          <span v-if="hasActive" class="text-xs text-primary">
            ({{ activeCount }} 进行中)
          </span>
        </div>
        <div>
          <ElButton
            v-if="tasks.length"
            link
            size="small"
            type="primary"
            :disabled="false"
            @click="handleClear"
          >
            清理
          </ElButton>
          <ElButton
            link
            size="small"
            type="primary"
            :disabled="false"
            @click="handleClose"
          >
            关闭
          </ElButton>
        </div>
      </header>

      <ul v-if="tasks.length" class="art-download-indicator__list">
        <li
          v-for="task in topTasks"
          :key="task.id"
          class="art-download-indicator__item"
          :class="[`status-${task.status}`, { 'is-expanded': isExpanded(task.id) }]"
        >
          <div
            class="art-download-indicator__item-row"
            :class="{ 'c-p': hasFileList(task) }"
            @click="hasFileList(task) && toggleExpand(task.id)"
          >
            <span class="art-download-indicator__name" :title="task.title">{{ task.title }}</span>
            <!-- <span class="art-download-indicator__percent">{{ task.progress.toFixed(0) }}%</span> -->
            <div
              v-if="hasFileList(task)"
              class="art-download-indicator__expand"
              :class="{ 'is-open': isExpanded(task.id) }"
            >
              <span class="art-download-indicator__file-count">
                {{ task.processInfo!.fileInfoList!.length }} 文件
              </span>
              <ArtSvgIcon
                :icon="isExpanded(task.id) ? 'ri:arrow-up-s-line' : 'ri:arrow-down-s-line'"
                class="art-download-indicator__chevron"
              />
            </div>
          </div>
          <div
            v-if="task.status === 'error' && task.errorMessage"
            class="art-download-indicator__err"
          >
            <ArtSvgIcon icon="ri:error-warning-fill" class="text-[11px] text-danger" />
            <span class="art-download-indicator__err-text">{{ task.errorMessage }}</span>
          </div>
          <!-- <ElProgress
            :percentage="task.progress"
            :stroke-width="4"
            :status="task.status === 'success' ? 'success' : task.status === 'error' ? 'exception' : undefined"
            :show-text="false"
          /> -->

          <!-- 文件级进度：展开后展示当前 in_file_config_id 对应的 fileInfoList -->
          <ul
            v-if="isExpanded(task.id) && hasFileList(task)"
            class="art-download-indicator__files"
          >
            <li
              v-for="(file, idx) in task.processInfo!.fileInfoList"
              :key="`${task.id}-ind-file-${idx}`"
              class="art-download-indicator__file"
            >
              <div class="art-download-indicator__file-row">
                <ArtSvgIcon icon="ri:file-3-line" class="text-[11px] text-g-500" />
                <span class="art-download-indicator__file-name" :title="file.name">
                  {{ file.name }}
                </span>
                <span
                  class="art-download-indicator__file-pct"
                  :class="{ 'is-done': (file.progress || 0) >= 100 }"
                >
                  {{ Math.floor(file.progress || 0) }}%
                </span>
              </div>
              <ElProgress
                :percentage="file.progress || 0"
                :stroke-width="2"
                :status="(file.progress || 0) >= 100 ? 'success' : undefined"
                :show-text="false"
                class="art-download-indicator__file-bar"
              />
              <div
                v-if="file.statusName || file.speed || file.size"
                class="art-download-indicator__file-meta"
              >
                <span v-if="file.statusName">{{ file.statusName }}</span>
                <span v-if="file.size">· {{ file.size }}</span>
                <span v-if="file.speed">· {{ file.speed }}</span>
              </div>
            </li>
          </ul>
        </li>
      </ul>
      <div v-else class="art-download-indicator__empty">
        <ArtSvgIcon icon="ri:cloud-off-line" class="text-3xl text-g-400" />
        <p class="mt-1 text-xs text-g-500">暂无采集任务</p>
      </div>

      <footer v-if="tasks.length > 5 && !showAlltasks" class="art-download-indicator__footer">
        <ElButton link size="small" type="primary" @click.stop="openFullPanel">
          查看全部 {{ tasks.length }} 条任务
        </ElButton>
      </footer>
    </div>
  </ElPopover>
</template>

<script setup lang="ts">
  import { computed, ref, watch, onMounted, onBeforeUnmount } from 'vue'
  import { storeToRefs } from 'pinia'
  import { useDownloadStore, type DownloadTask } from '@/store/modules/download'
  import { getProcess } from '@/api/DIConfig/fileinConfig'
  import mittBus from '@/utils/sys/mittBus'

  defineOptions({ name: 'ArtDownloadIndicator' })

  const downloadStore = useDownloadStore()
  const { tasks, activeCount } = storeToRefs(downloadStore)

  const popoverVisible = ref(false)

  const hasActive = computed(() => activeCount.value > 0)
  /** 弹窗中最多展示 5 条 */
  const topTasks = computed(() => showAlltasks.value ? tasks.value : tasks.value.slice(0, 5))
  const showAlltasks = ref(false)

  /** 简易圆环进度条（基于 CSS conic-gradient） */
  const ringStyle = computed(() => {
    if (!tasks.value.length) return {}
    const total = tasks.value.reduce((acc, t) => acc + t.progress, 0)
    const avg = total / tasks.value.length
    return {
      background: `conic-gradient(var(--el-color-primary) ${avg * 3.6}deg, var(--el-fill-color-light) 0)`
    }
  })

  /** 已展开的 taskId 集合 */
  const expandedTaskIds = ref<Set<string>>(new Set())

  function hasFileList(task: DownloadTask): boolean {
    return !!task.processInfo?.fileInfoList?.length
  }

  function isExpanded(taskId: string): boolean {
    return expandedTaskIds.value.has(taskId)
  }

  function toggleExpand(taskId: string) {
    const next = new Set(expandedTaskIds.value)
    if (next.has(taskId)) {
      next.delete(taskId)
    } else {
      next.add(taskId)
    }
    expandedTaskIds.value = next
  }

  function togglePopover() {
    popoverVisible.value = !popoverVisible.value
  }

  function handleShow() {
    popoverVisible.value = true
  }
  function handleHide() {
    popoverVisible.value = false
  }

  function openFullPanel() {
    showAlltasks.value = true
    // popoverVisible.value = false
    // mittBus.emit('openNotice')
  }

  function handleClear() {
    // 清空本地已完成任务（采集任务达到终态后 3s 已被自动清理，此处兜底清掉所有非运行中项）
    downloadStore.clearFinished()
    // 通知后端清理已完成/历史任务
    getProcess({ clearFinished: true })
  }

  function handleClose() {
    popoverVisible.value = false
  }

  /**
   * 小面板显隐直接驱动采集任务轮询：
   * - 展开：通知 store 进入轮询
   * - 关闭：通知 store 暂停轮询
   */
  watch(popoverVisible, (visible) => {
    downloadStore.setPanelOpen(visible)
  })

  /** 监听外部“展开小面板”指令（如采集开启成功时） */
  function handleOpenIndicator() {
    popoverVisible.value = true
  }

  onMounted(() => {
    mittBus.on('openDownloadIndicator', handleOpenIndicator)
  })

  onBeforeUnmount(() => {
    mittBus.off('openDownloadIndicator', handleOpenIndicator)
  })
</script>

<style scoped>
  @reference '@styles/core/tailwind.css';
  .art-download-indicator {
    @apply relative flex-cc c-p ml-3 size-9;
  }

  .art-download-indicator__btn {
    @apply relative z-[2];
  }

  .art-download-indicator__ring {
    @apply absolute top-0 left-0 size-9 rounded-full;
    mask: radial-gradient(circle, transparent 55%, #000 56%);
    -webkit-mask: radial-gradient(circle, transparent 55%, #000 56%);
    transition: background 0.3s ease;
  }

  .art-download-indicator.is-active :deep(.art-svg-icon) {
    color: var(--el-color-primary);
  }

  .art-download-indicator__badge {
    @apply absolute top-1 right-0.5 z-[3] min-w-[16px] h-4 px-1 text-[10px] leading-4 text-center text-white rounded-full;
    background-color: var(--el-color-primary);
    transform: translate(40%, -10%);
  }

  .art-download-indicator__panel {
    @apply flex flex-col;
    max-height: 480px;
  }

  .art-download-indicator__header {
    @apply flex-cb px-3.5 py-2.5 border-b border-[var(--art-card-border)];
  }

  .art-download-indicator__list {
    @apply flex flex-col gap-3 px-3.5 py-2.5 overflow-y-auto;
    max-height: 380px;
  }

  .art-download-indicator__item {
    @apply flex flex-col gap-1.5;
  }

  .art-download-indicator__item-row {
    @apply flex-cb gap-2;
  }

  .art-download-indicator__name {
    @apply text-xs text-g-700 truncate flex-1;
  }

  .art-download-indicator__percent {
    @apply text-[11px] text-g-500 flex-shrink-0;
  }

  .art-download-indicator__expand {
    @apply flex-c gap-1 text-g-500 flex-shrink-0;
    transition: color 0.2s ease;
  }

  .art-download-indicator__item.is-expanded .art-download-indicator__expand {
    color: var(--el-color-primary);
  }

  .art-download-indicator__file-count {
    @apply text-[10px];
  }

  .art-download-indicator__chevron {
    @apply text-[12px] transition-transform;
  }

  .art-download-indicator__item.is-expanded .art-download-indicator__chevron {
    transform: rotate(0deg);
  }

  .art-download-indicator__item:not(.is-expanded) .art-download-indicator__chevron {
    transform: rotate(0deg);
  }

  .art-download-indicator__item.status-success .art-download-indicator__percent {
    color: var(--el-color-success);
  }

  .art-download-indicator__item.status-error .art-download-indicator__percent {
    color: var(--el-color-danger);
  }

  .art-download-indicator__files {
    @apply flex flex-col gap-1 pl-2 mt-1 border-l border-[var(--el-border-color-lighter)];
  }

  .art-download-indicator__file {
    @apply flex flex-col gap-1;
  }

  .art-download-indicator__file-row {
    @apply flex-cb gap-1.5;
  }

  .art-download-indicator__file-bar {
    @apply w-full;
  }

  .art-download-indicator__file-meta {
    @apply flex-cb gap-1 text-[10px] text-g-500 truncate;
  }

  .art-download-indicator__file-meta > span:first-child {
    @apply truncate flex-1;
  }

  .art-download-indicator__err {
    @apply flex-c gap-1 px-0.5 text-danger;
  }

  .art-download-indicator__err-text {
    @apply text-[11px] truncate;
  }

  .art-download-indicator__file-name {
    @apply text-[11px] text-g-600 truncate flex-1;
  }

  .art-download-indicator__file-pct {
    @apply text-[10px] text-g-500 flex-shrink-0;
  }

  .art-download-indicator__file-pct.is-done {
    @apply text-success;
  }

  .art-download-indicator__file-more {
    @apply text-[10px] text-g-500;
  }

  .art-download-indicator__empty {
    @apply flex flex-col items-center justify-center py-8;
  }

  .art-download-indicator__footer {
    @apply flex-cc py-2 border-t border-[var(--art-card-border)];
  }
</style>

<style lang="scss">
  .art-download-indicator-popper {
    padding: 0 !important;
    border-radius: 8px;
    overflow: hidden;
  }
</style>
