<script lang="ts" setup>
import { ref, computed, reactive } from "vue";
import { VideoPlay, RefreshLeft } from "@element-plus/icons-vue";
import { runApiTest } from "@/api/rescatalog/apiInterface";

/**
 * 测试运行面板：模拟调用，不写库
 * 入参：table / fields / whereText / queryHead / format / pageFlag / layer
 */
interface FieldItem {
  name: string;
  type: string;
}
const props = defineProps<{
  table: string;
  layer: string;
  fields: FieldItem[];
  whereText: string;
  queryHead?: string;
  format: string;
  pageFlag: string; // '10' | '00'
}>();

const usePage = ref(true);
const pageNo = ref(1);
const pageSize = ref(20);
const running = ref(false);
const resultShow = ref(false);
const statusText = ref("就绪");
const statusKind = ref<"" | "running" | "ok" | "fail">("");
const resultJson = ref("");
const resultTableHtml = ref("");
const resultCsvText = ref("");
const resultRequest = ref("");
const resultMeta = ref("");
const activeTab = ref<"json" | "table" | "request">("json");

/* 从筛选条件中提取调用参数：:name（绑定）/$P.name（#if 判断）/&P.name（原文拼接），去重 */
const paramNames = computed<string[]>(() => {
  const src = props.whereText || "";
  const re = /(?::|\$P\.|&P\.)([A-Za-z_][A-Za-z0-9_]*)/g;
  const seen = new Set<string>();
  const names: string[] = [];
  let m: RegExpExecArray | null;
  while ((m = re.exec(src))) {
    if (!seen.has(m[1])) {
      seen.add(m[1]);
      names.push(m[1]);
    }
  }
  return names;
});
const paramValues = reactive<Record<string, string>>({});

/* 筛选条件已改为自由文本 where：测试直接使用上方传入的 whereText，不再按字段生成参数 */
function buildSpec() {
  const params: Record<string, string> = {};
  paramNames.value.forEach((n) => {
    const v = paramValues[n];
    // 留空则不下发：后端按缺省绑定 NULL；需要空字符串时手动输入
    if (v !== undefined && v !== null && v !== "") params[n] = v;
  });
  return {
    table: props.table,
    data_layer: props.layer,
    fields: props.fields.map((f) => f.name),
    // 查询前缀（select...from...join...）：联表时透传，单表默认前缀时为空由后端拼装
    query_head: (props.queryHead || "").trim(),
    // 筛选条件为自由文本 where：直接透传 where_sql，后端拼到 WHERE 之后
    where_sql: (props.whereText || "").trim(),
    // :参数 / $P.参数 的测试取值
    params,
    format: props.format,
    page: usePage.value ? { page_no: pageNo.value, page_size: pageSize.value } : undefined,
  };
}

async function runTest() {
  if (!props.fields.length) {
    statusText.value = "请先在「选择表与字段」中勾选字段";
    statusKind.value = "fail";
    resultShow.value = true;
    return;
  }
  running.value = true;
  resultShow.value = true;
  statusText.value = "正在请求接口…";
  statusKind.value = "running";
  const t0 = performance.now();
  const spec = buildSpec();
  try {
    const res: any = await runApiTest(spec);
    const cost = Math.round(performance.now() - t0);
    const code = res?.code ?? 200;
    const fmtMap: Record<string, string> = { json: "application/json", csv: "text/csv", xlsx: ".xlsx" };
    resultJson.value = JSON.stringify(res, null, 2);
    resultRequest.value =
      "POST " +
      (props.format === "xlsx" ? "/api/v1/data/query.xlsx" : props.format === "csv" ? "/api/v1/data/query.csv" : "/api/v1/data/query") +
      "\n\n" +
      JSON.stringify(spec, null, 2);
    // 后端返回形态多样：裸数组 [...] / {list:[...]} / {data:{list:[...]}} / {data:[...]}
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
    // 表格预览直接用 list 行的实际 keys 作为列，避免字段名大小写/不匹配问题
    const cols = rows.length ? Object.keys(rows[0]) : [];
    resultTableHtml.value = renderTableHtml(rows, cols);
    // 后端始终返回 JSON：返回值 JSON 标签固定展示 JSON 串；表格预览按 format 切换呈现
    resultCsvText.value = renderCsvText(rows, cols);
    if (!total) total = rows.length;
    resultMeta.value = `状态码 ${code}　耗时 ${cost} ms　命中 ${total} 条　返回 ${rows.length} 条　格式 ${fmtMap[props.format] || props.format}`;
    statusText.value = "调用成功";
    statusKind.value = "ok";
  } catch (e: any) {
    resultJson.value = "执行异常：" + e?.message || String(e);
    resultRequest.value = "";
    resultTableHtml.value = '<tr><td style="color:#fca5a5">无匹配数据</td></tr>';
    resultMeta.value = `状态码 500　${e?.message || "调用失败"}`;
    statusText.value = "调用失败：" + (e?.message || "未知错误");
    statusKind.value = "fail";
  } finally {
    running.value = false;
  }
}
/**
 * 选列：优先用前端选择的字段名，匹配不上行实际 keys 时回退到行 keys。
 * DM 返回大写列名（API_ID），前端 fields.name 是小写（api_id），需要大小写不敏感匹配。
 */
function pickCols(fieldCols: string[], rowKeys: string[]): string[] {
  if (!rowKeys.length) return fieldCols;
  const lowerRowKeys = rowKeys.map((k) => k.toLowerCase());
  const matched: string[] = [];
  for (const f of fieldCols) {
    const idx = lowerRowKeys.indexOf(f.toLowerCase());
    if (idx >= 0) matched.push(rowKeys[idx]); // 用行实际大小写形式作为 th
  }
  // 前端字段没匹配上的，加上行剩余的 keys（让用户看到所有数据）
  const matchedLower = new Set(matched.map((c) => c.toLowerCase()));
  for (const k of rowKeys) {
    if (!matchedLower.has(k.toLowerCase())) matched.push(k);
  }
  return matched.length ? matched : rowKeys;
}

/** 大小写不敏感从行对象取值 */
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
  if (!rows.length) return '<table><tbody><tr><td style="color:#94a3b8">无匹配数据</td></tr></tbody></table>';
  const useCols = cols.length ? cols : Object.keys(rows[0]);
  let h = "<table><thead><tr>" + useCols.map((c) => `<th>${c}</th>`).join("") + "</tr></thead><tbody>";
  rows.forEach((r) => {
    h += "<tr>" + useCols.map((c) => {
      const v = pickValue(r, c);
      const s = v === null || v === undefined ? '<span style="color:#64748b">NULL</span>' : typeof v === "object" ? JSON.stringify(v) : String(v);
      return `<td>${s}</td>`;
    }).join("") + "</tr>";
  });
  return h + "</tbody></table>";
}

/** 把 list 拼成 CSV 文本预览（与 RFC 4180 一致，含逗号/换行/引号的字段加双引号转义） */
function renderCsvText(rows: any[], cols: string[]): string {
  if (!rows.length) return "(空结果集)";
  const useCols = cols.length ? cols : Object.keys(rows[0]);
  const escape = (v: any) => {
    if (v === null || v === undefined) return "";
    const s = typeof v === "object" ? JSON.stringify(v) : String(v);
    return /[",\n\r]/.test(s) ? '"' + s.replace(/"/g, '""') + '"' : s;
  };
  const lines: string[] = [];
  lines.push(useCols.join(","));
  rows.forEach((r) => {
    lines.push(useCols.map((c) => escape(pickValue(r, c))).join(","));
  });
  return lines.join("\n");
}
function resetResult() {
  resultShow.value = false;
  statusText.value = "就绪";
  statusKind.value = "";
}
function resetAll() {
  resetResult();
}
function switchTab(t: "json" | "table" | "request") {
  activeTab.value = t;
}
</script>

<template>
  <div class="test-panel">
    <div class="test-title">
      测试运行
      <span class="badge-test">模拟调用，不写库</span>
    </div>

    <div class="test-hint">查询语句（select/from/join 部分）</div>
    <div class="test-where">{{ (queryHead || '').trim() || '（空）按所选表与字段自动生成' }}</div>

    <div class="test-hint">筛选条件（取自上方「查询语句与筛选条件」的 where 部分）</div>
    <div class="test-where">{{ (whereText || '').trim() || '（空）不附加筛选条件，返回全部数据' }}</div>

    <div v-if="paramNames.length" class="test-params">
      <div v-for="n in paramNames" :key="n" class="test-param">
        <span class="p-name">:{{ n }}</span>
        <input v-model="paramValues[n]" :placeholder="`参数 ${n} 的值`" />
      </div>
    </div>

    <div class="test-options">
      <label><input type="checkbox" v-model="usePage" :disabled="pageFlag !== '10'" /> 分页</label>
      <span>页码 <input type="number" v-model.number="pageNo" min="1" :disabled="!usePage" /></span>
      <span>每页条数 <input type="number" v-model.number="pageSize" min="1" max="1000" :disabled="!usePage" /></span>
    </div>

    <div class="test-runbar">
      <el-button type="success" :loading="running" @click="runTest">
        <el-icon v-if="!running"><VideoPlay /></el-icon>
        <span>&nbsp;测试运行</span>
      </el-button>
      <el-button @click="resetAll">
        <el-icon><RefreshLeft /></el-icon>&nbsp;重置
      </el-button>
      <span class="test-status" :class="statusKind">
        <span class="dot" />
        {{ statusText }}
      </span>
    </div>

    <div v-if="resultShow" class="test-result">
      <div class="result-tabs">
        <div class="result-tab" :class="{ active: activeTab === 'json' }" @click="switchTab('json')">返回值 JSON</div>
        <div class="result-tab" :class="{ active: activeTab === 'table' }" @click="switchTab('table')">表格预览</div>
        <div class="result-tab" :class="{ active: activeTab === 'request' }" @click="switchTab('request')">请求报文</div>
      </div>
      <div class="result-meta" v-html="resultMeta" />
      <div class="result-body">
        <pre v-show="activeTab === 'json'" class="result-json">{{ resultJson }}</pre>
        <!-- 表格预览：按 format 切换呈现 —— json/xlsx 用表格，csv 用 CSV 文本 -->
        <div v-show="activeTab === 'table' && props.format !== 'csv'" class="result-table-wrap" v-html="resultTableHtml" />
        <pre v-show="activeTab === 'table' && props.format === 'csv'" class="result-json">{{ resultCsvText }}</pre>
        <pre v-show="activeTab === 'request'" class="result-json">{{ resultRequest }}</pre>
      </div>
    </div>
  </div>
</template>

<style scoped>
.test-panel {
  background: #f8fafc;
  padding: 14px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  margin-top: 16px;
}
.test-title {
  font-weight: 600;
  margin-bottom: 12px;
  font-size: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
}
.badge-test {
  background: #f59e0b;
  color: #fff;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: normal;
}
.test-hint {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
}
.test-params {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}
.test-param {
  display: flex;
  align-items: center;
  gap: 6px;
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 5px 9px;
}
.p-name {
  font-size: 12px;
  font-weight: 500;
}
.p-type {
  font-size: 11px;
  color: #64748b;
  background: #f1f5f9;
  padding: 1px 5px;
  border-radius: 3px;
}
.test-param input {
  width: 150px;
  padding: 4px 7px;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  font-size: 12.5px;
  font-family: "JetBrains Mono", Consolas, monospace;
}
.test-param input:focus {
  outline: none;
  border-color: var(--primary, #2563eb);
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.15);
}
.test-empty {
  font-size: 12px;
  color: #64748b;
  padding: 6px 0;
}
.test-where {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 8px 10px;
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12.5px;
  color: #334155;
  word-break: break-all;
  margin-bottom: 10px;
}
.test-options {
  display: flex;
  gap: 16px;
  margin: 10px 0;
  flex-wrap: wrap;
  font-size: 12.5px;
  color: #64748b;
  align-items: center;
}
.test-options label {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
}
.test-options input[type="number"] {
  width: 70px;
  padding: 4px 7px;
  border: 1px solid #e2e8f0;
  border-radius: 4px;
  font-size: 12.5px;
}
.test-runbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-top: 4px;
}
.test-status {
  font-size: 12.5px;
  color: #64748b;
  display: flex;
  align-items: center;
  gap: 6px;
}
.test-status .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #e2e8f0;
}
.test-status.running .dot {
  background: var(--warning, #f59e0b);
  animation: pulse 1s infinite;
}
.test-status.ok .dot {
  background: var(--success, #10b981);
}
.test-status.fail .dot {
  background: var(--danger, #ef4444);
}
@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.35; }
}
.test-result {
  margin-top: 14px;
}
.result-tabs {
  display: flex;
  gap: 4px;
  border-bottom: 1px solid #e2e8f0;
  margin-bottom: 10px;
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
  display: flex;
  gap: 18px;
  font-size: 12px;
  color: #64748b;
  margin-bottom: 8px;
  flex-wrap: wrap;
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
  max-height: 320px;
  overflow: auto;
}
.result-table-wrap {
  width: 100%;
  max-width: 100%;
  overflow-x: auto;
  overflow-y: auto;
}
.result-table-wrap :deep(table) {
  /* 列多/内容长时按实际宽度展开，超出容器横向滚动，而不是压缩列宽导致看不到后面的列 */
  width: max-content;
  min-width: 100%;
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
  white-space: nowrap;
}
.result-table-wrap :deep(tr:nth-child(even) td) {
  background: #25303f;
}
</style>
