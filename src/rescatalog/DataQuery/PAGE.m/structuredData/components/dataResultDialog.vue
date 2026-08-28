<script lang="ts" setup>
const visible = defineModel<boolean>({
  default: false,
  type: Boolean,
});

const props = defineProps<{
  data?: unknown;
}>();

const displayText = computed(() => {
  if (props.data === undefined) return "暂无数据";
  if (typeof props.data === "string") return props.data;
  if (typeof props.data === "bigint") return props.data.toString();
  if (typeof props.data === "function") return String(props.data);

  try {
    const text = JSON.stringify(props.data, null, 2);
    return text === undefined ? String(props.data) : text;
  } catch {
    return String(props.data);
  }
});

const dataType = computed(() => {
  if (props.data === null) return "null";
  if (Array.isArray(props.data)) return "array";
  return typeof props.data;
});

const handleClose = () => {
  visible.value = false;
};
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="查询结果"
    width="800px"
    top="8vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="result-dialog">
      <div class="result-meta">数据类型：{{ dataType }}</div>
      <pre class="result-content">{{ displayText }}</pre>
    </div>
  </ss:HDialog>
</template>

<style scoped lang="scss">
.result-dialog {
  max-height: 70vh;
  overflow: auto;
}

.result-meta {
  margin-bottom: 8px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.result-content {
  box-sizing: border-box;
  min-height: 180px;
  max-height: 60vh;
  margin: 0;
  padding: 12px;
  overflow: auto;
  border: 1px solid var(--default-border);
  border-radius: 4px;
  background: var(--el-fill-color-light);
  color: var(--el-text-color-primary);
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
</style>
