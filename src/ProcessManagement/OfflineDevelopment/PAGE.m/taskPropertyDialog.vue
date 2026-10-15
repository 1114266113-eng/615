<script lang="ts" setup>
import { computed, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Close, Operation } from "@element-plus/icons-vue";
import "vue3-cron-plus-picker/style.css";
import { Vue3CronPlusPicker } from "vue3-cron-plus-picker";
import {
  queryConnectOptions,
  queryTaskByCatalogId,
  queryTaskDeps,
  saveDevTask,
  type OptionItem,
} from "./api";

/** 弹窗显示状态（v-model），用法与页面上的新建 / 编辑弹窗一致 */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  /** 保存成功后通知父组件刷新目录树（发布状态 / 责任人可能变化） */
  success: [payload: any];
}>();

/** 左侧目录树节点：打开弹窗至少要带 catalog_id，名称与节点类型用于回填与任务类型预选 */
interface TaskPropertyNode {
  /** 节点ID（bdst_dev_catalog.catalog_id = bdst_dev_task.catalog_id） */
  catalog_id?: string;
  name?: string;
  /** 节点类型编码（hive / sparksql / pyspark / python / hiveddl / sync / unstructured / shell …） */
  nodeType?: string;
}

const props = withDefaults(
  defineProps<{
    /** 责任人候选（value 取 account），由 selectUser.selectUser 带出 */
    ownerOptions?: OptionItem[];
    /** 上游依赖候选（value 取 task_id），由当前流程的节点带出 */
    nodeOptions?: OptionItem[];
  }>(),
  {
    ownerOptions: () => [],
    nodeOptions: () => [],
  },
);

/** 任务类型：只用于展示（真实类型由节点自身的 node_type 决定，这里不回写） */
const TASK_TYPES = [
  "SQL 脚本",
  "Shell 脚本",
  "Python 脚本",
  "数据同步",
  "存储过程",
];

/** 发布状态：值与 bdst_dev_task.release_state 一致（10 未发布 / 20 已发布 / 30 已下线） */
const PUBLISH_STATES: OptionItem[] = [
  { label: "未发布", value: "10" },
  { label: "已发布", value: "20" },
  { label: "已下线", value: "30" },
];

/** 调度周期：值与 bdst_dev_task.cycle 一致 */
const CYCLE_OPTIONS: OptionItem[] = [
  { label: "分钟", value: "minute" },
  { label: "小时", value: "hour" },
  { label: "天", value: "day" },
  { label: "周", value: "week" },
  { label: "月", value: "month" },
];

/** 超时单位：值与 bdst_dev_task.timeout_unit 一致 */
const TIMEOUT_UNITS: OptionItem[] = [
  { label: "分钟", value: "minute" },
  { label: "小时", value: "hour" },
];

/** 节点类型 → 任务类型：与左侧树的 8 种节点类型保持一套口径，打开弹窗时按节点预选 */
const NODE_TYPE_TASK_TYPE: Record<string, string> = {
  hive: "SQL 脚本",
  sparksql: "SQL 脚本",
  hiveddl: "SQL 脚本",
  hive_ddl: "SQL 脚本",
  shell: "Shell 脚本",
  python: "Python 脚本",
  pyspark: "Python 脚本",
  sync: "数据同步",
  unstructured: "数据同步",
  unstructured_sync: "数据同步",
};

const form = reactive({
  /** 节点ID：保存时回传后端 */
  catalogId: "",
  /** 任务ID：仅用于排除自身的上游依赖候选 */
  taskId: "",
  taskName: "",
  taskType: "SQL 脚本",
  /** 责任人 account */
  owner: "",
  /** 发布状态（只读展示，实际由审核通过后置 20） */
  publishState: "10",
  /** 调度周期（cycle） */
  cycle: "day",
  cron: "",
  retryTimes: 0,
  retryInterval: 1,
  timeout: 60,
  timeoutUnit: "minute",
  /** 执行目标库连接ID：空 / default 表示系统主库 */
  targetConnectId: "",
  memo: "",
  /** 上游依赖：值取上游节点的 task_id */
  deps: [] as string[],
});

/* ============================ 目标库 / 上游依赖候选 ============================ */
const connectOptions = ref<OptionItem[]>([]);
const depSelect = ref("");

/** 上游依赖候选：排除自身（后端也会校验不含自身、不成环） */
const depOptions = computed(() =>
  props.nodeOptions.filter((item) => item.value !== form.taskId),
);

/** 上游依赖标签：按 task_id 反查节点名，查不到就显示原ID */
const depLabel = (value: string) =>
  props.nodeOptions.find((item) => item.value === value)?.label ?? value;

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

/** 目标库下拉只在首次打开时拉一次 */
const loadConnectOptions = async () => {
  if (connectOptions.value.length) return;
  try {
    connectOptions.value = await queryConnectOptions();
  } catch {
    connectOptions.value = [];
  }
};

/* ============================ Cron 表达式 ============================ */
/** Cron 配置器显示状态（Element Plus 弹窗内置，与 ss:HDialog 互不影响） */
const showCron = ref(false);
/** 传给配置器的表达式：与表单分开保存，取消配置时不改动表单 */
const cronExpression = ref("");

/**
 * 规范化：压缩空白、`?` 转 `*`、去掉第 7 位年份、秒位固定 0。
 * 与「数据接入配置」的 cron 口径一致——后端调度按分钟粒度扫描，秒位非 0 永不触发。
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

/** 打开 Cron 配置器：带入当前表达式，便于在已有配置上修改 */
const openCronDialog = () => {
  cronExpression.value = form.cron;
  showCron.value = true;
};

/** 配置器「确定」回调：规范化后回填表单；取消（hide）则保留原值 */
const cronFill = (value: string) => {
  const normalized = normalizeCron(value);
  if (normalized && normalized !== String(value ?? "").trim()) {
    ElMessage.info("已按平台调度粒度调整：秒位固定为 0，并去除年份字段");
  }
  form.cron = normalized;
  showCron.value = false;
};

/* ============================ 打开 / 保存 ============================ */
const loading = ref(false);
const saving = ref(false);

/** 打开弹窗：按 catalog_id 拉任务配置回填（脚本本身在脚本编辑器里编辑） */
const open = async (node?: TaskPropertyNode) => {
  form.catalogId = node?.catalog_id ?? "";
  form.taskName = node?.name ?? "";
  const taskType = node?.nodeType ? NODE_TYPE_TASK_TYPE[node.nodeType] : "";
  if (taskType) form.taskType = taskType;
  visible.value = true;
  void loadConnectOptions();
  if (!form.catalogId) return;

  loading.value = true;
  try {
    const task = await queryTaskByCatalogId(form.catalogId);
    if (!task) {
      ElMessage.warning("该节点没有任务配置（目录 / 流程节点没有脚本与调度）");
      return;
    }
    form.taskId = String(task.task_id ?? "");
    form.taskName = String(task.node_name ?? form.taskName);
    form.owner = String(task.owner_id ?? "");
    form.publishState = String(task.release_state ?? "10");
    form.cycle = String(task.cycle ?? "day");
    form.cron = String(task.cron ?? "");
    form.retryTimes = Number(task.retry_times ?? 0);
    form.retryInterval = Number(task.retry_interval ?? 1);
    form.timeout = Number(task.timeout_value ?? 60);
    form.timeoutUnit = String(task.timeout_unit ?? "minute");
    form.targetConnectId = String(task.target_connect_id ?? "");
    form.memo = String(task.memo ?? "");
    // 上游依赖：库里按 up_task_id 存，回填时直接取
    const deps = await queryTaskDeps(form.taskId);
    form.deps = deps
      .map((item) => String(item?.up_task_id ?? ""))
      .filter(Boolean);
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
 * 保存（#12）：名称、责任人、调度、上游依赖一次提交。
 * cron 传空串表示清空调度（后端要求「一个流程只有一个调度入口」，先清旧的再配新的）；
 * 名称（node_name）改了就是改节点本身：后端同一流程内校验重名，改完目录树与流程图上的节点名同步。
 * 发布状态由审核链路维护（本弹窗只读展示），这里不回写。
 */
const handleSave = async () => {
  if (!isCronValid()) return;
  if (!form.catalogId) {
    ElMessage.warning("缺少节点ID，无法保存任务属性");
    return;
  }
  const name = String(form.taskName ?? "").trim();
  if (!name) {
    ElMessage.warning("任务名称不能为空");
    return;
  }
  saving.value = true;
  try {
    const res: any = await saveDevTask({
      catalog_id: form.catalogId,
      node_name: name,
      owner_id: form.owner,
      memo: form.memo,
      cycle: form.cycle,
      cron: form.cron,
      retry_times: Number(form.retryTimes ?? 0),
      retry_interval: Number(form.retryInterval ?? 1),
      timeout_value: Number(form.timeout ?? 60),
      timeout_unit: form.timeoutUnit,
      target_connect_id: form.targetConnectId,
      up_task_ids: form.deps,
    });
    emit("success", res);
    visible.value = false;
    ElMessage.success(res?.msg ?? "任务属性已保存");
  } catch {
    // 校验失败（cron 非法 / 调度入口被其它节点占用 / 依赖成环）：弹窗保持打开
  } finally {
    saving.value = false;
  }
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="780px"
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
        <!-- 任务名称就是节点名称：目录树与流程画布是同一份数据，改完两边同步（画布上的节点文字也会跟着换） -->
        <ss:HFormItem label="任务名称">
          <ss:HInput
            v-model="form.taskName"
            maxlength="200"
            placeholder="节点名称（目录树与流程图同步）"
          />
        </ss:HFormItem>
        <ss:HFormItem label="任务类型">
          <ss:HSelect v-model="form.taskType" style="width: 100%" disabled>
            <ss:HOption
              v-for="item in TASK_TYPES"
              :key="item"
              :label="item"
              :value="item"
            />
          </ss:HSelect>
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
        <ss:HFormItem label="执行目标库">
          <ss:HSelect
            v-model="form.targetConnectId"
            placeholder="留空表示系统主库"
            clearable
            style="width: 100%"
          >
            <ss:HOption
              v-for="item in connectOptions"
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
            >
              <template #append>
                <el-button @click="openCronDialog">配置cron</el-button>
              </template>
            </el-input>
          </div>
        </ss:HFormItem>

        <!-- 失败重试 + 超时时间：同一行内左右各占一列 -->
        <div class="od-prop-full od-prop-row">
          <ss:HFormItem label="失败重试">
            <div class="od-inline">
              <span class="od-inline-label">重试</span>
              <ss:HInput
                v-model="form.retryTimes"
                type="number"
                :min="0"
                :max="10"
                class="od-inline-input"
              />
              <span class="od-inline-label">次</span>
              <span class="od-inline-label">间隔</span>
              <ss:HInput
                v-model="form.retryInterval"
                type="number"
                :min="1"
                class="od-inline-input"
              />
              <span class="od-inline-label">分钟</span>
            </div>
          </ss:HFormItem>

          <ss:HFormItem label="超时时间">
            <div class="od-inline">
              <ss:HInput
                v-model="form.timeout"
                type="number"
                :min="1"
                class="od-inline-input"
              />
              <ss:HSelect v-model="form.timeoutUnit" class="od-inline-unit">
                <ss:HOption
                  v-for="item in TIMEOUT_UNITS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </ss:HSelect>
            </div>
          </ss:HFormItem>
        </div>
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
                placeholder="选择上游节点"
                clearable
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

        <!-- <div class="od-prop-full">
          <ss:HFormItem label="节点描述">
            <ss:HInput
              v-model="form.memo"
              type="textarea"
              :rows="2"
              maxlength="200"
              show-word-limit
              placeholder="选填，最多 200 字"
            />
          </ss:HFormItem>
        </div> -->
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

/* 两列表单：与设计稿的栅格布局一致 */
.od-prop-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

.od-prop-full {
  grid-column: 1 / -1;
}

/* 同一行内左右各占一列（失败重试 + 超时时间） */
.od-prop-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

.od-inline {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.od-inline-label {
  font-size: 13px;
  color: #606266;
}

.od-inline-input {
  width: 100px;
}

.od-inline-unit {
  width: 100px;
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

/* 弹窗内部（header / body / 表单项）的样式统一由 index.vue 中的非 scoped 样式约束：
   弹窗内容经过 teleport，scoped 的 :deep() 选择器无法命中 */
</style>
