<script lang="ts" setup>
interface FieldRule {
  field: string;
  name: string;
  memo: string;
  type: string;
  required: boolean;
}

interface DataPushInfo {
  field_rules?: FieldRule[];
  rescatalog_type?: string;
  push_url?: {
    headers?: Record<string, string>;
    method?: string;
    body_template?: Record<string, unknown>;
    url?: string;
  };
  rescatalog_id?: string;
}

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const pushInfo = ref<DataPushInfo | null>(null);

const setData = (data: DataPushInfo) => {
  pushInfo.value = data;
};

// ===== 请求信息 =====
const url = computed(() => pushInfo.value?.push_url?.url ?? "");
const method = computed(() => pushInfo.value?.push_url?.method ?? "");
const headers = computed(() => {
  const h = pushInfo.value?.push_url?.headers;
  return h ? Object.entries(h) : [];
});
const bodyText = computed(() => {
  const tpl = pushInfo.value?.push_url?.body_template;
  if (!tpl) return "";
  return JSON.stringify(tpl, null, 2);
});

// ===== 参数说明（memo 可能为空字符串，过滤掉） =====
const fieldRules = computed(() => pushInfo.value?.field_rules ?? []);
const paramDescriptions = computed(() =>
  fieldRules.value.filter((f) => f.memo && f.memo.trim() !== ""),
);

const handleClose = () => {
  visible.value = false;
};

defineExpose({
  setData,
});
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="数据推送"
    width="720px"
    top="8vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="push-dialog">
      <!-- 请求信息 -->
      <div class="section">
        <div class="section__title">请求</div>
        <div class="section__body">
          <div class="info-row">
            <span class="info-row__label">URL:</span>
            <span class="info-row__value info-row__value--url">{{ url }}</span>
          </div>
          <div class="info-row">
            <span class="info-row__label">请求方式:</span>
            <span class="info-row__method">{{ method }}</span>
          </div>
          <div v-for="[key, value] in headers" :key="key" class="info-row">
            <span class="info-row__label">请求头 {{ key }}:</span>
            <span class="info-row__value">{{ value }}</span>
          </div>
          <div class="info-row">
            <span class="info-row__label">请求体 body:</span>
          </div>
          <pre class="code-block">{{ bodyText }}</pre>
        </div>
      </div>

      <!-- 参数说明 -->
      <!-- <div v-if="paramDescriptions.length" class="section">
        <div class="section__title">参数说明</div>
        <div class="section__body">
          <div
            v-for="(rule, idx) in paramDescriptions"
            :key="`${rule.field}_${idx}`"
            class="desc-row"
          >
            <span class="desc-row__label">参数说明：</span>
            <span class="desc-row__text">{{ rule.memo }}</span>
          </div>
        </div>
      </div> -->

      <!-- data 中的参数字段 -->
      <div class="section">
        <div class="section__title">data中的参数字段包括：</div>
        <div class="section__body">
          <div class="table-wrapper">
            <ss:HGridPanel
              :data="fieldRules"
              border
              stripe
              size="small"
              style="height: 100%"
            >
              <ss:HGridColumn
                prop="name"
                label="参数名称"
                min-width="120"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="field"
                label="参数标识"
                min-width="130"
                show-overflow-tooltip
              />
              <ss:HGridColumn prop="type" label="类型" width="90" />
              <ss:HGridColumn label="是否必填" width="90">
                <template #default="{ row }">
                  <ss:HTag :type="row.required ? 'danger' : 'info'">
                    {{ row.required ? "必填" : "选填" }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="memo"
                label="参数说明"
                min-width="160"
                show-overflow-tooltip
              />
            </ss:HGridPanel>
          </div>
        </div>
      </div>
    </div>

    <!-- <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
    </template> -->
  </ss:HDialog>
</template>

<style lang="scss" scoped>
.push-dialog {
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
}

.info-row__method {
  font-weight: 600;
  color: #409eff;
  flex-shrink: 0;
}

.info-row__comma {
  flex-shrink: 0;
}

.info-row__value {
  word-break: break-all;
}

.info-row__value--url {
  color: #f56c6c;
  font-family: Consolas, Monaco, "Courier New", monospace;
}

/* ===== 请求体 JSON ===== */
.code-block {
  margin: 4px 0 0;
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

/* ===== 参数说明 ===== */
.desc-row {
  display: flex;
  align-items: baseline;
  gap: 4px;
  font-size: 13px;
  line-height: 1.6;
}

.desc-row__label {
  color: #606266;
  flex-shrink: 0;
}

.desc-row__text {
  color: #303133;
  word-break: break-all;
}

/* ===== 参数字段表格 ===== */
.table-wrapper {
  height: 220px;
}

:deep(.h-vbox-cell) {
  border: 0px;
}
</style>
