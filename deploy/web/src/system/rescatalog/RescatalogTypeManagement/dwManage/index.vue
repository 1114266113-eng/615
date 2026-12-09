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

        <!-- 工具栏 -->
        <div class="table-buttons">
          <el-button type="primary" size="small" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增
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
              <el-tag v-if="row._clean" :type="row.clean_published ? 'success' : 'info'">
                {{ row.clean_published ? '已发布' : '已清洗' }}
              </el-tag>
              <el-tag v-else :type="row.rescatalog_state === 'published' ? 'success' : 'warning'">
                {{ row.rescatalog_state === 'published' ? '已发布' : '未发布' }}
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
              <template v-if="row._clean">
                <el-tooltip content="查看数据">
                  <el-icon class="operate-icon view" @click="handleViewData(row)"><View /></el-icon>
                </el-tooltip>
                <el-tooltip v-if="!row.clean_published" content="发布">
                  <el-icon class="operate-icon publish" @click="handleCleanPublish(row)"><Upload /></el-icon>
                </el-tooltip>
                <el-tooltip v-else content="撤回">
                  <el-icon class="operate-icon edit" @click="handleCleanUnpublish(row)"><Download /></el-icon>
                </el-tooltip>
              </template>
              <template v-else-if="row.rescatalog_state !== 'published'">
                <el-tooltip content="发布">
                  <el-icon class="operate-icon publish" @click="handlePublish(row)"><Upload /></el-icon>
                </el-tooltip>
                <el-tooltip content="删除">
                  <el-icon class="operate-icon delete" @click="handleDelete(row)"><Delete /></el-icon>
                </el-tooltip>
              </template>
              <template v-else>
                <el-tooltip content="查看数据">
                  <el-icon class="operate-icon view" @click="handleViewData(row)"><View /></el-icon>
                </el-tooltip>
                <el-tooltip content="撤回">
                  <el-icon class="operate-icon edit" @click="handleUnpublish(row)"><Download /></el-icon>
                </el-tooltip>
                <el-tooltip content="已发布不可删除">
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
    <viewDataModal v-model="viewDataVisible" ref="viewDataModalRef" />
    <!-- 新增资料集弹窗：与 ODS 资料集管理一致 -->
    <itemModal
      ref="itemModalRef"
      v-model="itemModalVisible"
      :type-data="categoryTreeData"
      default-target-schema="HKBDST_DW"
      @refresh="handleItemSaved"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, watch, onMounted } from "vue";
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
import { ElMessage, ElMessageBox } from "element-plus";
import viewDataModal from "../dmManage/components/viewDataModal.vue";
import {
  queryCleanTables,
  publishCleanTable,
  unpublishCleanTable,
} from "@/api/rescatalog/cleanTable";
import itemModal from "../odsManage/components/itemModal.vue";
import {
  getRescatalogType,
  selectDwRescatalogList,
  deleteRescatalog,
  publishRescatalogByRecordId,
  unpublishRescatalogByRecordId,
  importExcelData,
} from "@/api/rescatalog/rescatalogType";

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
      { id: "dataClean", label: "数据清洗" },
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
  { label: "未发布", value: "pending" },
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
  total: 0,
});

// 表格数据类型
interface CatalogRecord {
  id: string
  /** 资料集记录ID（非清洗结果表时有值，用于发布/删除） */
  rescatalog_record_id?: string
  rescatalog_state: 'published' | 'pending'
  rescatalog_name: string
  rescatalog_code: string
  rescatalog_en: string
  memo: string
  version: string
  last_updated_date: string
  /** 清洗结果表标记 */
  _clean?: boolean
  table_name?: string
  /** 清洗结果表是否已发布 */
  clean_published?: boolean
  /** 清洗流程ID */
  flow_id?: string
  /** 目标数据库连接ID：查看数据弹窗按资料集查询物理表时使用 */
  target_connect_id?: string
}

// 表格数据：手动新增的资料集 + 清洗生成的结果表
const tableData = ref<CatalogRecord[]>([]);

// ========== 方法 ==========
// 当前选中的分类（空=全部资料集）
const currentCategoryId = ref("");

// 树操作：根节点/数据清洗展示全部资料集 + 清洗结果表；分类节点只展示该分类下的资料集
const handleNodeClick = (data: any) => {
  selectedNode.value = data.id;
  if (data.id === "dataClean" || data.id === "root") {
    currentCategoryId.value = "";
    loadDwList();
  } else {
    currentCategoryId.value = String(data.id);
    loadDwList();
  }
};

// DW 资料集查询参数：belongto=B 表示 DW 资源目录，并带上页面查询条件
const buildDwRecordParams = () => {
  const params: any = { belongto: "B", start: 0, limit: 1000 };
  if (currentCategoryId.value) params.id = currentCategoryId.value;
  if (searchForm.rescatalog_name) params.rescatalog_name = searchForm.rescatalog_name;
  if (searchForm.rescatalog_code) params.rescatalog_code = searchForm.rescatalog_code;
  if (searchForm.rescatalog_state) {
    params.rescatalog_state = searchForm.rescatalog_state === "published" ? "20" : "00";
  }
  return params;
};

// 资料集记录转表格行
const mapDwRecord = (item: any): CatalogRecord => ({
  id: item.rescatalog_record_id,
  rescatalog_record_id: item.rescatalog_record_id,
  rescatalog_state: item.rescatalog_state === "20" ? "published" : "pending",
  rescatalog_name: item.rescatalog_name,
  rescatalog_code: item.rescatalog_code || "",
  rescatalog_en: item.rescatalog_en || "",
  memo: item.memo || "",
  version: item.version || "-",
  last_updated_date: item.last_updated_date
    ? String(item.last_updated_date).replace("T", " ")
    : "",
  target_connect_id: item.target_connect_id ?? "",
});

// 查询 DW 资源目录下的资料集记录
const queryDwRecords = async (): Promise<CatalogRecord[]> => {
  const res: any = await selectDwRescatalogList(buildDwRecordParams());
  const list = Array.isArray(res) ? res : res?.data || [];
  return list.map(mapDwRecord);
};

// 清洗生成的结果表转表格行
const queryCleanTableRows = async (): Promise<CatalogRecord[]> => {
  const res: any = await queryCleanTables();
  const list = Array.isArray(res) ? res : res?.data || [];
  return list.map((item: any) => ({
    id: item.table_name,
    rescatalog_state: "published",
    rescatalog_name: item.flow_name || item.table_name,
    rescatalog_code: item.table_name,
    rescatalog_en: item.clean_type || "",
    memo: `${item.clean_type || "数据清洗"}生成的数据清洗结果表`,
    version: "-",
    last_updated_date: item.updated_at ? String(item.updated_at).replace("T", " ") : "",
    _clean: true,
    table_name: item.table_name,
    clean_published: item.publish_state === "20",
    flow_id: item.flow_id || "",
  }));
};

// 列表数据：手动新增的资料集 + 清洗生成的结果表
const loadDwList = async () => {
  let recordList: CatalogRecord[] = [];
  let cleanList: CatalogRecord[] = [];
  try {
    recordList = await queryDwRecords();
  } catch {
    recordList = [];
  }
  try {
    if (!currentCategoryId.value) {
      cleanList = await queryCleanTableRows();
    }
  } catch {
    cleanList = [];
  }
  // 清洗结果表在本地按同一套查询条件过滤，避免查询时仍展示不匹配的清洗表
  const nameKeyword = searchForm.rescatalog_name.trim().toLowerCase();
  const codeKeyword = searchForm.rescatalog_code.trim().toLowerCase();
  if (nameKeyword || codeKeyword || searchForm.rescatalog_state) {
    cleanList = cleanList.filter((row) => {
      const rowName = String(row.rescatalog_name || "").toLowerCase();
      const rowCode = String(row.rescatalog_code || "").toLowerCase();
      // 名称/编码关键字互相兼容，输入编码也能命中
      if (nameKeyword && !rowName.includes(nameKeyword) && !rowCode.includes(nameKeyword)) {
        return false;
      }
      if (codeKeyword && !rowCode.includes(codeKeyword) && !rowName.includes(codeKeyword)) {
        return false;
      }
      if (searchForm.rescatalog_state === "published" && !row.clean_published) {
        return false;
      }
      if (searchForm.rescatalog_state === "pending" && row.clean_published) {
        return false;
      }
      return true;
    });
  }
  // 新增的资料集排在前面，清洗结果表在后
  tableData.value = [...recordList, ...cleanList];
  page.total = tableData.value.length;
  page.current = 1;
};

onMounted(() => {
  loadDwList();
  loadCategoryTree();
});

// ========== 新增资料集（复用 ODS 资料集管理弹窗） ==========
const itemModalVisible = ref(false);
const itemModalRef = ref<typeof itemModal>();
const categoryTreeData = ref<any[]>([]);

const formatCategoryTree = (list: any[]): any[] =>
  (list || []).map((item: any) => ({
    ...item,
    text: item?.data?.text ?? item.text,
    children: formatCategoryTree(item.children || []),
  }));

// DW 资源目录根节点为 B
const loadCategoryTree = () => {
  getRescatalogType("", "B").then((res: any) => {
    const children = formatCategoryTree(res).filter((node: any) => node.id !== "B");
    categoryTreeData.value = [{ id: "B", text: "全部资料集", children }];
    // 左侧树：数据清洗 + DW 资源目录下的根分类（排除内置「数据清洗」分类本身）
    const root = treeData.value[0];
    root.children = [
      { id: "dataClean", label: "数据清洗" },
      ...children
        .filter((node: any) => node.code !== "cleanData")
        .map((node: any) => ({ id: String(node.id), label: node.text || node.code })),
    ];
  });
};

const handleAdd = () => {
  itemModalVisible.value = true;
  itemModalRef.value?.resetForm();
  itemModalRef.value?.setMode("add");
  itemModalRef.value?.setRescatalogId("");
};

const handleItemSaved = () => {
  // 保存后刷新列表，手动新增的资料集与清洗结果表都会立即展示
  loadDwList();
};

// 查看数据：清洗结果表按物理表名查询，手动新增的资料集按资料集ID查询目标库物理表
const viewDataVisible = ref(false);
const viewDataModalRef = ref<typeof viewDataModal>();
const handleViewData = (row: CatalogRecord) => {
  if (row._clean) {
    const tableName = row.table_name || row.rescatalog_code;
    viewDataVisible.value = true;
    viewDataModalRef.value?.open({
      name: `${row.rescatalog_name}（${tableName}）`,
      tableCode: tableName,
      tableName,
    });
    return;
  }
  viewDataVisible.value = true;
  viewDataModalRef.value?.open({
    rescatalogId: row.rescatalog_record_id,
    targetConnectId: row.target_connect_id,
    name: row.rescatalog_name,
    tableCode: row.rescatalog_code,
  });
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
  treeRef.value?.store?._getAllNodes?.().forEach((node: any) => {
    node.expanded = true;
  });
};

const handleCollapseAll = () => {
  treeRef.value?.store?._getAllNodes?.().forEach((node: any) => {
    node.expanded = false;
  });
};

// 搜索
const handleSearch = () => {
  page.current = 1;
  loadDwList();
};

const handleReset = () => {
  searchForm.rescatalog_state = "";
  searchForm.rescatalog_name = "";
  searchForm.rescatalog_code = "";
  page.current = 1;
  loadDwList();
};

// 表格操作
const handlePublish = (row: CatalogRecord) => {
  ElMessageBox.confirm(`确认发布"${row.rescatalog_name}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "info",
  }).then(async () => {
    if (!row.rescatalog_record_id) return;
    try {
      await publishRescatalogByRecordId(row.rescatalog_record_id);
      ElMessage.success("发布成功");
      loadDwList();
      // 发布成功后，如存在 Excel 暂存数据 → 自动批量 INSERT 到物理表（与 ODS 资料集管理一致）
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
    } catch {
      // 错误提示由请求拦截器统一处理
    }
  }).catch(() => {});
};

const handleUnpublish = (row: CatalogRecord) => {
  ElMessageBox.confirm("确认撤回吗？撤回后资料集将变为未发布状态", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(async () => {
    if (!row.rescatalog_record_id) return;
    try {
      await unpublishRescatalogByRecordId(row.rescatalog_record_id);
      ElMessage.success("撤回成功");
      loadDwList();
    } catch {
      // 错误提示由请求拦截器统一处理
    }
  }).catch(() => {});
};

const handleView = (row: CatalogRecord) => {
  handleViewData(row);
};

/** 发布清洗结果表 */
const handleCleanPublish = (row: CatalogRecord) => {
  ElMessageBox.confirm(`确认发布清洗结果表"${row.rescatalog_name}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "info",
  }).then(async () => {
    try {
      await publishCleanTable({
        table_name: row.table_name || row.rescatalog_code,
        flow_id: row.flow_id,
        flow_name: row.rescatalog_name,
      });
      ElMessage.success("发布成功");
      loadDwList();
    } catch {
      // 错误提示由请求拦截器统一处理
    }
  }).catch(() => {});
};

/** 撤回清洗结果表 */
const handleCleanUnpublish = (row: CatalogRecord) => {
  ElMessageBox.confirm("确认撤回吗？撤回后该清洗结果表将变为未发布状态", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(async () => {
    try {
      await unpublishCleanTable({ table_name: row.table_name || row.rescatalog_code });
      ElMessage.success("撤回成功");
      loadDwList();
    } catch {
      // 错误提示由请求拦截器统一处理
    }
  }).catch(() => {});
};

const handleDelete = (row: CatalogRecord) => {
  ElMessageBox.confirm(`确认删除资料集"${row.rescatalog_name}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(async () => {
    if (!row.rescatalog_record_id) return;
    try {
      await deleteRescatalog({ rescatalog_record_id: row.rescatalog_record_id });
      ElMessage.success("删除成功");
      loadDwList();
    } catch {
      // 错误提示由请求拦截器统一处理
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

.operate-icon.view {
  color: var(--theme-color);
}

.operate-icon.view:hover {
  color: #409eff;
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