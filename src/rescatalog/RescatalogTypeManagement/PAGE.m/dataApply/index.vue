<script lang="ts" setup>
import { ref, reactive, computed } from "vue";
import { Search, Setting, Plus, Edit, Delete } from "@element-plus/icons-vue";
import { ElMessage, ElMessageBox } from "element-plus";

// 数据行类型定义
interface ApplyRecord {
  id: string;
  applyNo: string;
  resourceCode: string;
  resourceName: string;
  applyType: string;
  applicant: string;
  department: string;
  version: string;
  reviewTime: string;
  approveStatus: "" | "返回";
}

// 静态原始数据（共12条，对应截图总数）
const allData = ref<ApplyRecord[]>([
  {
    id: "1",
    applyNo: "DATA-APPLY-202603001",
    resourceCode: "气家事业部",
    resourceName: "COM-002",
    applyType: "COM-003",
    applicant: "表态弹窗",
    department: "图标车",
    version: "v1.0.0",
    reviewTime: "2026-03-20 16:30:00",
    approveStatus: "返回",
  },
  {
    id: "2",
    applyNo: "DATA-APPLY-202603002",
    resourceCode: "用户行为日厂",
    resourceName: "COM-002",
    applyType: "COM-004",
    applicant: "表单组件",
    department: "图标车",
    version: "v1.0.0",
    reviewTime: "2026-03-29 15:30:08",
    approveStatus: "",
  },
  {
    id: "3",
    applyNo: "DATA-APPLY-202603003",
    resourceCode: "订单交易明志表",
    resourceName: "COM-004",
    applyType: "COM-005",
    applicant: "业务组件",
    department: "文:3.2",
    version: "v1.0.0",
    reviewTime: "2026-03-19 15:20:42",
    approveStatus: "返回",
  },
  {
    id: "4",
    applyNo: "设备运行状态数据",
    resourceCode: "设备易明细表",
    resourceName: "COM-004",
    applyType: "COM-004",
    applicant: "布局组件",
    department: "图标车",
    version: "v1.0.5",
    reviewTime: "2026-03-19 15:20:00",
    approveStatus: "",
  },
  {
    id: "5",
    applyNo: "地理信息基础数据",
    resourceCode: "气象监测数据",
    resourceName: "COM-006",
    applyType: "COM-007",
    applicant: "导航组件",
    department: "反谊组件",
    version: "v1.0.0",
    reviewTime: "2026-03-18 00:05:14",
    approveStatus: "返回",
  },
  {
    id: "6",
    applyNo: "企业信测数据",
    resourceCode: "气象监测数据",
    resourceName: "COM-007",
    applyType: "12:0050",
    applicant: "反谊组件",
    department: "校验组件",
    version: "v1.0.0",
    reviewTime: "2026-03-17 14:35:09",
    approveStatus: "",
  },
  {
    id: "7",
    applyNo: "企业流量数据",
    resourceCode: "交通流量数据",
    resourceName: "COM-007",
    applyType: "14:10.00",
    applicant: "通用组件",
    department: "校验组件",
    version: "v1.0.0",
    reviewTime: "2026-03-18 16:30:37",
    approveStatus: "返回",
  },
  {
    id: "8",
    applyNo: "交通流量数数据",
    resourceCode: "总经办",
    resourceName: "COM-018",
    applyType: "14:20.00",
    applicant: "基础组件包",
    department: "校馈件包",
    version: "19:10.00",
    reviewTime: "2026-03-19 16:45:00",
    approveStatus: "",
  },
  {
    id: "9",
    applyNo: "能转设计数据",
    resourceCode: "所发事业部",
    resourceName: "COM-017",
    applyType: "14:05.00",
    applicant: "导抗组件包",
    department: "反谊组件",
    version: "16:30.00",
    reviewTime: "2026-03-15 16:20:00",
    approveStatus: "",
  },
  {
    id: "10",
    applyNo: "能源管理部",
    resourceCode: "能源管理部",
    resourceName: "COM-016",
    applyType: "11:30.00",
    applicant: "通用组件包",
    department: "校验组件",
    version: "13:20.00",
    reviewTime: "2026-03-14 10:15:00",
    approveStatus: "返回",
  },
  {
    id: "11",
    applyNo: "DATA-APPLY-202603011",
    resourceCode: "政务数据资源",
    resourceName: "COM-020",
    applyType: "COM-021",
    applicant: "共享组件",
    department: "开放组件",
    version: "v2.1.0",
    reviewTime: "2026-03-13 10:15:00",
    approveStatus: "",
  },
  {
    id: "12",
    applyNo: "DATA-APPLY-202603012",
    resourceCode: "医疗数据集",
    resourceName: "COM-022",
    applyType: "COM-023",
    applicant: "脱敏组件",
    department: "清洗组件",
    version: "v1.2.0",
    reviewTime: "2026-03-12 09:30:00",
    approveStatus: "",
  },
]);

// 筛选表单
const searchForm = reactive({
  applyNo: "",
  department: "",
  resource: "",
  componentStatus: "",
  timeRange: "",
});

// 下拉选项
const departmentOptions = ref([
  { label: "全部部门", value: "" },
  { label: "气象事业部", value: "1" },
  { label: "研发部", value: "2" },
  { label: "总经办", value: "3" },
]);

const resourceOptions = ref([
  { label: "全部资源", value: "" },
  { label: "气象监测数据", value: "1" },
  { label: "交通流量数据", value: "2" },
]);

const statusOptions = ref([
  { label: "全部状态", value: "" },
  { label: "待提交", value: "0" },
  { label: "审批中", value: "1" },
  { label: "已返回", value: "2" },
]);

const timeOptions = ref([
  { label: "全部时间", value: "" },
  { label: "近7天", value: "7d" },
  { label: "近30天", value: "30d" },
  { label: "本月", value: "month" },
]);

// 分页参数
const currentPage = ref(1);
const pageSize = ref(10);

// 筛选后数据
const filteredData = computed(() => {
  let list = allData.value;
  if (searchForm.applyNo) {
    list = list.filter((item) => item.applyNo.includes(searchForm.applyNo));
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

// 搜索
const handleSearch = () => {
  currentPage.value = 1;
  ElMessage.success("搜索完成");
};

// 设置
const handleSetting = () => {
  ElMessage.info("打开列设置");
};

// 新建申请
const handleAdd = () => {
  ElMessage.info("打开新建申请弹窗");
};

// 编辑
const handleEdit = (row: ApplyRecord) => {
  ElMessage.info(`编辑申请：${row.applyNo}`);
};

// 提交
const handleSubmit = (row: ApplyRecord) => {
  ElMessage.success(`提交申请：${row.applyNo}`);
};

// 删除
const handleDelete = (row: ApplyRecord) => {
  ElMessageBox.confirm("确认删除该条申请吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    const index = allData.value.findIndex((item) => item.id === row.id);
    if (index > -1) {
      allData.value.splice(index, 1);
      ElMessage.success("删除成功");
    }
  });
};
</script>

<template>
  <div class="data-apply-page">
    <!-- 顶部标题 + 筛选栏 -->
    <div class="header-bar">
      <div class="page-title">数据申请</div>

      <div class="filter-group">
        <el-select
          v-model="searchForm.applyNo"
          placeholder="申请单号"
          clearable
          style="width: 120px"
        >
          <el-option label="全部单号" value="" />
        </el-select>

        <el-select
          v-model="searchForm.department"
          placeholder="申请部门"
          clearable
          style="width: 120px"
        >
          <el-option
            v-for="item in departmentOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-select
          v-model="searchForm.resource"
          placeholder="数据资源"
          clearable
          style="width: 120px"
        >
          <el-option
            v-for="item in resourceOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-select
          v-model="searchForm.componentStatus"
          placeholder="构件状态"
          clearable
          style="width: 120px"
        >
          <el-option
            v-for="item in statusOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-select
          v-model="searchForm.timeRange"
          placeholder="申请时间范围"
          clearable
          style="width: 220px"
        >
          <el-option
            v-for="item in timeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>

        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>
          搜索
        </el-button>

        <el-button @click="handleSetting">
          <el-icon><Setting /></el-icon>
          设置
        </el-button>
      </div>

      <el-button type="primary" class="btn-add" @click="handleAdd">
        <el-icon><Plus /></el-icon>
        新建申请
      </el-button>
    </div>

    <!-- 表格卡片 -->
    <div class="table-card">
      <!-- 数据表格 -->
      <el-table
        :data="tableData"
        border
        stripe
        style="width: 100%"
        class="apply-table"
      >
        <el-table-column type="selection" width="50" align="center" />
        <el-table-column
          prop="applyNo"
          label="申请单号"
          min-width="180"
          show-overflow-tooltip
        />
        <el-table-column
          prop="resourceCode"
          label="数据资源编码"
          min-width="140"
          show-overflow-tooltip
        />
        <el-table-column
          prop="resourceName"
          label="数据资源名称"
          min-width="140"
          show-overflow-tooltip
        />
        <el-table-column prop="applyType" label="申请类型" width="120" />
        <el-table-column prop="applicant" label="申请人" width="120" />
        <el-table-column prop="department" label="所属部门" width="120" />
        <el-table-column prop="version" label="版本号" width="100" />
        <el-table-column
          prop="reviewTime"
          label="所审时间"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column label="状态" width="80" align="center">
          <template #default="{ row }">
            <span v-if="row.approveStatus" class="status-return">{{
              row.approveStatus
            }}</span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right" align="center">
          <template #default="{ row }">
            <el-link type="primary" @click="handleEdit(row)">编辑</el-link>
            <el-link
              type="primary"
              @click="handleSubmit(row)"
              style="margin: 0 8px"
              >提交</el-link
            >
            <el-link type="danger" @click="handleDelete(row)">删除</el-link>
          </template>
        </el-table-column>
      </el-table>

      <!-- 底部分页 -->
      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          layout="total, prev, pager, next, jumper"
          :page-sizes="[10, 20, 50]"
          background
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.data-apply-page {
  padding: 15px;
  box-sizing: border-box;
  height: calc(100vh - 119px);
  overflow-y: auto;
  background: var(--default-bg-color);
}

/* 顶部栏卡片 */
.header-bar {
  display: flex;
  align-items: center;
  gap: 20px;
  padding: 14px 18px;
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  margin-bottom: 12px;
}

.page-title {
  font-size: 20px;
  font-weight: 600;
  color: var(--art-gray-900);
  flex-shrink: 0;
}

.filter-group {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.btn-add {
  flex-shrink: 0;
}

/* 表格卡片 */
.table-card {
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  overflow: hidden;
}

/* 表格 */
.apply-table {
  background: transparent;
}

.apply-table :deep(.el-table th.el-table__cell) {
  background: var(--art-gray-200);
  color: var(--art-gray-900);
  font-weight: 500;
}

/* 返回状态文字 */
.status-return {
  color: var(--theme-color);
  font-size: 14px;
  cursor: pointer;
}

/* 分页 */
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  padding: 12px 20px;
  border-top: 1px solid var(--default-border);
}
</style>