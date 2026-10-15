<template>
  <div class="dw-create-page">
    <div class="page-header">
      <div class="page-title">
        <div class="icon">🗄️</div>
        <div>
          DW 数据仓库 · 建表
          <div class="sub">选择 ODS 目录与表，调整字段后建到 DW 库</div>
        </div>
      </div>
    </div>

    <div class="layout">
      <!-- 左：ODS 目录树 -->
      <div class="panel tree-panel">
        <div class="panel-title">ODS 目录</div>
        <el-input v-model="treeKeyword" placeholder="搜索目录" size="small" clearable class="tree-search" />
        <div class="tree-wrap" v-loading="treeLoading">
          <el-tree
            ref="treeRef"
            :data="treeData"
            :props="treeProps"
            node-key="id"
            highlight-current
            default-expand-all
            :filter-node-method="filterTreeNode"
            @node-click="handleNodeClick"
          >
            <template #default="{ data }">
              <span class="tree-node">{{ data.text }}</span>
            </template>
          </el-tree>
        </div>
      </div>

      <!-- 右：表清单 + 字段编辑 -->
      <div class="right-col">
        <div class="panel">
          <div class="panel-title">
            选择 ODS 表
            <span class="count">共 {{ filteredTables.length }} 张</span>
          </div>
          <el-input v-model="tableKeyword" placeholder="按表名 / 中文名搜索" size="small" clearable class="table-search" />
          <div class="table-list" v-loading="tableLoading">
            <div v-if="!filteredTables.length" class="empty-row">
              {{ currentNodeId ? "该目录下暂无表" : "请先在左侧选择目录" }}
            </div>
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
            表信息与字段
            <span class="count">已选 {{ fields.length }} 个字段</span>
          </div>

          <div class="form-row">
            <div class="form-group">
              <label class="required">表英文名</label>
              <el-input v-model="form.table_code" placeholder="物理表名，如 dw_order_info" clearable />
            </div>
            <div class="form-group">
              <label class="required">表注释</label>
              <el-input v-model="form.table_name" placeholder="写入表注释，如 订单信息表" clearable />
            </div>
          </div>

          <div class="field-toolbar">
            <span class="field-tip">字段名与类型为必填；类型可选，长度对 decimal 填 “精度,小数位”</span>
            <el-button type="primary" size="small" @click="addField">添加字段</el-button>
          </div>

          <el-table :data="fields" border size="small" class="field-table" max-height="420">
            <el-table-column type="index" label="#" width="50" align="center" />
            <el-table-column label="字段名" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.field_name" size="small" placeholder="英文列名" />
              </template>
            </el-table-column>
            <el-table-column label="字段注释" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.field_comment" size="small" placeholder="中文注释" />
              </template>
            </el-table-column>
            <el-table-column label="类型" width="150">
              <template #default="{ row }">
                <el-select v-model="row.data_type" size="small" placeholder="类型">
                  <el-option v-for="t in typeOptions" :key="t" :label="t" :value="t" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="长度" width="120">
              <template #default="{ row }">
                <el-input v-model="row.data_length" size="small" placeholder="如 64" />
              </template>
            </el-table-column>
            <el-table-column label="是否为空" width="110" align="center">
              <template #default="{ row }">
                <el-select v-model="row.nullable" size="small">
                  <el-option label="是" value="Y" />
                  <el-option label="否" value="N" />
                </el-select>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center">
              <template #default="{ $index }">
                <el-button link type="danger" size="small" @click="removeField($index)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <div class="empty-row">暂无字段，请选择 ODS 表自动加载，或点击「添加字段」手动创建</div>
            </template>
          </el-table>

          <div class="footer-bar">
            <el-button @click="resetAll">重置</el-button>
            <el-button type="primary" :loading="creating" @click="handleCreate">建表</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from "vue"
import { ElMessage } from "element-plus"
import { getRescatalogType, selectMetaDataByRescatalogId } from "@/api/rescatalog/rescatalogType"
import { selectRescatalogByType, createDwTable } from "@/api/rescatalog/apiInterface"

interface TreeNode {
  id: string | number
  text: string
  children?: TreeNode[]
}

interface FieldRow {
  field_name: string
  field_comment: string
  data_type: string
  data_length: string
  nullable: string
}

const treeData = ref<TreeNode[]>([])
const treeLoading = ref(false)
const treeKeyword = ref("")
const treeRef = ref()
const treeProps = { children: "children", label: "text" }

const currentNodeId = ref<string | number>("")
const tableList = ref<any[]>([])
const tableLoading = ref(false)
const tableKeyword = ref("")
const selectedTableKey = ref("")

const form = reactive({ table_code: "", table_name: "" })
const fields = ref<FieldRow[]>([])
const creating = ref(false)

// 仅列出后端 DatabaseDialect 对达梦（Oracle 口径）有明确映射的类型，
// 不在列表内的类型会退化成 VARCHAR2(255)，避免建表结果与所选类型不一致
const typeOptions = [
  "VARCHAR", "NVARCHAR", "CHAR", "INT", "INTEGER", "BIGINT", "DECIMAL", "NUMERIC",
  "DATE", "DATETIME", "TIMESTAMP", "TEXT", "CLOB", "BLOB",
]

const filteredTables = computed(() => {
  const kw = tableKeyword.value.trim().toLowerCase()
  if (!kw) return tableList.value
  return tableList.value.filter(
    (t) =>
      String(t.table_code || "").toLowerCase().includes(kw) ||
      String(t.table_name || t.rescatalog_name || "").toLowerCase().includes(kw),
  )
})

watch(treeKeyword, (v) => treeRef.value?.filter(v))

function filterTreeNode(value: string, data: TreeNode) {
  if (!value) return true
  return String(data.text || "").toLowerCase().includes(value.toLowerCase())
}

const ROOT_NODE_ID = "A"

/** 后端 TreeData 返回 { data: { id, text }, children } 结构，拍平成 el-tree 用的 { id, text, children } */
function formatTreeNodes(list: any[]): TreeNode[] {
  return (list ?? []).map((item) => ({
    id: String(item?.data?.id ?? item?.id ?? ""),
    text: String(item?.data?.text ?? item?.text ?? ""),
    children: formatTreeNodes(item?.children ?? []),
  }))
}

/* 左侧：ODS 目录树（belongto='A'） */
async function loadTree() {
  treeLoading.value = true
  try {
    const res: any = await getRescatalogType("", "A")
    const arr = Array.isArray(res) ? res : res?.data || []
    treeData.value = [{ id: ROOT_NODE_ID, text: "全部资料集", children: formatTreeNodes(arr) }]
  } catch (e) {
    treeData.value = [{ id: ROOT_NODE_ID, text: "全部资料集", children: [] }]
  } finally {
    treeLoading.value = false
  }
}

function handleNodeClick(data: TreeNode) {
  currentNodeId.value = data.id
  tableKeyword.value = ""
  loadTables(data.id)
}

/* 右侧：目录下的 ODS 表 */
async function loadTables(typeId: string | number) {
  tableLoading.value = true
  try {
    // id: 目录分类ID（根节点 'A' 传空表示不按目录过滤）
    const res: any = await selectRescatalogByType(String(typeId) === "A" ? "" : String(typeId), "1", "A")
    const arr = Array.isArray(res) ? res : res?.data || []
    const seen = new Set<string>()
    tableList.value = arr
      .filter((r: any) => r.rescatalog_record_id && !seen.has(r.rescatalog_record_id) && seen.add(r.rescatalog_record_id))
      .map((r: any) => ({
        uid: r.rescatalog_record_id,
        rescatalog_record_id: r.rescatalog_record_id,
        table_code: r.table_code || r.rescatalog_en || r.rescatalog_code || "",
        table_name: r.table_name || r.rescatalog_name || "",
        rescatalog_name: r.rescatalog_name || "",
      }))
  } catch (e) {
    tableList.value = []
  } finally {
    tableLoading.value = false
  }
}

/* 选表 → 带出表名与字段 */
async function selectTable(t: any) {
  selectedTableKey.value = t.uid
  form.table_code = t.table_code || ""
  form.table_name = t.table_name || t.rescatalog_name || ""
  await loadFields(t.rescatalog_record_id)
}

async function loadFields(rescatalogId: string) {
  fields.value = []
  if (!rescatalogId) return
  try {
    const res: any = await selectMetaDataByRescatalogId({ rescatalog_id: rescatalogId })
    const arr = Array.isArray(res) ? res : res?.data || []
    fields.value = arr
      .map((m: any) => ({
        field_name: m.metadata_code || m.name_item || "",
        field_comment: m.metadata_name || "",
        data_type: String(m.data_type || "VARCHAR").toUpperCase(),
        data_length: m.data_scale != null && String(m.data_scale) !== ""
          ? `${m.data_length ?? ""},${m.data_scale}`
          : String(m.data_length ?? ""),
        nullable: "Y",
      }))
      .filter((f: FieldRow) => f.field_name)
  } catch (e) {
    fields.value = []
  }
}

function addField() {
  fields.value.push({ field_name: "", field_comment: "", data_type: "VARCHAR", data_length: "", nullable: "Y" })
}

function removeField(index: number) {
  fields.value.splice(index, 1)
}

function resetAll() {
  currentNodeId.value = ""
  selectedTableKey.value = ""
  tableList.value = []
  tableKeyword.value = ""
  form.table_code = ""
  form.table_name = ""
  fields.value = []
}

async function handleCreate() {
  if (!form.table_code.trim()) {
    ElMessage.warning("请填写表英文名")
    return
  }
  if (!fields.value.length) {
    ElMessage.warning("字段列表不能为空")
    return
  }
  const blank = fields.value.findIndex((f) => !f.field_name.trim())
  if (blank >= 0) {
    ElMessage.warning(`第 ${blank + 1} 行字段名不能为空`)
    return
  }
  const names = fields.value.map((f) => f.field_name.trim().toLowerCase())
  const dup = names.find((n, i) => names.indexOf(n) !== i)
  if (dup) {
    ElMessage.warning(`存在重复字段名：${dup}`)
    return
  }

  creating.value = true
  try {
    await createDwTable({
      table_code: form.table_code.trim(),
      table_name: form.table_name.trim(),
      fields: fields.value.map((f) => ({
        field_name: f.field_name.trim(),
        field_comment: f.field_comment,
        data_type: f.data_type,
        data_length: f.data_length,
        nullable: f.nullable,
      })),
    })
    ElMessage.success(`建表成功：${form.table_code.trim()}`)
  } catch (e: any) {
    // 建表失败（含 DW 库已存在同名表）保留当前填写内容，不清空、不刷新
    ElMessage.error(e?.message || "建表失败")
  } finally {
    creating.value = false
  }
}

onMounted(loadTree)
</script>

<style scoped>
.dw-create-page {
  padding: 16px;
  background: #f1f5f9;
  min-height: 100%;
}
.page-header {
  margin-bottom: 16px;
}
.page-title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 20px;
  font-weight: 700;
  color: #1e293b;
}
.page-title .icon {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: linear-gradient(135deg, #2563eb, #3b82f6);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
}
.page-title .sub {
  font-size: 12px;
  font-weight: 400;
  color: #94a3b8;
  margin-top: 2px;
}
.layout {
  display: flex;
  gap: 16px;
  align-items: flex-start;
}
.tree-panel {
  width: 260px;
  flex: 0 0 260px;
}
.right-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.panel {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 14px 16px;
}
.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
  margin-bottom: 10px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.panel-title .count {
  font-size: 12px;
  font-weight: 400;
  color: #64748b;
}
.tree-search,
.table-search {
  margin-bottom: 8px;
}
.tree-wrap {
  height: 560px;
  overflow: auto;
}
.tree-node {
  font-size: 13px;
}
.table-list {
  max-height: 220px;
  overflow: auto;
}
.table-item {
  padding: 8px 10px;
  border-radius: 8px;
  cursor: pointer;
  border: 1px solid transparent;
}
.table-item:hover {
  background: #eff6ff;
}
.table-item.active {
  background: #eff6ff;
  border-color: #93c5fd;
}
.table-name {
  font-size: 13px;
  font-weight: 600;
  color: #1e293b;
}
.table-desc {
  font-size: 12px;
  color: #94a3b8;
}
.empty-row {
  padding: 24px 10px;
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
}
.form-row {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}
.form-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.form-group label {
  font-size: 13px;
  color: #475569;
  font-weight: 600;
}
.form-group label.required::after {
  content: " *";
  color: #dc2626;
}
.field-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  gap: 12px;
}
.field-tip {
  font-size: 12px;
  color: #94a3b8;
}
.footer-bar {
  margin-top: 12px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
