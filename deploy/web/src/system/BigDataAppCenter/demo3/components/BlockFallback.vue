<template>
  <div class="block-fallback" :class="`is-${level}`">
    <div class="bf-head">
      <el-icon class="bf-icon"><WarningFilled v-if="level === 'warn'" /><CircleCloseFilled v-else /></el-icon>
      <span class="bf-title">{{ title }}</span>
    </div>
    <div class="bf-body">{{ reason }}</div>
    <div class="bf-fields" v-if="missing.length">
      <span class="bf-fields-label">缺少元数据：</span>
      <el-tag v-for="f in missing" :key="f" size="small" type="warning" effect="plain" class="bf-tag">{{ f }}</el-tag>
    </div>
    <div class="bf-hint" v-if="hint">{{ hint }}</div>
  </div>
</template>

<script setup>
import { WarningFilled, CircleCloseFilled } from '@element-plus/icons-vue'

defineProps({
  title: { type: String, default: '当前不可计算' },
  reason: { type: String, default: '' },
  missing: { type: Array, default: () => [] },
  hint: { type: String, default: '' },
  level: { type: String, default: 'block' },
})
</script>

<style scoped>
.block-fallback {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 14px 16px;
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
  background: #fafbfc;
  min-height: 96px;
  justify-content: center;
}
.block-fallback.is-warn { border-color: #f3d19e; background: #fdf6ec; }
.block-fallback.is-block { border-color: #e4e7ed; background: #fafbfc; }
.bf-head { display: flex; align-items: center; gap: 6px; }
.bf-icon { font-size: 15px; color: #e6a23c; }
.block-fallback.is-block .bf-icon { color: #909399; }
.bf-title { font-size: 13px; font-weight: 600; color: #323251; }
.bf-body { font-size: 12.5px; line-height: 1.6; color: #606266; }
.bf-fields { display: flex; align-items: center; flex-wrap: wrap; gap: 6px; }
.bf-fields-label { font-size: 12px; color: #909399; }
.bf-tag { font-family: inherit; }
.bf-hint { font-size: 11.5px; color: #909399; }
</style>
