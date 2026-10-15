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
    /** 当前执行时次 ID（run_id） */
    runId?: string;
    /** 节点执行日志：bdst_dev_node_run.log_text，按行展示 */
    logText?: string;
    /** 节点执行结果：bdst_dev_node_run.result_json */
    resultJson?: string;
    /** 执行状态汇总行（状态 / 耗时 / 行数 / 错误码） */
    stateText?: string;
    /** 状态汇总行的语气：成功 / 失败 / 运行中 */
    stateTone?: LogTone;
  }>(),
  {
    title: "执行详情",
    tab: "log",
    collapsed: false,
    nodeName: "",
    hint: "右键点击流程图中的节点，选择「查看执行日志」或「查看执行结果」",
    runId: "",
    logText: "",
    resultJson: "",
    stateText: "",
    stateTone: "warn",
  },
);

const emit = defineEmits<{
  "select-tab": [tab: BottomTab];
  "update:collapsed": [value: boolean];
}>();

/**
 * 执行日志：直接展示 bdst_dev_node_run.log_text（按行拆分），
 * 行内出现 ERROR / WARN 时高亮，最后补一行状态汇总。
 */
const logLines = computed<LogLine[]>(() => {
  if (!props.nodeName) return [];
  const rows = String(props.logText ?? "")
    .split("\n")
    .map((line) => line.trim())
    .filter(Boolean);
  const lines: LogLine[] = rows.map((text) => {
    const upper = text.toUpperCase();
    const tone: LogTone | undefined = upper.includes("ERROR")
      ? "err"
      : upper.includes("WARN")
        ? "warn"
        : undefined;
    return { time: "", level: "", text, tone };
  });
  if (props.stateText) {
    lines.push({
      time: "",
      level: "",
      text: props.stateText,
      tone: props.stateTone,
    });
  }
  return lines;
});

/** 执行结果：bdst_dev_node_run.result_json（是 JSON 就格式化展示） */
const resultText = computed(() => {
  const raw = String(props.resultJson ?? "").trim();
  if (!raw) return "";
  try {
    return JSON.stringify(JSON.parse(raw), null, 2);
  } catch {
    return raw;
  }
});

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
      <div v-else-if="!resultText" class="pm-empty-tip">
        该节点没有执行结果（result_json 为空）
      </div>
      <pre v-else>{{ resultText }}</pre>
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