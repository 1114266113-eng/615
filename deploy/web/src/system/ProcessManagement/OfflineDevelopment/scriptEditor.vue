<script lang="ts" setup>
import { computed, nextTick, onMounted, ref, watch } from "vue";
import { ElMessage } from "element-plus";
import hljs from "highlight.js";
import {
  Close,
  Document,
  Download,
  InfoFilled,
  MagicStick,
  Promotion,
  RefreshLeft,
  VideoPlay,
  Coin,
  CopyDocument,
  Refresh,
} from "@element-plus/icons-vue";
import * as XLSX from "xlsx";
import { queryLatestNodeOutput, type DevNodeOutputItem } from "./api";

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

/**
 * 当前节点选择的「执行库」（`bdst_dev_task.target_connect_id`）。
 * 由父组件用 `:database` + `@update:database` 受控绑定：改库与改脚本都按页签缓存，
 * 保存脚本时一起提交（hiveddl 必须先选库，后端同样强制）。
 * 库里没配执行库时，父组件默认选中数据连接列表的第一条（本组件只负责展示与选择）。
 */
const database = defineModel<string>("database", { default: "" });

const props = withDefaults(
  defineProps<{
    /** 节点名称（用于文件名与脚本头部注释） */
    name: string;
    /** 节点类型（决定脚本语言） */
    nodeType?: string;
    /** 执行库候选项（value 取 connect_id，DbConnect.selectConnect 带出） */
    databaseOptions?: { label: string; value: string }[];
    /** 责任人（脚本头部注释） */
    owner?: string;
    /** 调度周期说明（脚本头部注释） */
    schedule?: string;
    /** 所属流程是否正在运行（DevFlowRun 提交 + #14 轮询期间为 true） */
    running?: boolean;
    /** 本节点的运行结果（父组件轮询 FlowMonitor.selectNodeRunByFlowRun 或试跑得到） */
    runResult?: { status?: string; logs?: string[]; resultData?: any } | null;
    /** 当前节点ID */
    nodeId?: string;
    /** 直接上游节点列表（含 id, name, alias, nodeType） */
    upstreamNodes?: { id: string; name: string; alias?: string; nodeType?: string }[];
  }>(),
  {
    nodeType: "",
    databaseOptions: () => [],
    owner: "张伟",
    schedule: "每天 02:00 执行",
    running: false,
    runResult: null,
    nodeId: "",
    upstreamNodes: () => [],
  },
);

const emit = defineEmits<{
  /** 提交脚本（父组件负责提示 / 落库） */
  submit: [value: string];
  /** 运行：由父组件执行当前节点脚本（单节点试跑，不影响同流程其它节点） */
  run: [options?: { useLastOutput?: boolean }];
}>();

/* ============================ 脚本内容 ============================ */
const language = computed<ScriptLanguage>(
  () => LANGUAGES[NODE_TYPE_LANGUAGE[props.nodeType] ?? "text"],
);

/** SQL 类节点（执行脚本时要发往目标库）：只有这些类型展示「执行库」选择 */
const SQL_NODE_TYPES = ["hive", "sparksql", "hiveddl"];

/** 是否展示执行库选择：SQL 类节点（hive / sparksql / hiveddl） */
const showDatabase = computed(() => SQL_NODE_TYPES.includes(String(props.nodeType ?? "")));

/**
 * 执行库是否必选：只有 hiveddl 强制（没库就不知道往哪儿建表）；
 * hive / sparksql 留空按「系统主库」执行（与后端 DevTargetResolver 的回落口径一致）。
 */
const databaseRequired = computed(() => props.nodeType === "hiveddl");

/** 底部提示：hiveddl 额外说明「只能写 SQL」的约束 */
const editorHint = computed(() =>
  props.nodeType === "hiveddl"
    ? "HiveDDL 节点只允许写 SQL 语句（建表 / 改表 / 删表等），并需在选择执行库后保存；执行时按「;」拆成多条语句逐条发往该库"
    : language.value.plugin,
);
const code = computed({
  get: () => content.value ?? "",
  set: (value: string) => {
    content.value = value;
  },
});

/* ==================== 编辑历史：「回滚」= 撤销一步（等同 Ctrl+Z） ==================== */
/**
 * 本地编辑历史。点「回滚」从历史里回退一格，效果与在编辑器里按 Ctrl+Z 相同。
 *
 * <p>合并口径与浏览器原生撤销栈一致：连续敲键（逐字符输入 / 退格）在
 * {@link HISTORY_MERGE_MS} 窗口内算一步，整块改动（粘贴、换行、Tab 缩进、格式化）
 * 各自单独成一步；所以点一次「回滚」≈ 按一次 Ctrl+Z。
 *
 * <p>起点是「打开节点页签时的那份内容」，最多回退 {@link HISTORY_LIMIT} 步。
 * 页签在父组件里带 `:key`，切走再切回会重建组件、历史从当前缓存内容重新开始记录。
 */
const HISTORY_LIMIT = 200;
/** 连续输入合并成一步的时间窗口（毫秒） */
const HISTORY_MERGE_MS = 600;
/** 可合并进上一步的输入类型（InputEvent.inputType）：逐字符输入、退格删除 */
const MERGEABLE_INPUT_TYPES = ["insertText", "deleteContentBackward"];

/** 历史栈，第 0 格 = 打开节点页签时的脚本内容 */
const editHistory = ref<string[]>([content.value ?? ""]);
/** 当前内容在 editHistory 里的下标（数值即「已撤销的步数」） */
const editHistoryIndex = ref(0);
/** 上一次记录的时间：用于判断连续输入能否并成一步 */
let lastRecordAt = 0;
/** 上一步是否可与后续输入合并（整块改动之后，下一段输入另起一步） */
let lastStepMergeable = false;

/**
 * 把内容追加成新的一步（内容未变化不记录；追加时丢弃已撤销的重做分支）。
 *
 * @param value 编辑后的新内容。必须由调用方传入：父组件以
 *   {@code :model-value + @update:model-value} 受控绑定，子组件 set 之后要等父组件
 *   把新值回传才会更新内部值，此刻直接读 {@link code} 拿到的还是旧值，会被误判成
 *   「内容未变化」而漏记一步。
 */
const pushHistory = (value: string) => {
  if (editHistory.value[editHistoryIndex.value] === value) return;
  editHistory.value.splice(editHistoryIndex.value + 1);
  editHistory.value.push(value);
  if (editHistory.value.length > HISTORY_LIMIT) editHistory.value.shift();
  editHistoryIndex.value = editHistory.value.length - 1;
};

/**
 * 记录一次编辑。
 *
 * @param inputType 取自 {@link InputEvent}；整块改动（插入缩进、格式化）传空串，使其单独成一步
 * @param value 编辑后的新内容，由调用方传入（原因见 {@link pushHistory}）
 */
const recordEdit = (inputType: string, value: string) => {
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
    editHistory.value.splice(editHistoryIndex.value, 1, value);
    return;
  }
  pushHistory(value);
};

/** 把历史里的当前一格写回编辑器（撤销 / 重做共用），并尽量保住光标位置 */
const applyHistory = () => {
  const el = inputRef.value;
  const target = editHistory.value[editHistoryIndex.value] ?? "";
  const caret = Math.min(el?.selectionStart ?? target.length, target.length);
  code.value = target;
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
 * <p>父组件是「先开页签、后异步拉脚本」（{@code activateTab} 先入栈再 {@code loadNodeTask}），
 * 编辑器挂载时内容往往还是空的；不重建起点的话，第一次「回滚」会把脚本清成空白。
 * 自己记账的改动（输入 / 撤销 / 格式化）在 recordEdit / applyHistory 里已同步写入历史，
 * 这里比对到相同内容就跳过。
 */
watch(content, (value) => {
  const next = value ?? "";
  if (next === (editHistory.value[editHistoryIndex.value] ?? "")) return;
  editHistory.value = [next];
  editHistoryIndex.value = 0;
  lastStepMergeable = false;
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
  recordEdit("", el.value);
  updateCaret();
  nextTick(syncScroll);
};

const handleInput = (event: Event) => {
  const value = (event.target as HTMLTextAreaElement).value;
  code.value = value;
  recordEdit((event as InputEvent).inputType ?? "", value);
  updateCaret();
};

/** 编辑快捷键：Tab 缩进、回车保持缩进、Ctrl+S 提交 */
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
  if (ctrl && key === "s") {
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
  recordEdit("", next);
  nextTick(syncScroll);
};

/** 回滚：撤销一步（等同于在编辑器里按 Ctrl+Z） */
const handleRollback = () => {
  if (!undo()) {
    ElMessage.info("已回到本次打开时的脚本内容，没有可撤销的编辑");
    return;
  }
  ElMessage.success("已撤销上一步");
};

/* ============================ 运行与结果 ============================ */
const showBottomPanel = ref(true);
const activeBottomTab = ref<"log" | "result">("log");

/** 运行日志：直接展示后端节点运行的 log_text（轮询结果由父组件传入） */
const logs = computed(() => props.runResult?.logs ?? []);

/** 原始运行结果数据 */
const rawResult = computed(() => props.runResult?.resultData);

/** 判断是否为 List<Map> 类型（对象数组） */
const isTableData = computed(() => {
  const data = rawResult.value;
  return (
    Array.isArray(data) &&
    data.length > 0 &&
    typeof data[0] === "object" &&
    data[0] !== null
  );
});

const tableData = computed<Record<string, any>[]>(() => {
  if (!isTableData.value) return [];
  return rawResult.value as Record<string, any>[];
});

/** 动态表格列（由 keys 提取） */
const tableColumns = computed(() => {
  if (!tableData.value.length) return [];
  const keySet = new Set<string>();
  tableData.value.forEach((row) => {
    if (row && typeof row === "object") {
      Object.keys(row).forEach((k) => keySet.add(k));
    }
  });
  return Array.from(keySet).map((col) => ({
    prop: col,
    label: col,
  }));
});

const formatRawResult = (val: any) => {
  if (typeof val === "string") return val;
  try {
    return JSON.stringify(val, null, 2);
  } catch {
    return String(val);
  }
};

/** 下载运行结果为 Excel 文件 */
const downloadExcel = () => {
  if (!isTableData.value || !tableData.value.length) {
    ElMessage.warning("暂无表格数据可下载");
    return;
  }
  try {
    const ws = XLSX.utils.json_to_sheet(tableData.value);
    const wb = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(wb, ws, "运行结果");
    const pad = (n: number) => String(n).padStart(2, "0");
    const d = new Date();
    const timeStr = `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}_${pad(d.getHours())}${pad(d.getMinutes())}${pad(d.getSeconds())}`;
    const fileName = `${props.name || "运行结果"}_${timeStr}.xlsx`;
    XLSX.writeFile(wb, fileName);
    ElMessage.success("结果已成功下载为 Excel 文件");
  } catch (err: any) {
    ElMessage.error(`导出 Excel 失败：${err?.message || err}`);
  }
};

watch(
  () => props.running,
  (val, oldVal) => {
    if (val) {
      showBottomPanel.value = true;
      activeBottomTab.value = "log";
    } else if (oldVal && !val) {
      if (isTableData.value) {
        activeBottomTab.value = "result";
      }
    }
  },
);

watch(
  () => props.runResult,
  (val) => {
    if (val?.logs?.length || val?.resultData !== undefined) {
      showBottomPanel.value = true;
      if (isTableData.value && !props.running) {
        activeBottomTab.value = "result";
      }
    }
  },
  { deep: true },
);

/**
 * 执行库校验：hiveddl 必须先选库（父组件同样会拦，这里先在本组件给即时提示）。
 * @returns 是否通过
 */
const ensureDatabase = () => {
  if (!databaseRequired.value) return true;
  if (String(database.value ?? "").trim()) return true;
  ElMessage.warning("HiveDDL 节点只允许写 SQL，且必须先选择执行库再保存");
  return false;
};

/** 二期：脚本含 ${up...} 时，是否用上次成功运行的上游输出试跑 */
const useLastOutput = ref(false);
/** 当前脚本是否依赖上游数据（决定是否展示「用上次运行数据」开关） */
const hasUpReference = computed(() => /\$\{up\.[A-Za-z0-9_]+\./.test(code.value));

/** 运行：转交父组件（只执行当前节点，整条流程运行走画布工具栏「运行流程」） */
const handleRun = () => {
  if (props.running) return;
  if (!ensureDatabase()) return;
  emit("run", { useLastOutput: useLastOutput.value });
};

const handleSubmit = () => {
  if (!ensureDatabase()) return;
  emit("submit", code.value);
};

/* ============================ 上游节点数据与输出引用（设计 §7.3） ============================ */
const showUpstreamDrawer = ref(false);
const upstreamLoading = ref(false);
const upstreamOutputs = ref<Record<string, DevNodeOutputItem | null>>({});

const loadUpstreamOutputs = async () => {
  if (!props.upstreamNodes || props.upstreamNodes.length === 0) return;
  upstreamLoading.value = true;
  const map: Record<string, DevNodeOutputItem | null> = {};
  await Promise.all(
    props.upstreamNodes.map(async (up) => {
      try {
        const out = await queryLatestNodeOutput(up.id);
        map[up.id] = out;
      } catch {
        map[up.id] = null;
      }
    }),
  );
  upstreamOutputs.value = map;
  upstreamLoading.value = false;
};

watch(
  () => [props.upstreamNodes, showUpstreamDrawer.value],
  ([nodes, show]) => {
    if (show && Array.isArray(nodes) && nodes.length > 0) {
      loadUpstreamOutputs();
    }
  },
  { immediate: true },
);

const parseColumns = (output?: DevNodeOutputItem | null): { name: string; type: string; comment?: string }[] => {
  if (!output?.column_json) return [];
  try {
    const list = JSON.parse(output.column_json);
    if (Array.isArray(list)) {
      return list.map((item) => ({
        name: String(item.name || item.columnName || item.column_name || ""),
        type: String(item.type || item.dataType || item.column_type || "string"),
        comment: item.comment || item.columnComment,
      })).filter((c) => c.name);
    }
  } catch {
    // ignore
  }
  return [];
};

/** 插入引用表达式到当前光标处 */
const insertSnippet = (snippet: string) => {
  const el = inputRef.value;
  if (!el) {
    code.value += snippet;
    return;
  }
  const start = el.selectionStart ?? el.value.length;
  const end = el.selectionEnd ?? el.value.length;
  const text = el.value;
  const next = text.substring(0, start) + snippet + text.substring(end);
  code.value = next;
  nextTick(() => {
    el.focus();
    el.setSelectionRange(start + snippet.length, start + snippet.length);
    updateCaret();
  });
  ElMessage.success(`已插入引用：${snippet}`);
};

onMounted(() => {
  // 首次渲染时把光标复位到第一行第一列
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
        <!-- 执行库：SQL 类节点在这里选目标库；hiveddl 必选，其余留空按系统主库执行 -->
        <template v-if="showDatabase">
          <span class="se-db-label">
            执行库
            <em v-if="databaseRequired">*</em>
          </span>
          <el-select
            :model-value="database"
            class="se-db-select"
            :class="{ 'is-required': databaseRequired && !database }"
            placeholder="请选择执行库"
            size="small"
            clearable
            filterable
            @update:model-value="(value: string) => (database = value)"
          >
            <el-option
              v-for="item in props.databaseOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </template>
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
        <el-checkbox
          v-if="hasUpReference"
          v-model="useLastOutput"
          size="small"
          class="se-use-last"
          title="勾选后用最近一次成功运行的上游输出试跑（不重跑上游）"
        >
          用上次运行数据
        </el-checkbox>
        <ss:HButton size="small" :loading="running" @click="handleRun">
          <ss:HIcon><VideoPlay /></ss:HIcon>
          运行
        </ss:HButton>
        <ss:HButton
          size="small"
          :type="showUpstreamDrawer ? 'primary' : 'default'"
          title="查看并引用上游节点产出数据"
          @click="showUpstreamDrawer = !showUpstreamDrawer"
          style="height: 24px !important;"
        >
          <ss:HIcon><Coin /></ss:HIcon>
          上游数据
          <span v-if="props.upstreamNodes && props.upstreamNodes.length" class="se-badge">{{ props.upstreamNodes.length }}</span>
        </ss:HButton>
        <ss:HButton size="small" type="primary" @click="handleSubmit">
          <ss:HIcon><Promotion /></ss:HIcon>
          保存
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

    <!-- 运行日志与运行结果面板：双 Tab 切换，支持表格展示与 Excel 导出 -->
    <div
      v-if="showBottomPanel && (running || logs.length || rawResult !== undefined)"
      class="se-bottom-panel"
    >
      <div class="se-bottom-tabs">
        <div class="se-bottom-tabs-left">
          <div
            class="se-bottom-tab"
            :class="{ 'is-active': activeBottomTab === 'log' }"
            @click="activeBottomTab = 'log'"
          >
            运行日志
          </div>
          <div
            class="se-bottom-tab"
            :class="{ 'is-active': activeBottomTab === 'result' }"
            @click="activeBottomTab = 'result'"
          >
            运行结果
            <span v-if="isTableData" class="se-badge">{{ tableData.length }}</span>
          </div>
        </div>
        <div class="se-bottom-tabs-right">
          <ss:HButton
            v-if="activeBottomTab === 'result' && isTableData"
            size="small"
            type="primary"
            link
            @click="downloadExcel"
          >
            <ss:HIcon :size="14"><Download /></ss:HIcon>
            下载结果
          </ss:HButton>
          <ss:HButton
            size="small"
            link
            title="关闭面板"
            @click="showBottomPanel = false"
          >
            <ss:HIcon :size="14"><Close /></ss:HIcon>
          </ss:HButton>
        </div>
      </div>
      <div class="se-bottom-content">
        <!-- Tab 1: 运行日志 -->
        <div v-show="activeBottomTab === 'log'" class="se-log">
          <div v-if="!logs.length" class="se-log-line">
            [INFO] 已提交运行，等待节点执行…
          </div>
          <div v-for="(line, index) in logs" :key="index" class="se-log-line">
            {{ line }}
          </div>
        </div>
        <!-- Tab 2: 运行结果 -->
        <div v-show="activeBottomTab === 'result'" class="se-result-pane">
          <div v-if="isTableData" class="se-table-wrap">
            <el-table
              :data="tableData"
              border
              stripe
              size="small"
              height="100%"
              style="width: 100%"
            >
              <el-table-column
                type="index"
                label="#"
                width="50"
                align="center"
              />
              <el-table-column
                v-for="col in tableColumns"
                :key="col.prop"
                :prop="col.prop"
                :label="col.label"
                min-width="120"
                show-overflow-tooltip
              />
            </el-table>
          </div>
          <div
            v-else-if="Array.isArray(rawResult) && rawResult.length === 0"
            class="se-result-empty"
          >
            查询成功，返回 0 条记录
          </div>
          <pre
            v-else-if="rawResult !== null && rawResult !== undefined"
            class="se-result-raw"
          >{{ formatRawResult(rawResult) }}</pre>
          <div v-else class="se-result-empty">
            暂无运行结果数据
          </div>
        </div>
      </div>
    </div>

    <!-- 编辑器插件 / 类型约束提示 -->
    <div class="se-plugin">
      <ss:HIcon :size="13"><InfoFilled /></ss:HIcon>
      <span>{{ editorHint }}</span>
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
    <!-- 上游节点数据抽屉（设计 §7.3） -->
    <el-drawer
      v-model="showUpstreamDrawer"
      title="上游节点数据与输出引用"
      size="420px"
      :with-header="true"
      append-to-body
    >
      <div v-loading="upstreamLoading" class="se-up-panel">
        <div class="se-up-header-actions">
          <span class="se-up-tip">点击字段名或「插入表引用」快捷插入到代码光标处</span>
          <el-button size="small" link type="primary" @click="loadUpstreamOutputs">
            <ss:HIcon><Refresh /></ss:HIcon>
            刷新数据
          </el-button>
        </div>

        <div v-if="!props.upstreamNodes || !props.upstreamNodes.length" class="se-up-empty">
          当前节点暂无直接上游节点。<br />
          （在画布上将上游节点连线到当前节点，即可在此处查看其产出数据并快捷引用）
        </div>

        <div v-else class="se-up-list">
          <div v-for="up in props.upstreamNodes" :key="up.id" class="se-up-item">
            <div class="se-up-item-header">
              <div class="se-up-item-title">
                <span class="se-up-name">{{ up.name }}</span>
                <span class="se-up-alias" :title="'别名：' + (up.alias || '未设置')">
                  ${up.{{ up.alias || 'alias' }}}
                </span>
              </div>
              <div class="se-up-item-status">
                <el-tag
                  v-if="
                    upstreamOutputs[up.id]?.status === 'active' ||
                    upstreamOutputs[up.id]?.status === 'ready'
                  "
                  size="small"
                  type="success"
                >
                  已就绪
                </el-tag>
                <el-tag
                  v-else-if="
                    upstreamOutputs[up.id]?.status === 'creating' ||
                    upstreamOutputs[up.id]?.status === 'pending'
                  "
                  size="small"
                  type="warning"
                >
                  等待产出
                </el-tag>
                <el-tag
                  v-else-if="upstreamOutputs[up.id]?.status === 'failed'"
                  size="small"
                  type="danger"
                >
                  产出失败
                </el-tag>
                <el-tag v-else size="small" type="info">未生成</el-tag>
              </div>
            </div>

            <div class="se-up-item-body">
              <div class="se-up-meta">
                <span v-if="upstreamOutputs[up.id]">
                  介质：{{ upstreamOutputs[up.id]?.output_kind === 'table' ? '临时物化表' : '内联数据集' }}
                  <template v-if="upstreamOutputs[up.id]?.row_count !== undefined">
                    · {{ upstreamOutputs[up.id]?.row_count }} 行
                  </template>
                </span>
                <span v-else class="text-muted">（尚未运行该流程时次，显示空或历史采样）</span>
              </div>

              <!-- 快捷插入表引用 -->
              <div class="se-up-actions">
                <el-button
                  size="small"
                  type="primary"
                  plain
                  @click="insertSnippet('${up.' + (up.alias || up.id) + '.result.table}')"
                >
                  插入表引用: ${up.{{ up.alias || up.id }}.result.table}
                </el-button>
                <el-button
                  v-if="upstreamOutputs[up.id]?.source_sql"
                  size="small"
                  plain
                  title="把上游原始查询作为子查询内联，避免为小结果建临时表"
                  @click="insertSnippet('${up.' + (up.alias || up.id) + '.result.sql}')"
                >
                  插入子查询: ${up.{{ up.alias || up.id }}.result.sql}
                </el-button>
              </div>

              <!-- 字段列表 -->
              <div class="se-up-columns" v-if="parseColumns(upstreamOutputs[up.id]).length">
                <div class="se-up-cols-title">字段列表 (点击字段插入引用)：</div>
                <div class="se-up-col-tags">
                  <span
                    v-for="col in parseColumns(upstreamOutputs[up.id])"
                    :key="col.name"
                    class="se-up-col-tag"
                    :title="col.comment ? `${col.name} (${col.type}): ${col.comment}` : `${col.name} (${col.type})`"
                    @click="insertSnippet('${up.' + (up.alias || up.id) + '.result.' + col.name + '}')"
                  >
                    <span class="col-name">{{ col.name }}</span>
                    <span class="col-type">{{ col.type }}</span>
                  </span>
                </div>
              </div>
              <div v-else class="se-up-no-cols">
                暂无字段元数据（流程运行产出后自动呈现）
              </div>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>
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
  /* gap: 8px; */
}

/* 试跑开关：用上次运行数据（仅脚本引用上游时展示） */
.se-use-last {
  margin: 0 8px 0 4px;
}

.se-use-last :deep(.el-checkbox__label) {
  font-size: 12px;
}

/* 执行库：SQL 节点（hive / sparksql / hiveddl）的选择器 */
.se-db-label {
  font-size: 12px;
  color: var(--art-gray-900);
  white-space: nowrap;
}

.se-db-label em {
  font-style: normal;
  color: var(--el-color-danger);
}

.se-db-select {
  width: 200px;
  margin-right: 50px;
}

/* hiveddl 未选库时描边提醒（保存 / 运行会被拦下） */
.se-db-select.is-required :deep(.el-select__wrapper) {
  box-shadow: 0 0 0 1px var(--el-color-danger) inset;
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
  /* 裁剪只能交给外层 .se-editor：pre 会随 textarea 滚动被 transform 平移，
     overflow: hidden 的裁剪窗口也会跟着平移，首屏（约 20 行）之外的代码
     会被永久裁掉，怎么滚动都显示不出来 */
  overflow: visible;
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

/* 运行面板（日志 / 结果 双 Tab） */
.se-bottom-panel {
  display: flex;
  flex-direction: column;
  height: 250px;
  background-color: #22262e;
  border-top: 1px solid #2c313a;
}

.se-bottom-tabs {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 34px;
  padding: 0 12px;
  background-color: #1a1d24;
  border-bottom: 1px solid #2c313a;
  user-select: none;
}

.se-bottom-tabs-left {
  display: flex;
  align-items: center;
  gap: 16px;
  height: 100%;
}

.se-bottom-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 100%;
  font-size: 12px;
  color: #8b949e;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: all 0.2s;
}

.se-bottom-tab:hover {
  color: #c9d1d9;
}

.se-bottom-tab.is-active {
  font-weight: 500;
  color: #58a6ff;
  border-bottom-color: #58a6ff;
}

.se-badge {
  display: inline-block;
  padding: 1px 6px;
  font-size: 11px;
  line-height: 14px;
  color: #58a6ff;
  background-color: rgb(56 139 253 / 15%);
  border-radius: 10px;
}

.se-bottom-tabs-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.se-bottom-content {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}

.se-log {
  height: 100%;
  padding: 8px 16px;
  overflow-y: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12px;
  line-height: 1.9;
  color: #a6accd;
  background-color: #22262e;
}

.se-log-line {
  white-space: pre-wrap;
  word-break: break-all;
}

.se-result-pane {
  display: flex;
  flex-direction: column;
  height: 100%;
  background-color: #22262e;
}

.se-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: auto;
  background-color: #22262e;
}

/* 深色表格适配：与脚本编辑器及运行日志背景保持一致 */
.se-table-wrap :deep(.el-table) {
  --el-table-border-color: #2c313a;
  --el-table-header-bg-color: #1a1d24;
  --el-table-header-text-color: #c9d1d9;
  --el-table-row-hover-bg-color: #2c313c;
  --el-table-tr-bg-color: #22262e;
  --el-table-text-color: #abb2bf;
  --el-table-bg-color: #22262e;
  background-color: #22262e;
  color: #abb2bf;
}

.se-table-wrap :deep(.el-table th.el-table__cell) {
  background-color: #1a1d24;
  color: #c9d1d9;
  border-bottom: 1px solid #2c313a;
  border-right: 1px solid #2c313a;
}

.se-table-wrap :deep(.el-table td.el-table__cell) {
  background-color: #22262e;
  color: #abb2bf;
  border-bottom: 1px solid #2c313a;
  border-right: 1px solid #2c313a;
}

.se-table-wrap :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
  background-color: #1e2228;
}

.se-table-wrap :deep(.el-table__inner-wrapper::before) {
  background-color: #2c313a;
}

.se-table-wrap :deep(.el-table__border-left-patch) {
  background-color: #2c313a;
}

.se-table-wrap :deep(.el-table--border .el-table__inner-wrapper::after) {
  background-color: #2c313a;
}

.se-table-wrap :deep(.el-table__empty-block) {
  background-color: #22262e;
}

.se-table-wrap :deep(.el-table__empty-text) {
  color: #8b949e;
}

.se-result-raw {
  height: 100%;
  padding: 10px 16px;
  margin: 0;
  overflow: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12px;
  line-height: 1.6;
  color: #abb2bf;
  background-color: #1a1d24;
  border: 1px solid #2c313a;
  border-radius: 4px;
}

.se-result-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: 13px;
  color: #8b949e;
  background-color: #22262e;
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

/* 上游数据抽屉样式 */
.se-up-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.se-up-header-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.se-up-tip {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.se-up-empty {
  font-size: 13px;
  color: var(--el-text-color-placeholder);
  text-align: center;
  padding: 40px 16px;
  line-height: 1.8;
}
.se-up-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.se-up-item {
  border: 1px solid var(--el-border-color);
  border-radius: 6px;
  background: var(--el-fill-color-blank);
  overflow: hidden;
}
.se-up-item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: var(--el-fill-color-light);
  border-bottom: 1px solid var(--el-border-color-lighter);
}
.se-up-item-title {
  display: flex;
  align-items: center;
  gap: 6px;
}
.se-up-name {
  font-weight: 600;
  font-size: 13px;
  color: var(--el-text-color-primary);
}
.se-up-alias {
  font-size: 12px;
  color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
  padding: 1px 4px;
  border-radius: 3px;
  font-family: monospace;
}
.se-up-item-body {
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.se-up-meta {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
.se-up-actions {
  margin: 4px 0;
}
.se-up-cols-title {
  font-size: 12px;
  font-weight: 500;
  color: var(--el-text-color-regular);
  margin-bottom: 6px;
}
.se-up-col-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.se-up-col-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  background: var(--el-fill-color);
  border: 1px solid var(--el-border-color-light);
  border-radius: 4px;
  padding: 2px 6px;
  font-size: 11px;
  cursor: pointer;
  transition: all 0.2s;
}
.se-up-col-tag:hover {
  border-color: var(--el-color-primary);
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}
.se-up-col-tag .col-name {
  font-weight: 500;
}
.se-up-col-tag .col-type {
  color: var(--el-text-color-placeholder);
  font-size: 10px;
}
.se-up-no-cols {
  font-size: 12px;
  color: var(--el-text-color-placeholder);
  padding: 4px 0;
}
</style>
