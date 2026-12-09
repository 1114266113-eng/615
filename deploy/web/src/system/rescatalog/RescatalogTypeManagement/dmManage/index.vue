<script lang="ts" setup>
import { ref, reactive, computed, nextTick } from "vue";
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
  DocumentAdd,
  View,
} from "@element-plus/icons-vue";

import {
  getRescatalogType,
  deleteRescatalogType,
  deleteRescatalog,
  publishRescatalogByRecordId,
  unpublishRescatalogByRecordId,
} from "@/api/rescatalog/rescatalogType";
import itemModal from "./components/itemModal.vue";
import settingModal from "./components/settingModal.vue";
import typeModal from "./components/typeModal.vue";
import cleanConfigModal from "./components/cleanConfigModal.vue";
import viewDataModal from "./components/viewDataModal.vue";
import BatchTableDesignDialog from "./components/BatchTableDesignDialog.vue";
import { ElMessage, ElMessageBox } from "element-plus";

const typeModalRef = ref<typeof typeModal>();
const viewDataModalRef = ref<typeof viewDataModal>();
const viewDataVisible = ref(false);
const itemModalRef = ref<typeof itemModal>();
const gridPaging = ref();
const typeModalVisible = ref(false);
const settingVisible = ref(false);
const settingModalRef = ref<typeof settingModal>();
const cleanConfigVisible = ref(false);
const cleanConfigModalRef = ref<typeof cleanConfigModal>();
const itemModalVisible = ref(false);
const batchDesignVisible = ref(false);
const batchDesignRef = ref<typeof BatchTableDesignDialog>();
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
      root_id: "C",
      // 只取 DM 资源目录（C）下的资料集，避免 DW/ODS 资料集混入
      belongto: "C",
    },
  );
});

const loadTreeData = () => {
  getRescatalogType(filterWord.value, "C").then((res) => {
    // 接口会返回根节点 C 自身（DM资源目录），页面根节点已固定为「全部资料集」，这里过滤掉
    const children = formatTreeData(res).filter((node: any) => node.id !== "C");
    treeData.value = [{ id: "C", text: "全部资料集", children }];
  });
};
const searchForm = reactive({
  rescatalog_name: "",
  rescatalog_state: "",
  rescatalog_code: "",
});

const selectedNode = ref<number | string | null>(null);
/** 左侧当前选中的资料集分类（树节点 id/名称，用于「批量新增」画布默认带入分类） */
const selectedCategoryId = ref<number | string>("");
const selectedCategoryName = ref("");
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

const handleNodeClick = (nodeData: any) => {
  const id = nodeData?.data?.id ?? nodeData?.id;
  selectedNode.value = id;
  selectedCategoryId.value = id;
  selectedCategoryName.value = nodeData?.data?.text ?? nodeData?.text ?? "";
  gridPaging.value.reload(
    "/sunsheen_system/service/data/GridData.json?dataId=Rescatalog.selectRescatalog",
    {
      dataId: "Rescatalog.selectRescatalog",
      id: id == "C" ? "" : id,
      belongto: "C",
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
    id: selectedNode.value == "C" ? null : selectedNode.value,
    root_id: selectedNode.value == "C" ? "C" : null,
    belongto: "C",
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

const handleBatchAdd = () => {
  batchDesignVisible.value = true;
  // 弹窗打开后把左侧选中的资料集分类带入画布
  nextTick(() => {
    if (selectedCategoryId.value && selectedCategoryId.value !== "C") {
      batchDesignRef.value?.setCategory(selectedCategoryId.value);
    }
  });
};

const handleBatchSaved = () => {
  gridPaging.value.reload();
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
const openCleanConfigDialog = () => {
  const rows = selectedTableRows.value;
  if (rows.length !== 1) {
    ElMessage.warning("请先勾选一条列表数据");
    return;
  }
  cleanConfigModalRef.value?.setRescatalogId(rows[0].rescatalog_record_id);
  cleanConfigVisible.value = true;
};

const handleStatusChange = (row: TableData) => {
  // console.log("状态变更:", row.id, row.enabled);
  publishRescatalogByRecordId(row.rescatalog_record_id).then((res) => {
    ElMessage.success("发布成功");
    gridPaging.value.reload();
  });
};

const handleUnpublish = (row: TableData) => {
  ElMessageBox.confirm("确认撤回吗？撤回后资料集将变为未发布状态", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    unpublishRescatalogByRecordId(row.rescatalog_record_id).then(() => {
      ElMessage.success("撤回成功");
      gridPaging.value.reload();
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

/** 查看数据：按资料集动态渲染物理表字段与分页数据 */
const handleViewData = (row: TableData) => {
  viewDataVisible.value = true;
  viewDataModalRef.value?.open({
    rescatalogId: row.rescatalog_record_id,
    targetConnectId: row.target_connect_id,
    name: row.rescatalog_name,
    tableCode: row.rescatalog_code,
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
              <span class="node-actions" v-if="node.data.id != 'C'">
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
              <ss:HButton type="primary" plain @click="handleBatchAdd">
                <ss:HIcon><DocumentAdd /></ss:HIcon>
                批量新增
              </ss:HButton>
              <ss:HButton type="danger" plain @click="handleBatchDelete">
                <ss:HIcon><Delete /></ss:HIcon>
                批量删除
              </ss:HButton>
            </div>
            <div style="height: calc(100% - 53px); padding: 0px 10px 10px" >
              <ss:HGridPanel ref="tableRef" border stripe @selection-change="(rows) => (selectedTableRows = rows)">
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
                      <ss:HToolTip content="查看数据">
                        <ss:HIcon
                          class="operate-icon view"
                          @click="handleViewData(row)"
                        >
                          <View />
                        </ss:HIcon>
                      </ss:HToolTip>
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
                      <ss:HToolTip content="查看数据">
                        <ss:HIcon
                          class="operate-icon view"
                          @click="handleViewData(row)"
                        >
                          <View />
                        </ss:HIcon>
                      </ss:HToolTip>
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
    <BatchTableDesignDialog
      v-model="batchDesignVisible"
      ref="batchDesignRef"
      @refresh="handleBatchSaved"
      :typeData="treeData[0]?.children ?? []"
      :default-category-id="selectedCategoryId === 'C' ? '' : selectedCategoryId"
      :default-category-name="selectedCategoryName"
    />
    <settingModal
      v-model="settingVisible"
      ref="settingModalRef"
    />
    <cleanConfigModal
      v-model="cleanConfigVisible"
      ref="cleanConfigModalRef"
    />
    <viewDataModal v-model="viewDataVisible" ref="viewDataModalRef" />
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
  margin: 0 3px;
  font-size: 16px;
}

.operate-icon.view {
  color: #409eff;
}

.operate-icon.edit {
  color: #409eff;
}

.operate-icon.delete {
  color: #f56c6c;
}

.re-table{
  
}
</style>
