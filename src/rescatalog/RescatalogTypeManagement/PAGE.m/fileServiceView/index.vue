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

// 静态原始数据（共12条）
const allTableData = ref<StorageService[]>([
  {
    id: "1",
    service_name: "企业文档管理文件服务",
    storage_type: "FTP存储",
    service_status: "normal",
    server_ip: "192.168.10.20",
    server_port: "21",
    storage_usage: "245.6",
    last_detect_time: "2026-08-19 14:30:25",
  },
  {
    id: "2",
    service_name: "医疗影像归档文件服务",
    storage_type: "MinIO存储",
    service_status: "alarm",
    server_ip: "10.0.5.22",
    server_port: "9000",
    storage_usage: "1,024.8",
    last_detect_time: "2026-08-19 13:15:10",
  },
  {
    id: "3",
    service_name: "气象数据分析文件服务",
    storage_type: "MinIO存储",
    service_status: "normal",
    server_ip: "192.168.15.33",
    server_port: "9000",
    storage_usage: "512.3",
    last_detect_time: "2026-08-19 12:00:00",
  },
  {
    id: "4",
    service_name: "制造ERP项目文件服务",
    storage_type: "FastDFS存储",
    service_status: "normal",
    server_ip: "10.0.1.15",
    server_port: "23000",
    storage_usage: "1,856.2",
    last_detect_time: "2026-08-19 10:45:30",
  },
  {
    id: "5",
    service_name: "政务数据共享文件服务",
    storage_type: "FTP存储",
    service_status: "offline",
    server_ip: "192.168.20.15",
    server_port: "21",
    storage_usage: "0.0",
    last_detect_time: "2026-08-18 18:20:15",
  },
  {
    id: "6",
    service_name: "科研数据存储文件服务",
    storage_type: "MinIO存储",
    service_status: "normal",
    server_ip: "10.0.8.88",
    server_port: "9000",
    storage_usage: "2,348.5",
    last_detect_time: "2026-08-18 16:30:40",
  },
  {
    id: "7",
    service_name: "视频监控归档文件服务",
    storage_type: "FastDFS存储",
    service_status: "alarm",
    server_ip: "192.168.30.10",
    server_port: "23000",
    storage_usage: "4,567.9",
    last_detect_time: "2026-08-18 14:10:05",
  },
  {
    id: "8",
    service_name: "备份容灾文件服务",
    storage_type: "FTP存储",
    service_status: "normal",
    server_ip: "10.0.2.66",
    server_port: "21",
    storage_usage: "3,456.2",
    last_detect_time: "2026-08-18 10:00:00",
  },
  {
    id: "9",
    service_name: "AI训练数据集文件服务",
    storage_type: "MinIO存储",
    service_status: "normal",
    server_ip: "192.168.40.50",
    server_port: "9000",
    storage_usage: "6,789.3",
    last_detect_time: "2026-08-17 20:30:18",
  },
  {
    id: "10",
    service_name: "日志归档文件服务",
    storage_type: "FastDFS存储",
    service_status: "offline",
    server_ip: "10.0.3.77",
    server_port: "23000",
    storage_usage: "0.0",
    last_detect_time: "2026-08-17 15:45:30",
  },
  {
    id: "11",
    service_name: "用户画像存储文件服务",
    storage_type: "FTP存储",
    service_status: "normal",
    server_ip: "192.168.50.25",
    server_port: "21",
    storage_usage: "789.4",
    last_detect_time: "2026-08-17 09:20:00",
  },
  {
    id: "12",
    service_name: "物联网数据采集文件服务",
    storage_type: "MinIO存储",
    service_status: "alarm",
    server_ip: "10.0.6.99",
    server_port: "9000",
    storage_usage: "1,234.7",
    last_detect_time: "2026-08-16 22:10:45",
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

// 过滤后的数据
const filteredData = computed(() => {
  let list = allTableData.value;
  if (searchForm.service_name) {
    list = list.filter((item) =>
      item.service_name.includes(searchForm.service_name)
    );
  }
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
  ElMessage.success("查询完成");
};

// 重置
const handleReset = () => {
  searchForm.service_name = "";
  searchForm.storage_type = "";
  currentPage.value = 1;
  ElMessage.info("已重置筛选条件");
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
  Object.assign(addForm, { ...defaultAddForm, id: "" });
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
  try {
    const valid = await addFormRef.value?.validate();
    if (!valid) return;
    
    if (dialogType.value === "add") {
      const newId = String(Date.now());
      allTableData.value.push({ 
        ...addForm, 
        id: newId,
        service_status: "normal",
        storage_usage: "0.0",
        last_detect_time: new Date().toLocaleString('zh-CN', { 
          year: 'numeric', 
          month: '2-digit', 
          day: '2-digit',
          hour: '2-digit',
          minute: '2-digit',
          second: '2-digit',
          hour12: false 
        }).replace(/\//g, '-')
      });
      ElMessage.success("新增成功");
    } else {
      const index = allTableData.value.findIndex((item) => item.id === addForm.id);
      if (index > -1) {
        allTableData.value[index] = { ...allTableData.value[index], ...addForm };
        ElMessage.success("编辑成功");
      }
    }
    visible.value = false;
  } catch (error) {
    // 验证失败
  }
};

// 删除
const handleDelete = (row: StorageService) => {
  ElMessageBox.confirm(`确认删除"${row.service_name}"吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    const index = allTableData.value.findIndex((item) => item.id === row.id);
    if (index > -1) {
      allTableData.value.splice(index, 1);
      ElMessage.success("删除成功");
    }
  }).catch(() => {});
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
              placeholder="请输入服务名称"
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
              placeholder="请选择存储类别"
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
            <ss:HGridPanel :data="tableData" border stripe>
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
                align="right"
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
      :title="dialogType === 'add' ? '新增存储服务' : '编辑存储服务'"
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
            placeholder="请选择存储类别"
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

.operate-icon.edit:hover {
  color: #409eff;
}

.operate-icon.delete {
  color: var(--art-danger);
}

.operate-icon.delete:hover {
  color: #f56c6c;
}

.empty-text {
  color: var(--art-gray-500);
}
</style>