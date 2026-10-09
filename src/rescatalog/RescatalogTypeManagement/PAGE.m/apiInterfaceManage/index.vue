<script lang="ts" setup>
import { ref, reactive, computed, onMounted } from "vue";
import { Search, Edit, Delete, Plus, RefreshLeft, Upload, Download } from "@element-plus/icons-vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  selectApiList,
  deleteApi,
  updateApiPublishState,
} from "@/api/rescatalog/apiInterface";
import type { ApiRow } from "@/api/rescatalog/apiInterface";
import ApiEditDialog from "./components/apiEditDialog.vue";

// 列表数据
const allTableData = ref<ApiRow[]>([]);
const loading = ref(false);

// 搜索表单
const searchForm = reactive({
  api_name: "",
  data_layer: "",
  publish_state: "",
});

const dataLayerOptions = ref([
  { label: "全部", value: "" },
  { label: "ODS", value: "ODS" },
  { label: "DW", value: "DW" },
]);
const publishStateOptions = ref([
  { label: "全部", value: "" },
  { label: "未发布", value: "10" },
  { label: "已发布", value: "20" },
  { label: "已下线", value: "30" },
]);

// 状态映射
const publishStateMap: Record<string, { text: string; type: string }> = {
  "10": { text: "未发布", type: "info" },
  "20": { text: "已发布", type: "success" },
  "30": { text: "已下线", type: "danger" },
};
const layerTagType = (layer: string) => (layer === "ODS" ? "primary" : "warning");

// 分页
const currentPage = ref(1);
const pageSize = ref(10);

const filteredData = computed(() => {
  let list = allTableData.value;
  if (searchForm.api_name) list = list.filter((r) => r.api_name.includes(searchForm.api_name));
  if (searchForm.data_layer) list = list.filter((r) => r.data_layer === searchForm.data_layer);
  if (searchForm.publish_state) list = list.filter((r) => r.publish_state === searchForm.publish_state);
  return list;
});
const tableData = computed(() => {
  const s = (currentPage.value - 1) * pageSize.value;
  return filteredData.value.slice(s, s + pageSize.value);
});
const total = computed(() => filteredData.value.length);

const loadList = async () => {
  loading.value = true;
  try {
    const res: any = await selectApiList({});
    // 兼容数组 / {data:[]} / {datalist:[]} 三种返回
    const arr = Array.isArray(res) ? res : res?.data || res?.datalist || res?.rows || [];
    allTableData.value = arr as ApiRow[];
  } catch (e) {
    allTableData.value = [];
  } finally {
    loading.value = false;
  }
};

const handleSearch = () => {
  currentPage.value = 1;
  ElMessage.success("查询完成");
};
const handleReset = () => {
  searchForm.api_name = "";
  searchForm.data_layer = "";
  searchForm.publish_state = "";
  currentPage.value = 1;
  ElMessage.info("已重置筛选条件");
};

// 弹框
const dialogVisible = ref(false);
const dialogMode = ref<"add" | "edit">("add");
const dialogApiId = ref("");
const handleAdd = () => {
  dialogMode.value = "add";
  dialogApiId.value = "";
  dialogVisible.value = true;
};
const handleEdit = (row: ApiRow) => {
  dialogMode.value = "edit";
  dialogApiId.value = row.api_id;
  dialogVisible.value = true;
};
const handleDialogSaved = () => {
  dialogVisible.value = false;
  loadList();
};

// 删除
const handleDelete = (row: ApiRow) => {
  ElMessageBox.confirm(`确认删除接口「${row.api_name}」吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  })
    .then(async () => {
      await deleteApi(row.api_id);
      ElMessage.success("删除成功");
      loadList();
    })
    .catch(() => {});
};

// 发布 / 下线
const handleTogglePublish = (row: ApiRow) => {
  const isPublished = row.publish_state === "20";
  const next = isPublished ? "30" : "20"; // 已发布→下线(30)；未发布/已下线→发布(20)
  const verb = isPublished ? "下线" : "发布";
  ElMessageBox.confirm(`确认${verb}接口「${row.api_name}」？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  })
    .then(async () => {
      await updateApiPublishState(row.api_id, next);
      ElMessage.success(`${verb}成功`);
      loadList();
    })
    .catch(() => {});
};

onMounted(loadList);
</script>

<template>
  <div class="api-page">
    <ss:HViewPort :border="false" layout="vbox" :gap="10">
      <template #cell-0>
        <div :style="{ height: '100px' }">
          <ss:HFormPanel :model="searchForm">
            <ss:HTextField
              label-width="100px"
              label="接口名称"
              v-model="searchForm.api_name"
              placeholder="请输入接口名称"
              prop="api_name"
              clearable
            />
            <ss:HComboField
              :options="dataLayerOptions"
              label="数据来源"
              label-width="100px"
              prop="data_layer"
              v-model="searchForm.data_layer"
              placeholder="请选择数据来源"
              clearable
            />
            <ss:HComboField
              :options="publishStateOptions"
              label="发布状态"
              label-width="100px"
              prop="publish_state"
              v-model="searchForm.publish_state"
              placeholder="请选择发布状态"
              clearable
            />
            <ss:HFormItem class="form-btn-wrapper">
              <ss:HButton @click="handleSearch" type="primary">
                <ss:HIcon><Search /></ss:HIcon>
                查询
              </ss:HButton>
              <ss:HButton @click="handleReset">
                <ss:HIcon><RefreshLeft /></ss:HIcon>
                重置
              </ss:HButton>
            </ss:HFormItem>
          </ss:HFormPanel>
        </div>
      </template>
      <template #cell-1>
        <div class="cell-inner middle" :attrs="{ flex: 2 }">
          <div class="table-header-actions">
            <ss:HButton type="primary" @click="handleAdd">
              <ss:HIcon><Plus /></ss:HIcon>
              新增
            </ss:HButton>
          </div>
          <div style="height: calc(100% - 53px); padding: 10px">
            <ss:HGridPanel :data="tableData" border stripe v-loading="loading">
              <ss:HGridColumn label="状态" width="100" align="center">
                <template #default="{ row }">
                  <ss:HTag
                    v-if="row.publish_state"
                    :type="publishStateMap[row.publish_state]?.type || 'info'"
                  >
                    {{ publishStateMap[row.publish_state]?.text }}
                  </ss:HTag>
                  <span v-else class="empty-text">-</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="api_name"
                label="接口名称"
                min-width="200"
                show-overflow-tooltip
              />
              <ss:HGridColumn label="数据来源" width="100" align="center">
                <template #default="{ row }">
                  <ss:HTag :type="layerTagType(row.data_layer)">{{ row.data_layer }}</ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="table_code"
                label="表名称"
                width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="table_remark"
                label="表备注"
                min-width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn label="接口 URL" min-width="220" show-overflow-tooltip>
                <template #default="{ row }">
                  <span class="api-url">{{ row.http_method || 'POST' }} {{ row.api_url }}</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="params"
                label="参数"
                width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="content_type"
                label="返回值类型"
                width="140"
                align="center"
              />
              <ss:HGridColumn label="操作" width="160" fixed="right" align="center">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center; justify-content: center">
                    <ss:HIcon class="operate-icon edit" @click="handleEdit(row)">
                      <Edit />
                    </ss:HIcon>
                    <ss:HIcon
                      class="operate-icon"
                      :class="row.publish_state === '20' ? 'offline' : 'publish'"
                      :title="row.publish_state === '20' ? '下线' : '发布'"
                      @click="handleTogglePublish(row)"
                    >
                      <Upload v-if="row.publish_state !== '20'" />
                      <Download v-else />
                    </ss:HIcon>
                    <ss:HIcon class="operate-icon delete" @click="handleDelete(row)">
                      <Delete />
                    </ss:HIcon>
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HPagination
                  v-model:current-page="currentPage"
                  v-model:page-size="pageSize"
                  :total="total"
                  layout="total, prev, next"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </template>
    </ss:HViewPort>

    <ApiEditDialog
      v-model="dialogVisible"
      :mode="dialogMode"
      :api-id="dialogApiId"
      @saved="handleDialogSaved"
    />
  </div>
</template>

<style scoped>
.api-page {
  padding: 15px;
  box-sizing: border-box;
  height: calc(100vh - 119px);
  background-color: transparent;
}
.api-page :deep(.h-panel-body) {
  background-color: transparent;
}
.form-btn-wrapper {
  width: 300px;
}
.table-header-actions {
  padding: 10px;
  display: flex;
}
.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
  color: var(--art-gray-500);
}
.operate-icon.edit {
  color: var(--theme-color);
}
.operate-icon.edit:hover {
  color: #409eff;
}
.operate-icon.publish {
  color: var(--success, #67c23a);
}
.operate-icon.publish:hover {
  color: #85ce61;
}
.operate-icon.offline {
  color: var(--warning, #e6a23c);
}
.operate-icon.offline:hover {
  color: #ebb563;
}
.operate-icon.delete {
  color: var(--art-danger);
}
.operate-icon.delete:hover {
  color: #f56c6c;
}
.empty-text {
  color: var(--art-gray-500);
}
.api-url {
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12px;
  color: var(--theme-color);
}
</style>
