<script lang="ts" setup>
import { ref, computed, reactive, watch } from "vue";
import { VideoPlay, RefreshLeft } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import {
  selectApiById,
  runApiTest,
  deleteConditionsByApiId,
  insertCondition,
} from "@/api/rescatalog/apiInterface";

/**
 * 接口测试弹窗（列表「测试」按钮打开）：
 * - 带出已保存的查询前缀（select/from/join）与筛选条件（where 之后）
 * - 筛选条件可实时修改，不影响已保存配置
 * - 自动识别 :name / $P.name / &P.name 参数并提供填写框
 * - 结果（JSON / 表格）回显在下方
 */
const props = defineProps<{
  modelValue: boolean;
  apiId: string;
  apiName?: string;
}>();
const emit = defineEmits(["update:modelValue"]);
const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit("update:modelValue", v),
});

const loading = ref(false);
const loaded = ref(false);
const dataLayer = ref("");
const tableCode = ref("");
const outputFormat = ref("json");
const savedFields = ref<string[]>([]);
// 整条查询语句（SELECT...FROM...[JOIN...] where 筛选条件）由一个编辑器承载，与编辑弹窗第 3 步同口径：
// WHERE 之前是查询前缀，WHERE 之后是筛选条件；保存时按 WHERE 关键字拆回两段
const sqlText = ref("");
const pageFlag = ref("10");
/* 非 RAW / SQLHEAD 的条件行（保存时原样保留）；已加载内容基线（判断是否有未同步修改） */
const otherConditions = ref<any[]>([]);
const baseSql = ref("");

/* ============ 整条 SQL 的拆分与高亮（沿用编辑弹窗第 3 步的一套口径） ============ */
const WHERE_SPLIT_RE = /\bwhere\b/i;
function splitSql(text: string): { head: string; where: string } {
  const m = WHERE_SPLIT_RE.exec(text || "");
  if (!m) return { head: (text || "").trim(), where: "" };
  return {
    head: text.slice(0, m.index).trim(),
    where: text.slice(m.index + m[0].length).trim(),
  };
}
/** 没有自定义前缀时，后端按「表 + 字段」自动拼出来的语句，作为编辑器初值/占位提示 */
const autoHead = computed(() => {
  const cols = savedFields.value.length ? savedFields.value.join(", ") : "*";
  return tableCode.value ? `select ${cols} from ${tableCode.value}` : "";
});
const sqlHead = computed(() => splitSql(sqlText.value).head);
const sqlWhere = computed(() => splitSql(sqlText.value).where);
/** 下发/落库用的前缀：与自动生成完全一致的（默认单表）前缀不下发，沿用后端按表名+字段加引号的拼装 */
const effectiveHead = computed(() => {
  const h = sqlHead.value;
  if (!h) return "";
  return h === autoHead.value ? "" : h;
});

/* 语法高亮（叠层方案：透明文字 textarea 盖在高亮 pre 上，与编辑弹窗第 3 步一致） */
const sqlPreRef = ref<HTMLElement | null>(null);
const sqlInputRef = ref<HTMLTextAreaElement | null>(null);
function syncSqlScroll() {
  const el = sqlInputRef.value;
  const pre = sqlPreRef.value;
  if (el && pre) {
    pre.scrollTop = el.scrollTop;
    pre.scrollLeft = el.scrollLeft;
  }
}
function escapeHtml(s: string): string {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
/** 模板指令 / $P. / &P. / :绑定 / 字符串 / 数字 / SQL 关键词 依次高亮 */
function highlightSql(src: string): string {
  if (!src) return "";
  const re =
    /(#(?:if|else|end)\b)|(&amp;P\.[A-Za-z_][A-Za-z0-9_]*)|(\$P\.[A-Za-z_][A-Za-z0-9_]*)|('[^']*')|(:[A-Za-z_][A-Za-z0-9_]*)|\b(select|distinct|from|left|right|inner|outer|full|join|on|where|and|or|not|like|between|in|is|null|group|order|by|as|case|when|then|else|end)\b|\b(\d+(?:\.\d+)?)\b/gi;
  let out = escapeHtml(src).replace(re, (m, dir, rawP, dollarP, str, bind, kw, num) => {
    if (dir) return `<span class="tk-dir">${dir}</span>`;
    if (rawP) return `<span class="tk-raw">${rawP}</span>`;
    if (dollarP) return `<span class="tk-param">${dollarP}</span>`;
    if (str) return `<span class="tk-str">${str}</span>`;
    if (bind) return `<span class="tk-bind">${bind}</span>`;
    if (kw) return `<span class="tk-kw">${kw}</span>`;
    if (num) return `<span class="tk-num">${num}</span>`;
    return m;
  });
  // 结尾是换行时补一个空格，让 pre 渲染出最后一行高度，与 textarea 对齐
  if (out.endsWith("\n")) out += " ";
  return out;
}
const highlightedSql = computed(() => highlightSql(sqlText.value));

/* 打开时加载已保存配置 */
watch(visible, async (v) => {
  if (!v || !props.apiId) return;
  loading.value = true;
  loaded.value = false;
  resultShow.value = false;
  statusText.value = "就绪";
  statusKind.value = "";
  resultJson.value = "";
  resultTableHtml.value = "";
  resultMeta.value = "";
  activeTab.value = "json";
  otherConditions.value = [];
  baseSql.value = "";
  try {
    const res: any = await selectApiById(props.apiId);
    const main = res?.main || {};
    dataLayer.value = main.data_layer || "";
    tableCode.value = main.table_code || "";
    outputFormat.value = main.output_format || "json";
    pageFlag.value = main.page_flag || "10";
    savedFields.value = (res?.fields || []).map((f: any) => f.field_name).filter(Boolean);
    const conditions = res?.conditions || [];
    const rawCond = conditions.find(
      (c: any) => String(c.operator || "").toUpperCase() === "RAW" || c.field_name === "__RAW_WHERE__",
    );
    const headCond = conditions.find(
      (c: any) => String(c.operator || "").toUpperCase() === "SQLHEAD" || c.field_name === "__SQL_HEAD__",
    );
    // 库里分开存的两段（前缀 / 筛选条件）在这里合并成一整条 SQL 再编辑
    const savedHead = headCond?.condition_value || "";
    const savedWhere = rawCond?.condition_value || "";
    sqlText.value = savedHead || autoHead.value;
    if (savedWhere) {
      sqlText.value = sqlText.value ? `${sqlText.value}\nwhere ${savedWhere}` : `where ${savedWhere}`;
    }
    // 其它条件行（非 RAW / SQLHEAD）：保存时原样回写，避免误删历史结构化条件
    otherConditions.value = conditions
      .filter((c: any) => !isRawRow(c) && !isHeadRow(c))
      .map((c: any) => ({ ...c }));
    // 重新打开时清空上一次的参数填写
    Object.keys(paramValues).forEach((k) => delete paramValues[k]);
    usePage.value = true;
    pageNo.value = 1;
    pageSize.value = 20;
    // 基线快照：用于判断是否有「改了但未同步」的内容
    baseSql.value = sqlText.value.trim();
    loaded.value = true;
  } catch (e: any) {
    ElMessage.error("加载接口配置失败：" + (e?.message || "未知错误"));
  } finally {
    loading.value = false;
  }
});

/* 参数：实时从整条 SQL 的 where 片段里提取 :name / $P.name / &P.name，去重 */
const paramNames = computed<string[]>(() => {
  const re = /(?::|\$P\.|&P\.)([A-Za-z_][A-Za-z0-9_]*)/g;
  const seen = new Set<string>();
  const names: string[] = [];
  let m: RegExpExecArray | null;
  while ((m = re.exec(sqlWhere.value || ""))) {
    if (!seen.has(m[1])) {
      seen.add(m[1]);
      names.push(m[1]);
    }
  }
  return names;
});
const paramValues = reactive<Record<string, string>>({});

/* 分页 */
const usePage = ref(true);
const pageNo = ref(1);
const pageSize = ref(20);

/* 运行结果 */
const running = ref(false);
const resultShow = ref(false);
const statusText = ref("就绪");
const statusKind = ref<"" | "running" | "ok" | "fail">("");
const resultJson = ref("");
const resultTableHtml = ref("");
const resultMeta = ref("");
const activeTab = ref<"json" | "table">("json");

async function runTest() {
  running.value = true;
  resultShow.value = true;
  statusText.value = "正在请求接口…";
  statusKind.value = "running";
  const t0 = performance.now();
  const params: Record<string, string> = {};
  paramNames.value.forEach((n) => {
    const v = paramValues[n];
    // 留空不下发：后端按缺省绑定 NULL
    if (v !== undefined && v !== null && v !== "") params[n] = v;
  });
  const spec = {
    api_id: props.apiId,
    data_layer: dataLayer.value,
    table: tableCode.value,
    fields: savedFields.value,
    // 编辑器里的整条 SQL 按 WHERE 拆成前缀 / 筛选条件下发，后端临时覆盖已保存配置（不落库）
    query_head: effectiveHead.value,
    where_sql: sqlWhere.value,
    params,
    format: outputFormat.value,
    page: usePage.value ? { page_no: pageNo.value, page_size: pageSize.value } : undefined,
  };
  try {
    const res: any = await runApiTest(spec);
    const cost = Math.round(performance.now() - t0);
    resultJson.value = JSON.stringify(res, null, 2);
    let rows: any[] = [];
    let total = 0;
    if (Array.isArray(res)) {
      rows = res;
    } else if (Array.isArray(res?.list)) {
      rows = res.list;
      total = res.total ?? 0;
    } else if (Array.isArray(res?.data?.list)) {
      rows = res.data.list;
      total = res.data.total ?? 0;
    } else if (Array.isArray(res?.data)) {
      rows = res.data;
    }
    const cols = rows.length ? Object.keys(rows[0]) : [];
    resultTableHtml.value = renderTableHtml(rows, cols);
    if (!total) total = rows.length;
    resultMeta.value = `耗时 ${cost} ms　命中 ${total} 条　返回 ${rows.length} 条`;
    statusText.value = "调用成功";
    statusKind.value = "ok";
  } catch (e: any) {
    resultJson.value = "执行异常：" + (e?.message || String(e));
    resultTableHtml.value = '<tr><td style="color:#fca5a5">执行失败，请检查筛选条件与参数</td></tr>';
    resultMeta.value = `调用失败：${e?.message || "未知错误"}`;
    statusText.value = "调用失败：" + (e?.message || "未知错误");
    statusKind.value = "fail";
  } finally {
    running.value = false;
  }
}

/* ============ 保存到接口：把编辑好的整条 SQL 同步进数据库 ============ */
// 整条 SQL 按 WHERE 拆成两段落库（bdst_api_condition 复用两类特殊行存片段）：
//   operator=RAW    / field_name=__RAW_WHERE__ 存 WHERE 之后的筛选条件
//   operator=SQLHEAD/ field_name=__SQL_HEAD__  存 WHERE 之前的查询前缀
// 保存时只替换这两类行，其余条件行原样回写，保证数据库中条件与当前编辑内容一致。
const saving = ref(false);
const dirty = computed(() => sqlText.value.trim() !== baseSql.value);
/** 整条 SQL 的安全校验：前缀段与筛选条件段分别按编辑弹窗口径校验 */
const sqlError = computed(() => validateHeadText(sqlHead.value) || validateWhereText(sqlWhere.value));
function isRawRow(c: any): boolean {
  return String(c.operator || "").toUpperCase() === "RAW" || c.field_name === "__RAW_WHERE__";
}
function isHeadRow(c: any): boolean {
  return String(c.operator || "").toUpperCase() === "SQLHEAD" || c.field_name === "__SQL_HEAD__";
}
/* 校验口径与编辑弹窗 / 后端执行时保持一致，避免保存出无法执行的语句 */
const FORBIDDEN_SQL_SYMBOLS = [";", "--", "/*", "*/"];
const FORBIDDEN_SQL_KEYWORDS = [
  "insert", "update", "delete", "drop", "alter", "truncate", "create", "replace", "merge", "rename",
  "grant", "revoke", "commit", "rollback", "savepoint", "begin", "transaction", "lock", "unlock",
  "exec", "execute", "call", "declare", "prepare", "deallocate", "into", "outfile", "dumpfile",
  "load_file", "xp_cmdshell", "sleep", "benchmark", "waitfor", "shutdown", "union", "set",
];
const ALLOWED_HASH_DIRECTIVES = ["if", "else", "end"];
function validateHeadText(head: string): string {
  const t = (head || "").trim();
  if (!t) return "";
  if (!/^select\b/i.test(t)) return "查询前缀必须以 SELECT 开头";
  if (!/\bfrom\b/i.test(t)) return "查询前缀缺少 FROM 子句";
  if (/\bwhere\b/i.test(t)) return "WHERE 条件请写在下方筛选条件中，前缀中不要包含 WHERE";
  for (const sym of FORBIDDEN_SQL_SYMBOLS) {
    if (t.includes(sym)) return `查询前缀不能包含符号“${sym}”`;
  }
  if (t.includes(":")) return "查询前缀不支持 :参数，命名参数请写在筛选条件中";
  if (t.includes("#") || t.includes("&")) {
    return "查询前缀不支持模板指令（#if / &P. 等），请只写在筛选条件中";
  }
  for (const kw of FORBIDDEN_SQL_KEYWORDS) {
    if (new RegExp(`\\b${kw}\\b`, "i").test(t)) return `查询前缀不能包含关键字“${kw}”`;
  }
  return "";
}
function validateWhereText(text: string): string {
  const t = (text || "").trim();
  if (!t) return "";
  for (const sym of FORBIDDEN_SQL_SYMBOLS) {
    if (t.includes(sym)) return `筛选条件不能包含符号“${sym}”`;
  }
  const hashRe = /#([A-Za-z]*)/g;
  let hm: RegExpExecArray | null;
  while ((hm = hashRe.exec(t))) {
    if (!ALLOWED_HASH_DIRECTIVES.includes((hm[1] || "").toLowerCase())) {
      return "筛选条件仅支持 #if / #else / #end 指令，不支持其他 # 用法";
    }
  }
  for (const kw of FORBIDDEN_SQL_KEYWORDS) {
    if (new RegExp(`\\b${kw}\\b`, "i").test(t)) return `筛选条件不能包含关键字“${kw}”`;
  }
  return "";
}

async function handleSave() {
  if (!loaded.value) return;
  if (sqlError.value) {
    ElMessage.warning(sqlError.value);
    return;
  }
  // 与自动生成完全一致的默认单表前缀不落库，沿用后端按表名+字段加引号的拼装（与编辑弹窗同规则）
  const head = effectiveHead.value;
  const where = sqlWhere.value;
  saving.value = true;
  try {
    // 先删该接口全部条件行，再回写「保留行 + 筛选条件 + 查询前缀」
    await deleteConditionsByApiId(props.apiId);
    let seq = 0;
    for (const c of otherConditions.value) {
      await insertCondition({ ...c, api_id: props.apiId, condition_seq: seq++ });
    }
    if (where) {
      await insertCondition({
        condition_id: `CD_${props.apiId}_${seq}`,
        api_id: props.apiId,
        node_kind: "0",
        parent_id: "0",
        logic: "",
        field_name: "__RAW_WHERE__",
        operator: "RAW",
        condition_value: where,
        connector: "AND",
        condition_seq: seq++,
      });
    }
    if (head) {
      await insertCondition({
        condition_id: `CD_${props.apiId}_${seq}`,
        api_id: props.apiId,
        node_kind: "0",
        parent_id: "0",
        logic: "",
        field_name: "__SQL_HEAD__",
        operator: "SQLHEAD",
        condition_value: head,
        connector: "AND",
        condition_seq: seq++,
      });
    }
    baseSql.value = sqlText.value.trim();
    ElMessage.success("已同步到接口：查询语句与筛选条件已保存");
  } catch (e: any) {
    ElMessage.error("保存失败：" + (e?.message || "未知错误"));
  } finally {
    saving.value = false;
  }
}

function resetResult() {
  resultShow.value = false;
  statusText.value = "就绪";
  statusKind.value = "";
}
function pickValue(row: any, col: string): any {
  if (row == null) return undefined;
  if (Object.prototype.hasOwnProperty.call(row, col)) return row[col];
  const lower = col.toLowerCase();
  for (const k of Object.keys(row)) {
    if (k.toLowerCase() === lower) return row[k];
  }
  return undefined;
}
function renderTableHtml(rows: any[], cols: string[]): string {
  if (!rows.length) {
    return '<table><tbody><tr><td style="color:#94a3b8">无匹配数据</td></tr></tbody></table>';
  }
  const useCols = cols.length ? cols : Object.keys(rows[0]);
  let h = "<table><thead><tr>" + useCols.map((c) => `<th>${c}</th>`).join("") + "</tr></thead><tbody>";
  rows.forEach((r) => {
    h +=
      "<tr>" +
      useCols
        .map((c) => {
          const v = pickValue(r, c);
          const s =
            v === null || v === undefined
              ? '<span style="color:#64748b">NULL</span>'
              : typeof v === "object"
                ? JSON.stringify(v)
                : String(v);
          return `<td>${s}</td>`;
        })
        .join("") +
      "</tr>";
  });
  return h + "</tbody></table>";
}
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="`接口测试${apiName ? '：' + apiName : ''}`"
    width="920px"
    top="6vh"
    :close-on-click-modal="false"
    destroy-on-close
  >
    <div v-loading="loading" class="test-dialog-body">
      <template v-if="loaded">
        <div class="sec-title">查询语句与筛选条件（整条 SQL 可直接修改）</div>
        <div class="sql-editor">
          <pre ref="sqlPreRef" class="where-highlight" aria-hidden="true" v-html="highlightedSql"></pre>
          <textarea
            ref="sqlInputRef"
            v-model="sqlText"
            class="where-input hl"
            rows="8"
            spellcheck="false"
            placeholder="WHERE 之前是查询语句（联表请补全 JOIN ... ON 关联条件），WHERE 之后是筛选条件，支持 #if / :参数 / &P. 模板写法；不写 where 表示不筛选"
            @scroll="syncSqlScroll"
          ></textarea>
        </div>
        <div v-if="sqlError" class="where-error">{{ sqlError }}</div>

        <div v-if="paramNames.length" class="param-block">
          <div class="sec-title">参数填写</div>
          <div class="param-list">
            <div v-for="n in paramNames" :key="n" class="param-item">
              <span class="param-name">:{{ n }}</span>
              <input v-model="paramValues[n]" :placeholder="`参数 ${n} 的值（留空为 NULL）`" />
            </div>
          </div>
        </div>

        <div class="opt-row">
          <label v-if="pageFlag === '10'" class="opt-check">
            <input type="checkbox" v-model="usePage" /> 分页
          </label>
          <span v-if="pageFlag === '10'" class="opt-field">
            页码 <input type="number" v-model.number="pageNo" min="1" :disabled="!usePage" />
          </span>
          <span v-if="pageFlag === '10'" class="opt-field">
            每页条数 <input type="number" v-model.number="pageSize" min="1" max="1000" :disabled="!usePage" />
          </span>
          <span v-else class="opt-tip">该接口未开启分页，将返回全部数据</span>
        </div>

        <div class="run-bar">
          <el-button type="success" :loading="running" @click="runTest">
            <el-icon v-if="!running"><VideoPlay /></el-icon>
            <span>&nbsp;运行测试</span>
          </el-button>
          <el-button type="primary" :loading="saving" @click="handleSave">保存到接口</el-button>
          <el-button @click="resetResult">
            <el-icon><RefreshLeft /></el-icon>&nbsp;清空结果
          </el-button>
          <span class="run-status" :class="statusKind">
            <span class="dot" />
            {{ statusText }}
          </span>
          <span v-if="dirty" class="dirty-tip">有修改未同步到接口</span>
        </div>

        <div v-if="resultShow" class="result-box">
          <div class="result-tabs">
            <div class="result-tab" :class="{ active: activeTab === 'json' }" @click="activeTab = 'json'">返回值 JSON</div>
            <div class="result-tab" :class="{ active: activeTab === 'table' }" @click="activeTab = 'table'">表格预览</div>
          </div>
          <div class="result-meta">{{ resultMeta }}</div>
          <div class="result-body">
            <pre v-show="activeTab === 'json'" class="result-json">{{ resultJson }}</pre>
            <div v-show="activeTab === 'table'" class="result-table-wrap" v-html="resultTableHtml" />
          </div>
        </div>
      </template>
    </div>
  </el-dialog>
</template>

<style scoped>
.sec-title {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin: 12px 0 6px;
}
/* 查询语句与筛选条件编辑器：高亮层与输入层盒模型/字体完全一致才能逐字对齐（同编辑弹窗第 3 步） */
.sql-editor {
  position: relative;
}
.where-highlight,
.where-input {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #334155;
  border-radius: 6px;
  padding: 8px 10px;
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12.5px;
  line-height: 1.6;
  white-space: pre-wrap;
  overflow-wrap: break-word;
  word-break: break-all;
  tab-size: 4;
}
.where-highlight {
  position: absolute;
  inset: 0;
  margin: 0;
  overflow: hidden;
  pointer-events: none;
  background: #1e1e1e;
  color: #d4d4d4;
}
.where-input {
  resize: vertical;
  outline: none;
}
.where-input.hl {
  position: relative;
  background: transparent;
  color: transparent;
  caret-color: #f8fafc;
  scrollbar-width: none; /* 隐藏滚动条，避免与 pre 宽度错位 */
}
.where-input.hl::-webkit-scrollbar {
  display: none;
}
.where-input.hl::selection {
  background: rgba(96, 165, 250, 0.35);
}
.where-input.hl::placeholder {
  color: #64748b;
}
.where-input:focus {
  border-color: var(--primary, #2563eb);
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.12);
}
/* token 配色（暗色主题，与 dm 文件写法对应）；v-html 注入的节点需 :deep 才能命中 scoped 样式 */
:deep(.tk-dir) {
  color: #e879f9;
  font-weight: 600;
} /* #if / #else / #end */
:deep(.tk-param) {
  color: #c4b5fd;
} /* $P.字段 */
:deep(.tk-raw) {
  color: #fb923c;
} /* &P.原文拼接 */
:deep(.tk-bind) {
  color: #2dd4bf;
} /* :绑定参数 */
:deep(.tk-kw) {
  color: #60a5fa;
  font-weight: 600;
} /* select / from / join / where ... */
:deep(.tk-str) {
  color: #86efac;
} /* '字符串' */
:deep(.tk-num) {
  color: #fbbf24;
} /* 数字 */
.where-error {
  margin-top: 6px;
  font-size: 12px;
  color: #dc2626;
}
.param-list {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.param-item {
  display: flex;
  align-items: center;
  gap: 6px;
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 5px 9px;
}
.param-name {
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12.5px;
  font-weight: 600;
  color: #0f766e;
}
.param-item input {
  width: 170px;
  padding: 4px 7px;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  font-size: 12.5px;
}
.param-item input:focus {
  outline: none;
  border-color: var(--primary, #2563eb);
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.15);
}
.opt-row {
  display: flex;
  gap: 16px;
  margin: 14px 0 4px;
  flex-wrap: wrap;
  font-size: 12.5px;
  color: #64748b;
  align-items: center;
}
.opt-check {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}
.opt-field input {
  width: 70px;
  padding: 4px 7px;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  font-size: 12.5px;
  margin-left: 4px;
}
.run-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 14px 0 4px;
}
.run-status {
  font-size: 12.5px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 6px;
}
.run-status .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #e2e8f0;
}
.run-status.running .dot {
  background: var(--warning, #f59e0b);
  animation: pulse 1s infinite;
}
.run-status.ok .dot {
  background: var(--success, #10b981);
}
.run-status.fail .dot {
  background: var(--danger, #ef4444);
}
/* 已修改但未同步到数据库的提示 */
.dirty-tip {
  font-size: 12.5px;
  color: var(--warning, #f59e0b);
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.result-box {
  margin-top: 12px;
}
.result-tabs {
  display: flex;
  gap: 4px;
  border-bottom: 1px solid #e2e8f0;
  margin-bottom: 8px;
}
.result-tab {
  padding: 6px 14px;
  font-size: 12.5px;
  cursor: pointer;
  color: #64748b;
  border-bottom: 2px solid transparent;
  user-select: none;
}
.result-tab.active {
  color: var(--primary, #2563eb);
  border-bottom-color: var(--primary, #2563eb);
  font-weight: 600;
}
.result-meta {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
}
.result-body {
  background: #1e293b;
  color: #e2e8f0;
  border-radius: 6px;
  padding: 12px 14px;
  overflow: auto;
}
.result-json {
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12.5px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-all;
  margin: 0;
  max-height: 360px;
  overflow: auto;
}
.result-table-wrap {
  width: 100%;
  overflow: auto;
  max-height: 360px;
}
.result-table-wrap :deep(table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 12.5px;
}
.result-table-wrap :deep(th) {
  background: #334155;
  color: #cbd5e1;
  padding: 7px 10px;
  text-align: left;
  font-weight: 600;
  border-bottom: 1px solid #475569;
  white-space: nowrap;
}
.result-table-wrap :deep(td) {
  padding: 6px 10px;
  border-bottom: 1px solid #334155;
  font-family: "JetBrains Mono", Consolas, monospace;
}
.result-table-wrap :deep(tr:nth-child(even) td) {
  background: #25303f;
}
</style>
