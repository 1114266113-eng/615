<template>
  <div class="rescatalog-page">
    <el-container class="page-container">
      <!-- 左侧树区域 -->
      <el-aside width="360px" class="aside-wrap">
        <div class="tree-header">
          <el-button size="small" type="primary" @click="handleAddRoot">
            <el-icon><Plus /></el-icon>
            新增根分类
          </el-button>
          <el-button size="small" @click="handleExpandAll">
            <el-icon><DArrowLeft /></el-icon>
            全部展开
          </el-button>
          <el-button size="small" @click="handleCollapseAll">
            <el-icon><DArrowRight /></el-icon>
            全部折叠
          </el-button>
        </div>
        <el-input
          v-model="filterWord"
          placeholder="搜索分类名称..."
          clearable
          class="tree-search"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="tree-wrap">
          <el-tree
            ref="treeRef"
            :data="treeData"
            node-key="id"
            default-expand-all
            highlight-current
            :filter-node-method="filterNode"
            @node-click="handleNodeClick"
          >
            <template #default="{ node, data }">
              <span class="custom-tree-node">
                <span>{{ node.label }}</span>
                <span class="node-actions" v-if="data.id !== 'root'">
                  <el-icon class="action-icon add" @click.stop="handleAddChild(data)"><Plus /></el-icon>
                  <el-icon class="action-icon edit" @click.stop="handleEditNode(data)"><Edit /></el-icon>
                  <el-icon class="action-icon delete" @click.stop="handleDeleteNode(data)"><Delete /></el-icon>
                </span>
              </span>
            </template>
          </el-tree>
        </div>
      </el-aside>

      <!-- 右侧主内容 -->
      <el-main class="main-wrap">
        <!-- 查询表单 -->
        <el-form :model="searchForm" inline class="search-form">
          <el-form-item label="状态">
            <el-select
              v-model="searchForm.rescatalog_state"
              placeholder="全部"
              clearable
              style="width:120px"
            >
              <el-option
                v-for="item in statusOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="资料集名称">
            <el-input
              v-model="searchForm.rescatalog_name"
              placeholder="请输入资料集名称"
              clearable
              style="width:200px"
            />
          </el-form-item>
          <el-form-item label="资料集编码">
            <el-input
              v-model="searchForm.rescatalog_code"
              placeholder="请输入资料集编码"
              clearable
              style="width:200px"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">
              <el-icon><Search /></el-icon>
              查询
            </el-button>
            <el-button @click="handleReset">
              <el-icon><RefreshLeft /></el-icon>
              重置
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 表格操作按钮 -->
        <div class="table-buttons">
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增
          </el-button>
          <el-button type="success" plain @click="handleBatchPublish">
            <el-icon><CircleCheck /></el-icon>
            批量发布
          </el-button>
        </div>

        <!-- 表格 -->
        <el-table
          :data="tableData"
          border
          stripe
          style="width:100%"
          class="re-table"
          @selection-change="handleSelectionChange"
        >
          <el-table-column type="selection" width="55" />
          <el-table-column label="状态" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.rescatalog_state === 'published' ? 'success' : 'warning'">
                {{ row.rescatalog_state === 'published' ? '已发布' : '审核中' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="资料集名称" prop="rescatalog_name" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <el-link type="primary" @click="handleView(row)">{{ row.rescatalog_name }}</el-link>
            </template>
          </el-table-column>
          <el-table-column label="资料集编码" prop="rescatalog_code" width="160" show-overflow-tooltip />
          <el-table-column label="英文名称" prop="rescatalog_en" width="150" show-overflow-tooltip />
          <el-table-column label="资料集摘要" prop="memo" min-width="200" show-overflow-tooltip />
          <el-table-column label="版本号" prop="version" width="100" align="center" />
          <el-table-column label="更新时间" prop="last_updated_date" width="160" align="center" />
          <el-table-column label="操作" width="160" fixed="right" align="center">
            <template #default="{ row }">
              <template v-if="row.rescatalog_state !== 'published'">
                <el-tooltip content="发布">
                  <el-icon class="operate-icon publish" @click="handlePublish(row)"><Upload /></el-icon>
                </el-tooltip>
                <el-tooltip content="编辑">
                  <el-icon class="operate-icon edit" @click="handleEdit(row)"><Edit /></el-icon>
                </el-tooltip>
                <el-tooltip content="删除">
                  <el-icon class="operate-icon delete" @click="handleDelete(row)"><Delete /></el-icon>
                </el-tooltip>
              </template>
              <template v-else>
                <el-tooltip content="已发布不可操作">
                  <el-icon class="operate-icon disabled"><Upload /></el-icon>
                </el-tooltip>
                <el-tooltip content="已发布不可操作">
                  <el-icon class="operate-icon disabled"><Edit /></el-icon>
                </el-tooltip>
                <el-tooltip content="已发布不可操作">
                  <el-icon class="operate-icon disabled"><Delete /></el-icon>
                </el-tooltip>
              </template>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          v-model:current-page="page.current"
          v-model:page-size="page.size"
          :total="page.total"
          layout="total, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50]"
          class="page-wrap"
          @current-change="handlePageChange"
        />
      </el-main>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch } from "vue";
import {
  Plus,
  DArrowLeft,
  DArrowRight,
  Search,
  Edit,
  Delete,
  RefreshLeft,
  CircleCheck,
  Upload,
} from "@element-plus/icons-vue";
import { ElMessage, ElMessageBox } from "element-plus";

// 过滤关键词
const filterWord = ref("");
const treeRef = ref();
const selectedNode = ref<string | null>("root");

// 左侧树静态数据
const treeData = ref([
  {
    id: "root",
    label: "全部资料集",
    children: [
      {
        id: "ods",
        label: "ODS资源目录",
        children: [
          { id: "weather", label: "气象数据" },
          { id: "medical", label: "医疗数据" },
          { id: "gov", label: "政务数据" },
          { id: "finance", label: "金融数据" },
        ],
      },
      {
        id: "dwd",
        label: "DWD资源目录",
        children: [
          { id: "clean", label: "清洗后数据" },
          { id: "standard", label: "标准化数据" },
        ],
      },
      {
        id: "dws",
        label: "DWS资源目录",
        children: [
          { id: "summary", label: "汇总数据" },
          { id: "report", label: "报表数据" },
        ],
      },
    ],
  },
]);

// 树搜索过滤
watch(filterWord, (val) => {
  treeRef.value?.filter(val);
});

const filterNode = (value: string, data: any) => {
  if (!value) return true;
  return data.label.includes(value);
};

// 状态选项
const statusOptions = ref([
  { label: "全部", value: "" },
  { label: "已发布", value: "published" },
  { label: "审核中", value: "pending" },
]);

// 搜索表单
const searchForm = reactive({
  rescatalog_state: "",
  rescatalog_name: "",
  rescatalog_code: "",
});

// 分页
const page = reactive({
  current: 1,
  size: 10,
  total: 48,
});

// 表格数据类型
interface CatalogRecord {
  id: string
  rescatalog_state: 'published' | 'pending'
  rescatalog_name: string
  rescatalog_code: string
  rescatalog_en: string
  memo: string
  version: string
  last_updated_date: string
}

// 表格数据
const tableData = ref<CatalogRecord[]>([
  {
    id: "1",
    rescatalog_state: "pending",
    rescatalog_name: "空气质量小时监测数据",
    rescatalog_code: "AQI_HOURLY_001",
    rescatalog_en: "Air Quality Hourly Data",
    memo: "全国主要城市空气质量实时监测数据，包含PM2.5、PM10、SO2等指标",
    version: "v2.3.1",
    last_updated_date: "2026-08-19 14:30:00",
  },
  {
    id: "2",
    rescatalog_state: "pending",
    rescatalog_name: "气象雷达原始回波数据",
    rescatalog_code: "RADAR_RAW_002",
    rescatalog_en: "Radar Raw Echo Data",
    memo: "多普勒气象雷达原始回波数据，用于天气预报和灾害预警",
    version: "v1.8.0",
    last_updated_date: "2026-08-19 10:15:22",
  },
  {
    id: "3",
    rescatalog_state: "pending",
    rescatalog_name: "中医医案知识图谱数据",
    rescatalog_code: "TCM_CASE_003",
    rescatalog_en: "TCM Case Knowledge Graph",
    memo: "基于Neo4j构建的中医经典医案知识图谱",
    version: "v3.0.0",
    last_updated_date: "2026-08-18 16:45:10",
  },
  {
    id: "4",
    rescatalog_state: "pending",
    rescatalog_name: "中医病因关联分析数据",
    rescatalog_code: "TCM_ETIOLOGY_004",
    rescatalog_en: "TCM Etiology Analysis",
    memo: "中医病因病机关联分析数据集，包含证候、治法、方药关系",
    version: "v1.2.5",
    last_updated_date: "2026-08-18 09:30:00",
  },
  {
    id: "5",
    rescatalog_state: "published",
    rescatalog_name: "中医病势演变数据",
    rescatalog_code: "TCM_TREND_005",
    rescatalog_en: "TCM Disease Trend Data",
    memo: "中医疾病演变趋势分析数据集，基于临床病例统计",
    version: "v2.0.1",
    last_updated_date: "2026-08-17 14:20:33",
  },
  {
    id: "6",
    rescatalog_state: "published",
    rescatalog_name: "中医疾病分类标准数据",
    rescatalog_code: "TCM_CLASSIFY_006",
    rescatalog_en: "TCM Disease Classification",
    memo: "中医疾病分类与诊疗规范标准数据集",
    version: "v1.5.0",
    last_updated_date: "2026-08-17 11:00:00",
  },
  {
    id: "7",
    rescatalog_state: "published",
    rescatalog_name: "政务数据共享交换目录",
    rescatalog_code: "GOV_SHARE_007",
    rescatalog_en: "Gov Data Sharing Catalog",
    memo: "政府部门数据共享交换资源目录，包含人口、法人、空间地理等基础数据",
    version: "v3.1.2",
    last_updated_date: "2026-08-16 08:45:15",
  },
  {
    id: "8",
    rescatalog_state: "pending",
    rescatalog_name: "金融风险监测数据集",
    rescatalog_code: "FIN_RISK_008",
    rescatalog_en: "Financial Risk Monitoring",
    memo: "金融机构风险监测指标数据集，包含流动性风险、信用风险等",
    version: "v1.0.0",
    last_updated_date: "2026-08-15 17:30:40",
  },
  {
    id: "9",
    rescatalog_state: "published",
    rescatalog_name: "人口统计数据资源",
    rescatalog_code: "POP_STATS_009",
    rescatalog_en: "Population Statistics",
    memo: "全国人口统计数据分析数据集，涵盖年龄、性别、地域分布",
    version: "v4.0.0",
    last_updated_date: "2026-08-15 09:20:00",
  },
  {
    id: "10",
    rescatalog_state: "pending",
    rescatalog_name: "环境监测综合数据",
    rescatalog_code: "ENV_MONITOR_010",
    rescatalog_en: "Environmental Monitoring",
    memo: "水、气、声环境质量综合监测数据集",
    version: "v2.1.3",
    last_updated_date: "2026-08-14 13:50:22",
  },
]);

// ========== 方法 ==========
// 树操作
const handleNodeClick = (data: any) => {
  selectedNode.value = data.id;
  ElMessage.info(`选中分类：${data.label}`);
};

const handleAddRoot = () => {
  ElMessage.info("打开新增根分类弹窗");
};

const handleAddChild = (data: any) => {
  ElMessage.info(`在 "${data.label}" 下新增子分类`);
};

const handleEditNode = (data: any) => {
  ElMessage.info(`编辑分类：${data.label}`);
};

const handleDeleteNode = (data: any) => {
  ElMessageBox.confirm(`确认删除分类"${data.label}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    ElMessage.success(`已删除分类：${data.label}`);
  }).catch(() => {});
};

const handleExpandAll = () => {
  treeRef.value?.defaultExpandAll();
  ElMessage.info("已全部展开");
};

const handleCollapseAll = () => {
  // 折叠所有节点需要遍历树
  const treeInstance = treeRef.value;
  if (treeInstance) {
    const nodes = treeInstance.store.nodesMap;
    Object.values(nodes).forEach((node: any) => {
      node.expanded = false;
    });
  }
  ElMessage.info("已全部折叠");
};

// 搜索
const handleSearch = () => {
  page.current = 1;
  ElMessage.success("查询完成");
};

const handleReset = () => {
  searchForm.rescatalog_state = "";
  searchForm.rescatalog_name = "";
  searchForm.rescatalog_code = "";
  page.current = 1;
  ElMessage.info("已重置筛选条件");
};

// 表格操作
const handleAdd = () => {
  ElMessage.info("打开新增资料集弹窗");
};

const handleBatchPublish = () => {
  ElMessage.success("批量发布成功");
};

const handlePublish = (row: CatalogRecord) => {
  ElMessageBox.confirm(`确认发布"${row.rescatalog_name}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "info",
  }).then(() => {
    row.rescatalog_state = "published";
    ElMessage.success(`已发布：${row.rescatalog_name}`);
  }).catch(() => {});
};

const handleEdit = (row: CatalogRecord) => {
  ElMessage.info(`编辑资料集：${row.rescatalog_name}`);
};

const handleView = (row: CatalogRecord) => {
  ElMessage.info(`查看资料集详情：${row.rescatalog_name}`);
};

const handleDelete = (row: CatalogRecord) => {
  ElMessageBox.confirm(`确认删除资料集"${row.rescatalog_name}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    const index = tableData.value.findIndex(item => item.id === row.id);
    if (index > -1) {
      tableData.value.splice(index, 1);
      page.total -= 1;
      ElMessage.success("删除成功");
    }
  }).catch(() => {});
};

const handleSelectionChange = (rows: CatalogRecord[]) => {
  ElMessage.info(`已选中 ${rows.length} 条记录`);
};

const handlePageChange = () => {
  // 实际项目中重新请求数据
};
</script>

<style scoped>
.rescatalog-page {
  height: calc(100vh - 119px);
  padding: 15px;
  box-sizing: border-box;
  background-color: transparent;
}

.page-container {
  height: 100%;
}

.aside-wrap {
  border: 1px solid var(--default-border);
  background-color: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  padding: 12px;
  display: flex;
  flex-direction: column;
}

.tree-header {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--default-border);
  margin-bottom: 10px;
}

.tree-search {
  margin-bottom: 12px;
}

.tree-wrap {
  flex: 1;
  overflow: auto;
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
  color: var(--art-success);
}

.action-icon.add:hover {
  color: #73d13d;
}

.action-icon.edit {
  color: var(--theme-color);
}

.action-icon.edit:hover {
  color: #409eff;
}

.action-icon.delete {
  color: var(--art-danger);
}

.action-icon.delete:hover {
  color: #f56c6c;
}

.main-wrap {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 0 10px;
  min-width: 0;
}

.search-form {
  padding: 12px 16px;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}

.search-form :deep(.el-form-item) {
  margin-bottom: 0;
}

.table-buttons {
  padding: 10px 14px;
  border: 1px solid var(--default-border);
  border-bottom: none;
  border-radius: calc(var(--custom-radius) / 3 + 2px) calc(var(--custom-radius) / 3 + 2px) 0 0;
  background-color: var(--default-box-color);
  display: flex;
  gap: 8px;
}

.re-table {
  background-color: var(--default-box-color);
}

.re-table :deep(.el-table th.el-table__cell) {
  background: var(--art-gray-200);
  color: var(--art-gray-900);
  font-weight: 500;
}

.operate-icon {
  cursor: pointer;
  margin: 0 6px;
  font-size: 18px;
  vertical-align: middle;
}

.operate-icon.publish {
  color: var(--art-success);
}

.operate-icon.publish:hover {
  color: #73d13d;
}

.operate-icon.edit {
  color: var(--theme-color);
}

.operate-icon.edit:hover {
  color: #409eff;
}

.operate-icon.delete {
  color: var(--art-danger);
}

.operate-icon.delete:hover {
  color: #f56c6c;
}

.operate-icon.disabled {
  color: #c0c4cc;
  cursor: not-allowed;
}

.page-wrap {
  margin-top: 10px;
  padding: 10px 0;
  text-align: right;
}

.rescatalog-page section {
  padding: 0;
}
</style>