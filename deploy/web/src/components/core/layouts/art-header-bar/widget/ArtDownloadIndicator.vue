<!-- 顶部下载任务迷你指示器 -->
<template>
  <ElPopover
    :visible="popoverVisible"
    placement="bottom-start"
    :width="360"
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
      <header class="art-download-indicator__header px-3.5">
        <div class="flex-c gap-1.5">
          <ArtSvgIcon icon="ri:download-cloud-2-line" class="text-base text-primary" />
          <span class="text-sm font-medium text-g-800">下载任务</span>
          <span v-if="hasActive" class="text-xs text-primary">
            ({{ activeCount }} 进行中)
          </span>
        </div>
        <ElButton
          v-if="tasks.length"
          link
          size="small"
          type="primary"
          :disabled="activeCount > 0"
          @click="downloadStore.clearFinished()"
        >
          清空已完成
        </ElButton>
      </header>

      <ul v-if="tasks.length" class="art-download-indicator__list px-3.5">
        <li
          v-for="task in topTasks"
          :key="task.id"
          class="art-download-indicator__item"
          :class="[`status-${task.status}`]"
        >
          <div class="art-download-indicator__item-row">
            <span class="art-download-indicator__name" :title="task.title">{{ task.title }}</span>
            <span class="art-download-indicator__percent">{{ task.progress.toFixed(0) }}%</span>
          </div>
          <ElProgress
            :percentage="task.progress"
            :stroke-width="4"
            :status="task.status === 'success' ? 'success' : task.status === 'error' ? 'exception' : undefined"
            :show-text="false"
          />
        </li>
      </ul>
      <div v-else class="art-download-indicator__empty px-3.5">
        <ArtSvgIcon icon="ri:cloud-off-line" class="text-3xl text-g-400" />
        <p class="mt-1 text-xs text-g-500">暂无下载任务</p>
      </div>

      <footer v-if="tasks.length > 5" class="art-download-indicator__footer">
        <ElButton link size="small" type="primary" @click="openFullPanel">
          查看全部 {{ tasks.length }} 条任务
        </ElButton>
      </footer>
    </div>
  </ElPopover>
</template>

<script setup lang="ts">
  import { computed, ref } from 'vue'
  import { storeToRefs } from 'pinia'
  import { useDownloadStore } from '@/store/modules/download'
  import mittBus from '@/utils/sys/mittBus'

  defineOptions({ name: 'ArtDownloadIndicator' })

  const downloadStore = useDownloadStore()
  const { tasks, activeCount } = storeToRefs(downloadStore)

  const popoverVisible = ref(false)

  const hasActive = computed(() => activeCount.value > 0)
  /** 弹窗中最多展示 5 条 */
  const topTasks = computed(() => tasks.value.slice(0, 5))

  /** 简易圆环进度条（基于 CSS conic-gradient） */
  const ringStyle = computed(() => {
    if (!tasks.value.length) return {}
    const total = tasks.value.reduce((acc, t) => acc + t.progress, 0)
    const avg = total / tasks.value.length
    return {
      background: `conic-gradient(var(--el-color-primary) ${avg * 3.6}deg, var(--el-fill-color-light) 0)`
    }
  })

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
    popoverVisible.value = false
    mittBus.emit('openNotice')
  }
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
    max-height: 420px;
  }

  .art-download-indicator__header {
    @apply flex-cb px-3.5 py-2.5 border-b border-[var(--art-card-border)];
  }

  .art-download-indicator__list {
    @apply flex flex-col gap-2.5 px-3.5 py-2.5 overflow-y-auto;
    max-height: 320px;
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

  .art-download-indicator__item.status-success .art-download-indicator__percent {
    color: var(--el-color-success);
  }

  .art-download-indicator__item.status-error .art-download-indicator__percent {
    color: var(--el-color-danger);
  }

  .art-download-indicator__empty {
    @apply flex-cc py-8;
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
