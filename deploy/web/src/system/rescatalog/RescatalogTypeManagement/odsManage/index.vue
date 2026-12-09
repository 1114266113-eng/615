<script lang="ts" setup>
import { ref, reactive, computed } from "vue";
import {
  Plus,
  DArrowLeft,
  DArrowRight,
  Search,
  Edit,
  Delete,
  RefreshLeft,
  Upload,
  Download,
  View,
} from "@element-plus/icons-vue";

import {
  getRescatalogType,
  deleteRescatalogType,
  deleteRescatalog,
  publishRescatalogByRecordId,
  unpublishRescatalogByRecordId,
  importExcelData,
} from "@/api/rescatalog/rescatalogType";
import cleanConfigModal from "./components/cleanConfigModal.vue";
import itemModal from "./components/itemModal.vue";
import settingModal from "./components/settingModal.vue";
import typeModal from "./components/typeModal.vue";
import unstructuredFilesModal from "./components/unstructuredFilesModal.vue";
import viewDataModal from "./components/viewDataModal.vue";
import { ElMessage, ElMessageBox } from "element-plus";

const typeModalRef = ref<typeof typeModal>();
const itemModalRef = ref<typeof itemModal>();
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
      // ODS 目录资料集 + DM 目录资料集（DM 发布的表也需要在 ODS 资料集管理中展示）
      belongto: "A",
      belongto2: "C",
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
/** 当前选中的资料集分类名称 */
const selectedNodeName = ref("");
const selectedTableRows = ref<TableData[]>([]);
const treeRef = ref();

const handleAddRoot = () => {
  console.log("新增根分类");
  typeModalRef.value?.isEdit(false);
  typeModalVisible.value = true;
  typeModalRef.value?.resetForm();
};

// 全部展开/折叠：通过重建树并设置 default-expand-all，避免依赖树组件内部状态
const treeExpandAll = ref(true);
const treeKey = ref(0);
const handleExpandAll = () => {
  treeExpandAll.value = true;
  treeKey.value += 1;
};

const handleCollapseAll = () => {
  treeExpandAll.value = false;
  treeKey.value += 1;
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

const handleNodeClick = (nodeData: any) => {
  const id = nodeData?.data?.id ?? nodeData?.id;
  selectedNode.value = id;
  selectedNodeName.value = nodeData?.data?.text ?? nodeData?.text ?? "";
  gridPaging.value.reload(
    "/sunsheen_system/service/data/GridData.json?dataId=Rescatalog.selectRescatalog",
    {
      dataId: "Rescatalog.selectRescatalog",
      id: id == "A" ? "" : id,
      belongto: "A",
      belongto2: "C",
    },
  );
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
    dataId: "Rescatalog.selectRescatalog",
    ...searchForm,
    id: selectedNode.value == "A" ? null : selectedNode.value,
    root_id: selectedNode.value == "A" || !selectedNode.value ? "A" : null,
    belongto: "A",
    belongto2: "C",
  };
  gridPaging.value.reload(
    "/sunsheen_system/service/data/GridData.json?dataId=Rescatalog.selectRescatalog",
    params,
  );
};

const handleReset = () => {
  Object.assign(searchForm, {
    rescatalog_name: "",
    rescatalog_state: "",
    rescatalog_code: "",
  });
  handleSearch();
};

const handleAdd = () => {
  itemModalVisible.value = true;
  itemModalRef.value?.resetForm();
  itemModalRef.value?.setMode("add");
  itemModalRef.value?.setRescatalogId("");
};

const handleBatchDelete = async () => {
  const rows = selectedTableRows.value;
  if (!rows.length) {
    ElMessage.warning("请先勾选要删除的资料集");
    return;
  }
  // 已发布的资料集不允许删除，需先撤回
  const publishedRows = rows.filter((row: any) => row.rescatalog_state === "20");
  if (publishedRows.length) {
    ElMessage.warning(
      `所选数据中包含 ${publishedRows.length} 个已发布的资料集，已发布的资料集不能删除，请先撤回后再删除`,
    );
    return;
  }
  try {
    await ElMessageBox.confirm(
      `确认删除选中的 ${rows.length} 个资料集吗？删除后不可恢复。`,
      "批量删除确认",
      { confirmButtonText: "确认删除", cancelButtonText: "取消", type: "warning" },
    );
  } catch {
    return;
  }
  let success = 0;
  let failed = 0;
  for (const row of rows) {
    try {
      await deleteRescatalog({ rescatalog_record_id: row.rescatalog_record_id });
      success++;
    } catch {
      failed++;
    }
  }
  selectedTableRows.value = [];
  gridPaging.value.reload();
  if (failed) {
    ElMessage.warning(`删除完成：成功 ${success} 个，失败 ${failed} 个`);
  } else {
    ElMessage.success(`已删除 ${success} 个资料集`);
  }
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
  publishRescatalogByRecordId(row.rescatalog_record_id)
    .then((res) => {
      loading.value = false;
      ElMessage.success("发布成功");
      gridPaging.value.reload();
      // 发布成功后，如存在 Excel 暂存数据 → 自动批量 INSERT 到物理表
      const pending = sessionStorage.getItem("excel_import_pending");
      if (pending) {
        let payload: any = null;
        try { payload = JSON.parse(pending); } catch { /* ignore */ }
        if (payload?.headers?.length && payload?.rows?.length) {
          importExcelData({
            rescatalog_record_id: row.rescatalog_record_id,
            headers: payload.headers,
            rows: payload.rows,
          }).then((r: any) => {
            if (r?.success !== false) {
              ElMessage.success(`Excel 数据导入成功：${r?.count ?? payload.rows.length} 条`);
            } else {
              ElMessage.warning(`Excel 数据导入失败：${r?.message || "未知原因"}`);
            }
            sessionStorage.removeItem("excel_import_pending");
          }).catch((e) => {
            ElMessage.warning(`Excel 数据导入异常：${e?.message || e}`);
            sessionStorage.removeItem("excel_import_pending");
          });
        } else {
          sessionStorage.removeItem("excel_import_pending");
        }
      }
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
  // 点击资料集名称直接进入编辑模式，保证元数据穿梭框可操作
  itemModalRef.value?.setMode("updata");
  itemModalRef.value?.setRescatalogId(row.rescatalog_record_id);
};

// ========== 非结构化数据文件（MinIO 等采集导入的文件） ==========
const filesVisible = ref(false);
const filesRescatalogId = ref("");
const filesRescatalogName = ref("");
const viewDataVisible = ref(false);
const viewDataModalRef = ref<InstanceType<typeof viewDataModal>>();
const handleViewFiles = (row: any) => {
  filesRescatalogId.value = row.rescatalog_record_id;
  filesRescatalogName.value = row.rescatalog_name;
  filesVisible.value = true;
};

/** 操作列「查看数据」：打开数据预览弹窗，按资料集查询物理表数据 */
const handleViewData = (row: any) => {
  viewDataModalRef.value?.open({
    rescatalogId: row.rescatalog_record_id,
    targetConnectId: row.target_connect_id,
    name: row.rescatalog_name,
    tableCode: row.rescatalog_code,
  });
};

/** 查看当前选中分类下导入的非结构化文件（采集配置的资料集为分类时使用） */
const handleViewCategoryFiles = () => {
  if (!selectedNode.value) {
    ElMessage.warning("请先在左侧选择资料集分类");
    return;
  }
  filesRescatalogId.value = String(selectedNode.value);
  filesRescatalogName.value = selectedNodeName.value;
  filesVisible.value = true;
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
        <el-tree
          :key="treeKey"
          ref="treeRef"
          :data="treeData"
          :props="{ label: 'text', children: 'children' }"
          node-key="id"
          :default-expand-all="treeExpandAll"
          highlight-current
          style="height: 100%; overflow: auto"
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
        </el-tree>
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
                label="资料集编码"
                label-width="100px"
                v-model="searchForm.rescatalog_code"
                placeholder="请输入资料集编码"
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
              <ss:HButton type="danger" plain @click="handleBatchDelete">
                <ss:HIcon><Delete /></ss:HIcon>
                批量删除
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
                <ss:HGridColumn label="操作" width="190" fixed="right">
                  <template #default="{ row }">
                    <div class="operate-btns">
                      <ss:HToolTip content="查看数据">
                        <ss:HIcon
                          class="operate-icon view"
                          @click="handleViewData(row)"
                        >
                          <View />
                        </ss:HIcon>
                      </ss:HToolTip>
                      <template v-if="row.rescatalog_state !== '20'">
                        <ss:HToolTip content="发布">
                          <ss:HIcon
                            class="operate-icon edit"
                            @click="handleStatusChange(row)"
                          >
                            <Upload />
                          </ss:HIcon>
                        </ss:HToolTip>
                        <ss:HToolTip content="编辑">
                          <ss:HIcon
                            class="operate-icon edit"
                            @click="handleEdit(row)"
                          >
                            <Edit />
                          </ss:HIcon>
                        </ss:HToolTip>
                        <ss:HToolTip content="删除">
                          <ss:HIcon
                            class="operate-icon delete"
                            @click="handleDelete(row)"
                          >
                            <Delete />
                          </ss:HIcon>
                        </ss:HToolTip>
                      </template>
                      <template v-else>
                        <ss:HToolTip content="撤回">
                          <ss:HIcon
                            class="operate-icon edit"
                            @click="handleUnpublish(row)"
                          >
                            <Download />
                          </ss:HIcon>
                        </ss:HToolTip>
                        <ss:HToolTip content="已发布不可编辑">
                          <ss:HIcon
                            class="operate-icon disabled"
                          >
                            <Edit />
                          </ss:HIcon>
                        </ss:HToolTip>
                        <ss:HToolTip content="已发布不可删除">
                          <ss:HIcon
                            class="operate-icon disabled"
                          >
                            <Delete />
                          </ss:HIcon>
                        </ss:HToolTip>
                      </template>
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
    <unstructuredFilesModal
      v-model="filesVisible"
      :rescatalog-id="filesRescatalogId"
      :rescatalog-name="filesRescatalogName"
    />
    <viewDataModal
      v-model="viewDataVisible"
      ref="viewDataModalRef"
    />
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

.operate-btns {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  justify-content: flex-start;
  width: 100%;
  gap: 2px;
}

.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
  flex-shrink: 0;
}

.operate-icon.view {
  color: #909399;
}
.operate-icon.view:hover {
  color: #409eff;
}

.operate-icon.edit {
  color: #409eff;
}

.operate-icon.delete {
  color: #f56c6c;
}

.operate-icon.disabled {
  cursor: not-allowed;
  pointer-events: not-allowed;
  color: #c0c4cc;
}
</style>
