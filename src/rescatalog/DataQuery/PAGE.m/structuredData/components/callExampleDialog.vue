<script lang="ts" setup>
interface CallExample {
  method?: string;
  body?: Record<string, unknown>;
  url?: string;
}

const props = defineProps({
  data: {
    type: Object as () => CallExample | null,
    default: null,
  },
});

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

// ===== 请求信息 =====
const url = computed(() => props.data?.url ?? "");
const method = computed(() => props.data?.method ?? "");
const bodyText = computed(() => {
  const body = props.data?.body;
  if (!body) return "";
  return JSON.stringify(body, null, 2);
});

const handleClose = () => {
  visible.value = false;
};
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="数据调用示例"
    width="720px"
    top="8vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="example-dialog">
      <!-- 请求信息 -->
      <div class="section">
        <div class="section__title">请求信息</div>
        <div class="section__body">
          <div class="info-row">
            <span class="info-row__label">请求URL:</span>
            <span class="info-row__value info-row__value--url">{{ url }}</span>
          </div>
          <div class="info-row">
            <span class="info-row__label">请求方式:</span>
            <span class="info-row__method">{{ method }}</span>
          </div>
          <div class="info-row">
            <span class="info-row__label">请求体 Body:</span>
            <div class="section__body code-block-box">
              <pre class="code-block">{{ bodyText }}</pre>
            </div>
          </div>
        </div>
      </div>
    </div>
  </ss:HDialog>
</template>

<style lang="scss" scoped>
.example-dialog {
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-height: 70vh;
  overflow: auto;
}

/* ===== 分区卡片 ===== */
.section {
  border: 1px solid #e4e7ed;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  flex-shrink: 0;
}

.section__title {
  padding: 8px 14px;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  background: #f5f7fa;
  border-bottom: 1px solid #e4e7ed;
}

.section__body {
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

/* ===== 请求信息行 ===== */
.info-row {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 4px;
  font-size: 13px;
  line-height: 1.6;
  color: #303133;
}

.info-row__label {
  color: #606266;
  flex-shrink: 0;
  font-weight: 500;
}

.info-row__method {
  font-weight: 600;
  color: #409eff;
  flex-shrink: 0;
}

.info-row__value {
  word-break: break-all;
  color: #303133;
}

.info-row__value--url {
  color: #f56c6c;
  font-family: Consolas, Monaco, "Courier New", monospace;
}

/* ===== 请求体 JSON ===== */
.code-block {
  margin: 0;
  padding: 10px 14px;
  background: #282c34;
  color: #abb2bf;
  border-radius: 4px;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12.5px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 240px;
  overflow: auto;
}

.code-block-box {
  padding: 0 !important;
}
</style>
