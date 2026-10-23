<script lang="ts" setup>
import { computed, ref, reactive, nextTick } from "vue";
import { EditPen } from "@element-plus/icons-vue";
import {
  queryTaskByCatalogId,
  saveDevTask,
  type OptionItem,
  type DevOutputProvider,
  type DevOutputMode,
  type DevOutputEmptyPolicy,
} from "./api";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  success: [payload: { id: string; name: string; alias?: string }];
}>();

const formRef = ref<any>();
const loading = ref(false);
const saving = ref(false);

const form = reactive({
  id: "",
  name: "",
  alias: "",
  outputProvider: "engine" as DevOutputProvider,
  outputMode: "auto" as DevOutputMode,
  outputTable: "",
  outputEmptyPolicy: "empty" as DevOutputEmptyPolicy,
});

/** 走 SQL 执行器的节点类型（与后端 DevNodeConstants.SQL_NODE_TYPES 一致）：只有它们支持 engine 输出 */
const SQL_NODE_TYPES = ["hive", "sparksql", "hiveddl"];
/** 数据同步类节点：写哪些表由同步规格的 target.table 决定，不需要再填 output_table */
const SYNC_NODE_TYPES = ["sync", "unstructured"];

/** 当前编辑节点的类型（由 queryTaskByCatalogId 带出） */
const nodeType = ref("");
const isSqlNode = computed(() => SQL_NODE_TYPES.includes(nodeType.value));
const isSyncNode = computed(() => SYNC_NODE_TYPES.includes(nodeType.value));

const OUTPUT_PROVIDER_OPTIONS: OptionItem[] = [
  { label: "引擎执行产出 (engine)", value: "engine" },
  { label: "写入业务表 (external)", value: "external" },
  { label: "无输出 (none)", value: "none" },
];

/** 非 SQL 节点不提供 engine（后端会拒绝 engine/script），避免存下一个用不了的值 */
const providerOptions = computed<OptionItem[]>(() =>
  isSqlNode.value
    ? OUTPUT_PROVIDER_OPTIONS
    : OUTPUT_PROVIDER_OPTIONS.filter((item) => item.value !== "engine"),
);

/** 只有非同步节点声明 external 时才需要手填业务表名 */
const outputTableRequired = computed(
  () => form.outputProvider === "external" && !isSyncNode.value,
);

/** 按节点类型纠正产出方：历史数据里所有节点都是 engine，非 SQL 节点要换成可用的值 */
const normalizeProvider = (provider: string, type: string): DevOutputProvider => {
  if (SQL_NODE_TYPES.includes(type)) {
    return ({ engine: "engine", external: "external", none: "none" } as any)[provider] ?? "engine";
  }
  if (provider === "external" || provider === "none") {
    return provider as DevOutputProvider;
  }
  // 同步类节点默认 external（执行器会把同步目标表登记为输出），其它脚本类节点默认 none
  return SYNC_NODE_TYPES.includes(type) ? "external" : "none";
};

const OUTPUT_MODE_OPTIONS: OptionItem[] = [
  { label: "自动选择 (auto - 推荐)", value: "auto" },
  { label: "仅内联落库 (inline)", value: "inline" },
  { label: "仅建表物化 (table)", value: "table" },
];

const OUTPUT_EMPTY_POLICY_OPTIONS: OptionItem[] = [
  { label: "产出空结果 (empty - 默认，下游照常执行)", value: "empty" },
  { label: "置为失败 (fail，避免下游拿空数据覆盖目标表)", value: "fail" },
];

const RESERVED_ALIASES = [
  "bizdate",
  "bizDate",
  "run_batch",
  "runBatch",
  "out",
  "up",
  "start",
  "end",
  "this",
  "system",
  "global",
  "env",
];

const validateAliasRule = (_rule: any, value: string, callback: any) => {
  const val = String(value ?? "").trim();
  if (!val) {
    callback();
    return;
  }
  if (!/^[a-zA-Z][a-zA-Z0-9_]{1,31}$/.test(val)) {
    callback(new Error("别名需以字母开头，仅允许字母、数字、下划线，长度 2-32 位"));
    return;
  }
  if (RESERVED_ALIASES.includes(val)) {
    callback(new Error(`别名「${val}」为系统保留字，不可使用`));
    return;
  }
  callback();
};

/** 空输出策略归一：兼容历史值 empty_dataset，其它未知值按 empty */
const normalizeEmptyPolicy = (value: string): DevOutputEmptyPolicy =>
  value === "fail" ? "fail" : "empty";

/** 打开弹窗：带入被双击的节点信息，并回填最新任务属性与输出配置 */
const open = async (node?: { id: string; name: string; alias?: string }) => {
  form.id = node?.id ?? "";
  form.name = node?.name ?? "";
  form.alias = node?.alias ?? "";
  nodeType.value = "";
  form.outputProvider = "engine";
  form.outputMode = "auto";
  form.outputTable = "";
  form.outputEmptyPolicy = "empty";
  visible.value = true;
  await nextTick();
  formRef.value?.clearValidate?.();

  if (form.id) {
    loading.value = true;
    try {
      const task = await queryTaskByCatalogId(form.id);
      if (task) {
        nodeType.value = String(task.node_type ?? "");
        if (!form.alias && task.node_alias) {
          form.alias = String(task.node_alias);
        }
        form.outputProvider = normalizeProvider(String(task.output_provider || ""), nodeType.value);
        form.outputMode = (task.output_mode || "auto") as DevOutputMode;
        form.outputTable = String(task.output_table || "");
        form.outputEmptyPolicy = normalizeEmptyPolicy(String(task.output_empty_policy || ""));
      }
    } catch {
      // ignore
    } finally {
      loading.value = false;
    }
  }
};

/** 确定：校验通过后把新的节点属性持久化，并回传给父组件刷新画布 */
const handleConfirm = async () => {
  try {
    const valid = await formRef.value?.validate?.();
    if (valid === false) return;
  } catch {
    return;
  }

  saving.value = true;
  try {
    if (form.id) {
      await saveDevTask({
        catalog_id: form.id,
        node_name: form.name.trim(),
        output_provider: form.outputProvider,
        // 只有 engine 才有交付形态；external / none 传回默认值，避免把无意义的配置写成 table
        output_mode: form.outputProvider === "engine" ? form.outputMode : "auto",
        // 同步节点的业务表来自同步规格的 target.table，这里不填
        output_table: outputTableRequired.value ? form.outputTable.trim() : "",
        output_empty_policy: form.outputEmptyPolicy,
      });
    }
    emit("success", { id: form.id, name: form.name.trim(), alias: form.alias.trim() });
    visible.value = false;
  } catch {
    // error handled by http
  } finally {
    saving.value = false;
  }
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="520px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-dialog-title">
        <ss:HIcon color="#303133" :size="18"><EditPen /></ss:HIcon>
        编辑节点属性
      </span>
    </template>

    <div v-loading="loading">
      <ss:HForm ref="formRef" :model="form" label-position="top">
        <ss:HFormItem
          label="节点名称"
          prop="name"
          required
          :rules="[{ required: true, message: '请输入节点名称', trigger: 'blur' }]"
        >
          <ss:HInput
            v-model="form.name"
            placeholder="请输入节点名称"
            clearable
          />
        </ss:HFormItem>

        <ss:HFormItem
          label="节点别名 (用于上游引用 ${up.<别名>...})"
          prop="alias"
          :rules="[{ validator: validateAliasRule, trigger: 'blur' }]"
        >
          <ss:HInput
            v-model="form.alias"
            placeholder="如 extract_ods、clean_dwd（留空自动生成）"
            clearable
          />
        </ss:HFormItem>

        <div class="od-dialog-divider">
          <span>输出契约配置</span>
        </div>

        <ss:HFormItem label="产出提供方">
          <ss:HSelect v-model="form.outputProvider" style="width: 100%">
            <ss:HOption
              v-for="item in providerOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
          <div v-if="!isSqlNode" class="od-dialog-tip">
            {{ isSyncNode ? "同步节点会把同步目标表自动登记为输出" : "该节点类型仅支持「写入业务表」或「无输出」" }}
          </div>
        </ss:HFormItem>

        <ss:HFormItem v-if="form.outputProvider === 'engine'" label="存储介质">
          <ss:HSelect v-model="form.outputMode" style="width: 100%">
            <ss:HOption
              v-for="item in OUTPUT_MODE_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>

        <ss:HFormItem
          v-if="outputTableRequired"
          label="产出业务表"
          prop="outputTable"
          required
          :rules="[{ required: true, message: 'external 输出必须输入业务表名', trigger: 'blur' }]"
        >
          <ss:HInput
            v-model="form.outputTable"
            placeholder="请输入脚本写入的业务表名（如 dwd_order_detail）"
            clearable
          />
        </ss:HFormItem>

        <ss:HFormItem v-if="form.outputProvider !== 'none'" label="空输出处理策略">
          <ss:HSelect v-model="form.outputEmptyPolicy" style="width: 100%">
            <ss:HOption
              v-for="item in OUTPUT_EMPTY_POLICY_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
      </ss:HForm>
    </div>

    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton type="primary" :loading="saving" @click="handleConfirm">确定</ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
/* 产出提供方下方的说明：非 SQL 节点不支持 engine */
.od-dialog-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 18px;
  color: var(--art-gray-700);
}

.od-dialog-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--art-gray-900);
}
.od-dialog-divider {
  display: flex;
  align-items: center;
  margin: 16px 0 12px;
  border-top: 1px dashed var(--el-border-color-lighter);
  padding-top: 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--el-text-color-regular);
}
</style>
