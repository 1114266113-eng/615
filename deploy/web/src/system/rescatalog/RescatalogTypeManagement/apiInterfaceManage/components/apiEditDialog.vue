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
  selectRescatalogByType,
} from "@/api/rescatalog/apiInterface";
import ConditionTree from "./ConditionTree.vue";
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
  selectedFields.value = [];
  fieldOptions.value = [];
  filterRoot.value = null;
  await loadTables(layer);
}
async function loadTables(layer: string) {
  tableLoading.value = true;
  const belongTo = layer === "DW" ? "D" : "A";
  try {
    // 一次调用：传 belongto 走后端 SQL 的 mt.root_id 过滤，拿该数据源层下所有资料集
    const res: any = await selectRescatalogByType("", "1", belongTo);
    const arr = Array.isArray(res) ? res : res?.data || [];
    // 去重 + 映射
    const seen = new Set<string>();
    tableList.value = arr
      .filter((r: any) => r.rescatalog_record_id && !seen.has(r.rescatalog_record_id) && seen.add(r.rescatalog_record_id))
      .map((r: any) => ({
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
  // 用 rescatalog_record_id 唯一定位（table_code 可能为空导致多行误判）
  form.rescatalog_id = t.rescatalog_record_id;
  form.table_code = t.table_code;
  form.table_remark = t.table_name || t.rescatalog_name || "";
  form.target_connect_id = t.target_connect_id || "";
  form.api_url = `/data/Api.json`; // 统一入口，覆盖历史遗留
  selectedFields.value = [];
  filterRoot.value = null;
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

/* ============ Step3 条件树 ============ */
const condTreeRef = ref<InstanceType<typeof ConditionTree>>();
const filterRoot = ref<any>(null);
const rootLogic = computed({
  get: () => filterRoot.value?.logic || "AND",
  set: (v: string) => condTreeRef.value?.setRootLogic(v),
});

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
  // where 条件字段：递归扫 filterRoot 树，把所有叶子 {field, value} 拼进 query
  const walk = (node: any) => {
    if (!node) return;
    if (node.type === "0" || (node.field && node.value !== undefined && node.value !== null && node.value !== "")) {
      // 叶子：node_kind='0' 或有 field 的就是条件节点
      if (node.field && !qp.has(node.field)) {
        qp.set(node.field, String(node.value ?? ""));
      }
    }
    if (Array.isArray(node.conditions)) {
      node.conditions.forEach(walk);
    }
  };
  walk(filterRoot.value);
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
function rebuildTree(rows: any[]): any {
  if (!rows || !rows.length) return null;
  const map: Record<string, any> = {};
  rows.forEach((r) => {
    map[r.condition_id] = {
      id: r.condition_id,
      type: r.node_kind,
      logic: r.logic,
      field: r.field_name,
      op: r.operator,
      value: r.condition_value,
      connector: r.connector || "AND",
      conditions: [],
    };
  });
  let root: any = null;
  rows.forEach((r) => {
    const node = map[r.condition_id];
    if (r.parent_id === "0" || !r.parent_id) {
      root = node;
    } else if (map[r.parent_id]) {
      map[r.parent_id].conditions.push(node);
    }
  });
  return root;
}

async function loadForEdit() {
  if (props.mode !== "edit" || !props.apiId) return;
  const res: any = await selectApiById(props.apiId);
  // selectApiById 返回 { main: 单条对象, fields: [], conditions: [], ips: [] }
  const main = res?.main || {};
  if (main) Object.assign(form, defaultForm(), main);

  // bdst_api_interface 表 DDL 没有 rescatalog_id 字段，保存时丢失，编辑时需要靠 table_code 从表列表反查
  // 先按 data_layer 加载表列表
  if (form.data_layer) await loadTables(form.data_layer);
  // 从 tableList 按 table_code 反查 rescatalog_record_id（用于 loadFields）
  if (!form.rescatalog_id && form.table_code) {
    const matched = tableList.value.find((t) => t.table_code === form.table_code);
    if (matched) form.rescatalog_id = matched.rescatalog_record_id;
  }

  // 字段选项加载（依赖 rescatalog_id）
  if (form.rescatalog_id) await loadFields(form.rescatalog_id);

  // 已选字段回显
  const fields = res?.fields || [];
  selectedFields.value = fields.map((f: any) => ({
    name: f.field_name,
    type: f.field_type || "string",
    desc: f.field_alias || f.field_desc || "",
  }));

  // 条件树回显
  const conditions = res?.conditions || [];
  filterRoot.value = rebuildTree(conditions);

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
  selectedFields.value = [];
  fieldOptions.value = [];
  tableList.value = [];
  filterRoot.value = null;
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
    let apiId = form.api_id;
    if (props.mode === "add" || !apiId) {
      const r: any = await insertApi(mainData);
      apiId = r?.api_id || r?.data?.api_id || apiId;
    } else {
      await updateApi(mainData);
    }
    // 字段
    const fields = selectedFields.value.map((f, i) => ({
      field_name: f.name,
      field_alias: f.desc,
      field_type: f.type,
      field_desc: f.desc,
      field_seq: i,
    }));
    await saveApiFields(apiId, fields);
    // 条件
    const condRows = condTreeRef.value?.flatten() || [];
    await saveApiConditions(apiId, condRows);
    // IP
    await saveApiIps(apiId, ips.value);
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
                :key="t.rescatalog_record_id"
                class="table-item"
                :class="{ active: form.rescatalog_id === t.rescatalog_record_id }"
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
            <ConditionTree ref="condTreeRef" v-model="filterRoot" :fields="fieldOptions" />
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
              <el-checkbox v-model="form.async_flag" true-value="10" false-value="00" label="异步下载 (提交后返回 task_id)" />
              <el-checkbox v-model="form.page_flag" true-value="10" false-value="00" label="支持分页" />
              <el-checkbox v-model="form.compress_flag" true-value="10" false-value="00" label="结果压缩 (gzip)" />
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
                <span class="url-hint">框架固定入口 /data/Api.json（GET，query 参数传 api_id + where 条件），可手动覆盖</span>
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
                条件字段作为查询参数拼接，例如 <code>{{ fullApiUrl }}&字段名=值</code>。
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
              :filter-root="filterRoot"
              :format="form.output_format"
              :async-flag="form.async_flag"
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
  overflow: auto;
  padding: 0 4px;
}
.steps-bar {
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
  display: grid;
  grid-template-columns: 340px 1fr;
  gap: 14px;
}
.panel {
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  padding: 14px;
  margin-bottom: 14px;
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
