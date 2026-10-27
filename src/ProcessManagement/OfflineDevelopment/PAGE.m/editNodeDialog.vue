<script lang="ts" setup>
import { computed, ref, reactive, nextTick } from "vue";
import { ElMessage } from "element-plus";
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
  outputStatement: 0,
  outputTable: "",
  outputEmptyPolicy: "empty" as DevOutputEmptyPolicy,
  outputSchema: "",
});

/** 走 SQL 执行器的节点类型（与后端 DevNodeConstants.SQL_NODE_TYPES 一致）：只有它们支持 engine 输出 */
const SQL_NODE_TYPES = ["hive", "sparksql", "hiveddl"];
/** 数据同步类节点：写哪些表由同步规格的 target.table 决定，不需要再填 output_table */
const SYNC_NODE_TYPES = ["sync", "unstructured"];
/** 脚本类节点：支持 value / inline / file 输出（三期） */
const SCRIPT_NODE_TYPES = ["pyspark", "python", "shell"];

/** 当前编辑节点的类型（由 queryTaskByCatalogId 带出） */
const nodeType = ref("");
const isSqlNode = computed(() => SQL_NODE_TYPES.includes(nodeType.value));
const isSyncNode = computed(() => SYNC_NODE_TYPES.includes(nodeType.value));
const isScriptNode = computed(() => SCRIPT_NODE_TYPES.includes(nodeType.value));

const SQL_PROVIDER_OPTIONS: OptionItem[] = [
  { label: "引擎执行产出 (engine)", value: "engine" },
  { label: "脚本自写临时表 (script - 用 ${out.result.table})", value: "script" },
  { label: "写入业务表 (external)", value: "external" },
  { label: "无输出 (none)", value: "none" },
];

const SCRIPT_PROVIDER_OPTIONS: OptionItem[] = [
  { label: "脚本返回命名标量 (value)", value: "value" },
  { label: "脚本返回 JSON 数组 (inline)", value: "inline" },
  { label: "脚本产出文件 (file)", value: "file" },
  { label: "脚本已写入业务表 (external)", value: "external" },
  { label: "无输出 (none)", value: "none" },
];

const PLAIN_PROVIDER_OPTIONS: OptionItem[] = [
  { label: "写入业务表 (external)", value: "external" },
  { label: "无输出 (none)", value: "none" },
];

/** 按节点类型给出可选产出方（后端会拒绝组合不合法的值，这里先限制可选项） */
const providerOptions = computed<OptionItem[]>(() => {
  if (isSqlNode.value) return SQL_PROVIDER_OPTIONS;
  if (isScriptNode.value) return SCRIPT_PROVIDER_OPTIONS;
  return PLAIN_PROVIDER_OPTIONS;
});

/** 只有非同步节点声明 external 时才需要手填业务表名 */
const outputTableRequired = computed(
  () => form.outputProvider === "external" && !isSyncNode.value,
);

/** 按节点类型纠正产出方：历史数据里所有节点都是 engine，非 SQL 节点要换成可用的值 */
const normalizeProvider = (provider: string, type: string): DevOutputProvider => {
  if (SQL_NODE_TYPES.includes(type)) {
    const allowed = ["engine", "script", "external", "none"];
    return (allowed.includes(provider) ? provider : "engine") as DevOutputProvider;
  }
  if (SCRIPT_NODE_TYPES.includes(type)) {
    const allowed = ["value", "inline", "file", "external", "none"];
    return (allowed.includes(provider) ? provider : "none") as DevOutputProvider;
  }
  // 同步类节点默认 external（执行器会把同步目标表登记为输出），其它未知类型默认 none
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
  form.outputStatement = 0;
  form.outputTable = "";
  form.outputEmptyPolicy = "empty";
  form.outputSchema = "";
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
        form.outputStatement = Number(task.output_statement ?? 0) || 0;
        form.outputTable = String(task.output_table || "");
        form.outputEmptyPolicy = normalizeEmptyPolicy(String(task.output_empty_policy || ""));
        form.outputSchema = String(task.output_schema || "");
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

  // 三期：output_schema 必须是 JSON 数组（后端保存时会再校验一次）
  const schemaText = form.outputSchema.trim();
  if (schemaText) {
    try {
      const parsed = JSON.parse(schemaText);
      if (!Array.isArray(parsed)) {
        ElMessage.error("输出 schema 必须是 JSON 数组，例如 [{\"name\":\"id\",\"type\":\"BIGINT\"}]");
        return;
      }
    } catch {
      ElMessage.error("输出 schema 不是合法 JSON");
      return;
    }
  }

  saving.value = true;
  try {
    if (form.id) {
      await saveDevTask({
        catalog_id: form.id,
        node_name: form.name.trim(),
        output_provider: form.outputProvider,
        // 只有 engine 才有交付形态；其它来源由后端固定为 table / inline
        output_mode: form.outputProvider === "engine" ? form.outputMode : "auto",
        output_statement: form.outputProvider === "engine" ? Number(form.outputStatement) || 0 : 0,
        // 同步节点的业务表来自同步规格的 target.table，这里不填
        output_table: outputTableRequired.value ? form.outputTable.trim() : "",
        output_empty_policy: form.outputEmptyPolicy,
        output_schema: schemaText,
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
          <div v-if="isSyncNode" class="od-dialog-tip">
            同步节点会把同步目标表自动登记为输出
          </div>
          <div v-else-if="isScriptNode" class="od-dialog-tip">
            脚本通过环境变量 DEV_OUTPUT_FILE 写产物：value 写 JSON 对象、inline 写 JSON 数组、file 直接写文件
          </div>
          <div v-else-if="!isSqlNode" class="od-dialog-tip">
            该节点类型仅支持「写入业务表」或「无输出」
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
          v-if="form.outputProvider === 'engine'"
          label="取第几条语句的结果集"
        >
          <el-input-number
            v-model="form.outputStatement"
            :min="0"
            :step="1"
            style="width: 100%"
            placeholder="0 表示最后一条产生结果集的语句"
          />
          <div class="od-dialog-tip">0 = 最后一条产生结果集的语句；N = 第 N 条语句（1 起）</div>
        </ss:HFormItem>

        <ss:HFormItem
          v-if="form.outputProvider === 'script'"
          label="脚本输出表"
        >
          <div class="od-dialog-tip">
            在脚本里用 ${out.result.table} 拿到引擎生成的表名，自行 CTAS / INSERT 写入；表由引擎清理
          </div>
        </ss:HFormItem>

        <ss:HFormItem v-if="form.outputProvider !== 'none'" label="输出 schema（选填）">
          <el-input
            v-model="form.outputSchema"
            type="textarea"
            :rows="3"
            placeholder='[{"name":"id","type":"BIGINT"},{"name":"amount","type":"DECIMAL"}]'
          />
          <div class="od-dialog-tip">声明后运行期会按列名/类型强校验，不一致报 OUTPUT_SCHEMA</div>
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
