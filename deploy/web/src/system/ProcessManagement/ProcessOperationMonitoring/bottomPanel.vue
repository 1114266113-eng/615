<script lang="ts" setup>
import { computed } from "vue";
import { Close, Monitor } from "@element-plus/icons-vue";

/** 底部面板页签：执行日志 / 执行结果 */
type BottomTab = "log" | "result";
/** 日志行的高亮语气：成功 / 警告 / 错误 */
type LogTone = "ok" | "warn" | "err";

/** 日志行：time 与 level 为空时表示状态汇总行 */
interface LogLine {
  time: string;
  level: string;
  text: string;
  tone?: LogTone;
}

const props = withDefaults(
  defineProps<{
    /** 面板标题 */
    title?: string;
    /** 当前页签 */
    tab?: BottomTab;
    /** 是否折叠（折叠后仅保留标题栏） */
    collapsed?: boolean;
    /** 当前查看的节点名称，为空时展示提示文案 */
    nodeName?: string;
    /** 未选中节点时的提示文案 */
    hint?: string;
    /** 当前执行时次 ID，展示在结果 JSON 的 run_id 中 */
    runId?: string;
  }>(),
  {
    title: "执行详情",
    tab: "log",
    collapsed: false,
    nodeName: "",
    hint: "右键点击流程图中的节点，选择「查看执行日志」或「查看执行结果」",
    runId: "",
  },
);

const emit = defineEmits<{
  "select-tab": [tab: BottomTab];
  "update:collapsed": [value: boolean];
}>();

/** 执行日志：静态演示数据，节点名替换首行内容 */
const logLines = computed<LogLine[]>(() => {
  const name = props.nodeName;
  if (!name) return [];
  return [
    {
      time: "2026-09-16 01:00:02",
      level: "INFO",
      text: `[${name}] 开始执行任务，实例ID=inst_8f3a2c`,
    },
    {
      time: "2026-09-16 01:00:03",
      level: "INFO",
      text: "加载配置：cluster=emr-prod, queue=root.offline",
    },
    {
      time: "2026-09-16 01:00:05",
      level: "INFO",
      text: "提交作业到 YARN，applicationId=application_1726xxxx",
    },
    {
      time: "2026-09-16 01:01:12",
      level: "WARN",
      tone: "warn",
      text: "输入分区 dt=20260915 存在延迟数据，继续处理",
    },
    {
      time: "2026-09-16 01:02:40",
      level: "INFO",
      text: "处理记录数: 12,483,921 rows",
    },
    {
      time: "2026-09-16 01:03:01",
      level: "ERROR",
      tone: "err",
      text: "java.sql.SQLException: Could not acquire connection -- 连接池耗尽",
    },
    {
      time: "2026-09-16 01:03:01",
      level: "ERROR",
      tone: "err",
      text: "任务执行失败，耗时 181s",
    },
    { time: "", level: "", tone: "ok", text: "执行状态: FAILED" },
  ];
});

/** 执行结果：静态演示数据 */
const resultJson = computed(() =>
  JSON.stringify(
    {
      node: props.nodeName,
      run_id: props.runId,
      start_time: "2026-09-16 01:00:02",
      end_time: "2026-09-16 01:03:01",
      duration_sec: 181,
      status: "FAILED",
      input_rows: 12483921,
      output_rows: 0,
      error_code: "CONN_POOL_EXHAUSTED",
      error_msg: "Could not acquire connection from pool",
      retryable: true,
      metrics: {
        shuffle_read_mb: 4820,
        shuffle_write_mb: 3105,
        gc_time_ms: 8420,
      },
    },
    null,
    2,
  ),
);

const toneClass = (tone?: LogTone) =>
  tone === "err"
    ? "pm-log-err"
    : tone === "warn"
      ? "pm-log-warn"
      : tone === "ok"
        ? "pm-log-ok"
        : "";
</script>

<template>
  <section class="pm-bottom-panel" :class="{ 'is-collapsed': collapsed }">
    <div class="pm-bottom-head">
      <div class="pm-bottom-head-left">
        <ss:HIcon color="#6b7280" :size="14"><Monitor /></ss:HIcon>
        <span class="pm-bottom-title">{{ title }}</span>
        <div class="pm-bottom-tabs">
          <div
            class="pm-bottom-tab"
            :class="{ 'is-active': tab === 'log' }"
            @click="emit('select-tab', 'log')"
          >
            执行日志
          </div>
          <div
            class="pm-bottom-tab"
            :class="{ 'is-active': tab === 'result' }"
            @click="emit('select-tab', 'result')"
          >
            执行结果
          </div>
        </div>
      </div>
      <ss:HIcon
        class="pm-bottom-close"
        :size="14"
        @click="emit('update:collapsed', true)"
      >
        <Close />
      </ss:HIcon>
    </div>

    <div v-show="!collapsed" class="pm-bottom-body">
      <div v-if="!nodeName" class="pm-empty-tip">{{ hint }}</div>
      <template v-else-if="tab === 'log'">
        <div v-for="(line, index) in logLines" :key="index" class="pm-log-line">
          <span v-if="line.time" class="pm-log-time">[{{ line.time }}]</span>
          <span v-if="line.level" :class="toneClass(line.tone)">
            {{ ` ${line.level}  ` }}
          </span>
          <span :class="line.tone === 'ok' ? 'pm-log-ok' : ''">
            {{ line.text }}
          </span>
        </div>
      </template>
      <pre v-else>{{ resultJson }}</pre>
    </div>
  </section>
</template>

<style scoped>
.pm-bottom-panel {
  display: flex;
  flex: 0 0 240px;
  flex-direction: column;
  height: 240px;
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 4px;
  transition: flex-basis 0.2s;
}

.pm-bottom-panel.is-collapsed {
  flex-basis: 34px;
  height: 34px;
}

.pm-bottom-head {
  display: flex;
  flex: 0 0 34px;
  align-items: center;
  justify-content: space-between;
  height: 34px;
  padding: 0 12px;
  font-size: 13px;
  font-weight: 600;
  color: var(--art-gray-900);
  background-color: #fafbfc;
  border-bottom: 1px solid var(--default-border);
}

.pm-bottom-head-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.pm-bottom-title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pm-bottom-tabs {
  display: flex;
  gap: 4px;
  font-weight: 400;
}

.pm-bottom-tab {
  padding: 3px 12px;
  font-size: 12px;
  color: #6b7280;
  cursor: pointer;
  border-radius: 5px;
}

.pm-bottom-tab.is-active {
  font-weight: 600;
  color: #2563eb;
  background-color: #eef4ff;
}

.pm-bottom-close {
  cursor: pointer;
  color: #9ca3af;
}

.pm-bottom-close:hover {
  color: #dc2626;
}

.pm-bottom-body {
  flex: 1;
  min-height: 0;
  padding: 10px 14px;
  overflow: auto;
  font-family: "JetBrains Mono", Consolas, Monaco, "Courier New", monospace;
  font-size: 12.5px;
  line-height: 18px;
  color: #24292e;
  background-color: #fafbfc;
}

.pm-log-line {
  white-space: pre-wrap;
  word-break: break-all;
}

.pm-log-time {
  color: #9ca3af;
}

.pm-log-ok {
  color: #16a34a;
}

.pm-log-err {
  color: #dc2626;
}

.pm-log-warn {
  color: #d97706;
}

.pm-bottom-body pre {
  margin: 0;
  font-family: inherit;
  white-space: pre-wrap;
}

.pm-empty-tip {
  font-family: -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif;
  font-size: 13px;
  color: #9ca3af;
}
</style>