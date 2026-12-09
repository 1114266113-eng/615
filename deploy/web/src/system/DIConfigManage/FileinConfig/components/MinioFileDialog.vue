<script lang="ts" setup>
import { ElMessage } from "element-plus";
import { Folder, Document, Back } from "@element-plus/icons-vue";
import { minioObjectList } from "@/api/DIConfig/fileinConfig";

const props = defineProps({
  endpoint: { type: String, default: "" },
  accessKey: { type: String, default: "" },
  secretKey: { type: String, default: "" },
  bucket: { type: String, default: "" },
});

const emit = defineEmits(["confirm"]);
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const loading = ref(false);
const prefix = ref("");
const bucketName = ref("");
const buckets = ref<any[]>([]);
const folders = ref<any[]>([]);
const files = ref<any[]>([]);
const selected = ref<any>(null);

const rows = computed(() => [
  ...folders.value.map((item: any) => ({ ...item, _type: "folder" })),
  ...files.value.map((item: any) => ({ ...item, _type: "file" })),
]);

const load = async () => {
  loading.value = true;
  try {
    const res: any = await minioObjectList({
      endpoint: props.endpoint,
      access_key: props.accessKey,
      secret_key: props.secretKey,
      bucket: bucketName.value,
      prefix: prefix.value,
    });
    buckets.value = res?.buckets || [];
    folders.value = res?.folders || [];
    files.value = res?.files || [];
  } catch {
    buckets.value = [];
    folders.value = [];
    files.value = [];
  } finally {
    loading.value = false;
  }
};

watch(visible, (val) => {
  if (!val) return;
  prefix.value = "";
  bucketName.value = props.bucket || "";
  selected.value = null;
  buckets.value = [];
  folders.value = [];
  files.value = [];
  load();
});

const enterFolder = (row: any) => {
  prefix.value = row.prefix;
  selected.value = null;
  load();
};

const goUp = () => {
  if (!prefix.value) return;
  const path = prefix.value.replace(/\/$/, "");
  const index = path.lastIndexOf("/");
  prefix.value = index >= 0 ? path.slice(0, index + 1) : "";
  selected.value = null;
  load();
};

const chooseBucket = (bucket: any) => {
  bucketName.value = bucket.name;
  prefix.value = "";
  selected.value = null;
  load();
};

const handleRowClick = (row: any) => {
  if (row._type === "folder") {
    enterFolder(row);
    return;
  }
  selected.value = row;
};

const handleRowDblClick = (row: any) => {
  if (row._type === "file") {
    selected.value = row;
    confirmSelect();
  }
};

const confirmSelect = () => {
  if (!selected.value?.object_name) {
    ElMessage.warning("请选择要导入的文件");
    return;
  }
  emit("confirm", selected.value.object_name);
  visible.value = false;
};
</script>

<template>
  <el-dialog
    v-model="visible"
    title="选择要导入的文件"
    width="900px"
    :close-on-click-modal="false"
    append-to-body
  >
    <div class="minio-toolbar">
      <el-button size="small" :icon="Back" :disabled="!prefix" @click="goUp">返回上级</el-button>
      <span class="current-path">当前 Bucket：{{ bucketName || "-" }}</span>
      <span class="current-path">当前路径：/{{ prefix }}</span>
      <el-button size="small" @click="load">刷新</el-button>
    </div>

    <div v-if="!bucketName && buckets.length" class="bucket-list">
      <div class="bucket-tip">请选择 Bucket：</div>
      <el-button
        v-for="bucket in buckets"
        :key="bucket.name"
        size="small"
        @click="chooseBucket(bucket)"
      >
        {{ bucket.name }}
      </el-button>
    </div>

    <el-table
      v-loading="loading"
      :data="rows"
      height="420"
      border
      highlight-current-row
      @row-click="handleRowClick"
      @row-dblclick="handleRowDblClick"
    >
      <el-table-column label="名称" min-width="360" show-overflow-tooltip>
        <template #default="{ row }">
          <span class="file-name">
            <el-icon v-if="row._type === 'folder'"><Folder /></el-icon>
            <el-icon v-else><Document /></el-icon>
            <span>{{ row._type === "folder" ? row.name : row.name }}</span>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="大小" width="140" align="right">
        <template #default="{ row }">
          {{ row._type === "folder" ? "-" : row.size_text }}
        </template>
      </el-table-column>
      <el-table-column label="修改时间" width="220" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row._type === "folder" ? "-" : row.last_modified }}
        </template>
      </el-table-column>
    </el-table>

    <div class="selected-tip">
      已选文件：{{ selected?.object_name || "未选择" }}
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="confirmSelect">确定</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.minio-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

.current-path {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.bucket-list {
  margin-bottom: 10px;
}

.bucket-tip {
  margin-bottom: 6px;
  color: var(--el-text-color-secondary);
}

.file-name {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.selected-tip {
  margin-top: 10px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}
</style>
