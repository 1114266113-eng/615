<script lang="ts" setup>
import { ref, reactive, computed } from "vue";
import { Search, Edit, Delete } from "@element-plus/icons-vue";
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

// 查看详情
const handleViewDetail = () => {
  ElMessage.info("查看存储服务详情");
};

// 编辑
const handleEdit = (row: StorageService) => {
  ElMessage.info(`编辑服务：${row.service_name}`);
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

// 分页切换
const handlePageChange = (page: number) => {
  currentPage.value = page;
};
</script>

<template>
  <div class="storage-page">
    <!-- 顶部搜索栏 -->
    <div class="search-bar">
      <el-form :model="searchForm" inline>
        <el-form-item label="服务名称">
          <el-input
            v-model="searchForm.service_name"
            placeholder="名称"
            clearable
            style="width: 220px"
          />
        </el-form-item>
        <el-form-item label="存储类别">
          <el-select
            v-model="searchForm.storage_type"
            placeholder="存储词"
            clearable
            style="width: 200px"
          >
            <el-option
              v-for="item in storageTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="btn-primary-custom" @click="handleSearch">
            <el-icon><Search /></el-icon>
            重置
          </el-button>
          <el-button class="btn-outline-custom" @click="handleViewDetail">
            查看详情
          </el-button>
        </el-form-item>
      </el-form>
    </div>

    <!-- 数据表格 -->
    <el-table
      :data="tableData"
      border
      stripe
      class="storage-table"
      style="width: 100%"
    >
      <el-table-column
        prop="service_name"
        label="服务名称"
        min-width="220"
        show-overflow-tooltip
      />
      <el-table-column
        prop="storage_type"
        label="存储类别"
        width="130"
        align="center"
      />
      <el-table-column label="服务状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag
            v-if="row.service_status"
            :type="statusMap[row.service_status]?.type || 'info'"
            effect="light"
          >
            {{ statusMap[row.service_status]?.text }}
          </el-tag>
          <span v-else class="empty-text">-</span>
        </template>
      </el-table-column>
      <el-table-column
        prop="server_ip"
        label="服务器IP"
        min-width="180"
        show-overflow-tooltip
      />
      <el-table-column
        prop="server_port"
        label="服务器端口"
        width="110"
        align="center"
      />
      <el-table-column
        prop="storage_usage"
        label="存储占用(GB)"
        min-width="130"
        show-overflow-tooltip
      />
      <el-table-column
        prop="last_detect_time"
        label="最近探测时间"
        min-width="170"
        show-overflow-tooltip
      />
      <el-table-column label="操作" width="100" fixed="right" align="center">
        <template #default="{ row }">
          <el-tooltip content="编辑" placement="top">
            <el-icon class="operate-icon edit-icon" @click="handleEdit(row)">
              <Edit />
            </el-icon>
          </el-tooltip>
          <el-tooltip content="删除" placement="top">
            <el-icon class="operate-icon delete-icon" @click="handleDelete(row)">
              <Delete />
            </el-icon>
          </el-tooltip>
        </template>
      </el-table-column>
    </el-table>

    <!-- 底部分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        layout="total, prev, next"
        :page-sizes="[10]"
        @current-change="handlePageChange"
      />
    </div>
  </div>
</template>

<style scoped>
.storage-page {
  padding: 15px;
  box-sizing: border-box;
  height: calc(100vh - 119px);
  display: flex;
  flex-direction: column;
  gap: 12px;
  background-color: transparent;
}

/* 搜索栏 */
.search-bar {
  padding: 12px 16px;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
}

/* 自定义按钮颜色：青绿色主题，对齐截图 */
.btn-primary-custom {
  background-color: #00a896;
  border-color: #00a896;
  color: #fff;
}
.btn-primary-custom:hover {
  background-color: #00b8a9;
  border-color: #00b8a9;
}

.btn-outline-custom {
  border-color: #00a896;
  color: #00a896;
  background: #fff;
}
.btn-outline-custom:hover {
  border-color: #00b8a9;
  color: #00b8a9;
}

/* 表格 */
.storage-table {
  flex: 1;
}

/* 表头样式：青绿色背景 + 白色文字 */
.storage-table :deep(.el-table th.el-table__cell) {
  background-color: #00a896;
  color: #ffffff;
  font-weight: 500;
}

.storage-table :deep(.el-table th.el-table__cell .cell) {
  color: #ffffff;
}

.empty-text {
  color: #c0c4cc;
}

/* 操作图标 */
.operate-icon {
  font-size: 16px;
  cursor: pointer;
  margin: 0 6px;
}
.edit-icon {
  color: #409eff;
}
.delete-icon {
  color: #f56c6c;
}

/* 分页居中 */
.pagination-wrap {
  display: flex;
  justify-content: center;
  padding: 10px 0;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-top: none;
  border-radius: 0 0 4px 4px;
}
</style>