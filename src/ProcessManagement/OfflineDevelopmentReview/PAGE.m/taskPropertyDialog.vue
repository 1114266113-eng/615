<script lang="ts" setup>
import { reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Close, Operation } from "@element-plus/icons-vue";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

/** 下拉候选 */
const TASK_TYPES = ["SQL 脚本", "Shell 脚本", "Python 脚本", "数据同步", "存储过程"];
const OWNERS = ["张伟", "李娜", "王强", "刘敏"];
const PUBLISH_STATES = ["未发布", "已发布", "已下线"];
const SCHEDULE_CYCLES = ["分钟", "小时", "天", "周", "月"];
const TIMEOUT_UNITS = ["分钟", "小时"];
const RESOURCE_GROUPS = [
  "default_resource_group",
  "offline_high_group",
  "offline_low_group",
];

const form = reactive({
  taskName: "",
  taskType: "SQL 脚本",
  owner: "张伟",
  publishState: "已发布",
  schedule: "天",
  cron: "0 0 2 * * ?",
  retryTimes: 3,
  retryInterval: 5,
  timeout: 60,
  timeoutUnit: "分钟",
  resourceGroup: "default_resource_group",
  deps: ["dwd_order_flow", "ods_user_sync"] as string[],
});

/** 上游依赖输入框 */
const depInput = ref("");

/** 打开弹窗：带入当前节点的名称 */
const open = (taskName = "") => {
  form.taskName = taskName;
  visible.value = true;
};

/** 添加上游依赖 */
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

/** 移除上游依赖 */
const removeDep = (name: string) => {
  form.deps = form.deps.filter((item) => item !== name);
};

const handleSave = () => {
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
    class="odr-dialog"
  >
    <template #header>
      <span class="odr-dialog-title">
        <ss:HIcon color="#409eff" :size="18"><Operation /></ss:HIcon>
        任务属性
      </span>
    </template>

    <ss:HForm :model="form" label-position="top">
      <div class="odr-prop-grid">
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
        <ss:HFormItem label="提交人">
          <ss:HSelect v-model="form.owner" style="width: 100%">
            <ss:HOption
              v-for="item in OWNERS"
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
          <ss:HInput v-model="form.cron" placeholder="0 0 2 * * ?" />
        </ss:HFormItem>

        <div class="odr-prop-full">
          <ss:HFormItem label="失败重试">
            <div class="odr-inline">
              <span class="odr-inline-label">重试</span>
              <ss:HInput
                v-model="form.retryTimes"
                type="number"
                :min="0"
                class="odr-inline-input"
              />
              <span class="odr-inline-label">次</span>
              <span class="odr-inline-label">间隔</span>
              <ss:HInput
                v-model="form.retryInterval"
                type="number"
                :min="1"
                class="odr-inline-input"
              />
              <span class="odr-inline-label">分钟</span>
            </div>
          </ss:HFormItem>
        </div>

        <ss:HFormItem label="超时时间">
          <div class="odr-inline">
            <ss:HInput
              v-model="form.timeout"
              type="number"
              :min="1"
              class="odr-inline-input"
            />
            <ss:HSelect v-model="form.timeoutUnit" class="odr-inline-unit">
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

        <div class="odr-prop-full">
          <ss:HFormItem label="上游依赖">
            <div class="odr-dep-box">
              <span v-for="item in form.deps" :key="item" class="odr-dep-tag">
                {{ item }}
                <ss:HIcon
                  class="odr-dep-close"
                  :size="12"
                  @click="removeDep(item)"
                >
                  <Close />
                </ss:HIcon>
              </span>
              <input
                v-model="depInput"
                class="odr-dep-input"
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
  </ss:HDialog>
</template>

<style scoped>
.odr-dialog-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--art-gray-900);
}

/* 两列表单：与设计稿的栅格布局一致 */
.odr-prop-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

.odr-prop-full {
  grid-column: 1 / -1;
}

.odr-inline {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.odr-inline-label {
  font-size: 13px;
  color: #606266;
}

.odr-inline-input {
  width: 120px;
}

.odr-inline-unit {
  width: 100px;
}

/* 上游依赖：标签 + 输入框 */
.odr-dep-box {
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

.odr-dep-box:focus-within {
  border-color: var(--el-color-primary);
}

.odr-dep-tag {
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

.odr-dep-close {
  cursor: pointer;
}

.odr-dep-input {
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