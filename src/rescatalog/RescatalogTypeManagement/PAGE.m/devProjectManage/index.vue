<script lang="ts" setup>
import { ref, computed, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  selectProjectList,
  deleteProject,
  insertProject,
  updateProject,
} from "@/api/rescatalog/project";
import type { ProjectRow } from "@/api/rescatalog/project";
import ProjectEditDialog from "./components/projectEditDialog.vue";

/* ============ 搜索区 ============ */
const searchForm = ref({
  project_name: "",
  project_code: "",
  project_state: "",
});

/* ============ 列表 ============ */
const allData = ref<ProjectRow[]>([]);
const loading = ref(false);
const currentPage = ref(1);
const pageSize = ref(10);

const tableData = computed(() => {
  const s = (currentPage.value - 1) * pageSize.value;
  return allData.value.slice(s, s + pageSize.value);
});
const total = computed(() => allData.value.length);

const stateMap: Record<string, { text: string; type: string }> = {
  "10": { text: "正常", type: "success" },
  "00": { text: "停用", type: "info" },
};

const loadList = async () => {
  loading.value = true;
  try {
    const res: any = await selectProjectList(searchForm.value);
    const arr = Array.isArray(res)
      ? res
      : res?.data?.data || res?.data || res?.rows || [];
    // 后端返回大写字段名，统一转小写以匹配模板 prop
    allData.value = (arr as any[]).map((row) => {
      const o: any = {};
      for (const k in row) o[k.toLowerCase()] = row[k];
      return o;
    }) as ProjectRow[];
  } catch (e) {
    allData.value = [];
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  currentPage.value = 1;
  loadList();
};
const handleReset = () => {
  searchForm.value = { project_name: "", project_code: "", project_state: "" };
  currentPage.value = 1;
  loadList();
};

/* ============ 弹框 ============ */
const dialogVisible = ref(false);
const dialogMode = ref<"add" | "edit">("add");
const editingRow = ref<ProjectRow | null>(null);

const handleAdd = () => {
  dialogMode.value = "add";
  editingRow.value = null;
  dialogVisible.value = true;
};
const handleEdit = (row: ProjectRow) => {
  dialogMode.value = "edit";
  editingRow.value = row;
  dialogVisible.value = true;
};

const handleDialogSaved = async (form: Partial<ProjectRow>) => {
  try {
    if (dialogMode.value === "add") {
      await insertProject(form);
      ElMessage.success("新增成功");
    } else {
      await updateProject(form);
      ElMessage.success("修改成功");
    }
    dialogVisible.value = false;
    loadList();
  } catch (e: any) {
    ElMessage.error(e?.message || "保存失败");
  }
};

/* ============ 状态切换 ============ */
const handleToggleState = (row: ProjectRow) => {
  const next = row.project_state === "10" ? "00" : "10";
  const verb = next === "10" ? "启用" : "停用";
  ElMessageBox.confirm(`确认${verb}项目「${row.project_name}」？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  })
    .then(async () => {
      await updateProject({ project_id: row.project_id, project_state: next });
      ElMessage.success(`${verb}成功`);
      loadList();
    })
    .catch(() => {});
};

/* ============ 删除 ============ */
const handleDelete = (row: ProjectRow) => {
  ElMessageBox.confirm(
    `确认删除项目「${row.project_name}」？删除后不可恢复`,
    "提示",
    { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" }
  )
    .then(async () => {
      await deleteProject(row.project_id);
      ElMessage.success("删除成功");
      loadList();
    })
    .catch(() => {});
};

onMounted(loadList);
</script>

<template>
  <div class="project-page">
    <!-- 搜索区 -->
    <div class="filter-bar">
      <div class="filter-left">
        <el-form :inline="true" :model="searchForm" size="default">
          <el-form-item label="项目名称">
            <el-input v-model="searchForm.project_name" placeholder="模糊搜索" clearable style="width:180px" />
          </el-form-item>
          <el-form-item label="项目编码">
            <el-input v-model="searchForm.project_code" placeholder="模糊搜索" clearable style="width:160px" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="searchForm.project_state" placeholder="全部" clearable style="width:120px">
              <el-option label="正常" value="10" />
              <el-option label="停用" value="00" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
      </div>
      <div class="filter-right">
        <ss:HButton type="primary" @click="handleAdd">新增项目</ss:HButton>
      </div>
    </div>

    <!-- 表格 -->
    <div class="table-area">
      <ss:HGridPanel :data="tableData" border stripe v-loading="loading">
        <ss:HGridColumn prop="project_code" label="项目编码" width="150" show-overflow-tooltip />
        <ss:HGridColumn prop="project_name" label="项目名称" min-width="200" show-overflow-tooltip />
        <ss:HGridColumn prop="owner_name" label="负责人" width="120" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.owner_name || "-" }}
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag
              :type="stateMap[row.project_state]?.type || 'info'"
              size="small"
            >
              {{ stateMap[row.project_state]?.text || "-" }}
            </el-tag>
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn prop="memo" label="项目描述" min-width="220" show-overflow-tooltip />
        <ss:HGridColumn prop="creation_date" label="创建时间" width="170" />
        <ss:HGridColumn prop="last_updated_date" label="最后更新" width="170" />
        <ss:HGridColumn label="操作" width="230" fixed="right" align="center">
          <template #default="{ row }">
            <span class="op-btns">
              <span class="op-btn edit" @click="handleEdit(row)">编辑</span>
              <span
                class="op-btn"
                :class="row.project_state === '10' ? 'disable' : 'enable'"
                @click="handleToggleState(row)"
              >{{ row.project_state === '10' ? "停用" : "启用" }}</span>
              <span class="op-btn delete" @click="handleDelete(row)">删除</span>
            </span>
          </template>
        </ss:HGridColumn>
        <template #paging>
          <ss:HPagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="total, prev, pager, next"
          />
        </template>
      </ss:HGridPanel>
      <div class="add-bar">
        <span class="total-hint">共 {{ total }} 条</span>
      </div>
    </div>

    <ProjectEditDialog
      v-model="dialogVisible"
      :mode="dialogMode"
      :row="editingRow"
      @saved="handleDialogSaved"
    />
  </div>
</template>

<style scoped>
.project-page {
  padding: 15px;
  box-sizing: border-box;
  height: calc(100vh - 119px);
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  padding: 10px 14px;
}
.filter-left {
  flex: 1;
  min-width: 0;
}
.filter-bar :deep(.el-form-item) {
  margin-bottom: 0;
}

.table-area {
  flex: 1;
  min-height: 0;
  position: relative;
}
.add-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 0 0;
}
.total-hint {
  font-size: 13px;
  color: var(--art-gray-500);
}

.op-btns {
  display: inline-flex;
  gap: 12px;
}
.op-btn {
  cursor: pointer;
  font-size: 13px;
  user-select: none;
}
.op-btn.edit {
  color: var(--theme-color, #409eff);
}
.op-btn.edit:hover {
  opacity: 0.8;
}
.op-btn.delete {
  color: #f56c6c;
}
.op-btn.delete:hover {
  opacity: 0.8;
}
.op-btn.enable {
  color: #67c23a;
}
.op-btn.disable {
  color: #e6a23c;
}
</style>
