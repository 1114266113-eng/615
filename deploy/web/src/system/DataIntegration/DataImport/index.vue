<script lang="ts" setup>
import {
  ref,
  reactive,
  computed,
  watch,
  nextTick,
  onMounted,
  onBeforeUnmount,
} from "vue";
import {
  DArrowLeft,
  DArrowRight,
  Search,
  Upload,
  Warning,
} from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import FileSaver from "file-saver";
import ImportDialog from "./importDialog.vue";
import {
  downloadImportFile,
  queryImportRecords,
  queryImportErrors,
  queryRescatalogTypeTree,
  queryRescatalogList,
} from "@/api/DataIntegration/dataImport";

/* ============================ 类型定义 ============================ */
interface RescatalogTypeNode {
  id: string;
  text: string;
  children?: RescatalogTypeNode[];
}

interface DataSetRow {
  /** 资料集ID（bdst_rescatalog_record.rescatalog_record_id） */
  rescatalog_id: string;
  rescatalog_code: string;
  rescatalog_name: string;
  /** 资料集分类节点ID（bdst_catalog_type_rel.rescatalog_type_id）：打开导入弹框时自动带出 */
  rescatalog_type_id: string;
  /** 数据表物理表名（bdst_rescatalog_record.table_code） */
  table_code: string;
  /** 资料集绑定的目标库连接ID（bdst_rescatalog_record.target_connect_id） */
  target_connect_id: string;
  /** 数据表中文名 */
  table_name: string;
  memo: string;
  /** 20 已配置 / 00 待配置 */
  rescatalog_state: string;
}

interface ImportRecordRow {
  /** 导入记录ID（bdst_data_import_record.data_import_record_id） */
  data_import_record_id: string;
  file_name: string;
  import_mode: "full" | "incr";
  table_code: string;
  table_name: string;
  table_remark: string;
  data_count: number;
  success_count: number;
  fail_count: number;
  duration_time: number;
  import_time: string;
  created_user_name: string;
  /** 10 进行中 / 20 全部成功 / 30 部分失败 / 40 失败 */
  import_state: string;
  error_msg: string;
}

interface ImportErrorRow {
  data_import_record_error_id: string;
  row_no: number;
  error_msg: string;
  row_data: string;
  created_date: string;
}

/* ============================ 通用工具 ============================ */
/**
 * 解析平台 GridData 分页响应。
 * http 层已解包一层，形如 { data: 当前页记录, count: 总条数 }；
 * 总数兼容 totalCount 写法，两者都取不到时退化为本页行数。
 */
const readGridPage = (res: any) => {
  const rows: any[] = Array.isArray(res?.data) ? res.data : [];
  const raw = res?.count ?? res?.totalCount;
  return {
    rows,
    total: Number.isFinite(Number(raw)) ? Number(raw) : rows.length,
  };
};

/* ============================ 数据状态 ============================ */
const treeData = ref<RescatalogTypeNode[]>([]);
/** 资料集列表：只保存后端返回的当前页 */
const dataSetRows = ref<DataSetRow[]>([]);
/** 资料集总条数：由后端随分页一起返回 */
const datasetTotal = ref(0);
/** 导入记录列表：只保存后端返回的当前页 */
const importRecordRows = ref<ImportRecordRow[]>([]);
/** 导入记录总条数：由后端随分页一起返回 */
const recordTotal = ref(0);

/** 资料集列表表格实例：取消过滤时清掉行选中高亮 */
const dataSetTableRef = ref<any>();
/** 当前选中的资料集行；为空表示不按资料集过滤，展示全部导入记录 */
const selectedRescatalog = ref<DataSetRow | null>(null);

const treeLoading = ref(false);
const datasetLoading = ref(false);
const recordLoading = ref(false);

/* ============================ 左侧资料集类型树 ============================ */
const treeRef = ref();
const filterWord = ref("");
/** 根节点：全部资料集 */
const ROOT_NODE_ID = "A";
const selectedNode = ref<string>(ROOT_NODE_ID);
let filterTimer: ReturnType<typeof setTimeout> | null = null;

/** 后端 TreeData 返回 { data: { id, text }, children } 结构，统一拍平成页面使用的 { id, text, children } */
const formatTreeNodes = (list: any[]): RescatalogTypeNode[] =>
  (list ?? []).map((item) => ({
    id: String(item?.data?.id ?? item?.id ?? ""),
    text: String(item?.data?.text ?? item?.text ?? ""),
    children: formatTreeNodes(item?.children ?? []),
  }));

/** 加载资源目录树（按名称模糊过滤） */
const loadTreeData = async () => {
  treeLoading.value = true;
  try {
    const res: any = await queryRescatalogTypeTree(filterWord.value.trim(), ROOT_NODE_ID);
    treeData.value = [
      { id: ROOT_NODE_ID, text: "全部资料集", children: formatTreeNodes(res) },
    ];
  } catch {
    treeData.value = [{ id: ROOT_NODE_ID, text: "全部资料集", children: [] }];
  } finally {
    treeLoading.value = false;
  }
};

watch(filterWord, () => {
  if (filterTimer) clearTimeout(filterTimer);
  filterTimer = setTimeout(() => {
    loadTreeData();
  }, 300);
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
  datasetPaging.currentPage = 1;
  // 重新加载后由 syncSelectedRescatalog 默认选中该分类下的第一条资料集，并刷新导入记录列表
  loadDataSetRows();
};

const handleExpandAll = () => {
  treeRef.value?.expandAll();
};

const handleCollapseAll = () => {
  treeRef.value?.collapseAll();
};

/* ============================ 资料集列表 ============================ */
/** 资料集列表请求序号：快速连点树节点时只保留最后一次响应 */
let datasetRequestSeq = 0;

/**
 * 拉取资料集列表（后端分页）：切到分类节点时用 id 在服务端过滤，根节点不传 id 查全部；
 * 页码与总数都由接口给出，前端不再全量拉取后切片
 */
const loadDataSetRows = async () => {
  const seq = ++datasetRequestSeq;
  datasetLoading.value = true;
  try {
    const res: any = await queryRescatalogList({
      start: datasetPaging.currentPage,
      limit: datasetPaging.pageSize,
      // 只取关系型数据库的资料集：Excel 导入只能落到关系型库的物理表
      relational_only: "1",
      // 根节点（全部资料集）不传 id；分类节点由后端按资料集类型过滤
      ...(selectedNode.value !== ROOT_NODE_ID
        ? { id: selectedNode.value }
        : {}),
    });
    if (seq !== datasetRequestSeq) return;
    const { rows, total } = readGridPage(res);
    datasetTotal.value = total;
    dataSetRows.value = rows.map((item) => ({
      rescatalog_id: String(
        item.rescatalog_record_id ?? item.rescatalog_id ?? item.id ?? "",
      ),
      rescatalog_code: item.rescatalog_code ?? "",
      rescatalog_name: item.rescatalog_name ?? "",
      // 资料集分类随「开始导入」回写到 bdst_catalog_type_rel，列表 SQL 直接带出；
      // 老版本服务端还没返回该列时退回 mt.id（列表 SQL 里与分类关系等值的另一列）
      rescatalog_type_id: String(item.rescatalog_type_id ?? ""),
      table_code: item.table_code ?? "",
      // 资料集绑定的目标库：导入时显式带给后端，避免只按表名反查而落到过期连接
      target_connect_id: item.target_connect_id ?? "",
      table_name: item.table_name ?? "",
      // bdst_rescatalog_record 没有 table_remark 列；弹框已不再采集表备注，这里不必再为弹框准备该字段
      memo: item.memo ?? "",
      rescatalog_state: item.rescatalog_state ?? "00",
    }));
    // 列表加载完成后默认选中一条资料集，并联动下方导入记录列表
    syncSelectedRescatalog();
  } catch {
    if (seq !== datasetRequestSeq) return;
    dataSetRows.value = [];
    datasetTotal.value = 0;
    syncSelectedRescatalog();
  } finally {
    if (seq === datasetRequestSeq) datasetLoading.value = false;
  }
};

/**
 * 资料集列表加载完成后的默认选中（需求）：
 * - 列表有数据：默认选中第一条（原选中项还在本次数据中则保留，避免刷新后跳行）；
 * - 列表没有数据：清空选中，导入记录列表也置空（不再残留上一次的查询结果）。
 */
const syncSelectedRescatalog = () => {
  const previousId = selectedRescatalog.value?.rescatalog_id;
  const rows = dataSetRows.value;
  const keep = previousId
    ? rows.find((row) => row.rescatalog_id === previousId)
    : undefined;
  const next = keep ?? rows[0];
  if (!next) {
    selectedRescatalog.value = null;
    dataSetTableRef.value?.tableRef?.setCurrentRow?.();
    recordPaging.currentPage = 1;
    importRecordRows.value = [];
    recordTotal.value = 0;
    return;
  }
  selectedRescatalog.value = next;
  nextTick(() => dataSetTableRef.value?.tableRef?.setCurrentRow?.(next));
  recordPaging.currentPage = 1;
  loadImportRecords();
};

/* ============================ 分页 ============================ */
const datasetPaging = reactive({
  currentPage: 1,
  pageSize: 10,
  pageSizes: [10, 20, 50, 100],
});
/** 翻页 / 换每页条数都要重新向后端取当前页 */
const handleDatasetPageChange = (page: number) => {
  datasetPaging.currentPage = page;
  loadDataSetRows();
};
/** 换每页条数时回到第一页再查 */
const handleDatasetSizeChange = (pageSize: number) => {
  datasetPaging.pageSize = pageSize;
  datasetPaging.currentPage = 1;
  loadDataSetRows();
};
const recordPaging = reactive({
  currentPage: 1,
  pageSize: 10,
  pageSizes: [10, 20, 50, 100],
});
/** 翻页 / 换每页条数都要重新向后端取当前页 */
const handleRecordPageChange = (page: number) => {
  recordPaging.currentPage = page;
  loadImportRecords();
};
/** 换每页条数时回到第一页再查 */
const handleRecordSizeChange = (pageSize: number) => {
  recordPaging.pageSize = pageSize;
  recordPaging.currentPage = 1;
  loadImportRecords();
};

/** 点击资料集行：下方导入记录列表只展示该资料集的记录 */
const handleDataSetRowClick = (row: DataSetRow) => {
  selectedRescatalog.value = row;
  recordPaging.currentPage = 1;
  loadImportRecords();
};

/* ============================ 数据导入记录 ============================ */
/** 导入状态：10 进行中 / 20 全部成功 / 30 部分失败 / 40 失败 */
const IMPORT_STATE_TEXT: Record<string, string> = {
  "10": "进行中",
  "20": "全部成功",
  "30": "部分失败",
  "40": "失败",
};
const IMPORT_STATE_TAG: Record<string, string> = {
  "10": "info",
  "20": "success",
  "30": "warning",
  "40": "danger",
};

/** 记录列表请求序号：连续点击资料集行时只保留最后一次响应 */
let recordRequestSeq = 0;

/**
 * 拉取导入记录列表（后端分页）：始终按选中的资料集过滤，页码与总数由接口给出。
 * 没有选中资料集（资料集列表为空）时直接置空并不发请求。
 */
const loadImportRecords = async () => {
  const rescatalogId = selectedRescatalog.value?.rescatalog_id;
  if (!rescatalogId) {
    // 自增序号让在途请求的结果失效，避免又把上一次的资料集记录写回列表
    recordRequestSeq += 1;
    recordLoading.value = false;
    importRecordRows.value = [];
    recordTotal.value = 0;
    return;
  }
  const seq = ++recordRequestSeq;
  recordLoading.value = true;
  try {
    const res: any = await queryImportRecords({
      start: recordPaging.currentPage,
      limit: recordPaging.pageSize,
      rescatalog_id: rescatalogId,
    });
    if (seq !== recordRequestSeq) return;
    const { rows, total } = readGridPage(res);
    recordTotal.value = total;
    importRecordRows.value = rows.map((item) => ({
      data_import_record_id: String(item.data_import_record_id ?? ""),
      file_name: item.file_name ?? "",
      import_mode: item.import_mode === "incr" ? "incr" : "full",
      table_code: item.table_code ?? "",
      table_name: item.table_name ?? "",
      table_remark: item.table_remark ?? "",
      data_count: Number(item.data_count ?? 0),
      success_count: Number(item.success_count ?? 0),
      fail_count: Number(item.fail_count ?? 0),
      duration_time: Number(item.duration_time ?? 0),
      import_time: item.import_time ?? "",
      created_user_name: item.created_user_name ?? "",
      import_state: item.import_state ?? "10",
      error_msg: item.error_msg ?? "",
    }));
  } catch {
    if (seq !== recordRequestSeq) return;
    importRecordRows.value = [];
    recordTotal.value = 0;
  } finally {
    if (seq === recordRequestSeq) recordLoading.value = false;
  }
};

/** 正在下载的记录ID：同一时间只允许一个下载，避免连点重复请求 */
const downloadingRecordId = ref("");

/**
 * 点击文件名下载原始导入文件。
 * 前端只把导入记录ID交给后端，磁盘路径由后端查库解析后回写文件流，页面上不涉及任何服务器路径。
 */
const handleDownloadFile = async (row: ImportRecordRow) => {
  if (!row.data_import_record_id || downloadingRecordId.value) return;
  downloadingRecordId.value = row.data_import_record_id;
  try {
    const { blob, fileName } = await downloadImportFile(
      row.data_import_record_id,
    );
    // 文件名优先用后端响应头里的原始文件名，取不到时退回列表展示的文件名
    FileSaver.saveAs(blob, fileName || row.file_name);
  } catch (error: any) {
    ElMessage.error(error?.message || "下载失败，请稍后重试");
  } finally {
    downloadingRecordId.value = "";
  }
};

/* ============================ 失败明细 ============================ */
const errorVisible = ref(false);
const errorLoading = ref(false);
const errorRows = ref<ImportErrorRow[]>([]);
const errorRecord = ref<ImportRecordRow | null>(null);

/** 查看某条导入记录的失败明细 */
const openErrorDialog = async (row: ImportRecordRow) => {
  errorRecord.value = row;
  errorVisible.value = true;
  errorLoading.value = true;
  errorRows.value = [];
  try {
    const res: any = await queryImportErrors(row.data_import_record_id);
    const list: any[] = Array.isArray(res) ? res : [];
    errorRows.value = list.map((item) => ({
      data_import_record_error_id: String(
        item.data_import_record_error_id ?? "",
      ),
      row_no: Number(item.row_no ?? 0),
      error_msg: item.error_msg ?? "",
      row_data: item.row_data ?? "",
      created_date: item.created_date ?? "",
    }));
  } catch {
    errorRows.value = [];
  } finally {
    errorLoading.value = false;
  }
};

/* ============================ Excel 导入弹框 ============================ */
const importDialogRef = ref();
const importVisible = ref(false);

const openImportDialog = (row?: DataSetRow) => {
  importDialogRef.value?.open(
    row
      ? {
          rescatalog_id: row.rescatalog_id,
          rescatalog_code: row.rescatalog_code,
          rescatalog_name: row.rescatalog_name,
          // 资料集自身保存的分类（随「开始导入」回写）：优先带出行上的值，
          rescatalog_type_id: row.rescatalog_type_id,
          table_code: row.table_code,
          target_connect_id: row.target_connect_id,
          table_name: row.table_name,
        }
      : {},
  );
};

/** 导入任务保存成功后刷新资料集列表（重新默认选中后会一并刷新导入记录列表） */
const handleImportSuccess = () => {
  datasetPaging.currentPage = 1;
  loadDataSetRows();
};

onMounted(() => {
  loadTreeData();
  // 资料集列表加载完成后会默认选中一条，并据此加载导入记录列表
  loadDataSetRows();
});

onBeforeUnmount(() => {
  if (filterTimer) clearTimeout(filterTimer);
});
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
        <div v-loading="treeLoading" class="tree-body">
          <ss:HTreePanel
            ref="treeRef"
            :treeData="treeData"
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
            <ss:HGridPanel
              ref="dataSetTableRef"
              v-loading="datasetLoading"
              :data="dataSetRows"
              border
              height="100%"
              highlight-current-row
              @row-click="handleDataSetRowClick"
            >
              <ss:HGridColumn label="状态" width="100">
                <template #default="{ row }">
                  <ss:HTag
                    :type="row.rescatalog_state === '20' ? 'success' : 'info'"
                  >
                    {{ row.rescatalog_state === "20" ? "已发布" : "未发布" }}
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
                prop="table_code"
                label="绑定表名称"
                min-width="200"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="table_name"
                label="数据表中文名"
                min-width="160"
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
                  <!-- @click.stop：点操作按钮只打开导入弹框，不算选中该资料集 -->
                  <span @click.stop>
                    <ss:HButton
                      type="primary"
                      size="small"
                      :disabled="!row.table_code"
                      @click="openImportDialog(row)"
                    >
                      Excel 导入
                    </ss:HButton>
                  </span>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HPagination
                  v-model:current-page="datasetPaging.currentPage"
                  v-model:page-size="datasetPaging.pageSize"
                  :page-sizes="datasetPaging.pageSizes"
                  :total="datasetTotal"
                  layout="total, sizes, prev, pager, next, jumper"
                  @current-change="handleDatasetPageChange"
                  @size-change="handleDatasetSizeChange"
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
              v-loading="recordLoading"
              scrollbar-always-on
              :data="importRecordRows"
              border
              height="100%"
            >
              <ss:HGridColumn
                prop="file_name"
                label="文件名称"
                min-width="200"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  <!-- 点击文件名下载原始文件：前端只带记录ID，磁盘路径由后端查库解析后回写文件流 -->
                  <ss:HLink
                    v-if="row.file_name"
                    type="primary"
                    @click="handleDownloadFile(row)"
                  >
                    {{
                      downloadingRecordId === row.data_import_record_id
                        ? "下载中..."
                        : row.file_name
                    }}
                  </ss:HLink>
                  <span v-else>-</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn label="导入方式" width="100">
                <template #default="{ row }">
                  <ss:HTag
                    :type="row.import_mode === 'incr' ? 'warning' : 'success'"
                  >
                    {{ row.import_mode === "incr" ? "增量导入" : "全量覆盖" }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn label="状态" width="100">
                <template #default="{ row }">
                  <ss:HTag :type="IMPORT_STATE_TAG[row.import_state] || 'info'">
                    {{ IMPORT_STATE_TEXT[row.import_state] || row.import_state }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="table_code"
                label="导入数据表"
                min-width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="table_name"
                label="数据表中文名"
                min-width="160"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="data_count"
                label="数据量"
                width="90"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="success_count"
                label="成功数量"
                width="90"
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
                width="90"
                show-overflow-tooltip
              >
                <template #default="{ row }">
                  <span class="fail-num">{{ row.fail_count }}</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="duration_time"
                label="耗时(秒)"
                width="90"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="import_time"
                label="导入时间"
                width="170"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="created_user_name"
                label="操作人"
                show-overflow-tooltip
              />
              <ss:HGridColumn label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <ss:HButton
                    type="warning"
                    size="small"
                    :disabled="!row.fail_count"
                    @click="openErrorDialog(row)"
                  >
                    <ss:HIcon><Warning /></ss:HIcon>
                    失败明细
                  </ss:HButton>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HPagination
                  v-model:current-page="recordPaging.currentPage"
                  v-model:page-size="recordPaging.pageSize"
                  :page-sizes="recordPaging.pageSizes"
                  :total="recordTotal"
                  layout="total, sizes, prev, pager, next, jumper"
                  @current-change="handleRecordPageChange"
                  @size-change="handleRecordSizeChange"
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
      :tree-data="treeData[0]?.children ?? []"
      @success="handleImportSuccess"
    />

    <!-- 导入失败明细 -->
    <ss:HDialog
      v-model="errorVisible"
      title="导入失败明细"
      width="960px"
      top="8vh"
      :close-on-click-modal="false"
    >
      <div class="error-dialog-body">
        <div class="error-summary">
          <span>文件：{{ errorRecord?.file_name || "-" }}</span>
          <span>目标表：{{ errorRecord?.table_code || "-" }}</span>
          <span class="fail-num">失败行数：{{ errorRecord?.fail_count ?? 0 }}</span>
        </div>
        <div
          v-if="errorRecord?.error_msg"
          class="error-message"
        >
          任务提示：{{ errorRecord.error_msg }}
        </div>
        <div style="height: 420px">
          <ss:HGridPanel
            v-loading="errorLoading"
            :data="errorRows"
            border
            height="100%"
          >
            <ss:HGridColumn
              prop="row_no"
              label="文件行号"
              width="110"
              align="center"
            />
            <ss:HGridColumn
              prop="error_msg"
              label="失败原因"
              min-width="240"
              show-overflow-tooltip
            />
            <ss:HGridColumn
              prop="row_data"
              label="原始数据"
              min-width="320"
              show-overflow-tooltip
            />
            <ss:HGridColumn
              prop="created_date"
              label="记录时间"
              width="180"
              show-overflow-tooltip
            />
          </ss:HGridPanel>
        </div>
      </div>
      <template #footer>
        <ss:HButton type="primary" @click="errorVisible = false">关闭</ss:HButton>
      </template>
    </ss:HDialog>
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

.error-dialog-body {
  max-height: 66vh;
  overflow-y: auto;
}

.error-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  font-size: 13px;
  color: var(--el-text-color-regular);
  margin-bottom: 10px;
}

.error-message {
  font-size: 12px;
  color: var(--el-color-danger);
  line-height: 1.6;
  margin-bottom: 10px;
}

:deep(.h-panel-tbar) {
  border-bottom: none !important;
}

.hpanel-box :deep(.h-vbox-cell) {
  border: none;
}
</style>
