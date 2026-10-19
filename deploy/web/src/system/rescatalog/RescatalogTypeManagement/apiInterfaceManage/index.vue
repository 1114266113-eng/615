<script lang="ts" setup>
import { ref, computed, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";
import {
  selectApiList,
  deleteApi,
  updateApiPublishState,
} from "@/api/rescatalog/apiInterface";
import type { ApiRow } from "@/api/rescatalog/apiInterface";
import ApiEditDialog from "./components/apiEditDialog.vue";
import ApiTestDialog from "./components/ApiTestDialog.vue";

// 列表数据
const allTableData = ref<ApiRow[]>([]);
const loading = ref(false);

// 状态映射
const publishStateMap: Record<string, { text: string; dot: string }> = {
  "10": { text: "未发布", dot: "unpublished" },
  "20": { text: "已发布", dot: "published" },
  "30": { text: "已下线", dot: "offline" },
};

// 分页
const currentPage = ref(1);
const pageSize = ref(10);

const tableData = computed(() => {
  const s = (currentPage.value - 1) * pageSize.value;
  return allTableData.value.slice(s, s + pageSize.value);
});
const total = computed(() => allTableData.value.length);

const loadList = async () => {
  loading.value = true;
  try {
    const res: any = await selectApiList({});
    // 兼容数组 / {data:[]} / {datalist:[]} 三种返回
    const arr = Array.isArray(res) ? res : res?.data || res?.datalist || res?.rows || [];
    allTableData.value = arr as ApiRow[];
  } catch (e) {
    allTableData.value = [];
  } finally {
    loading.value = false;
  }
};

// 弹框
const dialogVisible = ref(false);
const dialogMode = ref<"add" | "edit">("add");
const dialogApiId = ref("");
const handleAdd = () => {
  dialogMode.value = "add";
  dialogApiId.value = "";
  dialogVisible.value = true;
};
const handleEdit = (row: ApiRow) => {
  dialogMode.value = "edit";
  dialogApiId.value = row.api_id;
  dialogVisible.value = true;
};
const handleDialogSaved = () => {
  dialogVisible.value = false;
  loadList();
};

// 接口测试弹窗
const testVisible = ref(false);
const testApiId = ref("");
const testApiName = ref("");
const handleTest = (row: ApiRow) => {
  testApiId.value = row.api_id;
  testApiName.value = row.api_name;
  testVisible.value = true;
};

/** 拼出可直接在浏览器访问的完整调用地址（与弹窗内预览同一口径） */
const buildCallUrl = (row: ApiRow) => {
  const base = `/data/Api.${row.output_format || "json"}`;
  const qp = new URLSearchParams();
  qp.set("action", "invoke");
  qp.set("api_id", row.api_id);
  qp.set("format", row.output_format || "json");
  // 仅在接口勾选了分页时携带 start/limit，与弹窗口径一致
  if (row.page_flag === "10") {
    qp.set("start", "1");
    qp.set("limit", "10");
  }
  return `${window.location.origin}/sunsheen_system/service${base}?${qp.toString()}`;
};

/** 列表内直接复制完整调用地址；未发布的接口地址访问不了，只提示不拦截 */
const copyCallUrl = async (row: ApiRow) => {
  const url = buildCallUrl(row);
  try {
    await navigator.clipboard.writeText(url);
  } catch {
    const ta = document.createElement("textarea");
    ta.value = url;
    document.body.appendChild(ta);
    ta.select();
    document.execCommand("copy");
    document.body.removeChild(ta);
  }
  if (row.publish_state === "20") {
    ElMessage.success("已复制完整调用地址");
  } else {
    ElMessage.warning("已复制，但该接口未发布，复制出的地址暂时无法访问");
  }
};

// 删除
const handleDelete = (row: ApiRow) => {
  ElMessageBox.confirm(`确认删除接口「${row.api_name}」吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  })
    .then(async () => {
      await deleteApi(row.api_id);
      ElMessage.success("删除成功");
      loadList();
    })
    .catch(() => {});
};

// 发布 / 下线
const handleTogglePublish = (row: ApiRow) => {
  const isPublished = row.publish_state === "20";
  const next = isPublished ? "30" : "20"; // 已发布→下线(30)；未发布/已下线→发布(20)
  const verb = isPublished ? "下线" : "发布";
  ElMessageBox.confirm(`确认${verb}接口「${row.api_name}」？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  })
    .then(async () => {
      await updateApiPublishState(row.api_id, next);
      ElMessage.success(`${verb}成功`);
      loadList();
    })
    .catch(() => {});
};

onMounted(loadList);
</script>

<template>
  <div class="api-page">
    <div class="table-header">
      <div class="header-left">
        <span class="header-title">接口列表</span>
        <span class="header-count">共 {{ total }} 条</span>
      </div>
      <ss:HButton type="primary" @click="handleAdd">新增</ss:HButton>
    </div>
    <div class="table-wrapper">
      <ss:HGridPanel :data="tableData" border stripe v-loading="loading">
        <ss:HGridColumn label="状态" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.publish_state" class="status-cell">
              <span class="status-dot" :class="publishStateMap[row.publish_state]?.dot || 'unpublished'"></span>
              {{ publishStateMap[row.publish_state]?.text || "-" }}
            </span>
            <span v-else class="empty-text">-</span>
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn
          prop="api_name"
          label="接口名称"
          min-width="200"
          show-overflow-tooltip
        />
        <ss:HGridColumn label="数据来源" width="100" align="center">
          <template #default="{ row }">
            <span class="layer-tag">{{ row.data_layer || "-" }}</span>
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn
          prop="table_code"
          label="表名称"
          width="180"
          show-overflow-tooltip
        />
        <ss:HGridColumn
          prop="table_remark"
          label="表备注"
          min-width="180"
          show-overflow-tooltip
        />
        <ss:HGridColumn label="接口 URL" min-width="220">
          <template #default="{ row }">
            <div class="url-cell">
              <span class="api-url" :title="`${row.http_method || 'POST'} ${row.api_url}`">
                {{ row.http_method || 'POST' }} {{ row.api_url }}
              </span>
              <span class="op-btn copy" @click.stop="copyCallUrl(row)">复制</span>
            </div>
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn
          prop="params"
          label="参数"
          width="180"
          show-overflow-tooltip
        />
        <ss:HGridColumn
          prop="content_type"
          label="返回值类型"
          width="140"
          align="center"
        />
        <ss:HGridColumn label="操作" width="240" fixed="right" align="center">
          <template #default="{ row }">
            <span class="op-btns">
              <span class="op-btn test" @click="handleTest(row)">测试</span>
              <span class="op-btn edit" @click="handleEdit(row)">编辑</span>
              <span class="op-btn delete" @click="handleDelete(row)">删除</span>
              <span
                v-if="row.publish_state === '20'"
                class="op-btn offline"
                @click="handleTogglePublish(row)"
              >下线</span>
              <span
                v-else
                class="op-btn publish"
                @click="handleTogglePublish(row)"
              >发布</span>
            </span>
          </template>
        </ss:HGridColumn>
        <template #paging>
          <ss:HPagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :total="total"
            layout="total, prev, next"
          />
        </template>
      </ss:HGridPanel>
    </div>

    <ApiEditDialog
      v-model="dialogVisible"
      :mode="dialogMode"
      :api-id="dialogApiId"
      @saved="handleDialogSaved"
    />

    <ApiTestDialog
      v-model="testVisible"
      :api-id="testApiId"
      :api-name="testApiName"
    />
  </div>
</template>

<style scoped>
.api-page {
  padding: 15px;
  box-sizing: border-box;
  height: calc(100vh - 119px);
  background-color: transparent;
  display: flex;
  flex-direction: column;
}

/* 表头栏：标题+计数 在左，新增按钮在右 */
.table-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 0 12px 0;
}
.header-left {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--art-text-gray-900, #303133);
}
.header-count {
  font-size: 13px;
  color: var(--art-gray-500, #909399);
}

/* 表格容器 */
.table-wrapper {
  flex: 1;
  min-height: 0;
}

/* 状态：圆点 + 文字 */
.status-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.status-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.status-dot.published {
  background-color: #67c23a;
}
.status-dot.unpublished {
  background-color: #c0c4cc;
}
.status-dot.offline {
  background-color: #f56c6c;
}

/* 数据来源小标签 */
.layer-tag {
  display: inline-block;
  padding: 1px 8px;
  border-radius: 4px;
  font-size: 12px;
  background-color: var(--art-gray-100, #f0f0f0);
  color: var(--art-text-gray-700, #606266);
}

/* 操作按钮：文字链接式 */
.op-btns {
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
.op-btn {
  cursor: pointer;
  font-size: 13px;
  user-select: none;
}
.op-btn.edit {
  color: var(--theme-color, #409eff);
}
.op-btn.edit:hover {
  opacity: 0.8;
}
.op-btn.test {
  color: #0f766e;
  font-weight: 600;
}
.op-btn.test:hover {
  opacity: 0.8;
}
.op-btn.delete {
  color: #f56c6c;
}
.op-btn.delete:hover {
  opacity: 0.8;
}
.op-btn.publish {
  color: #67c23a;
}
.op-btn.publish:hover {
  opacity: 0.8;
}
.op-btn.offline {
  color: #e6a23c;
}
.op-btn.offline:hover {
  opacity: 0.8;
}

.empty-text {
  color: var(--art-gray-500, #909399);
}
.api-url {
  font-family: "JetBrains Mono", Consolas, monospace;
  font-size: 12px;
  color: var(--theme-color, #409eff);
}

/* 接口 URL 单元格：地址过长时省略，右侧「复制」始终可见 */
.url-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.url-cell .api-url {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.op-btn.copy {
  flex: none;
  color: var(--theme-color, #409eff);
}
.op-btn.copy:hover {
  opacity: 0.8;
}
</style>
