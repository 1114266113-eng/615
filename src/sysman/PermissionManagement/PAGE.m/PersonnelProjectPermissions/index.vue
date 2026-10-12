<template>
  <div class="art-full-height">
    <el-card class="h-full">
      <div class="h-full flex gap-4">
        <!-- 左侧：人员列表 -->
        <el-card class="h-full flex-1" shadow="never">
          <template #header><span>人员列表</span></template>
          <div class="flex items-center mb-3">
            <el-input clearable placeholder="姓名" v-model="searchForm.name" style="max-width:140px;margin-right:8px" />
            <el-input clearable placeholder="所属单位" v-model="searchForm.unit" style="max-width:140px;margin-right:8px" />
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </div>
          <div class="flex-1 h-0">
            <el-table :data="userList" height="100%" highlight-current-row @row-click="handleUserClick" :loading="tableLoading">
              <el-table-column prop="user_name" label="姓名" show-overflow-tooltip />
              <el-table-column prop="account" label="账号" show-overflow-tooltip />
              <el-table-column prop="department_name" label="所属单位" show-overflow-tooltip />
            </el-table>
          </div>
          <div class="mt-3 flex justify-center">
            <el-pagination
              v-model:current-page="userPageInfo.currentPage"
              v-model:page-size="userPageInfo.pageSize"
              :page-sizes="[15, 30, 50]"
              layout="total, sizes, prev, pager, next"
              :total="userPageInfo.total"
              @update:page-size="handleSearch"
              @update:current-page="getUserList"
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
const searchForm = reactive({ name: "", unit: "" });
const userPageInfo = ref({ total: 0, pageSize: 15, currentPage: 1 });
const tableLoading = ref(false);

/* ============ 人员列表 ============ */
const userList = ref<any[]>([]);
const selectedUser = ref<any | null>(null);

const getUserList = async () => {
  tableLoading.value = true;
  try {
    const res: any = await api.get({
      url: "/data/GridData.json",
      params: {
        dataId: "selectUser.selectUser",
        department_name: searchForm.unit || "",
        user_name: searchForm.name || "",
        start: userPageInfo.value.currentPage,
        limit: userPageInfo.value.pageSize,
      },
    });
    if (res?.data) {
      userList.value = res.data;
      userPageInfo.value.total = res.count;
    }
  } finally {
    tableLoading.value = false;
  }
};

const handleSearch = () => {
  userPageInfo.value.currentPage = 1;
  getUserList();
};
const resetSearch = () => {
  searchForm.name = "";
  searchForm.unit = "";
  userPageInfo.value.currentPage = 1;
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

/* ============ 点击人员 → 回显已授权项目 ============ */
const handleUserClick = async (row: any) => {
  selectedUser.value = row;
  if (projectTableRef.value) projectTableRef.value.clearSelection();

  const res: any = await api.get({
    url: "/data/QueryDataForList.json",
    params: { dataId: "DevProject.selectProjectsByUser", user_id: row.user_id },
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
  if (!selectedUser.value) {
    ElMessage.warning("请先选择一个人员");
    return;
  }
  saveLoading.value = true;
  try {
    // 1. 先删
    await api.post({
      url: "/data/SaveData.json",
      data: { dataId: "DevProject.deleteProjectUser", data: { user_id: selectedUser.value.user_id } },
    });
    // 2. 再插
    for (const project_id of selectedProjectIds.value) {
      await api.post({
        url: "/data/SaveData.json",
        data: { dataId: "DevProject.insertProjectUser", data: { project_id, user_id: selectedUser.value.user_id } },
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
  getUserList();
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
