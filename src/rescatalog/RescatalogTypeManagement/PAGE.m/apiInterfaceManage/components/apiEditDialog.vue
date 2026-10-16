<script lang="ts" setup>
import { ref, reactive, computed, watch, nextTick } from "vue";
import { Search, Check, Close } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import { selectMetaDataByRescatalogId } from "@/api/rescatalog/rescatalogType";
import {
  selectApiById,
  insertApi,
  updateApi,
  saveApiFields,
  saveApiConditions,
  saveApiIps,
  saveApiFull,
  selectRescatalogByType,
  selectDwTables,
} from "@/api/rescatalog/apiInterface";
import TestRunPanel from "./TestRunPanel.vue";

const props = defineProps<{
  modelValue: boolean;
  mode: "add" | "edit";
  apiId: string;
}>();
const emit = defineEmits(["update:modelValue", "saved"]);

const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit("update:modelValue", v),
});

/* ============ 主表单 ============ */
interface MainForm {
  api_id: string;
  api_name: string;
  data_layer: string;
  table_code: string;
  table_remark: string;
  api_url: string;
  http_method: string;
  output_format: string;
  content_type: string;
  async_flag: string;
  page_flag: string;
  compress_flag: string;
  publish_state: string;
  rescatalog_id: string;
  target_connect_id: string;
}
const defaultForm = (): MainForm => ({
  api_id: "",
  api_name: "",
  data_layer: "ODS",
  table_code: "",
  table_remark: "",
  api_url: "",
  http_method: "POST",
  output_format: "json",
  content_type: "application/json",
  async_flag: "00",
  page_flag: "10",
  compress_flag: "00",
  publish_state: "10",
  rescatalog_id: "",
  target_connect_id: "",
});
const form = reactive<MainForm>(defaultForm());

/* ============ Step1 数据源 / 表 ============ */
const tableList = ref<any[]>([]);
const tableLoading = ref(false);
// 选中行的唯一标识：ODS 用 rescatalog_record_id，DW 无资料集ID 用 "dw:表名"，避免空值导致多行同时高亮
const selectedTableKey = ref("");
const tableKeyword = ref("");
const filteredTables = computed(() => {
  const kw = tableKeyword.value.toLowerCase();
  if (!kw) return tableList.value;
  return tableList.value.filter(
    (t) =>
      String(t.table_code || t.rescatalog_code || "").toLowerCase().includes(kw) ||
      String(t.table_name || t.rescatalog_name || "").toLowerCase().includes(kw),
  );
});

async function switchDS(layer: string) {
  form.data_layer = layer;
  form.table_code = "";
  form.table_remark = "";
  form.rescatalog_id = "";
  form.target_connect_id = "";
  selectedTableKey.value = "";
  selectedFields.value = [];
  fieldOptions.value = [];
  whereText.value = "";
  await loadTables(layer);
}
async function loadTables(layer: string) {
  tableLoading.value = true;
  try {
    if (layer === "DW") {
      // DW：直接查系统内置 DW 库的表清单（表名 + 备注），不走资料集注册表
      const res: any = await selectDwTables();
      const arr = Array.isArray(res) ? res : res?.data || [];
      tableList.value = arr.map((r: any) => ({
        uid: "dw:" + (r.table_name || ""),
        rescatalog_record_id: "",
        rescatalog_id: "",
        rescatalog_code: r.table_name || "",
        rescatalog_name: r.table_name || "",
        table_code: r.table_name || "",
        table_name: r.table_comment || r.table_name || "",
        target_connect_id: "",
        comment: r.table_comment || "",
      }));
      return;
    }
    // ODS：走资料集注册表
    const belongTo = "A";
    // 一次调用：传 belongto 走后端 SQL 的 mt.root_id 过滤，拿该数据源层下所有资料集
    const res: any = await selectRescatalogByType("", "1", belongTo);
    const arr = Array.isArray(res) ? res : res?.data || [];
    // 去重 + 映射
    const seen = new Set<string>();
    tableList.value = arr
      .filter((r: any) => r.rescatalog_record_id && !seen.has(r.rescatalog_record_id) && seen.add(r.rescatalog_record_id))
      .map((r: any) => ({
        uid: r.rescatalog_record_id,
        rescatalog_record_id: r.rescatalog_record_id,
        rescatalog_id: r.rescatalog_record_id, // selectMetaDataByRescatalogId 关联用 rescatalog_id
        rescatalog_code: r.rescatalog_code,
        rescatalog_name: r.rescatalog_name,
        table_code: r.table_code || r.rescatalog_en || r.rescatalog_code || "",
        table_name: r.table_name || r.rescatalog_name || "",
        target_connect_id: r.target_connect_id || "",
        comment: r.comment || r.memo || "",
      }));
  } catch (e) {
    tableList.value = [];
  } finally {
    tableLoading.value = false;
  }
}

async function selectTable(t: any) {
  // ODS 用 rescatalog_record_id 唯一定位（table_code 可能为空导致多行误判）；DW 直连库，无资料集ID
  selectedTableKey.value = t.uid || "";
  form.rescatalog_id = t.rescatalog_record_id || "";
  form.table_code = t.table_code;
  form.table_remark = t.table_name || t.rescatalog_name || "";
  form.target_connect_id = t.target_connect_id || "";
  form.api_url = `/data/Api.json`; // 统一入口，覆盖历史遗留
  selectedFields.value = [];
  whereText.value = "";
  await loadFields(t.rescatalog_record_id);
}

/* ============ Step2 字段 ============ */
interface FieldItem {
  name: string;
  type: string;
  desc: string;
}
const fieldOptions = ref<FieldItem[]>([]);
const selectedFields = ref<FieldItem[]>([]);
const fieldLoading = ref(false);

async function loadFields(rescatalog_id: string) {
  // DW 直连库：没有资料集ID，按物理表名直接从 DW 库查字段+备注
  if (form.data_layer === "DW") {
    if (!form.table_code) {
      fieldOptions.value = [];
      return;
    }
    fieldLoading.value = true;
    try {
      const res: any = await selectDwTables(form.table_code);
      const arr = Array.isArray(res) ? res : res?.data || [];
      fieldOptions.value = arr
        .map((c: any) => ({
          name: c.column_name || c.COLUMN_NAME || "",
          type: (c.data_type || c.DATA_TYPE || "string").toLowerCase(),
          desc: c.column_comment || c.COLUMN_COMMENT || "",
        }))
        .filter((f: FieldItem) => f.name);
    } catch (e) {
      fieldOptions.value = [];
    } finally {
      fieldLoading.value = false;
    }
    return;
  }
  if (!rescatalog_id) {
    fieldOptions.value = [];
    return;
  }
  fieldLoading.value = true;
  try {
    const res: any = await selectMetaDataByRescatalogId({ rescatalog_id });
    const arr = Array.isArray(res) ? res : res?.data || [];
    fieldOptions.value = arr.map((m: any) => ({
      name: m.metadata_code || m.metadata_name_en || m.en_name,
      type: (m.data_type || m.metadata_type || "string").toLowerCase(),
      desc: m.metadata_name || m.cn_name || "",
    })).filter((f: FieldItem) => f.name);
  } catch (e) {
    fieldOptions.value = [];
  } finally {
    fieldLoading.value = false;
  }
}
const isSelected = (name: string) => selectedFields.value.some((f) => f.name === name);
function toggleField(f: FieldItem) {
  if (isSelected(f.name)) selectedFields.value = selectedFields.value.filter((x) => x.name !== f.name);
  else selectedFields.value.push(f);
}
function selectAllFields() {
  selectedFields.value = [...fieldOptions.value];
}
function clearFields() {
  selectedFields.value = [];
}

/* ============ Step3 筛选条件（自由文本 where） ============ */
// 用户直接输入 where 之后的筛选条件；上方固定展示「select 选中字段 from 表名 where」作为 SQL 前缀提示
const whereText = ref("");
const wherePrefixFields = computed(() => selectedFields.value.map((f) => f.name).join(", ") || "*");
const wherePrefix = computed(
  () => `select ${wherePrefixFields.value} from ${form.table_code || "表名"} where`,
);
/* 筛选条件安全校验：只允许查询条件相关语句，禁止改变 SQL 语态的关键字与语句分隔/注释符 */
const FORBIDDEN_SQL_KEYWORDS = [
  "insert", "update", "delete", "drop", "alter", "truncate", "create", "replace", "merge", "rename",
  "grant", "revoke", "commit", "rollback", "savepoint", "begin", "transaction", "lock", "unlock",
  "exec", "execute", "call", "declare", "prepare", "deallocate", "into", "outfile", "dumpfile",
  "load_file", "xp_cmdshell", "sleep", "benchmark", "waitfor", "shutdown", "union", "set",
];
const FORBIDDEN_SQL_SYMBOLS = [";", "--", "/*", "*/"];
/** 仅允许的模板指令（#if / #else / #end），其余 # 视为非法 */
const ALLOWED_HASH_DIRECTIVES = ["if", "else", "end"];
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
const whereError = computed(() => validateWhereText(whereText.value));

/* ============ 语法高亮（backdrop 叠层方案：透明文字 textarea 盖在高亮 pre 上） ============ */
const wherePreRef = ref<HTMLElement | null>(null);
function syncWhereScroll() {
  const el = whereInputRef.value;
  const pre = wherePreRef.value;
  if (el && pre) {
    pre.scrollTop = el.scrollTop;
    pre.scrollLeft = el.scrollLeft;
  }
}
function escapeHtml(s: string): string {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
/** 把 where 文本转成带高亮 span 的 HTML：模板指令 / $P. / &P. / :绑定 / 字符串 / 数字 / SQL关键词 */
function highlightWhere(src: string): string {
  if (!src) return "";
  // 注意：escapeHtml 之后源码中的 &P. 已变成 &amp;P.，所以 rawP 分支匹配 &amp;P.
  const re =
    /(#(?:if|else|end)\b)|(&amp;P\.[A-Za-z_][A-Za-z0-9_]*)|(\$P\.[A-Za-z_][A-Za-z0-9_]*)|('[^']*')|(:[A-Za-z_][A-Za-z0-9_]*)|\b(and|or|not|like|between|in|is|null)\b|\b(\d+(?:\.\d+)?)\b/gi;
  let out = escapeHtml(src).replace(
    re,
    (m, dir, rawP, dollarP, str, bind, kw, num) => {
      if (dir) return `<span class="tk-dir">${dir}</span>`;
      if (rawP) return `<span class="tk-raw">${rawP}</span>`;
      if (dollarP) return `<span class="tk-param">${dollarP}</span>`;
      if (str) return `<span class="tk-str">${str}</span>`;
      if (bind) return `<span class="tk-bind">${bind}</span>`;
      if (kw) return `<span class="tk-kw">${kw}</span>`;
      if (num) return `<span class="tk-num">${num}</span>`;
      return m;
    },
  );
  // 结尾是换行时补一个空格，让 pre 渲染出最后一行高度，与 textarea 对齐
  if (out.endsWith("\n")) out += " ";
  return out;
}
const highlightedWhere = computed(() => highlightWhere(whereText.value));

/* 常用查询条件词 & 表字段提示：点击词条即在光标处插入 */
const COMMON_QUERY_KEYWORDS = [
  "and", "or", "not", "like", "between", "in", "is null", "is not null", ">", "<", ">=", "<=", "=", "!=", "(", ")",
];
/* 平台模板写法片段（与 dm 文件一致）：#if 条件块 / :name 绑定传参 / &P.name 原文拼接 */
const TEMPLATE_SNIPPETS = [
  { label: "#if 条件块", text: "#if ($P.field != '')" },
  { label: "#else", text: "#else" },
  { label: "#end", text: "#end" },
  { label: ":绑定参数", text: ":field" },
  { label: "&P.原文拼接", text: "&P.field" },
];
const whereInputRef = ref<HTMLTextAreaElement | null>(null);
function insertWhere(text: string) {
  const el = whereInputRef.value;
  if (!el) {
    const sep = whereText.value && !/\s$/.test(whereText.value) ? " " : "";
    whereText.value = `${whereText.value}${sep}${text}`;
    return;
  }
  const start = el.selectionStart ?? whereText.value.length;
  const end = el.selectionEnd ?? start;
  const before = whereText.value.slice(0, start);
  const after = whereText.value.slice(end);
  // 插入前若紧邻的左侧不是空白且插入的不是比较/括号符号，补一个空格
  const needSpace = !!before && !/\s$/.test(before) && !/^[<>=!(),]/.test(text);
  const insert = (needSpace ? " " : "") + text;
  whereText.value = before + insert + after;
  nextTick(() => {
    el.focus();
    const pos = start + insert.length;
    el.setSelectionRange(pos, pos);
  });
}

/* ============ Step4 输出格式 / 接口定义 ============ */
const contentTypeByFormat = (fmt: string) =>
  fmt === "csv" ? "text/csv" : fmt === "xlsx" ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" : "application/json";
/* 存储的 api_url 后缀随输出格式变化（仅元数据展示；实际调用路径仍为 /data/Api.json?format=xx） */
const urlByFormat = (fmt: string) => `/data/Api.${fmt || "json"}`;
function setFormat(fmt: string) {
  form.output_format = fmt;
  form.content_type = contentTypeByFormat(fmt);
  form.api_url = urlByFormat(fmt);
}
function genUrl() {
  form.api_url = urlByFormat(form.output_format);
  form.http_method = "GET";
}

/** GET 调用 URL 预览：路径后缀随输出格式（/data/Api.json|csv|xlsx），query 拼 api_id + where 条件 + start/limit */
const fullApiUrl = computed(() => {
  const base = urlByFormat(form.output_format);
  const qp = new URLSearchParams();
  qp.set("action", "invoke");
  if (form.api_id) {
    qp.set("api_id", form.api_id);
  } else if (form.table_code) {
    if (form.data_layer) qp.set("layer", form.data_layer);
    qp.set("table", form.table_code);
  } else {
    return "";
  }
  qp.set("format", form.output_format || "json");
  // 筛选条件为自由文本 where，无法序列化成 query 参数；调用时只传 api_id + 分页
  // 仅在勾选分页时传递 start/limit；未勾选则后端返回全部
  if (form.page_flag === "10") {
    qp.set("start", "1");
    qp.set("limit", "10");
  }
  return `${window.location.origin}/sunsheen_system/service${base}?${qp.toString()}`;
});
async function copyApiUrl() {
  if (!fullApiUrl.value) {
    ElMessage.warning("请先填写接口信息");
    return;
  }
  try {
    await navigator.clipboard.writeText(fullApiUrl.value);
    ElMessage.success("已复制，可直接粘到浏览器地址栏访问");
  } catch {
    const ta = document.createElement("textarea");
    ta.value = fullApiUrl.value;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand("copy");
    document.body.removeChild(ta);
    ElMessage.success("已复制");
  }
}

/* IP 白名单 */
const ipInput = ref("");
const ips = ref<string[]>([]);
function isValidIpOrCidr(ip: string): boolean {
  const parts = ip.trim().split("/");
  const v4 = /^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$/;
  if (!v4.test(parts[0])) return false;
  if (!parts[0].split(".").every((n) => +n >= 0 && +n <= 255)) return false;
  if (parts.length === 2) {
    const m = +parts[1];
    if (m < 0 || m > 32) return false;
  }
  return parts.length === 1 || parts.length === 2;
}
function addIp() {
  const v = ipInput.value.trim();
  if (!isValidIpOrCidr(v)) {
    ElMessage.warning("IP 格式无效（支持 IPv4 与 CIDR，如 192.168.1.0/24）");
    return;
  }
  if (ips.value.includes(v)) {
    ElMessage.warning("该 IP / 网段已存在");
    return;
  }
  ips.value.push(v);
  ipInput.value = "";
}
function removeIp(i: number) {
  ips.value.splice(i, 1);
}

/* ============ 编辑回显 ============ */
async function loadForEdit() {
  if (props.mode !== "edit" || !props.apiId) return;
  const res: any = await selectApiById(props.apiId);
  // selectApiById 返回 { main: 单条对象, fields: [], conditions: [], ips: [] }
  const main = res?.main || {};
  if (main) Object.assign(form, defaultForm(), main);

  // bdst_api_interface 表 DDL 没有 rescatalog_id 字段，保存时丢失，编辑时需要靠 table_code 从表列表反查
  // 先按 data_layer 加载表列表
  if (form.data_layer) await loadTables(form.data_layer);
  // 从 tableList 按 table_code 反查选中行（用于高亮与 loadFields）
  if (form.table_code) {
    const matched = tableList.value.find((t) => t.table_code === form.table_code);
    if (matched) {
      selectedTableKey.value = matched.uid || "";
      if (!form.rescatalog_id) form.rescatalog_id = matched.rescatalog_record_id || "";
    }
  }

  // 字段选项加载：DW 无资料集ID，改为按物理表名查；ODS 仍按资料集查
  if (form.table_code || form.rescatalog_id) await loadFields(form.rescatalog_id);

  // 已选字段回显
  const fields = res?.fields || [];
  selectedFields.value = fields.map((f: any) => ({
    name: f.field_name,
    type: f.field_type || "string",
    desc: f.field_alias || f.field_desc || "",
  }));

  // 筛选条件回显：自由文本 where 存为 operator=RAW 的单行条件
  const conditions = res?.conditions || [];
  const rawCond = conditions.find(
    (c: any) => String(c.operator || "").toUpperCase() === "RAW" || c.field_name === "__RAW_WHERE__",
  );
  whereText.value = rawCond ? rawCond.condition_value || "" : "";

  // IP 白名单回显
  ips.value = (res?.ips || []).map((x: any) => x.ip_value || x);

  // 让高亮的表行居中（等 DOM 渲染完再滚）
  await nextTick();
  const activeRow = document.querySelector<HTMLElement>(".table-item.active");
  if (activeRow) activeRow.scrollIntoView({ behavior: "smooth", block: "center" });
}

/* 打开时初始化 */
watch(visible, async (v) => {
  if (!v) return;
  Object.assign(form, defaultForm());
  selectedTableKey.value = "";
  selectedFields.value = [];
  fieldOptions.value = [];
  tableList.value = [];
  whereText.value = "";
  ips.value = [];
  if (props.mode === "edit") {
    await loadForEdit();
  } else {
    await loadTables("ODS");
  }
});

/* ============ 保存 ============ */
const saving = ref(false);
async function handleSave() {
  if (!form.api_name.trim()) return ElMessage.warning("请填写接口名称");
  if (!form.table_code) return ElMessage.warning("请先选择数据表");
  if (!selectedFields.value.length) return ElMessage.warning("请至少勾选一个输出字段");
  if (!ips.value.length) return ElMessage.warning("请至少配置一个 IP 白名单");
  saving.value = true;
  try {
    const mainData = {
      ...form,
      api_url: urlByFormat(form.output_format), // 后缀随输出格式：/data/Api.json | .csv | .xlsx
      content_type: form.content_type || contentTypeByFormat(form.output_format),
    };
    const fields = selectedFields.value.map((f, i) => ({
      field_name: f.name,
      field_alias: f.desc,
      field_type: f.type,
      field_desc: f.desc,
      field_seq: i,
    }));
    // 筛选条件安全校验：禁止改变 SQL 语态的关键字/语句分隔/注释符
    if (whereError.value) {
      ElMessage.warning(whereError.value);
      return;
    }
    // 筛选条件改为自由文本 where：非空则存为单行 RAW 条件（operator=RAW），后端直接拼到 WHERE 之后
    const rawWhere = whereText.value.trim();
    const condRows = rawWhere
      ? [{
          node_kind: "0",
          parent_id: "0",
          logic: "",
          field_name: "__RAW_WHERE__",
          operator: "RAW",
          condition_value: rawWhere,
          connector: "AND",
          condition_seq: 0,
        }]
      : [];
    // 一次性保存：主表 + 字段 + 条件 + IP，后端一个事务完成，替代前端串行 N 次调用
    const r: any = await saveApiFull({
      mode: props.mode,
      api_id: form.api_id,
      main: mainData,
      fields,
      conditions: condRows,
      ips: ips.value,
    });
    const apiId = r?.api_id || r?.data?.api_id;
    if (apiId) form.api_id = apiId;
    ElMessage.success("保存成功");
    emit("saved");
  } catch (e: any) {
    ElMessage.error("保存失败：" + (e?.message || "未知错误"));
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <ss:HDialog
    v-model="visible"
    :title="mode === 'add' ? '新增数据 API 接口' : '编辑数据 API 接口'"
    width="1180px"
    top="5vh"
    :close-on-click-modal="false"
  >
    <div class="dialog-body">
      <!-- 顶部步骤条 -->
      <div class="steps-bar">
        <div class="step done"><div class="step-num">1</div>选择数据源</div>
        <div class="step-line" />
        <div class="step done"><div class="step-num">2</div>选择表与字段</div>
        <div class="step-line" />
        <div class="step active"><div class="step-num">3</div>设置筛选条件</div>
        <div class="step-line" />
        <div class="step"><div class="step-num">4</div>定义输出格式</div>
      </div>

      <div class="main-container">
        <!-- 左列：Step1 + Step2 -->
        <div class="left-col">
          <div class="panel">
            <div class="panel-title"><span class="badge">1</span> 数据源 / 数据层</div>
            <div class="ds-cards">
              <div class="ds-card" :class="{ active: form.data_layer === 'ODS' }" @click="switchDS('ODS')">
                <div class="ds-icon">🗄️</div>
                <div>ODS</div>
                <div class="ds-desc">原始贴源层</div>
              </div>
              <div class="ds-card" :class="{ active: form.data_layer === 'DW' }" @click="switchDS('DW')">
                <div class="ds-icon">📚</div>
                <div>DW</div>
                <div class="ds-desc">数据仓库层</div>
              </div>
            </div>
            <div class="api-name-row">
              <ss:HTextField label="接口名称" prop="api_name" v-model="form.api_name" placeholder="请输入接口名称（必填）" clearable />
            </div>
            <div class="search-box">
              <el-input v-model="tableKeyword" placeholder="搜索表名 / 描述" size="small" :prefix-icon="Search" clearable />
            </div>
            <div class="table-list" v-loading="tableLoading">
              <div v-if="!filteredTables.length" class="empty-row">暂无资料集</div>
              <div
                v-for="t in filteredTables"
                :key="t.uid"
                class="table-item"
                :class="{ active: selectedTableKey === t.uid }"
                @click="selectTable(t)"
              >
                <div class="table-name">{{ t.table_code }}</div>
                <div class="table-desc">{{ t.table_name || t.rescatalog_name }}</div>
              </div>
            </div>
          </div>

          <div class="panel">
            <div class="panel-title">
              <span class="badge">2</span> 数据对象与字段
              <span class="count">已选 {{ selectedFields.length }} 个字段</span>
            </div>
            <div class="field-header">
              <el-button size="small" @click="selectAllFields" :disabled="!fieldOptions.length">全选</el-button>
              <el-button size="small" @click="clearFields" :disabled="!selectedFields.length">清空</el-button>
            </div>
            <div class="field-list" v-loading="fieldLoading">
              <div v-if="!fieldOptions.length" class="empty-row">请先在左侧选择一个表</div>
              <div
                v-for="f in fieldOptions"
                :key="f.name"
                class="field-item"
                :class="{ checked: isSelected(f.name) }"
                @click="toggleField(f)"
              >
                <el-checkbox :model-value="isSelected(f.name)" @click.stop />
                <span class="field-name">{{ f.name }}</span>
                <span class="field-type">{{ f.type }}</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 右列：Step3 + Step4 -->
        <div class="right-col">
          <div class="panel">
            <div class="panel-title"><span class="badge">3</span> 筛选条件</div>
            <div class="where-prefix">{{ wherePrefix }}</div>
            <div class="where-editor">
              <pre ref="wherePreRef" class="where-highlight" aria-hidden="true" v-html="highlightedWhere"></pre>
              <textarea
                ref="whereInputRef"
                v-model="whereText"
                class="where-input hl"
                rows="4"
                spellcheck="false"
                placeholder="输入 where 之后的筛选条件，如 test_int > 2 and test2 like '%增量%'；支持 #if / :参数 / &P. 模板写法；留空表示不筛选"
                @scroll="syncWhereScroll"
              ></textarea>
            </div>
            <div v-if="whereError" class="where-error">{{ whereError }}</div>
            <div class="where-hints">
              <span class="hint-label">常用词：</span>
              <span v-for="kw in COMMON_QUERY_KEYWORDS" :key="kw" class="hint-chip" @mousedown.prevent @click="insertWhere(kw)">{{ kw }}</span>
            </div>
            <div v-if="fieldOptions.length" class="where-hints">
              <span class="hint-label">表字段：</span>
              <span v-for="f in fieldOptions" :key="f.name" class="hint-chip field" :title="f.desc" @mousedown.prevent @click="insertWhere(f.name)">{{ f.name }}</span>
            </div>
            <div class="where-hints">
              <span class="hint-label">模板：</span>
              <span v-for="s in TEMPLATE_SNIPPETS" :key="s.label" class="hint-chip syntax" @mousedown.prevent @click="insertWhere(s.text)">{{ s.label }}</span>
            </div>
          </div>

          <div class="panel">
            <div class="panel-title"><span class="badge">4</span> 输出格式与接口定义</div>
            <div class="format-cards">
              <div class="format-card" :class="{ active: form.output_format === 'json' }" @click="setFormat('json')">
                <div class="format-icon">📄</div>
                <div class="fmt-name">JSON</div>
                <div class="fmt-desc">application/json</div>
              </div>
              <div class="format-card" :class="{ active: form.output_format === 'csv' }" @click="setFormat('csv')">
                <div class="format-icon">📄</div>
                <div class="fmt-name">CSV</div>
                <div class="fmt-desc">text/csv</div>
              </div>
              <div class="format-card" :class="{ active: form.output_format === 'xlsx' }" @click="setFormat('xlsx')">
                <div class="format-icon">📊</div>
                <div class="fmt-name">Excel</div>
                <div class="fmt-desc">.xlsx 文件</div>
              </div>
            </div>
            <div class="options-row">
              <el-checkbox v-model="form.page_flag" true-value="10" false-value="00" label="支持分页" />
            </div>

            <!-- 接口定义：直接平铺在输出格式下面，不再切换 -->
            <ss:HFormPanel :model="form" label-width="100px" style="background: transparent">
              <ss:HComboField
                label="请求方法"
                :options="[{ label: 'GET', value: 'GET' }]"
                v-model="form.http_method"
              />
              <ss:HTextField label="接口 URL" prop="api_url" v-model="form.api_url" placeholder="/data/Api.json" clearable />
              <div class="url-helper">
                <el-button size="small" @click="genUrl">自动生成 URL</el-button>
                <span class="url-hint">框架固定入口 /data/Api.json（GET，query 参数传 api_id），可手动覆盖</span>
              </div>
              <ss:HTextField label="表备注" v-model="form.table_remark" placeholder="表备注" clearable />
            </ss:HFormPanel>
            <div class="preview-label">浏览器可直接访问的接口地址（复制后粘到浏览器地址栏）</div>
            <div class="url-callable">
              <el-input :model-value="fullApiUrl" readonly size="small" placeholder="填写接口信息后自动生成">
                <template #append>
                  <el-button @click="copyApiUrl">复制</el-button>
                </template>
              </el-input>
              <div class="url-tip">
                筛选条件以 SQL 形式固定在接口配置中（即 where 之后的内容），调用时无需再传条件参数。
                返回效果：JSON → 浏览器直接展示数据；CSV → 文本；Excel → 下载文件。
                需接口已发布，且访问 IP 在白名单内。
              </div>
            </div>

            <!-- IP 白名单 -->
            <div class="ip-whitelist">
              <div class="ip-title">🛡️ 接口 IP 访问白名单</div>
              <div class="ip-add">
                <el-input v-model="ipInput" placeholder="输入 IP 或 CIDR (如 192.168.1.1 或 192.168.1.0/24)" size="small" @keyup.enter="addIp" />
                <el-button type="primary" size="small" @click="addIp">新增</el-button>
              </div>
              <div class="ip-list">
                <span v-if="!ips.length" class="ip-empty">尚未配置白名单，请至少添加一个 IP / CIDR</span>
                <span v-for="(ip, i) in ips" :key="i" class="ip-tag">
                  🛡️ {{ ip }}
                  <span class="remove" @click="removeIp(i)">✕</span>
                </span>
              </div>
            </div>

            <!-- 测试运行 -->
            <TestRunPanel
              :table="form.table_code"
              :layer="form.data_layer"
              :fields="selectedFields"
              :where-text="whereText"
              :format="form.output_format"
              :page-flag="form.page_flag"
            />
          </div>
        </div>
      </div>
    </div>

    <template #footer>
      <ss:HButton @click="visible = false">
        <ss:HIcon><Close /></ss:HIcon>
        取消
      </ss:HButton>
      <ss:HButton type="primary" :loading="saving" @click="handleSave">
        <ss:HIcon><Check /></ss:HIcon>
        保存接口
      </ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
.dialog-body {
  height: 72vh;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 0 4px;
}
/* 步骤条固定不滚动，高度全部留给下方左右两列 */
.steps-bar {
  flex: 0 0 auto;
  background: #fff;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  border-radius: 6px;
  border: 1px solid #e2e8f0;
  margin-bottom: 14px;
}
.step {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #64748b;
  font-size: 13px;
}
.step-num {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  color: #fff;
  font-size: 12px;
}
.step.active .step-num {
  background: var(--primary, #2563eb);
}
.step.done .step-num {
  background: var(--success, #10b981);
}
.step-line {
  flex: 1;
  height: 2px;
  background: #e2e8f0;
  margin: 0 10px;
}
.main-container {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 340px 1fr;
  /* minmax(0,1fr)：行高严格等于容器高度，不被内容撑破，超出部分由两列各自滚动 */
  grid-template-rows: minmax(0, 1fr);
  gap: 14px;
}
/* 左右两列由 grid 拉伸为等高（对齐到最长一侧）；
   各自独立滚动，不压缩内部面板，避免左列字段面板被挤没 */
.left-col,
.right-col {
  min-height: 0;
  overflow-y: auto;
}
.panel {
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  padding: 14px;
  margin-bottom: 14px;
}
.where-prefix {
  background: #0f172a;
  border: 1px solid #334155;
  border-bottom: none;
  border-radius: 6px 6px 0 0;
  padding: 8px 10px;
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12.5px;
  color: #94a3b8;
  word-break: break-all;
}
.where-editor {
  position: relative;
}
/* 高亮层与输入层必须保持完全一致的盒模型/字体，文字才能逐字对齐 */
.where-highlight,
.where-input {
  width: 100%;
  box-sizing: border-box;
  border: 1px solid #334155;
  border-radius: 0 0 6px 6px;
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
} /* and / or / not / like / in ... */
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
.where-hints {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 8px;
}
.hint-label {
  font-size: 12px;
  color: #64748b;
}
.hint-chip {
  display: inline-block;
  padding: 2px 8px;
  border: 1px solid #cbd5e1;
  border-radius: 12px;
  background: #f8fafc;
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12px;
  color: #334155;
  cursor: pointer;
  user-select: none;
}
.hint-chip:hover {
  border-color: var(--primary, #2563eb);
  color: var(--primary, #2563eb);
  background: #eff6ff;
}
.hint-chip.field {
  background: #f0fdf4;
  border-color: #bbf7d0;
  color: #15803d;
}
.hint-chip.field:hover {
  background: #dcfce7;
  border-color: #16a34a;
  color: #166534;
}
.hint-chip.syntax {
  background: #fef3c7;
  border-color: #fde68a;
  color: #b45309;
}
.hint-chip.syntax:hover {
  background: #fde68a;
  border-color: #f59e0b;
  color: #92400e;
}
.where-syntax {
  margin-top: 8px;
  font-size: 12px;
  color: #64748b;
  line-height: 1.7;
}
.where-syntax code {
  background: #f1f5f9;
  border-radius: 4px;
  padding: 1px 5px;
  font-family: "JetBrains Mono", Consolas, monospace;
  color: #334155;
}
.panel-title {
  font-weight: 600;
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}
.panel-title .badge {
  background: var(--primary, #2563eb);
  color: #fff;
  width: 20px;
  height: 20px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
}
.panel-title .count {
  margin-left: auto;
  color: #64748b;
  font-size: 12px;
  font-weight: normal;
}
.ds-cards {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 12px;
}
.ds-card {
  border: 2px solid #e2e8f0;
  border-radius: 8px;
  padding: 12px;
  text-align: center;
  cursor: pointer;
  transition: all 0.15s;
}
.ds-card:hover {
  border-color: var(--primary, #2563eb);
  background: #eff6ff;
}
.ds-card.active {
  border-color: var(--primary, #2563eb);
  background: #eff6ff;
  color: var(--primary, #2563eb);
  font-weight: 600;
}
.ds-icon {
  font-size: 20px;
  margin-bottom: 4px;
}
.ds-desc {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}
.api-name-row {
  margin: 10px 0;
}
.search-box {
  margin-bottom: 10px;
}
.table-list {
  max-height: 220px;
  overflow-y: auto;
}
.table-item {
  padding: 8px 10px;
  border-radius: 6px;
  cursor: pointer;
  border: 1px solid transparent;
  margin-bottom: 3px;
}
.table-item:hover {
  background: #f8fafc;
}
.table-item.active {
  background: #eff6ff;
  border-color: var(--primary, #2563eb);
  color: var(--primary, #2563eb);
  font-weight: 500;
}
.table-name {
  font-weight: 500;
  font-size: 13px;
}
.table-desc {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}
.empty-row {
  color: #94a3b8;
  padding: 12px;
  text-align: center;
  font-size: 12px;
}
.field-header {
  display: flex;
  gap: 6px;
  margin-bottom: 10px;
}
.field-list {
  max-height: 300px;
  overflow-y: auto;
}
.field-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 4px;
  border-radius: 4px;
  cursor: pointer;
}
.field-item:hover {
  background: #f8fafc;
}
.field-item.checked {
  background: #eff6ff;
}
.field-name {
  flex: 1;
  font-size: 13px;
}
.field-type {
  font-size: 11px;
  color: #64748b;
  background: #f1f5f9;
  padding: 2px 6px;
  border-radius: 4px;
}
.format-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-bottom: 14px;
}
.format-card {
  border: 2px solid #e2e8f0;
  border-radius: 8px;
  padding: 14px;
  text-align: center;
  cursor: pointer;
  transition: all 0.15s;
}
.format-card:hover {
  border-color: var(--primary, #2563eb);
}
.format-card.active {
  border-color: var(--primary, #2563eb);
  background: #eff6ff;
}
.format-icon {
  font-size: 24px;
  margin-bottom: 4px;
}
.fmt-name {
  font-weight: 600;
  font-size: 13px;
}
.fmt-desc {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}
.options-row {
  display: flex;
  gap: 18px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}
.preview-label {
  font-size: 12px;
  color: #64748b;
  margin: 12px 0 6px;
}
.url-callable {
  background: #f8fafc;
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px dashed #cbd5e1;

  .url-tip {
    font-size: 12px;
    color: #64748b;
    margin-top: 6px;
    line-height: 1.6;

    code {
      background: #e2e8f0;
      padding: 1px 5px;
      border-radius: 3px;
      font-family: "JetBrains Mono", Consolas, monospace;
      font-size: 11.5px;
      word-break: break-all;
    }
  }
}
.ip-whitelist {
  background: #f8fafc;
  padding: 14px;
  border-radius: 8px;
  border: 1px dashed #e2e8f0;
  margin-top: 14px;
}
.ip-title {
  font-weight: 600;
  margin-bottom: 10px;
  font-size: 13px;
}
.ip-add {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}
.ip-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
.ip-tag {
  background: #fff;
  border: 1px solid #e2e8f0;
  padding: 5px 9px;
  border-radius: 4px;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.ip-tag .remove {
  color: var(--danger, #ef4444);
  cursor: pointer;
  font-weight: bold;
}
.ip-empty {
  font-size: 12px;
  color: #64748b;
}
.step4-tabs :deep(.el-tabs__header) {
  margin-bottom: 12px;
}
.url-helper {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 0 12px 100px;
}
.url-hint {
  font-size: 12px;
  color: #94a3b8;
}
</style>
