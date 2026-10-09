<script lang="ts" setup>
import { computed, nextTick, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import {
  CircleCheck,
  CircleClose,
  Document,
  MagicStick,
  RefreshLeft,
  VideoPlay,
} from "@element-plus/icons-vue";

/* ============================ 类型与语言 ============================ */
/** 节点类型 → 脚本语言 */
const NODE_TYPE_LANGUAGE: Record<string, "sql" | "python" | "shell" | "json"> = {
  hive: "sql",
  sparksql: "sql",
  hive_ddl: "sql",
  pyspark: "python",
  python: "python",
  shell: "shell",
  sync: "json",
  unstructured_sync: "json",
};

/** 语言 → 状态栏文案与文件名后缀 */
const LANGUAGE: Record<string, { label: string; ext: string }> = {
  sql: { label: "SQL", ext: "sql" },
  python: { label: "Python", ext: "py" },
  shell: { label: "Shell", ext: "sh" },
  json: { label: "JSON", ext: "json" },
};

const props = defineProps<{
  /** 节点名称（用于文件名与脚本头部注释） */
  name: string;
  /** 节点类型（决定脚本语言） */
  nodeType?: string;
}>();

const emit = defineEmits<{
  approve: [name: string];
  reject: [name: string];
}>();

const language = computed(
  () => LANGUAGE[NODE_TYPE_LANGUAGE[props.nodeType ?? ""] ?? "sql"],
);

/* ============================ 脚本内容 ============================ */
const content = defineModel<string>({ default: "" });

/** 示例脚本：与设计稿一致的静态演示内容 */
const buildSample = () => {
  const typeLabel = props.nodeType || "hive";
  return [
    "-- =====================================================",
    `-- 节点名称 : ${props.name}`,
    `-- 节点类型 : ${typeLabel}`,
    "-- 调度周期 : 每天 02:00 执行",
    "-- 责任人   : 张伟",
    "-- 更新时间 : 2025-01-20",
    "-- =====================================================",
    "",
    "INSERT OVERWRITE TABLE dwd.ao_task_di PARTITION (dt = '${bizdate}')",
    "SELECT",
    "    t.order_id                 AS order_id,",
    "    t.user_id                  AS user_id,",
    "    t.biz_type                 AS biz_type,",
    "    SUM(t.amount)              AS total_amount,",
    "    COUNT(DISTINCT t.sku_id)   AS sku_cnt,",
    "    MAX(t.create_time)         AS last_modify_time,",
    "    '${bizdate}'               AS dt",
    "FROM ods.ao_order t",
    "WHERE t.dt = '${bizdate}'",
    "  AND t.status IN (1, 2, 3)",
    "GROUP BY",
    "    t.order_id,",
    "    t.user_id,",
    "    t.biz_type",
    ";",
    "",
  ].join("\n");
};

/** 回滚目标：打开节点时的脚本内容 */
const initialCode = ref(content.value || buildSample());
if (!content.value) content.value = initialCode.value;

/* ============================ 编辑器 ============================ */
const inputRef = ref<HTMLTextAreaElement>();
const gutterRef = ref<HTMLDivElement>();

const lineCount = computed(() => (content.value || "").split("\n").length);
const caretLine = ref(1);
const caretColumn = ref(1);

/** 行 / 列：由 textarea 光标位置换算 */
const updateCaret = () => {
  const el = inputRef.value;
  if (!el) return;
  const index = el.selectionStart ?? 0;
  const lineStart = el.value.lastIndexOf("\n", index - 1) + 1;
  caretLine.value = el.value.slice(0, lineStart).split("\n").length;
  caretColumn.value = index - lineStart + 1;
};

/** 行号列跟随 textarea 滚动 */
const syncScroll = () => {
  const el = inputRef.value;
  if (el && gutterRef.value) {
    gutterRef.value.style.transform = `translateY(${-el.scrollTop}px)`;
  }
};

const handleInput = (event: Event) => {
  content.value = (event.target as HTMLTextAreaElement).value;
  updateCaret();
};

/** Tab 缩进 4 个空格 */
const handleKeydown = (event: KeyboardEvent) => {
  if (event.key !== "Tab") return;
  event.preventDefault();
  const el = inputRef.value;
  if (!el) return;
  const start = el.selectionStart ?? 0;
  const end = el.selectionEnd ?? 0;
  el.setRangeText("    ", start, end, "end");
  content.value = el.value;
  updateCaret();
  nextTick(syncScroll);
};

onMounted(() => {
  inputRef.value?.setSelectionRange(0, 0);
  updateCaret();
  syncScroll();
});

/* ============================ 工具栏 ============================ */
const running = ref(false);

/** 回滚：恢复到打开节点时的脚本内容 */
const handleRollback = () => {
  content.value = initialCode.value;
  nextTick(syncScroll);
  ElMessage.success("已回滚到本次打开的脚本内容");
};

const handleFormat = () => {
  ElMessage.success("已格式化（演示数据）");
};

/** 运行：静态演示页不调用调度服务 */
const handleRun = () => {
  if (running.value) return;
  running.value = true;
  window.setTimeout(() => {
    running.value = false;
    ElMessage.success("脚本运行成功（演示数据）");
  }, 900);
};
</script>

<template>
  <div class="odr-editor">
    <div class="odr-editor-topbar">
      <span class="odr-editor-tab">
        <ss:HIcon color="#409eff" :size="15"><Document /></ss:HIcon>
        <span>{{ name }}.{{ language.ext }}</span>
      </span>
      <div class="odr-editor-actions">
        <ss:HButton size="small" @click="handleRollback">
          <ss:HIcon><RefreshLeft /></ss:HIcon>
          回滚
        </ss:HButton>
        <ss:HButton size="small" @click="handleFormat">
          <ss:HIcon><MagicStick /></ss:HIcon>
          格式化
        </ss:HButton>
        <ss:HButton size="small" :loading="running" @click="handleRun">
          <ss:HIcon><VideoPlay /></ss:HIcon>
          运行
        </ss:HButton>
        <ss:HButton size="small" type="success" @click="emit('approve', name)">
          <ss:HIcon><CircleCheck /></ss:HIcon>
          通过
        </ss:HButton>
        <ss:HButton size="small" type="danger" @click="emit('reject', name)">
          <ss:HIcon><CircleClose /></ss:HIcon>
          驳回
        </ss:HButton>
      </div>
    </div>

    <div class="odr-editor-main">
      <div class="odr-editor-gutter">
        <div ref="gutterRef" class="odr-editor-gutter-inner">
          <div v-for="line in lineCount" :key="line" class="odr-line-no">
            {{ line }}
          </div>
        </div>
      </div>
      <textarea
        ref="inputRef"
        class="odr-code-area"
        wrap="off"
        spellcheck="false"
        :value="content"
        @input="handleInput"
        @scroll="syncScroll"
        @click="updateCaret"
        @keyup="updateCaret"
        @keydown="handleKeydown"
      ></textarea>
    </div>

    <div class="odr-editor-status">
      <span>行 {{ caretLine }}，列 {{ caretColumn }}</span>
      <span>{{ language.label }}</span>
      <span>UTF-8</span>
      <span class="odr-editor-resource">资源组：default_resource_group</span>
    </div>
  </div>
</template>

<style scoped>
.odr-editor {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 4px;
}

.odr-editor-topbar {
  display: flex;
  flex: 0 0 48px;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 48px;
  padding: 0 12px;
  background-color: #fafbfc;
  border-bottom: 1px solid var(--default-border);
}

.odr-editor-tab {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 6px 14px;
  font-size: 13px;
  color: #374151;
  white-space: nowrap;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 6px;
}

.odr-editor-actions {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  gap: 8px;
}

.odr-editor-main {
  display: flex;
  flex: 1;
  min-height: 0;
  background-color: #1e222a;
}

.odr-editor-gutter {
  flex: 0 0 52px;
  padding: 10px 8px 10px 0;
  overflow: hidden;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 20px;
  color: #5c6370;
  text-align: right;
  background-color: #1a1d23;
  user-select: none;
}

.odr-editor-gutter-inner {
  will-change: transform;
}

.odr-line-no {
  height: 20px;
}

.odr-code-area {
  flex: 1;
  min-width: 0;
  padding: 10px 14px;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 20px;
  color: #abb2bf;
  white-space: pre;
  background-color: transparent;
  border: 0;
  outline: none;
  resize: none;
}

.odr-editor-status {
  display: flex;
  flex: 0 0 28px;
  align-items: center;
  gap: 18px;
  height: 28px;
  padding: 0 14px;
  font-size: 12px;
  color: #7d8799;
  background-color: #1a1d23;
  border-top: 1px solid #2c313a;
}

.odr-editor-resource {
  margin-left: auto;
}
</style>