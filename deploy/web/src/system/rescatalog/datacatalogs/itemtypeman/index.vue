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
import { getMetaDataType, deleteMetaDataType } from "@/api/rescatalog/datacatalogs";
import itemModal from './components/itemModal.vue'
import typeModal from "./components/typeModal.vue";
import { ElMessage, ElMessageBox } from "element-plus";

const typeModalRef = ref<typeof typeModal>();

const typeModalVisible = ref(false);

const itemModalVisible = ref(false)
interface TreeNode {
  id: number | string;
  text: string;
  children?: TreeNode[];
  data?:any
}

interface TableData {
  id: number;
  status: string;
  fieldName: string;
  chineseName: string;
  englishName: string;
  category: string;
  dataType: string;
  dataLength: string;
  description: string;
  sourceSystem: string;
  sourceTable: string;
  updateTime: string;
  enabled: boolean;
}

const treeData = ref<TreeNode[]>([]);

const sysOptions = ref([
  { label: "全部", value: "" },
  { label: "业务系统1", value: "sys1" },

  { label: "业务系统2", value: "sys2" },
  { label: "数据中台", value: "sys3" },
]);

const statusOptions = ref([
  { label: "全部", value: "" },
  { label: "已发布", value: "1" },
  { label: "未发布", value: "0" },
]);

const tableData = ref<TableData[]>([
  {
    id: 1,
    status: "已发布",
    fieldName: "user_id",
    chineseName: "用户编号",
    englishName: "UserID",
    category: "用户分类",
    dataType: "VARCHAR",
    dataLength: "32",
    description: "系统唯一用户标识",
    sourceSystem: "业务系统1",
    sourceTable: "用户信息表",
    updateTime: "2026-05-26 10:20:30",
    enabled: true,
  },
  {
    id: 2,
    status: "未发布",
    fieldName: "user_name",
    chineseName: "用户姓名",
    englishName: "UserName",
    category: "用户分类",
    dataType: "VARCHAR",
    dataLength: "50",
    description: "用户真实姓名",
    sourceSystem: "业务系统1",
    sourceTable: "用户信息表",
    updateTime: "2026-05-26 09:10:22",
    enabled: false,
  },
  {
    id: 3,
    status: "已发布",
    fieldName: "dept_code",
    chineseName: "部门编码",
    englishName: "DeptCode",
    category: "组织分类",
    dataType: "CHAR",
    dataLength: "20",
    description: "所属部门编码",
    sourceSystem: "数据中台",
    sourceTable: "组织机构表",
    updateTime: "2026-05-25 16:40:11",
    enabled: true,
  },
]);

const formatTreeData: any = (data: any[]) => {
  return data.map((item) => ({
    ...item,
    text: item.data.name,
    children: item.children ? formatTreeData(item.children) : [],
  }));
};

onMounted(() => {
  loadTreeData();
});


const loadTreeData = () => {
  getMetaDataType("").then((res) => {
    treeData.value = [
      { id: "root", text: "全部元数据", children: formatTreeData(res) },
    ];

  });
}
const searchForm = reactive({
  status: "",
  fieldName: "",
  chineseName: "",
  englishName: "",
  sourceSystem: "",
  sourceTable: "",
});

const treeSearch = ref("");
const selectedNode = ref<number | string>(0);
const selectedTableRows = ref<number[]>([]);
const treeRef = ref();
const tableRef = ref();

/**
 * 浏览器缩放 / 窗口尺寸变化后重算表格列宽。
 * Element Plus 表格在缩放后表头与数据列容易错位，调用 doLayout 重新同步列宽。
 */
const reflowTable = () => {
  tableRef.value?.doLayout?.();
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

const handleAddRoot = () => {
  console.log("新增根分类");
  typeModalRef.value.isEdit(false);
  typeModalVisible.value = true;
  typeModalRef.value.resetForm();
  
};

const handleExpandAll = () => {
  const expandAllNodes = (nodes: TreeNode[]) => {
    nodes.forEach((node) => {
      treeRef.value?.store.nodesMap[node.id]?.expand();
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
      treeRef.value?.store.nodesMap[node.id]?.collapse();
      if (node.children) {
        collapseAllNodes(node.children);
      }
    });
  };
  collapseAllNodes(treeData.value);
};

const handleNodeClick = (data: TreeNode) => {
  selectedNode.value = data.id;
  console.log("选中节点:", data.text);
};

const handleNodeAppend = (data: TreeNode) => {
  
  console.log("新增子级:", data);
  typeModalVisible.value = true;
  typeModalRef.value.resetForm();
  typeModalRef.value.isEdit(false);
  typeModalRef.value.setForm({
    belongto: data.id,
    grade: data.data.grade + 1,
  });
};

const handleNodeEdit = (data: TreeNode) => {
  typeModalVisible.value = true;
  typeModalRef.value.setForm(data.data);
  typeModalRef.value.isEdit(true);
};

const handleNodeRemove = (data: TreeNode) => {
  console.log("删除节点:", data.text);
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    deleteMetaDataType({id:data.id}).then((res) => {
      ElMessage.success("删除成功");
      loadTreeData();
    });
  });
};

const handleSearch = () => {
  console.log("查询条件:", searchForm);
};

const handleReset = () => {
  Object.assign(searchForm, {
    status: "",
    fieldName: "",
    chineseName: "",
    englishName: "",
    sourceSystem: "",
    sourceTable: "",
  });
};

const handleAICollect = () => {
  console.log("AI采集");
};

const handleAdd = () => {
  itemModalVisible.value = true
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

const handleTableSelectionChange = (selection: TableData[]) => {
  selectedTableRows.value = selection.map((item) => item.id);
};

const handleStatusChange = (row: TableData) => {
  console.log("状态变更:", row.id, row.enabled);
};

const handleEdit = (row: TableData) => {
  console.log("编辑:", row.fieldName);
};

const handleDelete = (row: TableData) => {
  console.log("删除:", row.fieldName);
};

const handleFieldClick = (fieldName: string) => {
  console.log("查看字段详情:", fieldName);
};

const handleSelectAll = (selection: TableData[]) => {
  selectedTableRows.value = selection.map((item) => item.id);
};

const handleRefresh = () => {
  loadTreeData();
};
</script>

<template>
  <div class="metadata-management">
    <ss:HRow :gutter="15" class="full-height">
      <ss:HCol :span="6">
        <ss:HCard class="tree-card" shadow="never">
          <template #header>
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
          </template>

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
        </ss:HCard>
      </ss:HCol>

      <ss:HCol :span="18">
        <div class="right-main">
          <ss:HCard class="search-card" shadow="never">
       
              <div :style="{ height: '210px' }">
                <ss:HFormPanel :model="searchForm" label-width="120px">
                  <ss:HComboField
                    label="状态"
                    placeholder="全部"
                    clearable
                    :options="statusOptions"
                  ></ss:HComboField>
                  <ss:HTextField
                    label="字段名"
                    v-model="searchForm.fieldName"
                    placeholder="请输入字段名"
                    clearable
                  />
                  <ss:HTextField
                    label="中文名"
                    v-model="searchForm.chineseName"
                    placeholder="请输入中文名"
                    clearable
                  />

                  <ss:HTextField
                    label="英文名"
                    v-model="searchForm.englishName"
                    placeholder="请输入英文名"
                    clearable
                  />
                  <ss:HComboField
                    label="来源系统"
                    placeholder="全部"
                    clearable
                    :options="sysOptions"
                  ></ss:HComboField>

                  <ss:HFormItem label="来源表">
                    <ss:HSelect
                      v-model="searchForm.sourceTable"
                      placeholder="全部"
                      clearable
                    >
                      <ss:HOption value="">全部</ss:HOption>
                      <ss:HOption value="tab1">用户信息表</ss:HOption>
                      <ss:HOption value="tab2">组织机构表</ss:HOption>
                      <ss:HOption value="tab3">日志记录表</ss:HOption>
                    </ss:HSelect>
                  </ss:HFormItem>
                  <ss:HFormItem class="form-btn-wrapper">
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
 
          </ss:HCard>

          <ss:HCard class="table-card" shadow="never">
            <template #header>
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
            </template>

            <ss:HTable
              ref="tableRef"
              :data="tableData"
              border
              stripe
              @selection-change="handleTableSelectionChange"
              @select-all="handleSelectAll"
            >
              <ss:HTableColumn type="selection" width="55" />
              <ss:HTableColumn prop="status" label="状态" show-overflow-tooltip>
                <template #default="{ row }">
                  <ss:HTag :type="row.status === '已发布' ? 'success' : 'info'">
                    {{ row.status }}
                  </ss:HTag>
                </template>
              </ss:HTableColumn>
              <ss:HTableColumn prop="fieldName" label="字段名" show-overflow-tooltip>
                <template #default="{ row }">
                  <ss:HLink
                    type="primary"
                    @click="handleFieldClick(row.fieldName)"
                  >
                    {{ row.fieldName }}
                  </ss:HLink>
                </template>
              </ss:HTableColumn>
              <ss:HTableColumn prop="chineseName" label="中文名" show-overflow-tooltip />
              <ss:HTableColumn prop="englishName" label="英文名" show-overflow-tooltip />
              <ss:HTableColumn prop="category" label="分类" show-overflow-tooltip />
              <ss:HTableColumn prop="dataType" label="数据类型" show-overflow-tooltip />
              <ss:HTableColumn prop="dataLength" label="数据长度" show-overflow-tooltip />
              <ss:HTableColumn
                prop="description"
                label="元数据描述"
                show-overflow-tooltip
              />
              <ss:HTableColumn
                prop="sourceSystem"
                label="来源系统"
                show-overflow-tooltip
              />
              <ss:HTableColumn prop="sourceTable" label="来源表" show-overflow-tooltip />
              <ss:HTableColumn prop="updateTime" label="更新时间" show-overflow-tooltip />
              <ss:HTableColumn label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <ss:HSwitch
                    v-model="row.enabled"
                    @change="handleStatusChange(row)"
                  />
                  <ss:HIcon class="operate-icon edit" @click="handleEdit(row)">
                    <Edit />
                  </ss:HIcon>
                  <ss:HIcon
                    class="operate-icon delete"
                    @click="handleDelete(row)"
                  >
                    <Delete />
                  </ss:HIcon>
                </template>
              </ss:HTableColumn>
            </ss:HTable>
          </ss:HCard>
        </div>
      </ss:HCol>
    </ss:HRow>
    <typeModal v-model="typeModalVisible" ref="typeModalRef" @refresh="handleRefresh" />
    <itemModal v-model="itemModalVisible" />
  </div>
</template>

<style scoped>
.metadata-management {
  height: 100%;
  padding: 15px;
  box-sizing: border-box;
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
  gap: 4px;
  flex-wrap: wrap;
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

.table-card :deep(.ss-table) {
  flex: 1;
}

.form-btn-wrapper {
  width: 100%;
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 15px;
}

.table-header-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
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
