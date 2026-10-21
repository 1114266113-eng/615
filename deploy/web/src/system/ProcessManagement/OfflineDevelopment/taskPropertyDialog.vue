<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { Close, Operation } from "@element-plus/icons-vue";
import "vue3-cron-plus-picker/style.css";
import { Vue3CronPlusPicker } from "vue3-cron-plus-picker";
import {
  queryCatalogById,
  queryRescatalogDatasets,
  querySubmitRecords,
  queryTaskDeps,
  saveDevFlowSchedule,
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
});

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
 * 规范化：压缩空白、`?` 转 `*`、去掉第 7 位年份。
 * 秒位按用户配置保留（秒级调度已支持），不再静默改成 0——以前那样会把「每 30 秒」悄悄变成「每分钟」。
 */
const normalizeCron = (expr: unknown) => {
  const text = String(expr ?? "")
    .trim()
    .replace(/\s+/g, " ");
  if (!text) return "";
  const fields = text.split(" ");
  if (fields.length === 7) fields.pop();
  if (fields.length !== 6) return text;
  return fields.map((field) => (field === "?" ? "*" : field)).join(" ");
};

/** 秒位是否非 0（秒级调度）：第一段不是全 0 即视为秒级 */
const isSubMinuteCron = (cron: string) => {
  const fields = cron.trim().split(" ");
  return fields.length === 6 && !/^0+$/.test(fields[0]);
};

/**
 * 估算每天时次数（只认 `* / N` 与 `0 / N` 两种常见写法）：用于保存前的量级提示。
 * 算不出来返回 null（仍会提示秒级，但不给具体数字）。
 */
const estimateDailyRuns = (cron: string): number | null => {
  const step = cron.trim().split(" ")[0]?.match(/^(?:\*|0)\/(\d+)$/);
  if (!step) return null;
  const seconds = Number(step[1]);
  return seconds > 0 ? Math.floor(86400 / seconds) : null;
};

/** 保存前确认：秒级 cron 会产生大量时次，让用户看到量级再决定 */
const confirmSecondLevelSchedule = async (cron: string) => {
  if (!cron || !isSubMinuteCron(cron)) return true;
  const daily = estimateDailyRuns(cron);
  const scale = daily
    ? `约每 ${Math.max(1, Math.floor(86400 / daily))} 秒一次、每天约 ${daily} 个时次`
    : "按 cron 的秒位触发，每天会产生大量时次";
  try {
    await ElMessageBox.confirm(
      `该 cron 的秒位非 0，将按秒级触发（${scale}）。监控页时次会明显增多，确认保存？`,
      "秒级调度确认",
      { type: "warning", confirmButtonText: "确认保存", cancelButtonText: "返回修改" },
    );
    return true;
  } catch {
    return false;
  }
};

/** 打开 Cron 配置器：带入当前表达式，便于在已有配置上修改 */
const openCronDialog = () => {
  cronExpression.value = form.cron;
  showCron.value = true;
};

/** 配置器「确定」回调：规范化后回填表单；取消（hide）则保留原值 */
const cronFill = (value: string) => {
  const normalized = normalizeCron(value);
  if (normalized && normalized !== String(value ?? "").trim()) {
    ElMessage.info("已按平台口径规范化：去除年份字段、`?` 转 `*`（秒位保持不变）");
  }
  form.cron = normalized;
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
  } catch {
    // 拉取失败：提示由 http 层统一给出，弹窗保留可编辑状态
  } finally {
    loading.value = false;
  }
};

/** 保存前校验：cron 非空时必须是「秒 分 时 日 月 周」6 段 */
const isCronValid = () => {
  form.cron = normalizeCron(form.cron);
  if (!form.cron) return true;
  if (form.cron.split(" ").length !== 6) {
    ElMessage.error(
      "cron 表达式需为 6 段「秒 分 时 日 月 周」，请点击「配置cron」重新配置",
    );
    return false;
  }
  return true;
};

/**
 * 保存：流程名称、责任人、描述、调度周期、Cron 表达式、上游依赖一次提交。
 * cron 传空串表示清空调度；
 * 名称（node_name）改了就是改作业流程本身：目录树与流程图同步。
 */
const handleSave = async () => {
  if (!isCronValid()) return;
  if (!(await confirmSecondLevelSchedule(form.cron))) return;
  if (!form.catalogId) {
    ElMessage.warning("缺少流程ID，无法保存任务属性");
    return;
  }
  const name = String(form.taskName ?? "").trim();
  if (!name) {
    ElMessage.warning("流程名称不能为空");
    return;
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
              placeholder="留空表示不定时调度；6 段「秒 分 时 日 月 周」，秒级如 */10 * * * * *"
              clearable
            >
              <template #append>
                <el-button @click="openCronDialog">配置cron</el-button>
              </template>
            </el-input>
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

/* 两列表单 */
.od-prop-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

.od-prop-full {
  grid-column: 1 / -1;
}

/* Cron 表达式：输入框 +「配置cron」按钮 */
.od-cron {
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
