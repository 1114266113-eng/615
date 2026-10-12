<script lang="ts" setup>
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Close, Operation } from "@element-plus/icons-vue";
import "vue3-cron-plus-picker/style.css";
import { Vue3CronPlusPicker } from "vue3-cron-plus-picker";

/** 弹窗显示状态（v-model），用法与页面上的新建 / 编辑弹窗一致 */
const visible = defineModel({ default: false, type: Boolean, required: true });

/** 左侧目录树节点：打开弹窗只需名称与节点类型两项，用于回填任务名称与任务类型 */
interface TaskPropertyNode {
  name?: string;
  /** 节点类型编码（hive / sparksql / pyspark / python / hiveddl / sync / unstructured / shell …） */
  nodeType?: string;
}

const props = withDefaults(
  defineProps<{
    /** 责任人候选：与「新建离线开发节点」弹窗共用同一份数据 */
    ownerOptions?: string[];
  }>(),
  {
    ownerOptions: () => ["张伟", "李娜", "王强", "刘敏"],
  },
);

/** 下拉候选 */
const TASK_TYPES = [
  "SQL 脚本",
  "Shell 脚本",
  "Python 脚本",
  "数据同步",
  "存储过程",
];
const PUBLISH_STATES = ["未发布", "已发布", "已下线"];
const SCHEDULE_CYCLES = ["分钟", "小时", "天", "周", "月"];
const TIMEOUT_UNITS = ["分钟", "小时"];
const RESOURCE_GROUPS = [
  "default_resource_group",
  "offline_high_group",
  "offline_low_group",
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
  taskName: "",
  taskType: "SQL 脚本",
  owner: props.ownerOptions[0],
  publishState: "已发布",
  /** 调度周期：与 cron 表达式配套，前者用于列表展示，后者用于实际调度 */
  schedule: "天",
  cron: "0 0 2 * * ?",
  /** 失败重试次数 */
  retryTimes: 3,
  /** 失败重试间隔（分钟） */
  retryInterval: 5,
  /** 超时时间数值 + 单位 */
  timeout: 60,
  timeoutUnit: "分钟",
  resourceGroup: "default_resource_group",
  /** 上游依赖节点名列表 */
  deps: ["dwd_order_flow", "ods_user_sync"] as string[],
});

/** 上游依赖输入框 */
const depInput = ref("");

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

/* ============================ 上游依赖 ============================ */
const addDep = () => {
  const name = depInput.value.trim();
  if (!name) return;
  if (form.deps.includes(name)) {
    ElMessage.warning("该上游依赖已存在");
    return;
  }
  form.deps = [...form.deps, name];
  depInput.value = "";
};

const removeDep = (name: string) => {
  form.deps = form.deps.filter((item) => item !== name);
};

/* ============================ 打开 / 保存 ============================ */
/** 打开弹窗：带入左侧树节点的名称，并按节点类型预选任务类型 */
const open = (node?: TaskPropertyNode) => {
  form.taskName = node?.name ?? "";
  const taskType = node?.nodeType ? NODE_TYPE_TASK_TYPE[node.nodeType] : "";
  if (taskType) form.taskType = taskType;
  visible.value = true;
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

const handleSave = () => {
  if (!isCronValid()) return;
  visible.value = false;
  ElMessage.success("任务属性已保存");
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

    <ss:HForm :model="form" label-position="top">
      <div class="od-prop-grid">
        <ss:HFormItem label="任务名称">
          <ss:HInput v-model="form.taskName" placeholder="请输入任务名称" />
        </ss:HFormItem>
        <ss:HFormItem label="任务类型">
          <ss:HSelect v-model="form.taskType" style="width: 100%">
            <ss:HOption
              v-for="item in TASK_TYPES"
              :key="item"
              :label="item"
              :value="item"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="责任人">
          <ss:HSelect v-model="form.owner" style="width: 100%">
            <ss:HOption
              v-for="item in props.ownerOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="发布状态">
          <ss:HSelect v-model="form.publishState" style="width: 100%">
            <ss:HOption
              v-for="item in PUBLISH_STATES"
              :key="item"
              :label="item"
              :value="item"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="调度周期">
          <ss:HSelect v-model="form.schedule" style="width: 100%">
            <ss:HOption
              v-for="item in SCHEDULE_CYCLES"
              :key="item"
              :label="item"
              :value="item"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="Cron 表达式">
          <div class="od-cron">
            <el-input
              v-model="form.cron"
              placeholder="请输入正确的cron表达式"
              clearable
            >
              <template #append>
                <el-button @click="openCronDialog">配置cron</el-button>
              </template>
            </el-input>
          </div>
        </ss:HFormItem>

        <div class="od-prop-full">
          <ss:HFormItem label="失败重试">
            <div class="od-inline">
              <span class="od-inline-label">重试</span>
              <ss:HInput
                v-model="form.retryTimes"
                type="number"
                :min="0"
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
        </div>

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
                :key="item"
                :label="item"
                :value="item"
              />
            </ss:HSelect>
          </div>
        </ss:HFormItem>
        <ss:HFormItem label="资源组">
          <ss:HSelect v-model="form.resourceGroup" style="width: 100%">
            <ss:HOption
              v-for="item in RESOURCE_GROUPS"
              :key="item"
              :label="item"
              :value="item"
            />
          </ss:HSelect>
        </ss:HFormItem>

        <div class="od-prop-full">
          <ss:HFormItem label="上游依赖">
            <div class="od-dep-box">
              <span v-for="item in form.deps" :key="item" class="od-dep-tag">
                {{ item }}
                <ss:HIcon class="od-dep-close" :size="12" @click="removeDep(item)">
                  <Close />
                </ss:HIcon>
              </span>
              <input
                v-model="depInput"
                class="od-dep-input"
                placeholder="输入节点名后回车添加"
                @keydown.enter.prevent="addDep"
              />
            </div>
          </ss:HFormItem>
        </div>
      </div>
    </ss:HForm>

    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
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
  width: 120px;
}

.od-inline-unit {
  width: 100px;
}

/* Cron 表达式：输入框 +「配置cron」按钮 */
.od-cron {
  width: 100%;
}

/* 上游依赖：标签 + 输入框 */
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

.od-dep-input {
  flex: 1;
  min-width: 140px;
  padding: 2px 0;
  font-size: 13px;
  color: var(--art-gray-900);
  border: 0;
  outline: none;
}

/* 弹窗内部（header / body / 表单项）的样式统一由 index.vue 中的非 scoped 样式约束：
   弹窗内容经过 teleport，scoped 的 :deep() 选择器无法命中 */
</style>
