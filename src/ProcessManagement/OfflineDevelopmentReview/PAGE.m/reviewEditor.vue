<script lang="ts" setup>
import { computed, nextTick, onMounted, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import hljs from "highlight.js";
import {
  CircleCheck,
  CircleClose,
  Document,
  MagicStick,
  RefreshLeft,
} from "@element-plus/icons-vue";

/* ============================ 类型与语言 ============================ */
/** 节点类型 → 脚本语言 */
const NODE_TYPE_LANGUAGE: Record<string, "sql" | "python" | "shell" | "json"> = {
  hive: "sql",
  sparksql: "sql",
  /** 与 bdst_dev_task.node_type 一致：hiveddl 只写 SQL（hive_ddl 为历史别名，保留兼容） */
  hiveddl: "sql",
  hive_ddl: "sql",
  pyspark: "python",
  python: "python",
  shell: "shell",
  /** 数据同步节点：脚本位置存的是 JSON 规格（unstructured_sync 为历史别名） */
  sync: "json",
  unstructured: "json",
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
  /** 审核状态：10 待审核 / 20 已通过 / 30 已驳回；仅「待审核」才展示通过 / 驳回 */
  auditState?: string;
}>();

const emit = defineEmits<{
  approve: [name: string];
  reject: [name: string];
}>();

const language = computed(
  () => LANGUAGE[NODE_TYPE_LANGUAGE[props.nodeType ?? ""] ?? "sql"],
);

/** 是否可审核：只有「待审核」（10）才展示通过 / 驳回，已通过 / 已驳回后隐藏 */
const canAudit = computed(() => (props.auditState ?? "10") === "10");

/* ============================ 脚本内容 ============================ */
const content = defineModel<string>({ default: "" });

/* ==================== 编辑历史：「回滚」= 撤销一步（等同 Ctrl+Z） ==================== */
/**
 * 本地编辑历史。点「回滚」从历史里回退一格，效果与在编辑器里按 Ctrl+Z 相同。
 *
 * <p>合并口径与浏览器原生撤销栈一致：连续敲键（逐字符输入 / 退格）在
 * {@link HISTORY_MERGE_MS} 窗口内算一步，整块改动（粘贴、换行、Tab 缩进、格式化）
 * 各自单独成一步；所以点一次「回滚」≈ 按一次 Ctrl+Z。
 *
 * <p>起点是打开节点时传进来的那份脚本（优先提交快照、兜底当前任务配置），
 * 最多回退 {@link HISTORY_LIMIT} 步；全部改动只留在本地，不回写后端。
 */
const HISTORY_LIMIT = 200;
/** 连续输入合并成一步的时间窗口（毫秒） */
const HISTORY_MERGE_MS = 600;
/** 可合并进上一步的输入类型（InputEvent.inputType）：逐字符输入、退格删除 */
const MERGEABLE_INPUT_TYPES = ["insertText", "deleteContentBackward"];

/** 历史栈，第 0 格 = 打开节点时的脚本内容 */
const editHistory = ref<string[]>([content.value ?? ""]);
/** 当前内容在 editHistory 里的下标（数值即「已撤销的步数」） */
const editHistoryIndex = ref(0);
/** 上一次记录的时间：用于判断连续输入能否并成一步 */
let lastRecordAt = 0;
/** 上一步是否可与后续输入合并（整块改动之后，下一段输入另起一步） */
let lastStepMergeable = false;

/** 把当前内容追加成新的一步（内容未变化不记录；追加时丢弃已撤销的重做分支） */
const pushHistory = () => {
  if (editHistory.value[editHistoryIndex.value] === (content.value ?? "")) return;
  editHistory.value.splice(editHistoryIndex.value + 1);
  editHistory.value.push(content.value ?? "");
  if (editHistory.value.length > HISTORY_LIMIT) editHistory.value.shift();
  editHistoryIndex.value = editHistory.value.length - 1;
};

/**
 * 记录一次编辑。
 *
 * @param inputType 取自 {@link InputEvent}；整块改动（插入缩进、格式化）传空串，使其单独成一步
 */
const recordEdit = (inputType: string) => {
  const now = Date.now();
  const mergeable =
    editHistoryIndex.value > 0 &&
    lastStepMergeable &&
    MERGEABLE_INPUT_TYPES.includes(inputType) &&
    now - lastRecordAt <= HISTORY_MERGE_MS;
  lastRecordAt = now;
  lastStepMergeable = MERGEABLE_INPUT_TYPES.includes(inputType);
  if (mergeable) {
    // 合并进当前这一步：只覆盖内容、不新增历史
    editHistory.value.splice(editHistoryIndex.value, 1, content.value ?? "");
    return;
  }
  pushHistory();
};

/** 把历史里的当前一格写回编辑器（撤销 / 重做共用），并尽量保住光标位置 */
const applyHistory = () => {
  const el = inputRef.value;
  const target = editHistory.value[editHistoryIndex.value] ?? "";
  const caret = Math.min(el?.selectionStart ?? target.length, target.length);
  content.value = target;
  // 撤销 / 重做后的输入另起一步，不再与上一次输入合并
  lastStepMergeable = false;
  nextTick(() => {
    el?.setSelectionRange(caret, caret);
    updateCaret();
    syncScroll();
  });
};

/**
 * 撤销一步（与编辑器里的 Ctrl+Z 等价）。
 *
 * @returns 是否真的回退了一格（已在历史起点时为 false）
 */
const undo = () => {
  if (editHistoryIndex.value <= 0) return false;
  editHistoryIndex.value -= 1;
  applyHistory();
  return true;
};

/** 重做一步：撤销后又前进一格（Ctrl+Shift+Z / Ctrl+Y），与撤销共用同一套历史 */
const redo = () => {
  if (editHistoryIndex.value >= editHistory.value.length - 1) return false;
  editHistoryIndex.value += 1;
  applyHistory();
  return true;
};

/**
 * 内容被外部改写时，把这份新内容当作新的历史起点。
 *
 * <p>审核页也是「先切内容区、后异步拉快照」（{@code loadNodeScript}），编辑器挂载时
 * 内容往往还是空的；不重建起点的话，第一次「回滚」会把脚本清成空白。
 * 自己记账的改动（输入 / 撤销 / 格式化）已同步写入历史，这里比对到相同内容就跳过。
 */
watch(content, (value) => {
  const next = value ?? "";
  if (next === (editHistory.value[editHistoryIndex.value] ?? "")) return;
  editHistory.value = [next];
  editHistoryIndex.value = 0;
  lastStepMergeable = false;
});

/* ============================ 编辑器 ============================ */
const inputRef = ref<HTMLTextAreaElement>();
const preRef = ref<HTMLPreElement>();
const gutterRef = ref<HTMLDivElement>();

const escapeHtml = (value: string) =>
  value.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

const HLJS_LANG: Record<string, string> = {
  sql: "sql",
  python: "python",
  shell: "bash",
  json: "json",
};

/** 语法高亮：highlight.js 渲染带有语法标记的 HTML，与 scriptEditor 保持一致 */
const highlighted = computed(() => {
  const source = content.value ?? "";
  const langKey = NODE_TYPE_LANGUAGE[props.nodeType ?? ""] ?? "sql";
  const hljsLang = HLJS_LANG[langKey] ?? "sql";
  try {
    return (
      hljs.highlight(source, {
        language: hljsLang,
        ignoreIllegals: true,
      }).value + "\n"
    );
  } catch {
    return escapeHtml(source) + "\n";
  }
});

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

/** 高亮层与行号列跟随 textarea 滚动 */
const syncScroll = () => {
  const el = inputRef.value;
  if (!el) return;
  if (preRef.value) {
    preRef.value.style.transform = `translate(${-el.scrollLeft}px, ${-el.scrollTop}px)`;
  }
  if (gutterRef.value) {
    gutterRef.value.style.transform = `translateY(${-el.scrollTop}px)`;
  }
};

const handleInput = (event: Event) => {
  content.value = (event.target as HTMLTextAreaElement).value;
  recordEdit((event as InputEvent).inputType ?? "");
  updateCaret();
};

/** Tab 缩进 4 个空格；Ctrl+Z / Ctrl+Shift+Z（Ctrl+Y）走本地历史 */
const handleKeydown = (event: KeyboardEvent) => {
  const ctrl = event.ctrlKey || event.metaKey;
  const key = event.key.toLowerCase();
  if (ctrl && key === "z") {
    // 撤销 / 重做统一走本地历史：否则原生撤销栈与「回滚」按钮各记一套，两边会错乱
    event.preventDefault();
    if (event.shiftKey) redo();
    else undo();
    return;
  }
  if (ctrl && key === "y") {
    event.preventDefault();
    redo();
    return;
  }
  if (event.key !== "Tab") return;
  event.preventDefault();
  const el = inputRef.value;
  if (!el) return;
  const start = el.selectionStart ?? 0;
  const end = el.selectionEnd ?? 0;
  el.setRangeText("    ", start, end, "end");
  content.value = el.value;
  recordEdit("");
  updateCaret();
  nextTick(syncScroll);
};

onMounted(() => {
  inputRef.value?.setSelectionRange(0, 0);
  updateCaret();
  syncScroll();
});

/* ============================ 工具栏 ============================ */
/** 回滚：撤销一步（等同于在编辑器里按 Ctrl+Z） */
const handleRollback = () => {
  if (!undo()) {
    ElMessage.info("已回到打开时的脚本内容，没有可撤销的编辑");
    return;
  }
  ElMessage.success("已撤销上一步");
};

/**
 * 格式化：审核视图的本地整理（去行尾空白、压缩多余空行），
 * 只影响当前查看内容，不改动后端脚本。
 */
const handleFormat = () => {
  const raw = content.value ?? "";
  const formatted = raw
    .split("\n")
    .map((line) => line.replace(/[ \t]+$/, ""))
    .join("\n")
    .replace(/\n{3,}/g, "\n\n");
  if (formatted === raw) {
    ElMessage.info("脚本已是整理后的格式");
    return;
  }
  content.value = formatted;
  recordEdit("");
  nextTick(() => {
    updateCaret();
    syncScroll();
  });
  ElMessage.success("已整理脚本格式（仅本地视图）");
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
        <ss:HButton
          size="small"
          title="撤销一步（等同 Ctrl+Z）"
          :disabled="editHistoryIndex <= 0"
          @click="handleRollback"
        >
          <ss:HIcon><RefreshLeft /></ss:HIcon>
          回滚
        </ss:HButton>
        <ss:HButton size="small" @click="handleFormat">
          <ss:HIcon><MagicStick /></ss:HIcon>
          格式化
        </ss:HButton>
        <ss:HButton
          v-if="canAudit"
          size="small"
          type="success"
          @click="emit('approve', name)"
        >
          <ss:HIcon><CircleCheck /></ss:HIcon>
          通过
        </ss:HButton>
        <ss:HButton
          v-if="canAudit"
          size="small"
          type="danger"
          @click="emit('reject', name)"
        >
          <ss:HIcon><CircleClose /></ss:HIcon>
          驳回
        </ss:HButton>
      </div>
    </div>

    <div class="odr-editor-main">
      <div class="odr-editor-gutter">
        <div ref="gutterRef" class="odr-editor-gutter-inner">
          <div
            v-for="line in lineCount"
            :key="line"
            class="odr-line-no"
            :class="{ 'is-active': line === caretLine }"
          >
            {{ line }}
          </div>
        </div>
      </div>
      <div class="odr-editor-code">
        <pre ref="preRef" class="odr-highlight" aria-hidden="true"><code
          class="hljs"
          v-html="highlighted"
        ></code></pre>
        <textarea
          ref="inputRef"
          class="odr-code-input"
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
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 22px;
  background-color: #1e1e1e;
}

.odr-editor-gutter {
  flex: 0 0 52px;
  padding: 12px 8px 12px 0;
  overflow: hidden;
  font-family: inherit;
  font-size: inherit;
  line-height: inherit;
  color: #5c6370;
  text-align: right;
  background-color: #1a1d24;
  border-right: 1px solid #2c313a;
  user-select: none;
}

.odr-editor-gutter-inner {
  will-change: transform;
}

.odr-line-no {
  height: 22px;
}

.odr-line-no.is-active {
  color: #d7dae0;
}

.odr-editor-code {
  position: relative;
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.odr-highlight,
.odr-code-input {
  position: absolute;
  top: 0;
  left: 0;
  box-sizing: border-box;
  width: 100%;
  height: 100%;
  padding: 12px 16px;
  margin: 0;
  font-family: inherit;
  font-size: inherit;
  line-height: inherit;
  white-space: pre;
  tab-size: 4;
  border: 0;
}

.odr-highlight {
  overflow: visible;
  pointer-events: none;
  will-change: transform;
}

.odr-highlight code {
  display: block;
  padding: 0;
  font-family: inherit;
}

.odr-code-input {
  overflow: auto;
  color: transparent;
  resize: none;
  background-color: transparent;
  caret-color: #d7dae0;
  outline: none;
}

.odr-code-input::selection {
  background-color: rgb(64 158 255 / 35%);
}

/* 语法高亮主题配色（one-dark-pro） */
:deep(.hljs) {
  color: #a6accd;
}

:deep(.hljs-comment),
:deep(.hljs-quote) {
  color: #6f747d;
  font-style: italic;
}

:deep(.hljs-keyword),
:deep(.hljs-doctag),
:deep(.hljs-formula) {
  color: #c792ea;
  font-weight: 500;
}

:deep(.hljs-string),
:deep(.hljs-regexp),
:deep(.hljs-meta-string) {
  color: #aed07e;
}

:deep(.hljs-number),
:deep(.hljs-attr),
:deep(.hljs-variable),
:deep(.hljs-template-variable) {
  color: #de7e61;
}

:deep(.hljs-title),
:deep(.hljs-built_in),
:deep(.hljs-class) {
  color: #82aaff;
}

:deep(.hljs-type),
:deep(.hljs-name),
:deep(.hljs-selector-tag),
:deep(.hljs-deletion),
:deep(.hljs-subst) {
  color: #f07178;
}

:deep(.hljs-literal) {
  color: #56b6c2;
}

:deep(.hljs-symbol),
:deep(.hljs-bullet),
:deep(.hljs-link),
:deep(.hljs-meta),
:deep(.hljs-selector-id) {
  color: #61aeee;
}

:deep(.hljs-section),
:deep(.hljs-attribute),
:deep(.hljs-selector-class) {
  color: #aed07e;
}

:deep(.hljs-operator) {
  color: #89ddff;
}

:deep(.hljs-strong) {
  font-weight: 700;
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