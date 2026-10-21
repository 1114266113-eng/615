<script lang="ts" setup>
import { computed, reactive, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { Clock } from "@element-plus/icons-vue";
import "vue3-cron-plus-picker/style.css";
import { Vue3CronPlusPicker } from "vue3-cron-plus-picker";
import { saveDevFlowSchedule } from "./api";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  /** 保存成功：父组件据此刷新审核树，把流程标签上的调度文案同步过来 */
  saved: [payload: { flowId: string; cron: string; cycle: string }];
}>();

/** 调度周期：值与 bdst_dev_catalog.cycle / bdst_dev_task.cycle 一致 */
const CYCLE_OPTIONS = [
  { label: "分钟", value: "minute" },
  { label: "小时", value: "hour" },
  { label: "天", value: "day" },
  { label: "周", value: "week" },
  { label: "月", value: "month" },
];

const form = reactive({
  flowId: "",
  flowName: "",
  cycle: "day",
  cron: "",
  /** 流程审核状态：10 待审核 / 20 已通过 / 30 已驳回（流程级调度需通过后才生效） */
  auditState: "",
});
const saving = ref(false);

/** 审核状态文案 */
const AUDIT_TEXT: Record<string, string> = {
  "10": "待审核",
  "20": "已通过",
  "30": "已驳回",
};
const auditLabel = computed(
  () => AUDIT_TEXT[form.auditState] ?? (form.auditState || "无提交记录"),
);
/** 当前调度是否会实际触发：cron 非空 且 流程审核已通过（门禁开启时） */
const activeHint = computed(() => {
  if (!form.cron) return "未配置调度，只能手工运行";
  if (form.auditState === "20") return "审核已通过，将按 cron 自动触发";
  return `审核未通过（${auditLabel.value}），已暂停触发；审核通过后自动生效`;
});

/* ============================ Cron 表达式 ============================ */
/** Cron 配置器显示状态（Element Plus 弹窗内置，与 ss:HDialog 互不影响） */
const showCron = ref(false);
const cronExpression = ref("");

/**
 * 规范化：压缩空白、`?` 转 `*`、去掉第 7 位年份。
 * 秒位按用户配置保留（秒级调度已支持），不再静默改成 0。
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

/** 秒位是否非 0（秒级调度） */
const isSubMinuteCron = (cron: string) => {
  const fields = cron.trim().split(" ");
  return fields.length === 6 && !/^0+$/.test(fields[0]);
};

/** 估算每天时次数（只认 `* / N` 与 `0 / N`），算不出来返回 null */
const estimateDailyRuns = (cron: string): number | null => {
  const step = cron.trim().split(" ")[0]?.match(/^(?:\*|0)\/(\d+)$/);
  if (!step) return null;
  const seconds = Number(step[1]);
  return seconds > 0 ? Math.floor(86400 / seconds) : null;
};

/** 保存前确认：秒级 cron 会产生大量时次 */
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
/** 打开弹窗：带入流程当前的调度配置与审核状态（未配置时 cron 为空、周期默认「天」） */
const open = (flow: {
  flowId?: string;
  flowName?: string;
  cron?: string;
  cycle?: string;
  auditState?: string;
}) => {
  form.flowId = String(flow?.flowId ?? "");
  form.flowName = String(flow?.flowName ?? "");
  form.cron = normalizeCron(flow?.cron ?? "");
  form.cycle = String(flow?.cycle ?? "") || "day";
  form.auditState = String(flow?.auditState ?? "");
  visible.value = true;
};

/** 保存（#流程调度）：cron 传空串 = 清空流程调度 */
const handleSave = async () => {
  form.cron = normalizeCron(form.cron);
  if (form.cron && form.cron.split(" ").length !== 6) {
    ElMessage.error("cron 表达式需为 6 段「秒 分 时 日 月 周」，请点击「配置cron」重新配置");
    return;
  }
  if (!(await confirmSecondLevelSchedule(form.cron))) return;
  saving.value = true;
  try {
    const res: any = await saveDevFlowSchedule({
      flow_id: form.flowId,
      cycle: form.cycle,
      cron: form.cron,
    });
    ElMessage.success(res?.msg ?? "已保存");
    visible.value = false;
    emit("saved", { flowId: form.flowId, cron: form.cron, cycle: form.cycle });
  } catch {
    // 校验失败（cron 非法 / 与节点级调度冲突）：提示由 http 层统一给出，弹窗保持打开
  } finally {
    saving.value = false;
  }
};

/** 清空流程调度：与保存走同一接口，cron 传空串 */
const handleClear = async () => {
  form.cron = "";
  await handleSave();
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="560px"
    :close-on-click-modal="false"
    class="odr-dialog"
  >
    <template #header>
      <span class="odr-schedule-title">
        <ss:HIcon color="#409eff" :size="18"><Clock /></ss:HIcon>
        设置流程定时任务
      </span>
    </template>

    <p class="odr-schedule-flow">
      流程：{{ form.flowName || "-" }}
      <ss:HTag
        size="small"
        :type="form.auditState === '20' ? 'success' : form.auditState === '30' ? 'danger' : 'warning'"
      >
        {{ auditLabel }}
      </ss:HTag>
    </p>
    <p class="odr-schedule-hint">
      流程级调度需<b>审核通过</b>后才生效（以流程级提交最近一次的审核结论为准）；待审核 / 已驳回 / 无提交记录时暂停触发。该门禁可由 <code>dev.flow.flow-schedule-require-audit</code> 关闭（关闭后为「配置即调度」）。一个流程只能有一个调度入口：若流程内已有节点配置了 cron，请先清空节点调度再在此配置。
    </p>
    <p
      class="odr-schedule-status"
      :class="{ 'is-active': form.cron && form.auditState === '20' }"
    >
      {{ activeHint }}
    </p>

    <ss:HForm :model="form" label-position="top">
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
        <div class="odr-schedule-cron">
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
    </ss:HForm>

    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton
        v-if="form.cron"
        type="danger"
        plain
        :loading="saving"
        @click="handleClear"
      >
        清空调度
      </ss:HButton>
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
.odr-schedule-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--art-gray-900);
}

.odr-schedule-flow {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 500;
  color: var(--art-gray-900);
}

.odr-schedule-hint {
  margin: 0 0 16px;
  padding: 8px 12px;
  font-size: 12.5px;
  line-height: 1.7;
  color: #b45309;
  background-color: #fffbeb;
  border: 1px solid #fde68a;
  border-radius: 4px;
}

.odr-schedule-status {
  margin: 0 0 16px;
  font-size: 12.5px;
  color: #b45309;
}

.odr-schedule-status.is-active {
  color: #16a34a;
}

.odr-schedule-cron {
  width: 100%;
}
</style>
