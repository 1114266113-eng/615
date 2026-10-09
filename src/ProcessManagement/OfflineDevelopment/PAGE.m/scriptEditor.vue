<script lang="ts" setup>
import { computed, nextTick, onMounted, ref } from "vue";
import { ElMessage } from "element-plus";
import hljs from "highlight.js";
import {
  Document,
  InfoFilled,
  MagicStick,
  Promotion,
  RefreshLeft,
  VideoPlay,
} from "@element-plus/icons-vue";

/* ============================ 类型与语言定义 ============================ */
/** 节点类型允许的脚本语言键 */
type ScriptLanguageKey = "sql" | "python" | "shell" | "json" | "text";

/** 语言配置：高亮语法、状态栏文案、文件后缀与增强插件提示 */
interface ScriptLanguage {
  /** highlight.js 语言名 */
  hljs: string;
  /** 状态栏展示的语言名 */
  label: string;
  /** 文件名后缀 */
  ext: string;
  /** 该语言可用的增强插件提示（编辑器底部提示条） */
  plugin: string;
  /** 是否支持结构化格式化 */
  formattable: boolean;
}

const LANGUAGES: Record<ScriptLanguageKey, ScriptLanguage> = {
  sql: {
    hljs: "sql",
    label: "SQL",
    ext: "sql",
    plugin:
      "已启用内置 SQL 高亮；如需语法补全、校验与更完整的格式化，可安装 monaco-editor 插件",
    formattable: true,
  },
  python: {
    hljs: "python",
    label: "Python",
    ext: "py",
    plugin:
      "已启用内置 Python 高亮；如需自动补全与类型检查，可安装 monaco-editor 插件",
    formattable: false,
  },
  shell: {
    hljs: "bash",
    label: "Shell",
    ext: "sh",
    plugin:
      "已启用内置 Shell 高亮；如需 ShellCheck 语法校验，可安装 shellcheck 插件",
    formattable: false,
  },
  json: {
    hljs: "json",
    label: "JSON",
    ext: "json",
    plugin:
      "已启用内置 JSON 高亮与格式化；如需 Schema 校验与补全，可安装 monaco-editor 插件",
    formattable: true,
  },
  text: {
    hljs: "plaintext",
    label: "文本",
    ext: "txt",
    plugin:
      "当前节点类型暂无内置高亮，安装对应语言的语法插件（如 monaco-editor）后可获得完整编辑体验",
    formattable: false,
  },
};

/** 节点类型 → 脚本语言：不同类型节点打开不同语言的编辑框 */
const NODE_TYPE_LANGUAGE: Record<string, ScriptLanguageKey> = {
  hive: "sql",
  sparksql: "sql",
  hiveddl: "sql",
  pyspark: "python",
  python: "python",
  shell: "shell",
  sync: "json",
  unstructured: "json",
};

/* ============================ 组件属性 ============================ */
const content = defineModel<string>();

const props = withDefaults(
  defineProps<{
    /** 节点名称（用于文件名与脚本头部注释） */
    name: string;
    /** 节点类型（决定脚本语言） */
    nodeType?: string;
    /** 责任人（脚本头部注释） */
    owner?: string;
    /** 调度周期说明（脚本头部注释） */
    schedule?: string;
  }>(),
  {
    nodeType: "",
    owner: "张伟",
    schedule: "每天 02:00 执行",
  },
);

const emit = defineEmits<{
  /** 提交脚本（父组件负责提示 / 落库） */
  submit: [value: string];
}>();

/* ============================ 脚本内容 ============================ */
const language = computed<ScriptLanguage>(
  () => LANGUAGES[NODE_TYPE_LANGUAGE[props.nodeType] ?? "text"],
);
/** 节点类型的中文名（脚本头部注释，取 NODE_TYPE_LANGUAGE 无中文，这里直接用入参类型编码） */
const nodeTypeLabel = computed(() => props.nodeType || "通用");

const today = () => {
  const date = new Date();
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
};

/** 脚本头部注释：注释符号按语言区分 */
const buildHeader = () => {
  const marks: Record<string, string> = { sql: "--", python: "#", shell: "#" };
  const mark = marks[language.value.hljs] ?? "#";
  const rows = [
    `节点名称 : ${props.name}`,
    `节点类型 : ${nodeTypeLabel.value}`,
    `调度周期 : ${props.schedule}`,
    `责任人   : ${props.owner}`,
    `更新时间 : ${today()}`,
  ];
  const line = `${mark} ${"=".repeat(60)}`;
  return [line, ...rows.map((row) => `${mark} ${row}`), line].join("\n");
};

/** 各语言的默认脚本模板：新建 / 首次打开节点时使用 */
const buildTemplate = () => {
  const header = buildHeader();
  const name = props.name;
  const script: Record<string, string> = {
    sql: `${header}

INSERT OVERWRITE TABLE dwd.ao_task_di PARTITION (dt = '\${bizdate}')
SELECT
    t.order_id               AS order_id,
    t.user_id                AS user_id,
    t.biz_type               AS biz_type,
    SUM(t.amount)            AS total_amount,
    COUNT(DISTINCT t.sku_id) AS sku_cnt,
    MAX(t.create_time)       AS last_modify_time,
    '\${bizdate}'             AS dt
FROM ods.ao_order t
WHERE t.dt = '\${bizdate}'
  AND t.status IN (1, 2, 3)
GROUP BY
    t.order_id,
    t.user_id,
    t.biz_type
;`,
    python: `${header}

from pyspark.sql import SparkSession, functions as F

spark = (
    SparkSession.builder.appName("${name}")
    .enableHiveSupport()
    .getOrCreate()
)

order_df = spark.table("ods.ao_order").where(F.col("dt") == "\${bizdate}")

result_df = order_df.groupBy("order_id", "user_id", "biz_type").agg(
    F.sum("amount").alias("total_amount"),
    F.countDistinct("sku_id").alias("sku_cnt"),
)

result_df.write.mode("overwrite").insertInto("dwd.ao_task_di")
spark.stop()`,
    shell: `${header}

set -euo pipefail

BIZDATE="\${bizdate:-$(date -d yesterday +%Y%m%d)}"
echo "[INFO] \${name} 开始执行，业务日期：\${BIZDATE}"

hive -e "
INSERT OVERWRITE TABLE adm.ao_task_archive PARTITION (dt = '\${BIZDATE}')
SELECT * FROM dwd.ao_task_di WHERE dt = '\${BIZDATE}';
"

echo "[INFO] \${name} 执行完成"`,
    json: `{
  "name": "${name}",
  "nodeType": "${nodeTypeLabel.value}",
  "source": {
    "type": "hive",
    "table": "ods.ao_order",
    "partition": "dt = '\${bizdate}'"
  },
  "target": {
    "type": "hive",
    "table": "dwd.ao_task_di",
    "writeMode": "overwrite"
  },
  "columnMapping": [
    { "source": "order_id", "target": "order_id", "type": "string" },
    { "source": "amount", "target": "total_amount", "type": "decimal(18,2)" }
  ],
  "concurrency": 4
}`,
    text: `${header}
（当前节点类型暂无内置脚本模板，可直接编辑内容）`,
  };
  return script[language.value.hljs] ?? script.text;
};

/** 节点类型对应的默认脚本模板 */
const template = buildTemplate();
/** 回滚目标：打开节点页签时的脚本内容（重新打开页签时以缓存内容为准） */
const initialCode = ref(content.value || template);
/** 脚本内容：undefined / 空串都视为尚未初始化，由节点类型生成模板
 *  注意：defineModel 的本地值要等父组件回传后才更新，因此这里直接用模板兜底，不依赖读回值 */
if (!content.value) content.value = initialCode.value;
const code = computed({
  get: () => content.value ?? "",
  set: (value: string) => {
    content.value = value;
  },
});

/* ============================ 编辑器：高亮与光标 ============================ */
const inputRef = ref<HTMLTextAreaElement>();
const preRef = ref<HTMLPreElement>();
const gutterRef = ref<HTMLDivElement>();

const escapeHtml = (value: string) =>
  value.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");

/** 语法高亮：highlight.js 会转义 HTML，失败时退化为纯文本 */
const highlighted = computed(() => {
  const source = code.value;
  try {
    return (
      hljs.highlight(source, {
        language: language.value.hljs,
        ignoreIllegals: true,
      }).value + "\n"
    );
  } catch {
    return escapeHtml(source) + "\n";
  }
});

const lineCount = computed(() => code.value.split("\n").length);
const caretLine = ref(1);
const caretColumn = ref(1);

/** 行 / 列：由 textarea 的光标位置换算 */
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

const insertText = (text: string) => {
  const el = inputRef.value;
  if (!el) return;
  const start = el.selectionStart ?? 0;
  const end = el.selectionEnd ?? 0;
  el.setRangeText(text, start, end, "end");
  code.value = el.value;
  updateCaret();
  nextTick(syncScroll);
};

const handleInput = (event: Event) => {
  code.value = (event.target as HTMLTextAreaElement).value;
  updateCaret();
};

/** 编辑快捷键：Tab 缩进、回车保持缩进、Ctrl+S 提交 */
const handleKeydown = (event: KeyboardEvent) => {
  if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "s") {
    event.preventDefault();
    handleSubmit();
    return;
  }
  if (event.key === "Tab") {
    event.preventDefault();
    insertText("  ");
    return;
  }
  if (event.key === "Enter") {
    const el = inputRef.value;
    if (!el) return;
    const index = el.selectionStart ?? 0;
    const lineStart = el.value.lastIndexOf("\n", index - 1) + 1;
    const line = el.value.slice(lineStart, index);
    const indent = (line.match(/^[ \t]*/) ?? [""])[0];
    // 行尾是左括号 / 冒号时多缩进一级
    const extra = /[{:([(]\s*$/.test(line) ? "  " : "";
    event.preventDefault();
    insertText(`\n${indent}${extra}`);
  }
};

/* ============================ 格式化 ============================ */
/** SQL 主子句：格式化时按这些关键字换行 */
const SQL_CLAUSES = [
  "INSERT OVERWRITE TABLE",
  "INSERT INTO TABLE",
  "INSERT INTO",
  "SELECT",
  "FROM",
  "WHERE",
  "GROUP BY",
  "ORDER BY",
  "HAVING",
  "LIMIT",
  "UNION ALL",
  "LEFT JOIN",
  "RIGHT JOIN",
  "INNER JOIN",
  "FULL JOIN",
  "JOIN",
  "ON",
  "VALUES",
];

/**
 * 用占位符屏蔽字符串与注释，避免格式化误伤字面量中的关键字。
 * @returns 与原文等长的掩码字符串，仅保留未加引号 / 非注释的字符
 */
const maskSqlLiterals = (source: string) => {
  const chars = source.split("");
  let i = 0;
  while (i < chars.length) {
    const char = chars[i];
    const next = chars[i + 1];
    if (char === "-" && next === "-") {
      while (i < chars.length && chars[i] !== "\n") chars[i++] = "\u0000";
      continue;
    }
    if (char === "/" && next === "*") {
      chars[i++] = "\u0000";
      chars[i++] = "\u0000";
      while (i < chars.length && !(chars[i] === "*" && chars[i + 1] === "/")) {
        chars[i++] = "\u0000";
      }
      continue;
    }
    if (char === "'" || char === '"' || char === "`") {
      const quote = char;
      chars[i++] = "\u0000";
      while (i < chars.length && chars[i] !== quote) chars[i++] = "\u0000";
      if (i < chars.length) chars[i++] = "\u0000";
      continue;
    }
    i += 1;
  }
  return chars.join("");
};

/** 子句关键字在掩码串中的匹配位置（大小写不敏感、词边界对齐） */
const matchClause = (masked: string, word: string, from: number) => {
  const target = word.toUpperCase();
  const probe = masked.toUpperCase();
  let index = probe.indexOf(target, from);
  while (index >= 0) {
    const before = index === 0 ? " " : probe[index - 1];
    const after = probe[index + target.length] ?? " ";
    if (!/[\w$]/.test(before) && !/[\w$]/.test(after)) {
      return index;
    }
    index = probe.indexOf(target, index + 1);
  }
  return -1;
};

/**
 * SQL 格式化：关键字大写、按主子句换行、SELECT 列表与子句内容缩进。
 * 说明：只处理字符串 / 注释之外的文本，是演示级的轻量格式化。
 */
const formatSql = (source: string) => {
  const masked = maskSqlLiterals(source);
  const breaks = new Set<number>();
  let cursor = 0;
  while (cursor < masked.length) {
    let found = -1;
    let foundLength = 0;
    SQL_CLAUSES.forEach((clause) => {
      const index = matchClause(masked, clause, cursor);
      if (index >= 0 && (found < 0 || index < found)) {
        found = index;
        foundLength = clause.length;
      }
    });
    if (found < 0) break;
    breaks.add(found);
    cursor = found + foundLength;
  }

  const chars = source.split("");
  [...breaks]
    .sort((a, b) => b - a)
    .forEach((index) => {
      // 关键字前换成换行：先吃掉已有空白，避免出现多余空行
      let start = index;
      while (start > 0 && /\s/.test(chars[start - 1])) start -= 1;
      chars.splice(start, index - start, "\n");
    });

  const keywords = SQL_CLAUSES.flatMap((clause) => clause.split(" "));
  return chars
    .join("")
    .split("\n")
    .map((line) => line.replace(/[ \t]+$/, ""))
    .filter((line, index, lines) => line.trim() || lines[index - 1]?.trim())
    .map((line) => {
      const trimmed = line.trim();
      if (!trimmed) return "";
      // 仅大写字符串 / 注释之外的关键字：掩码串与原文一致的片段才参与替换
      const maskedLine = maskSqlLiterals(trimmed);
      const formatted = trimmed.replace(
        /[A-Za-z_][A-Za-z_0-9]*/g,
        (word: string, offset: number) =>
          maskedLine.slice(offset, offset + word.length) === word &&
          keywords.includes(word.toUpperCase())
            ? word.toUpperCase()
            : word,
      );
      // 纯标点（如末尾的 ; ）不缩进；SELECT / INSERT 等子句顶格，其余内容缩进 4 空格
      if (/^[;),]+$/.test(formatted)) return formatted;
      const isClause = SQL_CLAUSES.some((clause) =>
        formatted.toUpperCase().startsWith(clause),
      );
      return isClause ? formatted : `    ${formatted}`;
    })
    .join("\n");
};

/** Python / Shell / 文本：清掉行尾空格与多余空行 */
const formatPlain = (source: string) =>
  `${source
    .replace(/\r\n/g, "\n")
    .split("\n")
    .map((line) => line.replace(/[ \t]+$/, ""))
    .join("\n")
    .replace(/\n{3,}/g, "\n\n")
    .replace(/\n+$/, "")}\n`;

const formatJson = (source: string) => {
  try {
    return `${JSON.stringify(JSON.parse(source), null, 2)}\n`;
  } catch (error) {
    ElMessage.error(
      `JSON 解析失败：${error instanceof Error ? error.message : "格式有误"}`,
    );
    return "";
  }
};

const handleFormat = () => {
  let next = "";
  if (language.value.hljs === "sql") {
    next = formatSql(code.value);
    ElMessage.success("已格式化：子句换行、关键字大写、缩进对齐");
  } else if (language.value.hljs === "json") {
    next = formatJson(code.value);
    if (!next) return;
    ElMessage.success("已格式化：JSON 缩进 2 空格");
  } else {
    next = formatPlain(code.value);
    ElMessage.success("已格式化：清理行尾空格与多余空行");
  }
  code.value = next;
  nextTick(syncScroll);
};

/** 回滚：恢复到打开节点时的脚本内容 */
const handleRollback = () => {
  code.value = initialCode.value;
  nextTick(syncScroll);
  ElMessage.success("已回滚到本次打开的脚本内容");
};

/* ============================ 运行与提交 ============================ */
const running = ref(false);
const logs = ref<string[]>([]);
const formatNow = () => {
  const date = new Date();
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
};

/** 运行：静态演示页不调用调度服务，按脚本行数生成稳定的模拟日志 */
const handleRun = () => {
  if (running.value) return;
  running.value = true;
  const rows = code.value.split("\n").length;
  logs.value = [`[INFO] ${formatNow()} 提交脚本到调度服务（演示环境）`];
  window.setTimeout(() => {
    logs.value = [
      `[INFO] ${formatNow()} 开始执行节点「${props.name}」`,
      `[INFO] 语言：${language.value.label}，脚本 ${rows} 行`,
      `[INFO] 读取上游数据 ${rows * 137} 行`,
      `[INFO] 输出结果 ${rows * 137} 行，耗时 ${(1.6 + rows / 10).toFixed(1)}s`,
      "[INFO] 节点执行成功",
    ];
    running.value = false;
    ElMessage.success("脚本运行成功（演示数据）");
  }, 900);
};

const handleSubmit = () => {
  emit("submit", code.value);
};

onMounted(() => {
  // 首次渲染时 caret 会被模板注入带到文末，这里复位到第一行第一列
  inputRef.value?.setSelectionRange(0, 0);
  updateCaret();
  syncScroll();
});
</script>

<template>
  <div class="se-root">
    <!-- 文件栏：文件名 + 回滚 / 格式化 / 运行 / 提交 -->
    <div class="se-filebar">
      <span class="se-file">
        <ss:HIcon color="#409eff" :size="15"><Document /></ss:HIcon>
        <span class="se-file-name">{{ name }}.{{ language.ext }}</span>
      </span>
      <div class="se-filebar-right">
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
        <ss:HButton size="small" type="primary" @click="handleSubmit">
          <ss:HIcon><Promotion /></ss:HIcon>
          提交
        </ss:HButton>
      </div>
    </div>

    <!-- 代码区：行号 + 高亮层 + 输入层 -->
    <div class="se-code">
      <div class="se-gutter">
        <div ref="gutterRef" class="se-gutter-inner">
          <div
            v-for="line in lineCount"
            :key="line"
            class="se-line-no"
            :class="{ 'is-active': line === caretLine }"
          >
            {{ line }}
          </div>
        </div>
      </div>
      <div class="se-editor">
        <pre ref="preRef" class="se-highlight" aria-hidden="true"><code
          class="hljs"
          v-html="highlighted"
        ></code></pre>
        <textarea
          ref="inputRef"
          class="se-input"
          wrap="off"
          spellcheck="false"
          :value="code"
          @input="handleInput"
          @scroll="syncScroll"
          @click="updateCaret"
          @keyup="updateCaret"
          @keydown="handleKeydown"
        ></textarea>
      </div>
    </div>

    <!-- 运行日志（演示数据） -->
    <div v-if="logs.length" class="se-log">
      <div v-for="(line, index) in logs" :key="index" class="se-log-line">
        {{ line }}
      </div>
    </div>

    <!-- 编辑器插件提示 -->
    <div class="se-plugin">
      <ss:HIcon :size="13"><InfoFilled /></ss:HIcon>
      <span>{{ language.plugin }}</span>
    </div>

    <!-- 状态栏 -->
    <div class="se-statusbar">
      <span>行 {{ caretLine }}, 列 {{ caretColumn }}</span>
      <span class="se-divider">|</span>
      <span>{{ language.label }}</span>
      <span class="se-divider">|</span>
      <span>UTF-8</span>
      <span class="se-resource">资源组: default_resource_group</span>
    </div>
  </div>
</template>

<style scoped>
.se-root {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  background-color: #fff;
}

/* 文件栏 */
.se-filebar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  border-bottom: 1px solid var(--default-border);
}

.se-file {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.se-file-name {
  font-size: 13px;
  font-weight: 500;
  color: var(--art-gray-900);
}

.se-filebar-right {
  display: flex;
  align-items: center;
}

/* 代码区 */
.se-code {
  display: flex;
  flex: 1;
  min-height: 0;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 13px;
  line-height: 22px;
  color: #a6accd;
  background-color: #1e1e1e;
}

.se-gutter {
  flex: 0 0 56px;
  padding: 12px 8px 12px 0;
  overflow: hidden;
  color: #5c6370;
  text-align: right;
  background-color: #1e1e1e;
  border-right: 1px solid #2c313a;
  user-select: none;
}

.se-gutter-inner {
  will-change: transform;
}

.se-line-no {
  height: 22px;
}

.se-line-no.is-active {
  color: #d7dae0;
}

.se-editor {
  position: relative;
  flex: 1;
  min-width: 0;
  overflow: hidden;
}

.se-highlight,
.se-input {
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

.se-highlight {
  overflow: hidden;
  pointer-events: none;
  will-change: transform;
}

.se-highlight code {
  display: block;
  padding: 0;
  font-family: inherit;
}

/* 输入层与高亮层完全重叠，文字透明只保留光标 */
.se-input {
  overflow: auto;
  color: transparent;
  resize: none;
  background-color: transparent;
  caret-color: #d7dae0;
  outline: none;
}

.se-input::selection {
  background-color: rgb(64 158 255 / 35%);
}

/* 运行日志 */
.se-log {
  max-height: 200px;
  padding: 8px 16px;
  overflow-y: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12px;
  line-height: 1.9;
  color: #a6accd;
  background-color: #22262e;
  border-top: 1px solid #2c313a;
}

.se-log-line {
  white-space: pre-wrap;
  word-break: break-all;
}

/* 插件提示与状态栏 */
.se-plugin {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  font-size: 12px;
  color: #909399;
  background-color: #f5f7fa;
  border-top: 1px solid var(--default-border);
}

.se-statusbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 5px 12px;
  font-size: 12px;
  color: #606266;
  background-color: #f5f7fa;
  border-top: 1px solid var(--default-border);
}

.se-divider {
  color: #dcdfe6;
}

.se-resource {
  margin-left: auto;
  color: #909399;
}

/* 深色代码区的语法配色（与项目 one-dark-pro 主题保持一致） */
:deep(.hljs) {
  color: #a6accd;
}

:deep(.hljs-comment),
:deep(.hljs-quote) {
  color: #6f747d;
}

:deep(.hljs-keyword),
:deep(.hljs-doctag),
:deep(.hljs-formula) {
  color: #c792ea;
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

:deep(.hljs-strong) {
  font-weight: 700;
}
</style>
