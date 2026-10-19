<template>
  <div class="dw-create-page">
    <div class="page-header">
      <div class="page-title">
        <div class="icon">🗄️</div>
        <div>
          DW 数据仓库 · 表管理
          <div class="sub">展示 DW 库全部物理表；点击某一行可查看该表的字段信息</div>
        </div>
      </div>
    </div>

    <!-- 主列表：DW 库全部表 -->
    <div class="panel">
      <div class="panel-title">
        DW 库表清单
        <span class="count">共 {{ filteredDwTables.length }} 张</span>
      </div>
      <el-input v-model="keyword" placeholder="按表英文名 / 表注释搜索" size="small" clearable class="table-search" />
      <el-table
        :data="filteredDwTables"
        v-loading="listLoading"
        border
        size="small"
        max-height="560"
        highlight-current-row
        @row-click="handleRowClick"
      >
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="table_code" label="表英文名" min-width="200" show-overflow-tooltip />
        <el-table-column prop="table_name" label="表注释" min-width="200" show-overflow-tooltip />
        <el-table-column prop="row_count" label="行数" width="100" align="right" />
        <el-table-column prop="field_count" label="字段数" width="90" align="center" />
        <template #empty>
          <div class="empty-row">DW 库暂无表</div>
        </template>
      </el-table>
    </div>

    <!-- 字段信息：点击上方列表行后展示（只读） -->
    <div class="panel" v-if="detailTableCode">
      <div class="panel-title">
        字段信息
        <span class="count">{{ detailTableCode }} · 共 {{ detailFields.length }} 个字段</span>
      </div>
      <el-table :data="detailFields" v-loading="detailLoading" border size="small" max-height="420">
        <el-table-column type="index" label="#" width="50" align="center" />
        <el-table-column prop="field_name" label="字段名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="field_comment" label="字段注释" min-width="180" show-overflow-tooltip />
        <el-table-column prop="data_type" label="类型" width="140" />
        <el-table-column prop="data_length" label="长度" width="110" align="center" />
        <el-table-column label="是否为空" width="100" align="center">
          <template #default="{ row }">{{ row.nullable === "N" ? "否" : "是" }}</template>
        </el-table-column>
        <template #empty>
          <div class="empty-row">该表暂无字段</div>
        </template>
      </el-table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue"
import { ElMessage } from "element-plus"
import { selectDwTableList, selectDwTableColumns } from "@/api/rescatalog/apiInterface"

interface FieldRow {
  field_name: string
  field_comment: string
  data_type: string
  data_length: string
  nullable: string
}

/* ==================== 主列表：DW 库全部表 ==================== */
const dwTables = ref<any[]>([])
const listLoading = ref(false)
const keyword = ref("")
const detailTableCode = ref("")
const detailFields = ref<FieldRow[]>([])
const detailLoading = ref(false)

/** 点击列表行：下方展示字段（只读） */
async function handleRowClick(row: any) {
  detailTableCode.value = row.table_code || ""
  detailFields.value = []
  if (!detailTableCode.value) return
  detailLoading.value = true
  try {
    const res: any = await selectDwTableColumns(row.table_code)
    const arr = Array.isArray(res) ? res : res?.data || []
    detailFields.value = arr.map((c: any) => ({
      field_name: c.field_name || "",
      field_comment: c.field_comment || "",
      data_type: String(c.data_type || "").toUpperCase(),
      data_length: c.data_length == null ? "" : String(c.data_length),
      nullable: c.nullable === "N" ? "N" : "Y",
    }))
  } catch (e: any) {
    ElMessage.error(e?.message || "字段加载失败")
  } finally {
    detailLoading.value = false
  }
}

const filteredDwTables = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return dwTables.value
  return dwTables.value.filter(
    (t) =>
      String(t.table_code || "").toLowerCase().includes(kw) ||
      String(t.table_name || "").toLowerCase().includes(kw),
  )
})

/** 加载 DW 库表清单 */
async function loadDwTables() {
  listLoading.value = true
  try {
    const res: any = await selectDwTableList()
    const arr = Array.isArray(res) ? res : res?.data || []
    dwTables.value = arr.map((r: any) => ({
      table_code: r.table_code || "",
      table_name: r.table_name || "",
      row_count: Number(r.row_count ?? 0),
      field_count: Number(r.field_count ?? 0),
    }))
  } catch (e: any) {
    dwTables.value = []
    ElMessage.error(e?.message || "DW 表清单加载失败")
  } finally {
    listLoading.value = false
  }
}

onMounted(loadDwTables)
</script>

<style scoped>
.dw-create-page {
  padding: 16px;
  background: #f1f5f9;
  min-height: 100%;
}
.page-header {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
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
.panel {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 14px 16px;
}
.panel + .panel {
  margin-top: 16px;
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
.table-search {
  margin-bottom: 8px;
}
.empty-row {
  padding: 24px 10px;
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
}
</style>
