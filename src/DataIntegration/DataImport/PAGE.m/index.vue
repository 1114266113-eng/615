<script lang="ts" setup>
import { ref, reactive, computed, watch } from "vue";
import {
  DArrowLeft,
  DArrowRight,
  Search,
  Upload,
} from "@element-plus/icons-vue";
import ImportDialog from "./importDialog.vue";

/* ============================ 类型定义 ============================ */
interface RescatalogTypeNode {
  id: string;
  text: string;
  children?: RescatalogTypeNode[];
}

interface DataSetRow {
  id: string;
  /** 所属资料集类型节点 */
  type_id: string;
  rescatalog_code: string;
  rescatalog_name: string;
  table_name: string;
  table_remark: string;
  memo: string;
  /** 20 已配置 / 00 待配置 */
  rescatalog_state: "20" | "00";
}

interface ImportRecordRow {
  id: string;
  file_name: string;
  import_mode: "full" | "incr";
  table_name: string;
  table_remark: string;
  success_count: number;
  fail_count: number;
  import_time: string;
  created_user_name: string;
}

/* ============================ 静态数据 ============================ */
const treeData = ref<RescatalogTypeNode[]>([
  {
    id: "A",
    text: "全部资料集",
    children: [
      {
        id: "T01",
        text: "ODS 资源目录",
        children: [
          {
            id: "T0101",
            text: "OA工时目录",
            children: [
              { id: "T010101", text: "OA工时信息" },
              { id: "T010102", text: "人力资源目录" },
            ],
          },
          {
            id: "T0102",
            text: "项目基础目录",
            children: [{ id: "T010201", text: "项目主数据" }],
          },
        ],
      },
      {
        id: "T02",
        text: "实验室资源目录",
        children: [
          {
            id: "T0201",
            text: "实验数据目录",
            children: [{ id: "T020101", text: "实验数据明细" }],
          },
        ],
      },
    ],
  },
]);

const dataSetRows = ref<DataSetRow[]>([
  {
    id: "1",
    type_id: "T010101",
    rescatalog_code: "OA_PROJECT_WKLY_TASK",
    rescatalog_name: "OA工时信息资料集",
    table_name: "ods_oa_worklog_day",
    table_remark: "OA每日工时填报明细表",
    memo: "汇总 OA 系统每日工时填报明细",
    rescatalog_state: "20",
  },
  {
    id: "2",
    type_id: "T010101",
    rescatalog_code: "OA_PROJECT_WKLY_TASK_EST",
    rescatalog_name: "OA工时信息资料集(预估)",
    table_name: "ods_oa_worklog_est",
    table_remark: "OA工时预估明细表",
    memo: "工时预估数据，用于计划与实际对比",
    rescatalog_state: "20",
  },
  {
    id: "3",
    type_id: "T010201",
    rescatalog_code: "OA_PROJECT_BASE",
    rescatalog_name: "项目基础资料集",
    table_name: "ods_oa_project",
    table_remark: "OA项目主数据表",
    memo: "项目主数据初始化",
    rescatalog_state: "20",
  },
  {
    id: "4",
    type_id: "T010102",
    rescatalog_code: "DIM_EMPLOYEE",
    rescatalog_name: "员工目录资料集",
    table_name: "dim_employee",
    table_remark: "员工组织架构维表",
    memo: "组织架构月度更新",
    rescatalog_state: "20",
  },
  {
    id: "5",
    type_id: "T010201",
    rescatalog_code: "DWD_FINANCE_REVENUE",
    rescatalog_name: "营收确认资料集",
    table_name: "dwd_finance_revenue",
    table_remark: "营收确认明细表",
    memo: "当日营收回写",
    rescatalog_state: "00",
  },
  {
    id: "6",
    type_id: "T020101",
    rescatalog_code: "LAB_EXP_DATA",
    rescatalog_name: "实验数据资料集",
    table_name: "ods_lab_exp",
    table_remark: "实验室实验数据明细表",
    memo: "实验室实验数据明细",
    rescatalog_state: "20",
  },
  {
    id: "7",
    type_id: "T010201",
    rescatalog_code: "DWD_PROJECT_COST",
    rescatalog_name: "项目成本资料集",
    table_name: "ods_oa_project_cost",
    table_remark: "项目成本月度归集表",
    memo: "项目成本月度归集",
    rescatalog_state: "20",
  },
  {
    id: "8",
    type_id: "T010102",
    rescatalog_code: "ODS_HR_ATTENDANCE",
    rescatalog_name: "考勤明细资料集",
    table_name: "ods_hr_attendance",
    table_remark: "员工考勤明细表",
    memo: "员工考勤明细同步",
    rescatalog_state: "20",
  },
  {
    id: "9",
    type_id: "T020101",
    rescatalog_code: "LAB_EXP_SAMPLE",
    rescatalog_name: "实验样本资料集",
    table_name: "ods_lab_sample",
    table_remark: "实验样本登记明细表",
    memo: "实验样本登记明细",
    rescatalog_state: "00",
  },
  {
    id: "10",
    type_id: "T010201",
    rescatalog_code: "DWD_SALES_ORDER",
    rescatalog_name: "销售订单资料集",
    table_name: "dwd_sales_order",
    table_remark: "销售订单明细表",
    memo: "销售订单增量同步",
    rescatalog_state: "20",
  },
]);

const importRecordRows = ref<ImportRecordRow[]>([
  {
    id: "r1",
    file_name: "OA工时明细_20260910.xlsx",
    import_mode: "full",
    table_name: "ods_oa_worklog_day",
    table_remark: "9月10日全量刷新",
    success_count: 12880,
    fail_count: 12,
    import_time: "2026-09-16 01:05:23",
    created_user_name: "张伟",
  },
  {
    id: "r2",
    file_name: "OA工时明细_20260909.xlsx",
    import_mode: "incr",
    table_name: "ods_oa_worklog_day",
    table_remark: "9月9日增量同步",
    success_count: 8432,
    fail_count: 0,
    import_time: "2026-09-15 01:02:11",
    created_user_name: "张伟",
  },
  {
    id: "r3",
    file_name: "项目基础信息_20260901.xlsx",
    import_mode: "full",
    table_name: "ods_oa_project",
    table_remark: "项目主数据初始化",
    success_count: 356,
    fail_count: 3,
    import_time: "2026-09-01 09:30:45",
    created_user_name: "李娜",
  },
  {
    id: "r4",
    file_name: "员工目录_20260831.xlsx",
    import_mode: "full",
    table_name: "dim_employee",
    table_remark: "组织架构月度更新",
    success_count: 4201,
    fail_count: 0,
    import_time: "2026-08-31 22:15:02",
    created_user_name: "王强",
  },
  {
    id: "r5",
    file_name: "营收确认_20260915.xlsx",
    import_mode: "incr",
    table_name: "dwd_finance_revenue",
    table_remark: "当日营收回写",
    success_count: 0,
    fail_count: 148,
    import_time: "2026-09-15 23:40:18",
    created_user_name: "赵敏",
  },
  {
    id: "r6",
    file_name: "实验数据_20260905.xlsx",
    import_mode: "incr",
    table_name: "ods_lab_exp",
    table_remark: "实验室周度同步",
    success_count: 980,
    fail_count: 2,
    import_time: "2026-09-05 14:20:00",
    created_user_name: "孙科",
  },
  {
    id: "r7",
    file_name: "项目成本_20260914.xlsx",
    import_mode: "full",
    table_name: "ods_oa_project_cost",
    table_remark: "项目成本月度归集",
    success_count: 1204,
    fail_count: 0,
    import_time: "2026-09-14 02:10:33",
    created_user_name: "陈明",
  },
  {
    id: "r8",
    file_name: "考勤明细_20260913.xlsx",
    import_mode: "incr",
    table_name: "ods_hr_attendance",
    table_remark: "9月13日考勤增量同步",
    success_count: 5610,
    fail_count: 4,
    import_time: "2026-09-13 06:30:12",
    created_user_name: "周涛",
  },
  {
    id: "r9",
    file_name: "实验样本_20260911.xlsx",
    import_mode: "full",
    table_name: "ods_lab_sample",
    table_remark: "样本登记全量刷新",
    success_count: 742,
    fail_count: 1,
    import_time: "2026-09-11 10:05:47",
    created_user_name: "孙科",
  },
  {
    id: "r10",
    file_name: "销售订单_20260912.xlsx",
    import_mode: "incr",
    table_name: "dwd_sales_order",
    table_remark: "订单增量同步",
    success_count: 3388,
    fail_count: 6,
    import_time: "2026-09-12 08:22:19",
    created_user_name: "吴倩",
  },
]);

/* ============================ 左侧资料集类型树 ============================ */
const treeRef = ref();
const filterWord = ref("");
const selectedNode = ref<string>("A");

const findNodeById = (
  nodes: RescatalogTypeNode[],
  id: string,
): RescatalogTypeNode | null => {
  for (const node of nodes) {
    if (node.id === id) return node;
    const hit = node.children ? findNodeById(node.children, id) : null;
    if (hit) return hit;
  }
  return null;
};

const collectNodeIds = (
  node: RescatalogTypeNode,
  collector: Set<string>,
): Set<string> => {
  collector.add(node.id);
  node.children?.forEach((child) => collectNodeIds(child, collector));
  return collector;
};

const filterTreeNode = (
  nodes: RescatalogTypeNode[],
  word: string,
): RescatalogTypeNode[] => {
  return nodes.reduce<RescatalogTypeNode[]>((acc, node) => {
    const children = node.children ? filterTreeNode(node.children, word) : [];
    if (node.text.includes(word) || children.length > 0) {
      acc.push({ ...node, children });
    }
    return acc;
  }, []);
};

const filteredTreeData = computed(() => {
  const word = filterWord.value.trim();
  if (!word) return treeData.value;
  return filterTreeNode(treeData.value, word);
});

const allTreeKeys = computed(() => {
  const keys: string[] = [];
  const walk = (nodes: RescatalogTypeNode[]) => {
    nodes.forEach((node) => {
      keys.push(node.id);
      if (node.children) walk(node.children);
    });
  };
  walk(treeData.value);
  return keys;
});

const handleNodeClick = ({ data }: { data: RescatalogTypeNode }) => {
  selectedNode.value = data.id;
};

const handleExpandAll = () => {
  treeRef.value?.expandAll();
};

const handleCollapseAll = () => {
  treeRef.value?.collapseAll();
};

/* ============================ 资料集列表 ============================ */
const filteredDataSetRows = computed(() => {
  const node = findNodeById(treeData.value, selectedNode.value);
  if (!node) return dataSetRows.value;
  const ids = collectNodeIds(node, new Set<string>());
  return dataSetRows.value.filter((row) => ids.has(row.type_id));
});

/* ============================ 分页 ============================ */
const datasetPaging = reactive({
  currentPage: 1,
  pageSize: 5,
  pageSizes: [5, 10, 20, 50],
});
const recordPaging = reactive({
  currentPage: 1,
  pageSize: 5,
  pageSizes: [5, 10, 20, 50],
});

/** 资料集列表分页数据 */
const pagedDataSetRows = computed(() => {
  const start = (datasetPaging.currentPage - 1) * datasetPaging.pageSize;
  return filteredDataSetRows.value.slice(start, start + datasetPaging.pageSize);
});

/** 数据导入记录列表分页数据 */
const pagedImportRecordRows = computed(() => {
  const start = (recordPaging.currentPage - 1) * recordPaging.pageSize;
  return importRecordRows.value.slice(start, start + recordPaging.pageSize);
});

// 切换资料集类型或每页条数后回到第一页
watch(
  () => [selectedNode.value, datasetPaging.pageSize],
  () => {
    datasetPaging.currentPage = 1;
  },
);

/* ============================ Excel 导入弹框 ============================ */
const importDialogRef = ref();
const importVisible = ref(false);

/** 打开导入弹框；传入资料集行时预置其绑定表 */
const openImportDialog = (row?: DataSetRow) => {
  importDialogRef.value?.open(
    row
      ? { table_name: row.table_name, table_remark: row.table_remark }
      : undefined,
  );
};

/** 导入成功后把记录追加到导入记录列表顶部 */
const handleImportSuccess = (payload: Omit<ImportRecordRow, "id">) => {
  importRecordRows.value.unshift({ ...payload, id: `r${Date.now()}` });
  recordPaging.currentPage = 1;
};
</script>

<template>
  <ss:HViewPort
    class="h-data-import-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: 320 }" class="tree-panel">
        <div class="tree-header">
          <ss:HText class="tree-title">资源目录树</ss:HText>
          <div>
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
        <div class="tree-body">
          <ss:HTreePanel
            ref="treeRef"
            :treeData="filteredTreeData"
            :treeProps="{ label: 'text', children: 'children' }"
            node-key="id"
            :default-expanded-keys="allTreeKeys"
            :highlight-current="true"
            @node-click="handleNodeClick"
          />
        </div>
      </div>
    </template>

    <ss:HPanel layout="vbox" :gap="10" :border="false">
      <!-- 资料集列表 -->
      <template #cell-0>
        <ss:HPanel
          :attrs="{ flex: 1 }"
          title="资料集列表"
          :border="false"
          class="hpanel-box"
        >
          <template #tbar>
            <ss:HButton type="primary" @click="openImportDialog()">
              <ss:HIcon><Upload /></ss:HIcon>
              从 Excel 导入
            </ss:HButton>
          </template>
          <div class="table-box">
            <ss:HGridPanel :data="pagedDataSetRows" border height="100%">
              <ss:HGridColumn label="状态" width="110">
                <template #default="{ row }">
                  <ss:HTag
                    :type="row.rescatalog_state === '20' ? 'success' : 'info'"
                  >
                    {{ row.rescatalog_state === "20" ? "已配置" : "待配置" }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="rescatalog_code"
                label="资料集编码"
                width="240"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="rescatalog_name"
                label="资料集名称"
                width="220"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="table_name"
                label="绑定表名称"
                min-width="200"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="memo"
                label="资料集摘要"
                min-width="200"
                show-overflow-tooltip
              />
              <ss:HGridColumn label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <ss:HButton
                    type="primary"
                    size="small"
                    @click="openImportDialog(row)"
                  >
                    Excel 导入
                  </ss:HButton>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HPagination
                  v-model:current-page="datasetPaging.currentPage"
                  v-model:page-size="datasetPaging.pageSize"
                  :page-sizes="datasetPaging.pageSizes"
                  :total="filteredDataSetRows.length"
                  layout="total, sizes, prev, pager, next, jumper"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </ss:HPanel>
      </template>

      <!-- 数据导入记录列表 -->
      <template #cell-1>
        <ss:HPanel
          :attrs="{ flex: 1 }"
          title="数据导入记录列表"
          :border="false"
          class="hpanel-box"
        >
          <div class="table-box" style="padding-top: 10px">
            <ss:HGridPanel
              scrollbar-always-on
              :data="pagedImportRecordRows"
              border
              height="100%"
            >
              <ss:HGridColumn
                prop="file_name"
                label="文件名称"
                min-width="200"
                show-overflow-tooltip
              />
              <ss:HGridColumn label="导入方式" width="100">
                <template #default="{ row }">
                  <ss:HTag
                    :type="row.import_mode === 'incr' ? 'warning' : 'success'"
                  >
                    {{ row.import_mode === "incr" ? "增量导入" : "全量覆盖" }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="table_name"
                label="导入数据表"
                min-width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="table_remark"
                label="表备注"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="success_count"
                label="成功数量"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  <span class="success-num">{{
                    row.success_count.toLocaleString()
                  }}</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="fail_count"
                label="失败数量"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  <span class="fail-num">{{ row.fail_count }}</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="import_time"
                label="时间"
                width="170"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="created_user_name"
                label="操作人"
                show-overflow-tooltip
              />
              <template #paging>
                <ss:HPagination
                  v-model:current-page="recordPaging.currentPage"
                  v-model:page-size="recordPaging.pageSize"
                  :page-sizes="recordPaging.pageSizes"
                  :total="importRecordRows.length"
                  layout="total, sizes, prev, pager, next, jumper"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </ss:HPanel>
      </template>
    </ss:HPanel>

    <!-- Excel 导入弹框 -->
    <ImportDialog
      ref="importDialogRef"
      v-model="importVisible"
      @success="handleImportSuccess"
    />
  </ss:HViewPort>
</template>

<style scoped>
.h-data-import-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}

.h-data-import-container :deep(.h-panel-body) {
  background-color: transparent;
}

.h-data-import-container :deep(.h-layout-border-center) {
  padding: 0px;
}

.tree-header {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  padding-bottom: 10px;
  border-bottom: 1px solid var(--default-border);
  margin-bottom: 10px;
}

.tree-title {
  font-size: 16px;
  /* font-weight: bold; */
  color: var(--art-gray-900);
}

.tree-search {
  margin-bottom: 12px;
}

.tree-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.tree-body {
  flex: 1;
  min-height: 0;
}

.success-num {
  color: #27ae60;
  font-weight: 600;
}

.fail-num {
  color: #eb5757;
  font-weight: 600;
}

.table-box {
  height: 100%;
  padding: 10px;
  padding-top: 0px;
}

:deep(.h-panel-tbar) {
  border-bottom: none !important;
}

.hpanel-box :deep(.h-vbox-cell) {
  border: none;
}
</style>
