<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Close, Operation } from "@element-plus/icons-vue";
import "vue3-cron-plus-picker/style.css";
import { Vue3CronPlusPicker } from "vue3-cron-plus-picker";
import {
  queryCatalogById,
  queryRescatalogDatasets,
  querySubmitRecords,
  queryTaskDeps,
  queryTaskByCatalogId,
  saveDevTask,
  saveDevFlowSchedule,
  type DevOutputProvider,
  type DevOutputMode,
  type DevOutputEmptyPolicy,
  type OptionItem,
} from "./api";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  /** 保存成功后通知父组件刷新目录树与页签 */
  success: [payload: any];
}>();

/** 作业流程节点参数 */
interface TaskPropertyNode {
  catalog_id?: string;
  name?: string;
  nodeType?: string;
}

const props = withDefaults(
  defineProps<{
    /** 责任人候选（value 取 account），由 selectUser.selectUser 带出 */
    ownerOptions?: OptionItem[];
    /** 上游依赖候选（value 取节点/流程ID，保留向后兼容） */
    nodeOptions?: OptionItem[];
    /** 数据集候选（上游依赖下拉项） */
    datasetOptions?: OptionItem[];
  }>(),
  {
    ownerOptions: () => [],
    nodeOptions: () => [],
    datasetOptions: () => [],
  },
);

/** 发布状态：值与 bdst_dev_submit.audit_state 一致（10 未发布 / 20 已发布 / 30 已下线） */
const PUBLISH_STATES: OptionItem[] = [
  { label: "未发布", value: "10" },
  { label: "已发布", value: "20" },
  { label: "已下线", value: "30" },
];

/** 调度周期：值与 bdst_dev_catalog.cycle 一致 */
/** 产出提供方（按节点类型分组）：值与 bdst_dev_task.output_provider 一致 */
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

/** 存储介质：值与 bdst_dev_task.output_mode 一致 */
const OUTPUT_MODE_OPTIONS: OptionItem[] = [
  { label: "自动选择 (auto - 推荐)", value: "auto" },
  { label: "仅内联落库 (inline)", value: "inline" },
  { label: "仅建表物化 (table)", value: "table" },
];

/** 空输出策略：值与 bdst_dev_task.output_empty_policy 一致（后端只认 empty / fail） */
const OUTPUT_EMPTY_POLICY_OPTIONS: OptionItem[] = [
  { label: "产出空结果 (empty - 默认，下游照常执行)", value: "empty" },
  { label: "置为失败 (fail，避免下游拿空数据覆盖目标表)", value: "fail" },
];

const CYCLE_OPTIONS: OptionItem[] = [
  { label: "分钟", value: "minute" },
  { label: "小时", value: "hour" },
  { label: "天", value: "day" },
  { label: "周", value: "week" },
  { label: "月", value: "month" },
];

const form = reactive({
  /** 流程ID：保存时回传后端 */
  catalogId: "",
  taskName: "",
  /** 责任人 account */
  owner: "",
  /** 发布状态（只读展示，实际由审核通过后置 20） */
  publishState: "10",
  /** 调度周期（cycle） */
  cycle: "day",
  cron: "",
  memo: "",
  /** 上游依赖：保存上游流程 / 任务的 catalog_id 或 task_id */
  deps: [] as string[],
  /** 输出契约配置（设计 §2.3.1 & §7.2） */
  outputProvider: "engine" as DevOutputProvider,
  outputMode: "auto" as DevOutputMode,
  outputStatement: 0,
  outputTable: "",
  outputEmptyPolicy: "empty" as DevOutputEmptyPolicy,
  outputSchema: "",
  /** 节点类型（queryTaskByCatalogId 带出，用于判断是否支持 engine 输出） */
  nodeType: "",
  isNode: false,
});

/** 走 SQL 执行器的节点类型（与后端 SQL_NODE_TYPES 一致）：只有它们支持 engine 输出 */
const SQL_NODE_TYPES = ["hive", "sparksql", "hiveddl"];
/** 数据同步类节点：业务表来自同步规格的 target.table，不需要再填 output_table */
const SYNC_NODE_TYPES = ["sync", "unstructured"];
/** 脚本类节点：支持 value / inline / file 输出（三期） */
const SCRIPT_NODE_TYPES = ["pyspark", "python", "shell"];

const isSqlNode = computed(() => SQL_NODE_TYPES.includes(form.nodeType));
const isSyncNode = computed(() => SYNC_NODE_TYPES.includes(form.nodeType));
const isScriptNode = computed(() => SCRIPT_NODE_TYPES.includes(form.nodeType));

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
  return SYNC_NODE_TYPES.includes(type) ? "external" : "none";
};

/** 空输出策略归一：历史值 empty_dataset 视为 empty */
const normalizeEmptyPolicy = (value: string): DevOutputEmptyPolicy =>
  value === "fail" ? "fail" : "empty";

/* ============================ 上游依赖（展示数据集数据） ============================ */
const depSelect = ref("");
const extraDepLabels = ref<Record<string, string>>({});
const datasetLoading = ref(false);
const internalDatasetOptions = ref<OptionItem[]>([]);

/** 加载数据集下拉候选（接口为 odsManage 列表数据接口 Rescatalog.selectRescatalog） */
const loadDatasetOptions = async () => {
  datasetLoading.value = true;
  try {
    internalDatasetOptions.value = await queryRescatalogDatasets();
  } catch {
    internalDatasetOptions.value = [];
  } finally {
    datasetLoading.value = false;
  }
};

/** 上游依赖候选：优先展示数据集数据 */
const depOptions = computed<OptionItem[]>(() => {
  if (props.datasetOptions && props.datasetOptions.length > 0) {
    return props.datasetOptions;
  }
  if (internalDatasetOptions.value.length > 0) {
    return internalDatasetOptions.value;
  }
  return props.nodeOptions.filter((item) => item.value !== form.catalogId);
});

/** 上游依赖标签：按 ID 反查名称，若未在下拉候选中则使用回填时记录的名称 */
const depLabel = (value: string) => {
  const opt = depOptions.value.find((item) => item.value === value);
  if (opt) return opt.label;
  if (extraDepLabels.value[value]) return extraDepLabels.value[value];
  return value;
};

const addDep = () => {
  const value = depSelect.value;
  if (!value) return;
  if (form.deps.includes(value)) {
    ElMessage.warning("该上游依赖已存在");
    depSelect.value = "";
    return;
  }
  form.deps = [...form.deps, value];
  depSelect.value = "";
};

const removeDep = (value: string) => {
  form.deps = form.deps.filter((item) => item !== value);
};

onMounted(() => {
  loadDatasetOptions();
});

/* ============================ Cron 表达式 ============================ */
/** Cron 配置器显示状态（Element Plus 弹窗内置） */
const showCron = ref(false);
/** 传给配置器的表达式：与表单分开保存，取消配置时不改动表单 */
const cronExpression = ref("");

/**
 * 规范化：压缩空白、`?` 转 `*`、去掉第 7 位年份、秒位固定 0。
 * 与平台调度口径一致——后端调度按分钟粒度扫描，秒位非 0 永不触发。
 */
const normalizeCron = (expr: unknown) => {
  const text = String(expr ?? "")
    .trim()
    .replace(/\s+/g, " ");
  if (!text) return "";
  const fields = text.split(" ");
  if (fields.length === 7) fields.pop();
  if (fields.length !== 6) return text;
  fields[0] = "0";
  return fields.map((field) => (field === "?" ? "*" : field)).join(" ");
};

/** 输入框是否已失焦：仅在填写完成后展示格式错误，避免边输入边报错 */
const cronTouched = ref(false);
/** 配置器回填时检测到秒级设置留下的提示，用户继续编辑时清除 */
const cronSecondsNotice = ref("");

/**
 * Cron 即时校验：
 * - error：段数不是「秒 分 时 日 月 周」6 段；
 * - warning：配置了秒级周期（或第 7 位年份），平台调度最小粒度为分钟。
 */
const cronCheck = computed(() => {
  const raw = String(form.cron ?? "")
    .trim()
    .replace(/\s+/g, " ");
  if (!raw) return { valid: true, error: "", warning: "" };
  const parts = raw.split(" ");
  // 第 7 位年份不参与调度，按 6 段校验
  const fields = parts.length === 7 ? parts.slice(0, 6) : parts;
  if (fields.length !== 6) {
    return {
      valid: false,
      error: `cron 表达式需为 6 段「秒 分 时 日 月 周」，当前 ${fields.length} 段`,
      warning: "",
    };
  }
  const warnings: string[] = [];
  if (fields[0] !== "0" && fields[0] !== "?") {
    warnings.push(
      "调度周期最小支持到分钟级，秒级设置不生效（保存时秒位将固定为 0）",
    );
  }
  if (parts.length === 7) warnings.push("年份字段会被忽略");
  return { valid: true, error: "", warning: warnings.join("；") };
});

/** 输入框下方的提示文案与样式 */
const cronTip = computed(() => {
  if (cronCheck.value.error) {
    return cronTouched.value
      ? { type: "danger" as const, text: cronCheck.value.error }
      : { type: "warning" as const, text: "" };
  }
  if (cronCheck.value.warning) {
    return { type: "warning" as const, text: cronCheck.value.warning };
  }
  if (cronSecondsNotice.value) {
    return { type: "warning" as const, text: cronSecondsNotice.value };
  }
  return { type: "warning" as const, text: "" };
});

/** 用户继续编辑时清除配置器留下的秒级提示 */
const handleCronInput = () => {
  cronSecondsNotice.value = "";
};

/** 打开 Cron 配置器：带入当前表达式，便于在已有配置上修改 */
const openCronDialog = () => {
  cronExpression.value = form.cron;
  showCron.value = true;
};

/** 配置器「确定」回调：规范化后回填表单；秒级设置会在输入框下方提示；取消（hide）则保留原值 */
const cronFill = (value: string) => {
  const raw = String(value ?? "").trim().replace(/\s+/g, " ");
  const rawFields = raw.split(" ");
  // 合规表达式才有秒位，5 段等异常表达式不判断，交由输入框校验提示
  const second = rawFields.length >= 6 ? rawFields[0] : "";
  cronSecondsNotice.value =
    second && second !== "0" && second !== "?"
      ? "调度周期最小支持到分钟级，秒级设置已忽略（秒位固定为 0）"
      : "";
  form.cron = normalizeCron(value);
  cronTouched.value = true;
  showCron.value = false;
};

/* ============================ 打开 / 保存 ============================ */
const loading = ref(false);
const saving = ref(false);

/** 打开弹窗：按 catalog_id 拉作业流程配置回填 */
const open = async (node?: TaskPropertyNode) => {
  form.catalogId = node?.catalog_id ?? "";
  form.taskName = node?.name ?? "";
  form.owner = "";
  form.publishState = "10";
  form.cycle = "day";
  form.cron = "";
  form.memo = "";
  form.deps = [];
  depSelect.value = "";
  extraDepLabels.value = {};
  cronTouched.value = false;
  cronSecondsNotice.value = "";
  visible.value = true;
  if (
    internalDatasetOptions.value.length === 0 &&
    (!props.datasetOptions || props.datasetOptions.length === 0)
  ) {
    loadDatasetOptions();
  }
  if (!form.catalogId) return;

  loading.value = true;
  try {
    const list: any = await queryCatalogById(form.catalogId);
    const row = Array.isArray(list) ? list[0] : (list?.data?.[0] ?? list);
    if (row) {
      form.taskName = String(row.node_name ?? form.taskName);
      form.owner = String(row.owner_id ?? "");
      form.cycle = String(row.cycle ?? "day");
      form.cron = String(row.cron ?? "");
      form.memo = String(row.memo ?? "");
    }
    const submits = await querySubmitRecords("flow", form.catalogId);
    const latestSubmit = submits?.[0];
    if (latestSubmit?.audit_state === "20") {
      form.publishState = "20";
    } else {
      form.publishState = "10";
    }

    // 上游依赖回填
    try {
      const deps = await queryTaskDeps(form.catalogId);
      form.deps = (deps ?? [])
        .map((item) => String(item?.up_task_id ?? item?.up_catalog_id ?? ""))
        .filter(Boolean);
      (deps ?? []).forEach((d: any) => {
        const id = String(d?.up_task_id ?? d?.up_catalog_id ?? "");
        const label = String(d?.up_node_name ?? id);
        if (id) extraDepLabels.value[id] = label;
      });
    } catch {
      // 查询依赖失败静默降级
    }
    // 节点输出契约回填
    try {
      const task = await queryTaskByCatalogId(form.catalogId);
      if (task) {
        form.isNode = true;
        form.nodeType = String(task.node_type ?? "");
        form.outputProvider = normalizeProvider(String(task.output_provider || ""), form.nodeType);
        form.outputMode = (task.output_mode || "auto") as DevOutputMode;
        form.outputStatement = Number(task.output_statement ?? 0) || 0;
        form.outputTable = String(task.output_table || "");
        form.outputEmptyPolicy = normalizeEmptyPolicy(String(task.output_empty_policy || ""));
        form.outputSchema = String(task.output_schema || "");
      } else {
        form.isNode = false;
        form.nodeType = "";
      }
    } catch {
      form.isNode = false;
    }
  } catch {
    // 拉取失败：提示由 http 层统一给出，弹窗保留可编辑状态
  } finally {
    loading.value = false;
  }
};

/** 保存前校验：cron 非空时必须是「秒 分 时 日 月 周」6 段，秒级设置按平台粒度固定为 0 */
const isCronValid = () => {
  if (!cronCheck.value.valid) {
    ElMessage.error(`${cronCheck.value.error}，请点击「配置cron」重新配置`);
    return false;
  }
  form.cron = normalizeCron(form.cron);
  return true;
};

/**
 * 保存：流程名称、责任人、描述、调度周期、Cron 表达式、上游依赖一次提交。
 * cron 传空串表示清空调度；
 * 名称（node_name）改了就是改作业流程本身：目录树与流程图同步。
 */
const handleSave = async () => {
  if (!isCronValid()) return;
  if (!form.catalogId) {
    ElMessage.warning("缺少流程ID，无法保存任务属性");
    return;
  }
  const name = String(form.taskName ?? "").trim();
  if (!name) {
    ElMessage.warning("流程名称不能为空");
    return;
  }
  // 三期：output_schema 必须是 JSON 数组
  const schemaText = form.outputSchema.trim();
  if (form.isNode && schemaText) {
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
    const res: any = await saveDevFlowSchedule({
      flow_id: form.catalogId,
      node_name: name,
      owner_id: form.owner,
      memo: form.memo,
      cycle: form.cycle,
      cron: form.cron,
      up_task_ids: form.deps,
    });
    if (form.isNode) {
      await saveDevTask({
        catalog_id: form.catalogId,
        node_name: name,
        owner_id: form.owner,
        memo: form.memo,
        cycle: form.cycle,
        cron: form.cron,
        up_task_ids: form.deps,
        output_provider: form.outputProvider,
        // 只有 engine 才有交付形态；同步节点的业务表来自同步规格，不写 output_table
        output_mode: form.outputProvider === "engine" ? form.outputMode : "auto",
        output_statement: form.outputProvider === "engine" ? Number(form.outputStatement) || 0 : 0,
        output_table: outputTableRequired.value ? form.outputTable : "",
        output_empty_policy: form.outputEmptyPolicy,
        output_schema: schemaText,
      });
    }
    emit("success", res);
    visible.value = false;
    ElMessage.success(res?.msg ?? "任务属性已保存");
  } catch {
    // 校验失败：弹窗保持打开
  } finally {
    saving.value = false;
  }
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="700px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-prop-title">
        <ss:HIcon color="#409eff" :size="18"><Operation /></ss:HIcon>
        任务属性
      </span>
    </template>

    <ss:HForm v-loading="loading" :model="form" label-position="top">
      <div class="od-prop-grid">
        <ss:HFormItem label="流程名称" class="od-prop-full">
          <ss:HInput
            v-model="form.taskName"
            maxlength="200"
            placeholder="作业流程名称（目录树与流程图同步）"
          />
        </ss:HFormItem>
        <ss:HFormItem label="责任人">
          <ss:HSelect
            v-model="form.owner"
            placeholder="请选择责任人"
            clearable
            filterable
            style="width: 100%"
          >
            <ss:HOption
              v-for="item in props.ownerOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="发布状态">
          <ss:HSelect v-model="form.publishState" style="width: 100%" disabled>
            <ss:HOption
              v-for="item in PUBLISH_STATES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="调度周期">
          <ss:HSelect v-model="form.cycle" style="width: 100%">
            <ss:HOption
              v-for="item in CYCLE_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="Cron 表达式">
          <div class="od-cron">
            <el-input
              v-model="form.cron"
              placeholder="留空表示不定时调度（只能手工运行）"
              clearable
              @input="handleCronInput"
              @blur="cronTouched = true"
              @clear="cronTouched = true"
            >
              <template #append>
                <el-button @click="openCronDialog">配置cron</el-button>
              </template>
            </el-input>
            <el-text v-if="cronTip.text" :type="cronTip.type" size="small">
              {{ cronTip.text }}
            </el-text>
          </div>
        </ss:HFormItem>
        <div class="od-prop-full">
          <ss:HFormItem label="上游依赖">
            <div class="od-dep-box">
              <span v-for="item in form.deps" :key="item" class="od-dep-tag">
                {{ depLabel(item) }}
                <ss:HIcon class="od-dep-close" :size="12" @click="removeDep(item)">
                  <Close />
                </ss:HIcon>
              </span>
              <ss:HSelect
                v-model="depSelect"
                placeholder="选择上游依赖数据集"
                clearable
                filterable
                :loading="datasetLoading"
                class="od-dep-select"
                @change="addDep"
              >
                <ss:HOption
                  v-for="item in depOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </ss:HSelect>
            </div>
          </ss:HFormItem>
        </div>
        <div v-if="form.isNode" class="od-prop-full od-prop-divider">
          <span class="od-section-title">输出契约配置</span>
        </div>
        <ss:HFormItem v-if="form.isNode" label="产出提供方">
          <ss:HSelect v-model="form.outputProvider" style="width: 100%">
            <ss:HOption
              v-for="item in providerOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
          <div v-if="isSyncNode" class="od-prop-tip">
            同步节点会把同步目标表自动登记为输出
          </div>
          <div v-else-if="isScriptNode" class="od-prop-tip">
            脚本通过环境变量 DEV_OUTPUT_FILE 写产物：value 写 JSON 对象、inline 写 JSON 数组、file 直接写文件
          </div>
          <div v-else-if="!isSqlNode" class="od-prop-tip">
            该节点类型仅支持「写入业务表」或「无输出」
          </div>
        </ss:HFormItem>
        <ss:HFormItem v-if="form.isNode && form.outputProvider === 'engine'" label="存储介质">
          <ss:HSelect v-model="form.outputMode" style="width: 100%">
            <ss:HOption
              v-for="item in OUTPUT_MODE_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem v-if="form.isNode && form.outputProvider === 'engine'" label="取第几条语句的结果集">
          <el-input-number
            v-model="form.outputStatement"
            :min="0"
            :step="1"
            style="width: 100%"
            placeholder="0 表示最后一条产生结果集的语句"
          />
        </ss:HFormItem>
        <ss:HFormItem v-if="form.isNode && form.outputProvider !== 'none'" label="输出 schema（选填）">
          <el-input
            v-model="form.outputSchema"
            type="textarea"
            :rows="3"
            placeholder='[{"name":"id","type":"BIGINT"},{"name":"amount","type":"DECIMAL"}]'
          />
          <div class="od-prop-tip">声明后运行期按列名/类型强校验，不一致报 OUTPUT_SCHEMA</div>
        </ss:HFormItem>
        <ss:HFormItem v-if="form.isNode && outputTableRequired" label="产出业务表" required>
          <ss:HInput
            v-model="form.outputTable"
            placeholder="请输入脚本写入的业务表名（如 dwd_order_detail）"
            clearable
          />
        </ss:HFormItem>
        <ss:HFormItem v-if="form.isNode && form.outputProvider !== 'none'" label="空输出处理策略">
          <ss:HSelect v-model="form.outputEmptyPolicy" style="width: 100%">
            <ss:HOption
              v-for="item in OUTPUT_EMPTY_POLICY_OPTIONS"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <div class="od-prop-full">
          <ss:HFormItem label="流程描述">
            <ss:HInput
              v-model="form.memo"
              type="textarea"
              :rows="3"
              maxlength="200"
              show-word-limit
              placeholder="选填，最多 200 字"
            />
          </ss:HFormItem>
        </div>
      </div>
    </ss:HForm>

    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton type="primary" :loading="saving" @click="handleSave">
        保存
      </ss:HButton>
    </template>

    <!-- Cron 表达式配置器：产出 Quartz 风格表达式，由 cronFill 统一成 6 段 -->
    <el-dialog v-model="showCron" title="配置Cron表达式" width="700px">
      <Vue3CronPlusPicker
        :expression="cronExpression"
        @fill="cronFill"
        @hide="showCron = false"
      />
    </el-dialog>
  </ss:HDialog>
</template>

<style scoped>
.od-prop-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--art-gray-900);
}

/* 产出提供方下方的说明：非 SQL 节点不支持 engine */
.od-prop-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 18px;
  color: var(--art-gray-700);
}

/* 两列表单 */
.od-prop-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

.od-prop-full {
  grid-column: 1 / -1;
}

/* Cron 表达式：输入框 +「配置cron」按钮 + 下方校验提示 */
.od-cron {
  display: flex;
  flex-direction: column;
  gap: 4px;
  width: 100%;
}

/* 上游依赖：标签 + 选择框 */
.od-dep-box {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  width: 100%;
  min-height: 40px;
  padding: 6px 8px;
  background-color: #fff;
  border: 1px solid #dee2e6;
  border-radius: 6px;
}

.od-dep-box:focus-within {
  border-color: var(--el-color-primary);
}

.od-dep-tag {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 8px;
  font-size: 12px;
  line-height: 18px;
  color: var(--el-color-primary);
  background-color: #eef4ff;
  border-radius: 4px;
}

.od-dep-close {
  cursor: pointer;
}

.od-dep-select {
  flex: 1;
  min-width: 180px;
}
</style>
