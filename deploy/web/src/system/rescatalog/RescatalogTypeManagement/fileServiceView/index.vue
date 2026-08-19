<script lang="ts" setup>
import { ref, reactive, computed } from "vue";
import { Search, Edit, Delete, Plus, RefreshLeft } from "@element-plus/icons-vue";
import { ElMessage, ElMessageBox } from "element-plus";

// 表格行数据类型
interface StorageService {
  id: string;
  service_name: string;
  storage_type: string;
  service_status: "normal" | "alarm" | "offline" | "";
  server_ip: string;
  server_port: string | number;
  storage_usage: string;
  last_detect_time: string;
}

// 静态原始数据（共7条，对应截图分页总数）
const allTableData = ref<StorageService[]>([
  {
    id: "1",
    service_name: "公司DAS文件服务",
    storage_type: "FTP存储",
    service_status: "normal",
    server_ip: "192.168.10.20",
    server_port: "5432",
    storage_usage: "dbedmin",
    last_detect_time: "HwCloud@pg2024",
  },
  {
    id: "2",
    service_name: "中医智能诊断文件服务",
    storage_type: "FTP存储",
    service_status: "alarm",
    server_ip: "redis-cluster-01.k...",
    server_port: "6379",
    storage_usage: "redis",
    last_detect_time: "R3dls@2024",
  },
  {
    id: "3",
    service_name: "北京气象现代化指标项目文件服务",
    storage_type: "MinIO存储",
    service_status: "",
    server_ip: "mongos-01.prod....",
    server_port: "27017",
    storage_usage: "admin",
    last_detect_time: "Mongo@Rds2024",
  },
  {
    id: "4",
    service_name: "成飞制造erp项目文件服务",
    storage_type: "FastDFS存储",
    service_status: "normal",
    server_ip: "10.0.1.15",
    server_port: "3306",
    storage_usage: "admin",
    last_detect_time: "Tencent2024",
  },
  {
    id: "5",
    service_name: "四川省气象决策项目文件服务",
    storage_type: "MinIO存储",
    service_status: "offline",
    server_ip: "127.0.0.1",
    server_port: "3306",
    storage_usage: "pdager",
    last_detect_time: "AliRds@2024#Hz",
  },
  {
    id: "6",
    service_name: "政务数据共享文件服务",
    storage_type: "FTP存储",
    service_status: "normal",
    server_ip: "192.168.20.15",
    server_port: "21",
    storage_usage: "ftpadmin",
    last_detect_time: "GovData@2024",
  },
  {
    id: "7",
    service_name: "医疗影像归档文件服务",
    storage_type: "MinIO存储",
    service_status: "alarm",
    server_ip: "10.0.5.22",
    server_port: "9000",
    storage_usage: "minioadmin",
    last_detect_time: "MedImg@2024",
  },
]);

// 搜索表单
const searchForm = reactive({
  service_name: "",
  storage_type: "",
});

// 存储类别下拉选项
const storageTypeOptions = ref([
  { label: "全部", value: "" },
  { label: "FTP存储", value: "FTP存储" },
  { label: "MinIO存储", value: "MinIO存储" },
  { label: "FastDFS存储", value: "FastDFS存储" },
]);

// 弹窗存储类别选项（不含"全部"）
const dialogStorageTypeOptions = computed(() =>
  storageTypeOptions.value.filter((item) => item.value)
);

// 状态映射：文本 + 标签类型
const statusMap: Record<string, { text: string; type: string }> = {
  normal: { text: "正常", type: "success" },
  alarm: { text: "告警", type: "warning" },
  offline: { text: "离线", type: "danger" },
};

// 分页参数
const currentPage = ref(1);
const pageSize = ref(10);

// 过滤后的数据（前端搜索 + 分页）
const filteredData = computed(() => {
  let list = allTableData.value;
  // 服务名称模糊匹配
  if (searchForm.service_name) {
    list = list.filter((item) =>
      item.service_name.includes(searchForm.service_name)
    );
  }
  // 存储类别精确匹配
  if (searchForm.storage_type) {
    list = list.filter((item) => item.storage_type === searchForm.storage_type);
  }
  return list;
});

// 当前页表格数据
const tableData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value;
  const end = start + pageSize.value;
  return filteredData.value.slice(start, end);
});

// 总条数
const total = computed(() => filteredData.value.length);

// 查询
const handleSearch = () => {
  currentPage.value = 1;
};

// 重置
const handleReset = () => {
  searchForm.service_name = "";
  searchForm.storage_type = "";
  currentPage.value = 1;
};

// 新增/编辑弹窗
const visible = ref(false);
const dialogType = ref("add");
const addFormRef = ref();
const defaultAddForm: StorageService = {
  id: "",
  service_name: "",
  storage_type: "",
  service_status: "",
  server_ip: "",
  server_port: "",
  storage_usage: "",
  last_detect_time: "",
};
const addForm = reactive<StorageService>({ ...defaultAddForm });

const formRules = reactive({
  service_name: [{ required: true, message: "请输入服务名称", trigger: "blur" }],
  storage_type: [{ required: true, message: "请选择存储类别", trigger: "change" }],
  server_ip: [{ required: true, message: "请输入服务器IP", trigger: "blur" }],
  server_port: [{ required: true, message: "请输入服务器端口", trigger: "blur" }],
});

// 打开新增弹窗
const handleAdd = () => {
  Object.assign(addForm, defaultAddForm);
  dialogType.value = "add";
  visible.value = true;
};

// 打开编辑弹窗
const handleEdit = (row: StorageService) => {
  Object.assign(addForm, row);
  dialogType.value = "edit";
  visible.value = true;
};

// 保存
const handleSave = async () => {
  const valid = await addFormRef.value.validate();
  if (!valid) return;
  if (dialogType.value === "add") {
    allTableData.value.push({ ...addForm, id: String(Date.now()) });
    ElMessage.success("新增成功");
  } else {
    const index = allTableData.value.findIndex((item) => item.id === addForm.id);
    if (index > -1) {
      allTableData.value[index] = { ...allTableData.value[index], ...addForm };
    }
    ElMessage.success("编辑成功");
  }
  visible.value = false;
};

// 删除
const handleDelete = (row: StorageService) => {
  ElMessageBox.confirm("确认删除该存储服务吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    const index = allTableData.value.findIndex((item) => item.id === row.id);
    if (index > -1) {
      allTableData.value.splice(index, 1);
      ElMessage.success("删除成功");
    }
  });
};
</script>
<template>
  <div class="storage-page">
    <ss:HViewPort :border="false" layout="vbox" :gap="10">
      <template #cell-0>
        <div :style="{ height: '100px' }">
          <ss:HFormPanel :model="searchForm">
            <ss:HTextField
              label-width="100px"
              label="服务名称"
              v-model="searchForm.service_name"
              placeholder="服务名称"
              prop="service_name"
              clearable
            />
            <ss:HComboField
              :options="storageTypeOptions"
              filterable
              label="存储类别"
              label-width="100px"
              prop="storage_type"
              v-model="searchForm.storage_type"
              placeholder="存储类别"
              clearable
            />
            <ss:HFormItem class="form-btn-wrapper">
              <ss:HButton @click="handleSearch" type="primary">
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
      </template>
      <template #cell-1>
        <div class="cell-inner middle" :attrs="{ flex: 2 }">
          <div class="table-header-actions">
            <ss:HButton type="primary" @click="handleAdd">
              <ss:HIcon><Plus /></ss:HIcon>
              新增
            </ss:HButton>
          </div>
          <div style="height: calc(100% - 53px); padding: 10px">
            <ss:HGridPanel :data="allTableData" border stripe>
              <ss:HGridColumn
                prop="service_name"
                label="服务名称"
                min-width="220"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="storage_type"
                label="存储类别"
                width="130"
                align="center"
              />
              <ss:HGridColumn label="服务状态" width="100" align="center">
                <template #default="{ row }">
                  <ss:HTag
                    v-if="row.service_status"
                    :type="statusMap[row.service_status]?.type || 'info'"
                  >
                    {{ statusMap[row.service_status]?.text }}
                  </ss:HTag>
                  <span v-else class="empty-text">-</span>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="server_ip"
                label="服务器IP"
                min-width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="server_port"
                label="服务器端口"
                width="110"
                align="center"
              />
              <ss:HGridColumn
                prop="storage_usage"
                label="存储占用(GB)"
                min-width="130"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="last_detect_time"
                label="最近探测时间"
                min-width="170"
                show-overflow-tooltip
              />
              <ss:HGridColumn label="操作" width="100" fixed="right" align="center">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center; justify-content: center">
                    <ss:HIcon class="operate-icon edit" @click="handleEdit(row)">
                      <Edit />
                    </ss:HIcon>
                    <ss:HIcon class="operate-icon delete" @click="handleDelete(row)">
                      <Delete />
                    </ss:HIcon>
                  </div>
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
        </div>
      </template>
    </ss:HViewPort>

    <ss:HDialog
      v-model="visible"
      title="文件服务"
      width="650px"
      :close-on-click-modal="false"
    >
      <div style="height: 280px">
        <ss:HFormPanel
          :ref="(ref: any) => (addFormRef = ref)"
          :model="addForm"
          :formRules="formRules"
        >
          <ss:HTextField
            label="服务名称"
            label-width="110px"
            required
            prop="service_name"
            v-model="addForm.service_name"
            placeholder="请输入服务名称"
            style="width: 100%"
            clearable
          />
          <ss:HComboField
            required
            :options="dialogStorageTypeOptions"
            filterable
            label="存储类别"
            label-width="110px"
            style="width: 100%"
            prop="storage_type"
            v-model="addForm.storage_type"
            placeholder="存储类别"
            clearable
          />
          <ss:HTextField
            label="服务器IP"
            label-width="110px"
            style="width: 100%"
            required
            prop="server_ip"
            v-model="addForm.server_ip"
            placeholder="请输入服务器IP"
            clearable
          />
          <ss:HTextField
            label="服务器端口"
            label-width="110px"
            style="width: 100%"
            required
            prop="server_port"
            v-model="addForm.server_port"
            placeholder="请输入服务器端口"
            clearable
          />
        </ss:HFormPanel>
      </div>
      <template #footer>
        <ss:HButton @click="visible = false">取消</ss:HButton>
        <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
      </template>
    </ss:HDialog>
  </div>
</template>

<style scoped>
.storage-page {
  padding: 15px;
  box-sizing: border-box;
  height: calc(100vh - 119px);
  background-color: transparent;
}

.storage-page :deep(.h-panel-body) {
  background-color: transparent;
}

.form-btn-wrapper {
  width: 300px;
}

.table-header-actions {
  padding: 10px;
  display: flex;
}

.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
}

.operate-icon.edit {
  color: var(--theme-color);
}

.operate-icon.delete {
  color: var(--art-danger);
}

.empty-text {
  color: var(--art-gray-500);
}
</style>
