<template>
  <div class="art-full-height">
    <el-card class="h-full">
      <div class="h-full flex gap-4">
        <!-- 左侧：角色列表 -->
        <el-card class="h-full flex-1" shadow="never">
          <template #header><span>角色列表</span></template>
          <div class="flex items-center mb-3">
            <el-input clearable placeholder="角色编码" v-model="searchForm.roleId" style="max-width:140px;margin-right:8px" />
            <el-input clearable placeholder="名称" v-model="searchForm.name" style="max-width:140px;margin-right:8px" />
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </div>
          <div class="flex-1 h-0">
            <el-table :data="roleList" height="100%" highlight-current-row @row-click="handleRoleClick" :loading="tableLoading">
              <el-table-column prop="role_code" label="角色编码" show-overflow-tooltip />
              <el-table-column prop="role_name" label="名称" show-overflow-tooltip />
              <el-table-column prop="sort" label="排序" width="80" />
              <el-table-column prop="remark" label="备注" show-overflow-tooltip />
            </el-table>
          </div>
          <div class="mt-3 flex justify-center">
            <el-pagination
              v-model:current-page="rolePageInfo.currentPage"
              v-model:page-size="rolePageInfo.pageSize"
              :page-sizes="[15, 30, 50]"
              layout="total, sizes, prev, pager, next"
              :total="rolePageInfo.total"
              @update:page-size="handleSearch"
              @update:current-page="getRoleList"
            />
          </div>
        </el-card>

        <!-- 右侧：项目列表（多选表格） -->
        <el-card class="h-full flex-1" shadow="never">
          <template #header>
            <div class="flex items-center justify-between">
              <span>项目列表</span>
              <el-button type="primary" @click="handleSave" :loading="saveLoading">保存</el-button>
            </div>
          </template>
          <div class="flex-1 h-0 overflow-auto">
            <el-table
              ref="projectTableRef"
              :data="projectList"
              height="100%"
              @selection-change="handleSelectionChange"
              row-key="project_id"
            >
              <el-table-column type="selection" width="50" />
              <el-table-column prop="project_code" label="项目编码" width="150" show-overflow-tooltip />
              <el-table-column prop="project_name" label="项目名称" min-width="200" show-overflow-tooltip />
              <el-table-column prop="owner_name" label="负责人" width="120" show-overflow-tooltip />
              <el-table-column prop="memo" label="描述" min-width="200" show-overflow-tooltip />
            </el-table>
          </div>
        </el-card>
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from "vue";
import { ElMessage } from "element-plus";
import api from "@/utils/http";

/* ============ 搜索 + 分页 ============ */
const searchForm = reactive({ roleId: "", name: "" });
const rolePageInfo = ref({ total: 0, pageSize: 15, currentPage: 1 });
const tableLoading = ref(false);

/* ============ 角色列表 ============ */
const roleList = ref<any[]>([]);
const selectedRole = ref<any | null>(null);

const getRoleList = async () => {
  tableLoading.value = true;
  try {
    const res: any = await api.get({
      url: "/data/GridData.json",
      params: {
        dataId: "selectRole.selectRoleEnableAll",
        role_id: searchForm.roleId || "",
        role_name: searchForm.name || "",
        start: rolePageInfo.value.currentPage,
        limit: rolePageInfo.value.pageSize,
      },
    });
    if (res?.data) {
      roleList.value = res.data;
      rolePageInfo.value.total = res.count;
    }
  } finally {
    tableLoading.value = false;
  }
};

const handleSearch = () => {
  rolePageInfo.value.currentPage = 1;
  getRoleList();
};
const resetSearch = () => {
  searchForm.roleId = "";
  searchForm.name = "";
  rolePageInfo.value.currentPage = 1;
  handleSearch();
};

/* ============ 项目列表 ============ */
const projectList = ref<any[]>([]);
const projectTableRef = ref();
const selectedProjectIds = ref<string[]>([]);
const saveLoading = ref(false);

const loadProjects = async () => {
  const res: any = await api.get({
    url: "/data/GridData.json",
    params: { dataId: "DevProject.selectProjectList" },
  });
  const arr = Array.isArray(res) ? res : res?.data?.data || res?.data || res?.rows || [];
  projectList.value = (arr as any[]).map((row) => {
    const o: any = {};
    for (const k in row) o[k.toLowerCase()] = row[k];
    return o;
  });
};

/* ============ 点击角色 → 回显已授权项目 ============ */
const handleRoleClick = async (row: any) => {
  selectedRole.value = row;
  if (projectTableRef.value) projectTableRef.value.clearSelection();

  const res: any = await api.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: "DevProject.selectProjectsByRole", role_code: row.role_code },
  });
  const arr = Array.isArray(res) ? res : res?.data || [];
  const assignedIds = arr.map((r: any) => r.PROJECT_ID || r.project_id);

  nextTick(() => {
    projectList.value.forEach((p) => {
      if (assignedIds.includes(p.project_id) && projectTableRef.value) {
        projectTableRef.value.toggleRowSelection(p, true);
      }
    });
  });
};

const handleSelectionChange = (selection: any[]) => {
  selectedProjectIds.value = selection.map((s) => s.project_id);
};

/* ============ 保存（先删后插） ============ */
const handleSave = async () => {
  if (!selectedRole.value) {
    ElMessage.warning("请先选择一个角色");
    return;
  }
  saveLoading.value = true;
  try {
    await api.post({
      url: "/data/SaveData.json",
      data: { dataId: "DevProject.deleteProjectRole", data: { role_code: selectedRole.value.role_code } },
    });
    for (const project_id of selectedProjectIds.value) {
      await api.post({
        url: "/data/SaveData.json",
        data: { dataId: "DevProject.insertProjectRole", data: { project_id, role_code: selectedRole.value.role_code } },
      });
    }
    ElMessage.success("保存成功");
  } catch (e: any) {
    ElMessage.error(e?.message || "保存失败");
  } finally {
    saveLoading.value = false;
  }
};

onMounted(() => {
  getRoleList();
  loadProjects();
});
</script>

<style scoped>
:deep(.el-card__body) {
  height: 100%;
  display: flex;
  flex-direction: column;
}
</style>
