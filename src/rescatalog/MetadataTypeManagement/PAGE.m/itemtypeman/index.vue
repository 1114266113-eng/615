<script lang="ts" setup>
import { ref, reactive, computed, onBeforeUnmount } from "vue";
import {
  Plus,
  DArrowLeft,
  DArrowRight,
  Search,
  Edit,
  Delete,
  RefreshLeft,
  Cpu,
  Upload,
  Download,
  CircleCheck,
  CircleClose,
} from "@element-plus/icons-vue";
import {
  getMetaDataType,
  deleteMetaDataType,
  updateEnable,
  deleteMetaData,
} from "@/api/rescatalog/datacatalogs";
import { selectBusinessSystem } from "@/api/DIConfig/sdatainConfig";
import itemModal from "./components/itemModal.vue";
import typeModal from "./components/typeModal.vue";
import { ElMessage, ElMessageBox } from "element-plus";

const typeModalRef = ref<typeof typeModal>();
const itemModalRef = ref<typeof itemModal>();
const gridPaging = ref();
const typeModalVisible = ref(false);
const tt = ref(false);
const itemModalVisible = ref(false);
interface TreeNode {
  id: number | string;
  text: string;
  children?: TreeNode[];
  data?: any;
  expanded?: boolean;
}

interface TableData {
  metadata_id: string;
  metadata_state: string;
  metadata_code: string;
  metadata_name: string;
  metadata_name_en: string;
  data_type: string;
  data_scale: string;
  metadata_type: string;
  data_length: string;
  source_system: string;
  source_table: string;
  updateTime: string;
  metadata_memo: string;
  metadata_type_id: string;
}

const treeData = ref<TreeNode[]>([]);

const sysOptions = ref([
  { label: "全部", value: "" },
]);

const loadBusinessSystemOptions = () => {
  selectBusinessSystem({ start: 1, limit: 1000 }).then((res: any) => {
    const list = (res.data || []).map((item: any) => ({
      label: item.business_system_name,
      value: item.business_system_code,
    }));
    sysOptions.value = [{ label: "全部", value: "" }, ...list];
  });
};

const statusOptions = ref([
  { label: "全部", value: "" },
  { label: "已启用", value: "20" },
  { label: "未启用", value: "00" },
]);

const formatTreeData = (data: any): any => {
  return data.map((item: TreeNode) => ({
    ...item,
    text: item.data.name,
    children: item.children ? formatTreeData(item.children) : [],
  }));
};

onMounted(() => {
  loadTreeData();
  loadBusinessSystemOptions();
});

const loadTreeData = () => {
  getMetaDataType("").then((res) => {
    treeData.value = formatTreeData(res);
  });
};
const searchForm = reactive({
  metadata_state: "",
  metadata_name: "",
  metadata_name_en: "",
  source_system: "",
  source_table: "",
  metadata_code: "",
});

const treeSearch = ref("");
const selectedNode = ref<number | string>(0);
const selectedTableRows = ref<number[]>([]);
const tableRef = ref();

/**
 * 浏览器缩放 / 窗口尺寸变化后重算表格列宽。
 * HGridPanel 内部为 Element Plus 表格，缩放后表头与数据列容易错位，调用 doLayout 重新同步列宽。
 */
const reflowTable = () => {
  const panel: any = tableRef.value;
  if (!panel) return;
  const table = typeof panel.tableRef === "function" ? panel.tableRef() : panel.tableRef ?? panel;
  table?.doLayout?.();
};

let reflowTimer: ReturnType<typeof setTimeout> | undefined;
const handleWindowResize = () => {
  if (reflowTimer) clearTimeout(reflowTimer);
  reflowTimer = setTimeout(reflowTable, 120);
};

window.addEventListener("resize", handleWindowResize);
onBeforeUnmount(() => {
  window.removeEventListener("resize", handleWindowResize);
  if (reflowTimer) clearTimeout(reflowTimer);
});
const treeRef = ref();

const handleAddRoot = () => {
  console.log("新增根分类");
  typeModalRef.value?.isEdit(false);
  typeModalVisible.value = true;
  typeModalRef.value?.resetForm();
};

const handleExpandAll = () => {
  const expandAllNodes = (nodes: TreeNode[]) => {
    nodes.forEach((node) => {
      node.expanded = true;
      if (node.children) {
        expandAllNodes(node.children);
      }
    });
  };
  expandAllNodes(treeData.value);
};

const handleCollapseAll = () => {
  const collapseAllNodes = (nodes: TreeNode[]) => {
    nodes.forEach((node) => {
      node.expanded = false;
    });
  };
  collapseAllNodes(treeData.value);
};

const handleNodeClick = (data: TreeNode) => {
  selectedNode.value = data.data.id;
  gridPaging.value.reload(null, { id: selectedNode.value });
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
    deleteMetaDataType({ id: data.id }).then((res) => {
      ElMessage.success("删除成功");
      loadTreeData();
    });
  });
};

const handleSearch = () => {
  console.log("查询条件:", searchForm);
  let params = { ...searchForm, id: selectedNode.value };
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

const handleAICollect = () => {
  console.log("AI采集");
};

const handleAdd = () => {
  itemModalVisible.value = true;
  itemModalRef.value?.resetForm();
  itemModalRef.value?.setMode("add");
};

const handleImport = () => {
  console.log("导入");
};

const handleDownloadTemplate = () => {
  console.log("下载导入模板");
};

const handleBatchEnable = () => {
  console.log("批量启用", selectedTableRows.value);
};

const handleBatchDisable = () => {
  console.log("批量停用", selectedTableRows.value);
};

const handleBatchDelete = () => {
  console.log("批量删除", selectedTableRows.value);
};

const handleStatusChange = (row: TableData) => {
  // console.log("状态变更:", row.id, row.enabled);
  updateEnable(row.metadata_id, row.metadata_state == "00" ? "20" : "00").then(
    (res) => {
      ElMessage.success(row.metadata_state == "00" ? "启用成功" : "停用成功");
      gridPaging.value.reload();
    },
  );
};

const handleEdit = (row: TableData) => {
  itemModalRef.value?.setForm({
    metadata_name: row.metadata_name,
    metadata_name_en: row.metadata_name_en,
    metadata_code: row.metadata_code,
    metadata_type: row.metadata_type,
    data_type: row.data_type,
    data_length: row.data_length,
    data_scale: row.data_scale,
    source_system: row.source_system,
    source_table: row.source_table,
    metadata_memo: row.metadata_memo,
    id: row.metadata_type_id,
    metadata_id: row.metadata_id,
  });
  itemModalVisible.value = true;
  itemModalRef.value?.setMode("updata");
};

const handleDelete = (row: TableData) => {
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    deleteMetaData(row.metadata_id).then((res) => {
      ElMessage.success("删除成功");
      gridPaging.value.reload();
    });
  });
};

const handleFieldClick = (row: any) => {
  itemModalRef.value?.setForm({
    metadata_name: row.metadata_name,
    metadata_name_en: row.metadata_name_en,
    metadata_code: row.metadata_code,
    metadata_type: row.metadata_type,
    data_type: row.data_type,
    data_length: row.data_length,
    data_scale: row.data_scale,
    source_system: row.source_system,
    source_table: row.source_table,
    metadata_memo: row.metadata_memo,
    id: row.metadata_type_id,
    metadata_id: row.metadata_id,
  });
  itemModalVisible.value = true;
  itemModalRef.value?.setMode("show");
};

const handleRefresh = () => {
  loadTreeData();
};
</script>

<template>
  <ss:HViewPort
    class="h-itemtypeman-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: 330 }">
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
        v-model="treeSearch"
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
              <span class="node-actions">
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
          <div :style="{ height: '185px' }">
            <ss:HFormPanel :model="searchForm">
              <ss:HComboField
                label-width="70px"
                label="状态"
                placeholder="全部"
                clearable
                v-model="searchForm.metadata_state"
                :options="statusOptions"
              ></ss:HComboField>
              <ss:HTextField
                label-width="70px"
                label="字段名"
   
                v-model="searchForm.metadata_code"
                placeholder="请输入字段名"
                clearable
              />
              <ss:HTextField
                label-width="70px"
                label="中文名"
   
                v-model="searchForm.metadata_name"
                placeholder="请输入中文名"
                clearable
              />

              <ss:HComboField
                label-width="70px"
                label="来源系统"
                placeholder="全部"

                clearable
                v-model="searchForm.source_system"
                :options="sysOptions"
              ></ss:HComboField>

              <ss:HFormItem label="来源表" label-width="70px">
                <ss:HSelect
                  v-model="searchForm.source_table"
                  placeholder="全部"
                  clearable
                >
                  <ss:HOption value="">全部</ss:HOption>
                  <ss:HOption value="tab1">用户信息表</ss:HOption>
                  <ss:HOption value="tab2">组织机构表</ss:HOption>
                  <ss:HOption value="tab3">日志记录表</ss:HOption>
                </ss:HSelect>
              </ss:HFormItem>
              <div class="form-btn-wrapper">
                <ss:HButton type="primary" @click="handleSearch">
                  <ss:HIcon><Search /></ss:HIcon>
                  查询
                </ss:HButton>
                <ss:HButton @click="handleReset">
                  <ss:HIcon><RefreshLeft /></ss:HIcon>
                  重置
                </ss:HButton>
              </div>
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
              <ss:HButton type="success" @click="handleAICollect">
                <ss:HIcon><Cpu /></ss:HIcon>
                AI采集
              </ss:HButton>
              <ss:HButton type="primary" @click="handleAdd">
                <ss:HIcon><Plus /></ss:HIcon>
                新增
              </ss:HButton>
              <ss:HButton type="info" @click="handleImport">
                <ss:HIcon><Upload /></ss:HIcon>
                导入
              </ss:HButton>
              <ss:HButton @click="handleDownloadTemplate">
                <ss:HIcon><Download /></ss:HIcon>
                下载导入模板
              </ss:HButton>
              <ss:HButton type="success" plain @click="handleBatchEnable">
                <ss:HIcon><CircleCheck /></ss:HIcon>
                批量启用
              </ss:HButton>
              <ss:HButton type="warning" plain @click="handleBatchDisable">
                <ss:HIcon><CircleClose /></ss:HIcon>
                批量停用
              </ss:HButton>
              <ss:HButton type="danger" plain @click="handleBatchDelete">
                <ss:HIcon><Delete /></ss:HIcon>
                批量删除
              </ss:HButton>
            </div>
            <div style="height: calc(100% - 52px); padding:0px 10px" class="metadata-table">
              <ss:HGridPanel ref="tableRef" border stripe >
                <ss:HGridColumn type="selection" width="55" />
                <ss:HGridColumn prop="status" label="状态">
                  <template #default="{ row }">
                    <ss:HTag
                      :type="row.metadata_state === '20' ? 'success' : 'info'"
                    >
                      {{ row.metadata_state === "20" ? "启用" : "停用" }}
                    </ss:HTag>
                  </template>
                </ss:HGridColumn>
                <ss:HGridColumn prop="metadata_code" label="字段名">
                  <template #default="{ row }">
                    <ss:HLink type="primary" @click="handleFieldClick(row)">
                      {{ row.metadata_code }}
                    </ss:HLink>
                  </template>
                </ss:HGridColumn>
                <ss:HGridColumn
                  prop="metadata_name"
                  label="中文名"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="metadata_name_en"
                  label="英文名"
                  show-overflow-tooltip
                />
                <ss:HGridColumn prop="metadata_type" label="分类" show-overflow-tooltip />
                <ss:HGridColumn prop="data_type" label="数据类型" show-overflow-tooltip />
                <ss:HGridColumn
                  prop="data_length"
                  label="数据长度"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="metadata_memo"
                  label="元数据描述"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="source_system"
                  label="来源系统"
                  show-overflow-tooltip
                >
                  <template #default="{ row }">
                    {{ sysOptions.find((o) => o.value === row.source_system)?.label || row.source_system }}
                  </template>
                </ss:HGridColumn>
                <ss:HGridColumn
                  prop="source_table"
                  label="来源表"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="last_updated_date"
                  label="更新时间"
                  show-overflow-tooltip
                />
                <ss:HGridColumn label="操作" width="180" fixed="right">
                  <template #default="{ row }">
                    <div style="display: flex; align-items: center">
                      <el-switch
                        :model-value="row.metadata_state == '20'"
                        @change="handleStatusChange(row)"
                      />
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
                  </template>
                </ss:HGridColumn>
                <template #paging>
                  <ss:HGridPaging
                    ref="gridPaging"
                    dataUrl="/sunsheen_system/service/data/GridData.json?dataId=MetaData.selectMetaDataByMetaDataTpyeId"
                    :pagesize="10"
                  />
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
      :typeData="treeData"
    />
    <itemModal
      v-model="itemModalVisible"
      ref="itemModalRef"
      @refresh="handleSearch"
      :typeData="treeData"
    />
  </ss:HViewPort>
</template>

<style scoped>
.h-itemtypeman-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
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

.h-itemtypeman-container :deep(.h-panel-body) {
  background-color: transparent;
}
.h-itemtypeman-container :deep(.h-layout-border-center) {
  padding: 0px;
}
.full-height {
  height: 100%;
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

.form-btn-wrapper :deep(.el-button+.el-button) {
  margin-left: 0px;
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

.metadata-table :deep(.el-table__cell) {
  padding: 4px 0px;
}
</style>
