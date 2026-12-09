<script lang="ts" setup>
import { computed, ref } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { GeneralDataBrowsing, deleteRowData, clearRowData } from "@/api/DIConfig/dataPreviewApi";
import { queryCleanTableData } from "@/api/rescatalog/cleanTable";

/** 查看数据弹窗：按资料集动态渲染物理表字段与分页数据 */
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

interface DatasetInfo {
  rescatalogId?: string;
  targetConnectId?: string;
  name?: string;
  tableCode?: string;
  /** 清洗结果表名：传入后按物理表名直接查询（浏览器清洗结果数据） */
  tableName?: string;
}

interface ViewColumn {
  prop: string;
  label: string;
}

const dataset = ref<DatasetInfo | null>(null);
const loading = ref(false);
const rows = ref<Record<string, any>[]>([]);
const columns = ref<ViewColumn[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = ref(10);
const pageSizes = [10, 20, 50, 100];

const title = computed(() =>
  dataset.value?.name ? `查看数据 · ${dataset.value.name}` : "查看数据",
);

/** 打开弹窗并加载第一页数据 */
const open = async (info: DatasetInfo) => {
  dataset.value = info;
  pageNum.value = 1;
  pageSize.value = 10;
  rows.value = [];
  columns.value = [];
  total.value = 0;
  visible.value = true;
  await load();
};

/** 构造表格列：prop 严格匹配 data 行的 key；label 只显示中文注释。
 *  后端返回的列名是元数据编码（大写），数据行 key 被平台统一转成小写，
 *  必须按大小写不敏感匹配真实 key，否则 el-table 绑定不到值，整行空白。
 */
const buildColumns = (data: Record<string, any>[], apiColumns: any[]): ViewColumn[] => {
  const colList = apiColumns || [];
  const rowKeys = data.length > 0 ? Object.keys(data[0]) : [];
  const resolveProp = (code: string): string => {
    const found = rowKeys.find((k) => k.toLowerCase() === code.toLowerCase());
    return found || code.toLowerCase();
  };
  const cols: ViewColumn[] = colList.map((item: any) => {
    const code = item.fieldName || item.columnName || "";
    const cn = item.comment || item.remarks || item.metadata_name || "";
    return { prop: resolveProp(code), label: cn || code };
  }).filter((c) => c.prop);

  if (cols.length === 0 && data.length > 0) {
    cols.push(...rowKeys.map((k) => ({ prop: k, label: k })));
  }
  return cols;
};

const load = async () => {
  if (!dataset.value?.rescatalogId && !dataset.value?.tableName) return;
  loading.value = true;
  try {
    const res: any = dataset.value.tableName
      ? await queryCleanTableData({
          table_name: dataset.value.tableName,
          pageNum: pageNum.value,
          pageSize: pageSize.value,
        })
      : await GeneralDataBrowsing({
          rescatalog_id: dataset.value.rescatalogId,
          connectId: dataset.value.targetConnectId || "",
          pageNum: pageNum.value,
          pageSize: pageSize.value,
        });
    if (res?.success === false) {
      ElMessage.warning(res?.message || "未获取到数据");
      rows.value = [];
      columns.value = [];
      total.value = 0;
      return;
    }
    // 跟 DataQuery.loadTableData 对齐：同时兼容外层和 result 内层
    const data = Array.isArray(res?.data)
      ? res.data
      : Array.isArray(res?.result?.data)
        ? res.result.data
        : [];
    const apiColumns = res?.columns || res?.result?.columns || [];
    const totalCnt = res?.totalCount ?? res?.result?.totalCount ?? 0;

    console.log("[viewDataModal] res keys:", Object.keys(res || {}));
    console.log("[viewDataModal] data:", data.length, "cols(api):", apiColumns.length);
    if (apiColumns.length > 0) console.log("[viewDataModal] col[0]:", apiColumns[0]);
    if (data.length > 0) console.log("[viewDataModal] row[0] keys:", Object.keys(data[0]));

    rows.value = data;
    total.value = Number(totalCnt);
    columns.value = buildColumns(data, apiColumns);
  } catch (e: any) {
    console.error("[viewDataModal] error:", e);
    rows.value = [];
    columns.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
  }
};

const indexMethod = (index: number) => (pageNum.value - 1) * pageSize.value + index + 1;

const handlePageChange = (page: number) => {
  pageNum.value = page;
  load();
};

const handleSizeChange = (size: number) => {
  pageSize.value = size;
  pageNum.value = 1;
  load();
};

const handleClose = () => {
  visible.value = false;
};

/* ========== 勾选删除 / 清空数据集 ========== */
const selectedRows = ref<Record<string, any>[]>([]);
const onSelectionChange = (rows: Record<string, any>[]) => {
  selectedRows.value = rows;
};

/** 组装删除/清空的目标：物理表名、资料集 ID 或 连接+表名 */
const buildDataPayload = () => {
  const payload: any = {};
  if (dataset.value?.tableName) {
    payload.table_name = dataset.value.tableName;
  } else if (dataset.value?.rescatalogId) {
    payload.dataset_id = dataset.value.rescatalogId;
  } else {
    payload.connect_id = dataset.value?.targetConnectId || "";
    payload.table_code = dataset.value?.tableCode || "";
  }
  return payload;
};

const runDataAction = async (action: "delete" | "clear") => {
  try {
    if (action === "delete") {
      await ElMessageBox.confirm(
        `确认删除选中的 ${selectedRows.value.length} 条数据？删除后不可恢复。`,
        "删除确认",
        { type: "warning", confirmButtonText: "删除", cancelButtonText: "取消" },
      );
    } else {
      await ElMessageBox.confirm(
        `确认清空数据集「${dataset.value?.name || ""}」的所有数据？清空后不可恢复。`,
        "清空确认",
        { type: "warning", confirmButtonText: "清空", cancelButtonText: "取消" },
      );
    }
  } catch {
    return;
  }
  loading.value = true;
  try {
    const payload = buildDataPayload();
    if (action === "delete") {
      payload.rows = selectedRows.value;
    }
    const res: any =
      action === "delete"
        ? await deleteRowData(payload)
        : await clearRowData(payload);
    const body = res?.data && typeof res.data === "object" ? res.data : res;
    if (body?.success === false) {
      ElMessage.error(body?.message || (action === "delete" ? "删除失败" : "清空失败"));
      return;
    }
    ElMessage.success(
      action === "delete"
        ? `已删除 ${body?.deleted ?? 0} 条数据`
        : `已清空 ${body?.deleted ?? 0} 条数据`,
    );
    await load();
  } catch (e: any) {
    ElMessage.error(e?.message || (action === "delete" ? "删除失败" : "清空失败"));
  } finally {
    loading.value = false;
  }
};

const handleDelete = () => runDataAction("delete");
const handleClear = () => runDataAction("clear");

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    :title="title"
    width="92%"
    top="5vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="view-data-dialog">
      <div class="vd-toolbar">
        <div class="vd-meta">
          <span>资料集编码：{{ dataset?.tableCode || dataset?.rescatalogId || "-" }}</span>
          <span>共 {{ total }} 条</span>
        </div>
        <div class="vd-actions">
          <ss:HButton
            type="danger"
            size="small"
            :disabled="selectedRows.length === 0"
            @click="handleDelete"
          >
            删除
          </ss:HButton>
          <ss:HButton type="warning" size="small" @click="handleClear">
            清空数据集
          </ss:HButton>
          <ss:HButton size="small" @click="load">刷新</ss:HButton>
        </div>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        border
        size="small"
        height="56vh"
        style="width: 100%"
        @selection-change="onSelectionChange"
      >
        <el-table-column type="selection" width="46" fixed="left" />
        <el-table-column
          type="index"
          label="序号"
          width="66"
          fixed="left"
          :index="indexMethod"
        />
        <el-table-column
          v-for="col in columns"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          min-width="180"
          show-overflow-tooltip
        />
        <template #empty>
          <el-empty description="暂无数据" :image-size="80" />
        </template>
      </el-table>

      <div class="vd-pagination">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="total"
          :page-sizes="pageSizes"
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </div>
  </ss:HDialog>
</template>

<style scoped>
.view-data-dialog {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.vd-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.vd-actions {
  display: flex;
  gap: 8px;
}

.vd-meta {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 12.5px;
  color: #606266;
}

.vd-pagination {
  display: flex;
  justify-content: flex-end;
}
</style>
