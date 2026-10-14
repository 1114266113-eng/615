<script lang="ts" setup>
import { ref, reactive, computed } from "vue";
import {
  Plus,
  DArrowLeft,
  DArrowRight,
  Search,
  Edit,
  Delete,
  MessageBox,
  RefreshLeft,
  CircleCheck,
  Upload,
  Download,
} from "@element-plus/icons-vue";

import {
  getRescatalogType,
  deleteRescatalogType,
  deleteRescatalog,
  publishRescatalogByRecordId,
  unpublishRescatalogByRecordId,
  structuredDataPush,
} from "@/api/rescatalog/rescatalogType";
import cleanConfigModal from "./components/cleanConfigModal.vue";
import itemModal from "./components/itemModal.vue";
import settingModal from "./components/settingModal.vue";
import typeModal from "./components/typeModal.vue";
import dataPushModal from "./components/dataPushModal.vue";
import { ElMessage, ElMessageBox } from "element-plus";

const typeModalRef = ref<typeof typeModal>();
const itemModalRef = ref<typeof itemModal>();
const dataPushModalRef = ref<typeof dataPushModal>();
const dataPushVisible = ref(false);
const gridPaging = ref();
const typeModalVisible = ref(false);
const settingVisible = ref(false);
const settingModalRef = ref<typeof settingModal>();
const cleanConfigVisible = ref(false);
const itemModalVisible = ref(false);
interface TreeNode {
  id: number | string;
  text: string;
  children?: TreeNode[];
  data?: any;
}
const filterWord = ref("");
interface TableData {
  rescatalog_record_id: string;
  rescatalog_state: string;
  rescatalog_code: string;
  rescatalog_name: string;
  rescatalog_en: string;
  memo: string;
  id: string;
  rescatalog_type: string;
  source_connect_id: string;
  target_connect_id: string;
}

const treeData = ref<TreeNode[]>([]);

const statusOptions = ref([
  { label: "全部", value: "" },
  { label: "已发布", value: "20" },
  { label: "未发布", value: "00" },
]);

const formatTreeData: any = (data: any[]) => {
  return data.map((item) => ({
    ...item,
    text: item.data.text,
    children: item.children ? formatTreeData(item.children) : [],
  }));
};

onMounted(() => {
  loadTreeData();
  gridPaging.value.reload(
    "/sunsheen_system/service/data/GridData.json?dataId=Rescatalog.selectRescatalog",
    {
      root_id: "A",
    },
  );
});

const loadTreeData = () => {
  getRescatalogType(filterWord.value, "A").then((res) => {
    treeData.value = [
      { id: "A", text: "全部资料集", children: formatTreeData(res) },
    ];
  });
};
const searchForm = reactive({
  rescatalog_name: "",
  rescatalog_state: "",
  rescatalog_code: "",
});

const selectedNode = ref<number | string | null>(null);
const selectedTableRows = ref<TableData[]>([]);
const treeRef = ref();

const handleAddRoot = () => {
  console.log("新增根分类");
  typeModalRef.value?.isEdit(false);
  typeModalVisible.value = true;
  typeModalRef.value?.resetForm();
};

const handleExpandAll = () => {
  treeRef.value.expandAll();
};

const handleCollapseAll = () => {
  treeRef.value.collapseAll();
};

const cleanConfigModalRef = ref<typeof cleanConfigModal>();
const openCleanConfigDialog = () => {
  const rows = selectedTableRows.value;
  if (rows.length !== 1) {
    ElMessage.warning("请先勾选一条列表数据");
    return;
  }
  cleanConfigModalRef.value?.setRescatalogId(rows[0].rescatalog_record_id);
  cleanConfigVisible.value = true;
}

const handleNodeClick = (data: TreeNode) => {
  selectedNode.value = data.data.id;
  gridPaging.value.reload(null, {
    id: selectedNode.value == "A" ? "" : selectedNode.value,
  });
};

const handleNodeAppend = (data: TreeNode) => {
  console.log("新增子级:", data);
  typeModalVisible.value = true;
  typeModalRef.value?.resetForm();
  typeModalRef.value?.isEdit(false);
  typeModalRef.value?.setForm({
    belongto: data.id,
    grade: data.data.grade + 1,
  });
};

const handleNodeEdit = (data: TreeNode) => {
  typeModalVisible.value = true;
  typeModalRef.value?.setForm(data.data);
  typeModalRef.value?.isEdit(true);
};

const handleNodeRemove = (data: TreeNode) => {
  console.log("删除节点:", data.text);
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    deleteRescatalogType({ id: data.id }).then((res) => {
      ElMessage.success("删除成功");
      loadTreeData();
    });
  });
};

const handleSearch = () => {
  console.log("查询条件:", searchForm);
  let params = {
    ...searchForm,
    id: selectedNode.value == "A" ? null : selectedNode.value,
    root_id: selectedNode.value == "A" || !selectedNode.value ? "A" : null,
  };
  gridPaging.value.reload(null, params);
};

const handleReset = () => {
  Object.assign(searchForm, {
    metadata_state: "",
    metadata_name: "",
    metadata_code: "",
    metadata_name_en: "",
    source_system: "",
    source_table: "",
  });
  gridPaging.value.reload(null, { page: 1, id: selectedNode.value });
};

const handleAdd = () => {
  itemModalVisible.value = true;
  itemModalRef.value?.resetForm();
  itemModalRef.value?.setMode("add");
  itemModalRef.value?.setRescatalogId("");
};

const handleBatchEnable = () => {
  console.log("批量启用", selectedTableRows.value);
};

const handleBatchDelete = () => {
  console.log("批量删除", selectedTableRows.value);
};

const handleSetting = () => {
  const selectedRows = selectedTableRows.value;
  if (selectedRows.length === 0) {
    ElMessage.warning("请先勾选一条列表数据");
    return;
  }
  if (selectedRows.length > 1) {
    ElMessage.warning("数据入库设置只能勾选一条列表数据");
    return;
  }

  const selectedRow = selectedRows[0];
  settingModalRef.value?.setRescatalogId(selectedRow.rescatalog_record_id);
  settingVisible.value = true;
};
const loading = ref(false);
const handleStatusChange = (row: TableData) => {
  loading.value = true;
  // console.log("状态变更:", row.id, row.enabled);
  publishRescatalogByRecordId(row.rescatalog_record_id)
    .then((res) => {
      loading.value = false;
      ElMessage.success("发布成功");
      gridPaging.value.reload();
    })
    .catch((e) => {
      loading.value = false;
    });
};

const handleUnpublish = (row: TableData) => {
  ElMessageBox.confirm("确认撤回吗？撤回后资料集将变为未发布状态", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    loading.value = true;
    unpublishRescatalogByRecordId(row.rescatalog_record_id)
      .then(() => {
        loading.value = false;
        ElMessage.success("撤回成功");
        gridPaging.value.reload();
      })
      .catch(() => {
        loading.value = false;
      });
  });
};

const handleEdit = (row: TableData) => {
  itemModalRef.value?.setForm({
    rescatalog_code: row.rescatalog_code,
    rescatalog_name: row.rescatalog_name,
    typeId: [row.id],
    memo: row.memo,
    source_connect_id: row.source_connect_id,
    target_connect_id: row.target_connect_id,
  });
  itemModalVisible.value = true;
  itemModalRef.value?.setMode("updata");
  itemModalRef.value?.setRescatalogId(row.rescatalog_record_id);
};

const handleDelete = (row: TableData) => {
  console.log("删除资料集:", row.rescatalog_name);
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    deleteRescatalog({ rescatalog_record_id: row.rescatalog_record_id }).then(
      (res) => {
        ElMessage.success("删除成功");
        gridPaging.value.reload();
      },
    );
  });
};

const handleDataPush = async (row: TableData) => {
  console.log("获取数据推送:", row.rescatalog_name);
  const res = await structuredDataPush({
    rescatalog_id: row.rescatalog_record_id,
  })
  if (res?.push_url) {
    dataPushModalRef.value?.setData(res);
    dataPushVisible.value = true;
  }
};

const handleFieldClick = (row: any) => {
  itemModalRef.value?.setForm({
    rescatalog_code: row.rescatalog_code,
    rescatalog_name: row.rescatalog_name,
    typeId: [row.id],
    rescatalog_type: row.rescatalog_type,
    memo: row.memo,
    source_connect_id: row.source_connect_id,
    target_connect_id: row.target_connect_id,
  });
  itemModalVisible.value = true;
  itemModalRef.value?.setMode("show");
  itemModalRef.value?.setRescatalogId(row.rescatalog_record_id);
};

const handleRefresh = () => {
  loadTreeData();
};
watch(filterWord, () => {
  filterTree();
});
const filterTree = () => {
  loadTreeData();
};
</script>

<template>
  <ss:HViewPort
    v-loading="loading"
    class="h-metadata-management-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: 360 }">
        <div class="tree-header">
          <ss:HButton type="primary" size="small" @click="handleAddRoot">
            <ss:HIcon><Plus /></ss:HIcon>
            新增根分类
          </ss:HButton>
          <ss:HButton size="small" @click="handleExpandAll">
            <ss:HIcon><DArrowLeft /></ss:HIcon>
            全部展开
          </ss:HButton>
          <ss:HButton size="small" @click="handleCollapseAll">
            <ss:HIcon><DArrowRight /></ss:HIcon>
            全部折叠
          </ss:HButton>
        </div>
      </div>
      <ss:HInput
        v-model="filterWord"
        placeholder="搜索分类名称..."
        clearable
        class="tree-search"
      >
        <template #prefix>
          <ss:HIcon><Search /></ss:HIcon>
        </template>
      </ss:HInput>
      <div style="height: calc(100% - 95px)">
        <ss:HTreePanel
          ref="treeRef"
          :treeData="treeData"
          :props="{ label: 'text', children: 'children' }"
          node-key="id"
          default-expand-all
          :highlight-current="true"
          @node-click="handleNodeClick"
        >
          <template #default="{ node, data }">
            <span class="custom-tree-node">
              <span>{{ node.label }}</span>
              <span class="node-actions" v-if="node.data.id != 'A'">
                <ss:HIcon
                  class="action-icon add"
                  @click.stop="handleNodeAppend(data)"
                >
                  <Plus />
                </ss:HIcon>
                <ss:HIcon
                  class="action-icon edit"
                  @click.stop="handleNodeEdit(data)"
                >
                  <Edit />
                </ss:HIcon>
                <ss:HIcon
                  class="action-icon delete"
                  @click.stop="handleNodeRemove(data)"
                >
                  <Delete />
                </ss:HIcon>
              </span>
            </span>
          </template>
        </ss:HTreePanel>
      </div>
    </template>
    <div class="main-content">
      <ss:HViewPort
        class="h-hbox-demo1-container"
        :border="false"
        layout="vbox"
        :gap="10"
      >
        <template #cell-0>
          <div :style="{ height: '146px' }">
            <ss:HFormPanel :model="searchForm">
              <ss:HComboField
                label-width="100px"
                label="状态"
                placeholder="全部"
                clearable
                v-model="searchForm.rescatalog_state"
                :options="statusOptions"
              ></ss:HComboField>
              <ss:HTextField
                label="资料集名称"
                label-width="100px"
                v-model="searchForm.rescatalog_name"
                placeholder="请输入资料集名称"
                clearable
              />
              <ss:HTextField
                label="资料级编码"
                label-width="100px"
                v-model="searchForm.rescatalog_code"
                placeholder="请输入中文名"
                clearable
              />
              <ss:HFormItem class="form-btn-wrapper" label-width="0px">
                <ss:HButton type="primary" @click="handleSearch">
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
          
          <div
            class="cell-inner middle"
            style="
              height: 120;
              border: 1px solid var(--default-border);
            "
            :attrs="{ flex: 2 }"
          >
            <div class="table-header-actions">
              <ss:HButton type="primary" @click="handleAdd">
                <ss:HIcon><Plus /></ss:HIcon>
                新增
              </ss:HButton>
              <ss:HButton type="success" plain @click="handleBatchEnable">
                <ss:HIcon><CircleCheck /></ss:HIcon>
                批量发布
              </ss:HButton>
              <ss:HButton type="danger" plain @click="handleBatchDelete">
                <ss:HIcon><Delete /></ss:HIcon>
                批量删除
              </ss:HButton>
              <ss:HButton type="primary" plain @click="handleSetting">
                <ss:HIcon><MessageBox /></ss:HIcon>
                数据入库设置
              </ss:HButton>
              <ss:HButton type="primary" plain @click="openCleanConfigDialog">
                <ss:HIcon><MessageBox /></ss:HIcon>
                数据清理配置
              </ss:HButton>
            </div>
            <div style="height: calc(100% - 53px); padding: 0px 10px 10px">
              <ss:HGridPanel
                ref="tableRef"
                border
                stripe
                @selection-change="(rows) => (selectedTableRows = rows)"
              >
                <ss:HGridColumn type="selection" width="55" />
                <ss:HGridColumn prop="status" label="状态" width="100">
                  <template #default="{ row }">
                    <ss:HTag
                      :type="row.rescatalog_state === '20' ? 'success' : 'info'"
                    >
                      {{ row.rescatalog_state === "20" ? "已发布" : "未发布" }}
                    </ss:HTag>
                  </template>
                </ss:HGridColumn>
                <ss:HGridColumn
                  prop="rescatalog_name"
                  label="资料集名称"
                  width="120"
                  show-overflow-tooltip
                >
                  <template #default="{ row }">
                    <ss:HLink type="primary" @click="handleFieldClick(row)">
                      {{ row.rescatalog_name }}
                    </ss:HLink>
                  </template>
                </ss:HGridColumn>
                <ss:HGridColumn
                  prop="rescatalog_code"
                  label="资料集编码"
                  width="120"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="rescatalog_en"
                  label="英文名"
                  width="120"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="memo"
                  label="资料集摘要"
                  show-overflow-tooltip
                
                />
                <ss:HGridColumn prop="version" label="版本号" width="100" />
                <ss:HGridColumn
                  prop="last_updated_date"
                  label="更新时间"
                  width="160"
                />
                <ss:HGridColumn label="操作" width="140" fixed="right">
                  <template #default="{ row }">
                    <div v-if="row.rescatalog_state !== '20'">
                      <ss:HToolTip content="发布">
                        <ss:HIcon
                          class="operate-icon edit"
                          @click="handleStatusChange(row)"
                        >
                          <Upload />
                        </ss:HIcon>
                      </ss:HToolTip>
                      <ss:HIcon
                        class="operate-icon edit"
                        @click="handleEdit(row)"
                      >
                        <Edit />
                      </ss:HIcon>
                      <ss:HIcon
                        class="operate-icon delete"
                        @click="handleDelete(row)"
                      >
                        <Delete />
                      </ss:HIcon>
                    </div>
                    <div v-else>
                      <ss:HToolTip content="撤回">
                        <ss:HIcon
                          class="operate-icon edit"
                          @click="handleUnpublish(row)"
                        >
                          <Download />
                        </ss:HIcon>
                      </ss:HToolTip>
                      <ss:HIcon
                        class="operate-icon edit"
                        style="
                          cursor: not-allowed;
                          pointer-events: not-allowed;
                          color: gray;
                        "
                      >
                        <Edit />
                      </ss:HIcon>
                      <ss:HIcon
                        class="operate-icon delete"
                        style="
                          cursor: not-allowed;
                          pointer-events: not-allowed;
                          color: gray;
                        "
                      >
                        <Delete />
                      </ss:HIcon>
                      <ss:HIcon
                        class="operate-icon edit"
                        title="获取数据推送"
                        style="
                          color: gray;
                        "
                        @click="handleDataPush(row)"
                      >
                        <MessageBox />
                      </ss:HIcon>
                    </div>
                  </template>
                </ss:HGridColumn>
                <template #paging>
                  <ss:HGridPaging ref="gridPaging" :pagesize="10" />
                </template>
              </ss:HGridPanel>
            </div>
          </div>
        </template>
      </ss:HViewPort>
    </div>
    <typeModal
      v-model="typeModalVisible"
      ref="typeModalRef"
      @refresh="handleRefresh"
      :typeData="treeData[0]?.children ?? []"
    />
    <itemModal
      v-model="itemModalVisible"
      ref="itemModalRef"
      @refresh="handleSearch"
      :typeData="treeData[0]?.children ?? []"
    />
    <settingModal
      v-model="settingVisible"
      ref="settingModalRef"
    />
    <cleanConfigModal
      v-model="cleanConfigVisible"
      ref="cleanConfigModalRef"
      @refresh="gridPaging?.reload()"
    />
    <dataPushModal v-model="dataPushVisible" ref="dataPushModalRef" />
  </ss:HViewPort>
</template>

<style scoped>
.h-metadata-management-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}

.h-metadata-management-container :deep(.h-panel-body) {
  background-color: transparent;
}
.h-metadata-management-container :deep(.h-layout-border-center) {
  padding: 0px;
}
.full-height {
  height: 100%;
}

.main-content {
  height: 100%;
}
.main-content :deep(.h-vbox-cell) {
  border: none;
}
.main-content :deep(.h-layout-border-center) {
  border: 1px solid var(--default-border);
}
.tree-card {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.tree-card :deep(.ss-card__body) {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.tree-header {
  display: flex;
  flex-wrap: wrap;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--default-border);
  margin-bottom: 10px;
}
.tree-search {
  margin-bottom: 12px;
}

.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-right: 8px;
  font-size: 14px;
}

.node-actions {
  display: none;
  gap: 6px;
}

.custom-tree-node:hover .node-actions {
  display: flex;
}

.action-icon {
  font-size: 14px;
  cursor: pointer;
  padding: 2px;
}

.action-icon.add {
  color: #67c23a;
}

.action-icon.edit {
  color: #409eff;
}

.action-icon.delete {
  color: #f56c6c;
}

.right-main {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 15px;
}

.search-card {
  flex-shrink: 0;
}

.table-card {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.table-card :deep(.ss-card__body) {
  flex: 1;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.table-card :deep(.ss-grid-panel) {
  flex: 1;
}

.form-btn-wrapper {
  width: 100%;
  display: flex;
  justify-content: center;
  gap: 12px;
}

.form-btn-wrapper :deep(.el-form-item__content) {
  justify-content: center;
}

.table-header-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  padding:8px 10px;
  /* background-color: #fff; */
}

.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
}

.operate-icon.edit {
  color: #409eff;
}

.operate-icon.delete {
  color: #f56c6c;
}
</style>
