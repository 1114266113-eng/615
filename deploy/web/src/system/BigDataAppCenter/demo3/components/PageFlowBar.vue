<template>
  <!-- 页面流程条：表单页 → 步骤页 × N → 结果页，运行态与配置台共用同一套视觉 -->
  <div class="page-flow-bar" :class="size === 'small' ? 'is-small' : ''">
    <div v-for="(it, i) in items" :key="it.key ?? i" class="pfb-item"
      :class="{ 'is-current': i === active, 'is-done': i < active, 'is-locked': i > reachable }" @click="onClick(i)">
      <span class="pfb-dot">{{ i < active ? '✓' : i + 1 }}</span>
      <div class="pfb-text">
        <div class="pfb-title">{{ it.title }}</div>
        <div class="pfb-page">{{ it.pageLabel }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
const props = defineProps({
  // [{ key, title, pageLabel }]
  items: { type: Array, default: () => [] },
  // 当前项索引；-1 表示此刻不在任何一项（如作业执行过渡态）
  active: { type: Number, default: -1 },
  // 可点击的最大索引
  reachable: { type: Number, default: Number.MAX_SAFE_INTEGER },
  size: { type: String, default: 'default' },
})

const emit = defineEmits(['select'])

const onClick = (i) => {
  if (i > props.reachable) return
  emit('select', i)
}
</script>

<style scoped>
.page-flow-bar { display: flex; align-items: stretch; gap: 6px; overflow-x: auto; padding-bottom: 2px; }

.pfb-item { flex: 1 1 0; min-width: 116px; display: flex; align-items: center; gap: 7px; padding: 7px 9px; border: 1px solid var(--el-border-color-lighter); border-radius: 6px; background: #fafbfc; cursor: pointer; }
.pfb-item.is-locked { cursor: not-allowed; opacity: .55; }
.pfb-item.is-current { border-color: #36B4BD; background: #eaf7f8; }
.pfb-item.is-done { background: #f6fbfb; }

.pfb-dot { flex: 0 0 18px; width: 18px; height: 18px; border-radius: 50%; background: #e4e7ed; color: #909399; font-size: 11px; display: flex; align-items: center; justify-content: center; }
.pfb-item.is-current .pfb-dot { background: #36B4BD; color: #fff; }
.pfb-item.is-done .pfb-dot { background: #67c23a; color: #fff; }

.pfb-text { min-width: 0; }
.pfb-title { font-size: 12px; color: #323251; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.pfb-item.is-current .pfb-title { font-weight: 600; color: #2b9097; }
.pfb-page { margin-top: 1px; font-size: 10.5px; color: #a8abb2; }

/* 配置台右栏窄容器 */
.is-small .pfb-item { min-width: 88px; padding: 5px 7px; gap: 5px; }
.is-small .pfb-dot { flex-basis: 16px; width: 16px; height: 16px; font-size: 10px; }
.is-small .pfb-title { font-size: 11px; }
.is-small .pfb-page { font-size: 10px; }
</style>
