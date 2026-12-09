<script lang="ts" setup>
import { ElMessage, ElMessageBox } from "element-plus";
import {
  selectRescatalogFiles,
  deleteRescatalogFile,
  minioPresignedUrl,
} from "@/api/DIConfig/fileinConfig";

const props = defineProps({
  rescatalogId: { type: String, default: "" },
  rescatalogName: { type: String, default: "" },
});

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const loading = ref(false);
const files = ref<any[]>([]);

const loadFiles = async () => {
  if (!props.rescatalogId) {
    files.value = [];
    return;
  }
  loading.value = true;
  try {
    const res: any = await selectRescatalogFiles({
      rescatalog_id: props.rescatalogId,
      start: 1,
      limit: 1000,
    });
    files.value = res?.data || [];
  } catch {
    files.value = [];
  } finally {
    loading.value = false;
  }
};

watch(visible, (val) => {
  if (val) loadFiles();
});

/** 文件大小格式化（字节） */
const formatSize = (size: any) => {
  const value = Number(size);
  if (!Number.isFinite(value) || value <= 0) return "-";
  if (value >= 1073741824) return `${(value / 1073741824).toFixed(2)} GB`;
  if (value >= 1048576) return `${(value / 1048576).toFixed(2)} MB`;
  if (value >= 1024) return `${(value / 1024).toFixed(2)} KB`;
  return `${value} B`;
};

/** 查看文件：MinIO 导入的文件重新生成临时访问地址 */
const handleView = async (row: any) => {
  let url = row.file_download_url || "";
  // MinIO 预签名地址包含 X-Amz- 签名参数，过期后重新生成
  const isMinioFile =
    /X-Amz-Algorithm/i.test(String(url)) ||
    !String(row.file_path || "").startsWith("/group");
  if (isMinioFile && row.in_file_config_id && row.file_path) {
    const res: any = await minioPresignedUrl({
      in_file_config_id: row.in_file_config_id,
      file_path: row.file_path,
    }).catch(() => null);
    if (res?.url) url = res.url;
  }
  if (!url) {
    ElMessage.warning("该文件没有可用的访问地址");
    return;
  }
  window.open(url, "_blank");
};

/** 删除导入的文件记录 */
const handleDelete = (row: any) => {
  ElMessageBox.confirm(
    `确定删除文件"${row.origin_file_name}"吗？删除后不可恢复。`,
    "删除确认",
    { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" },
  )
    .then(async () => {
      await deleteRescatalogFile(row.file_id);
      ElMessage.success("删除成功");
      loadFiles();
    })
    .catch(() => {});
};
</script>

<template>
  <el-dialog
    v-model="visible"
    :title="`非结构化数据文件${rescatalogName ? ' - ' + rescatalogName : ''}`"
    width="960px"
    :close-on-click-modal="false"
    append-to-body
  >
    <el-table v-loading="loading" :data="files" border height="420">
      <el-table-column label="类型" prop="file_type" width="100" align="center" />
      <el-table-column
        label="名称"
        prop="origin_file_name"
        min-width="220"
        show-overflow-tooltip
      />
      <el-table-column label="地址" min-width="320" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.file_download_url || row.file_path || "-" }}
        </template>
      </el-table-column>
      <el-table-column label="大小" width="120" align="right">
        <template #default="{ row }">
          {{ formatSize(row.file_size) }}
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="primary" link @click="handleView(row)">
            查看
          </el-button>
          <el-button size="small" type="danger" link @click="handleDelete(row)">
            删除
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="file-total">共 {{ files.length }} 个文件</div>
  </el-dialog>
</template>

<style scoped>
.file-total {
  margin-top: 10px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
</style>
