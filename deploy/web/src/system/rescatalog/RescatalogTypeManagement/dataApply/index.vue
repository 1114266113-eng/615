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
  approveStatus: "" | "已返回" | "已通过" | "审批中";
}

// 静态原始数据（共12条）
const allData = ref<ApplyRecord[]>([
  {
    id: "1",
    applyNo: "DATA-APPLY-202603001",
    resourceCode: "RES-001",
    resourceName: "用户行为数据",
    applyType: "数据查询",
    applicant: "张三",
    department: "研发部",
    version: "v1.0.0",
    reviewTime: "2026-03-20 16:30:00",
    approveStatus: "已返回",
  },
  {
    id: "2",
    applyNo: "DATA-APPLY-202603002",
    resourceCode: "RES-002",
    resourceName: "订单交易明细",
    applyType: "数据导出",
    applicant: "李四",
    department: "运营部",
    version: "v1.0.0",
    reviewTime: "2026-03-29 15:30:08",
    approveStatus: "",
  },
  {
    id: "3",
    applyNo: "DATA-APPLY-202603003",
    resourceCode: "RES-003",
    resourceName: "产品库存数据",
    applyType: "数据更新",
    applicant: "王五",
    department: "供应链部",
    version: "v1.0.0",
    reviewTime: "2026-03-19 15:20:42",
    approveStatus: "已返回",
  },
  {
    id: "4",
    applyNo: "DATA-APPLY-202603004",
    resourceCode: "RES-004",
    resourceName: "设备运行日志",
    applyType: "数据查询",
    applicant: "赵六",
    department: "运维部",
    version: "v1.0.5",
    reviewTime: "2026-03-19 15:20:00",
    approveStatus: "已通过",
  },
  {
    id: "5",
    applyNo: "DATA-APPLY-202603005",
    resourceCode: "RES-005",
    resourceName: "地理信息数据",
    applyType: "数据导出",
    applicant: "孙七",
    department: "研发部",
    version: "v1.0.0",
    reviewTime: "2026-03-18 00:05:14",
    approveStatus: "已返回",
  },
  {
    id: "6",
    applyNo: "DATA-APPLY-202603006",
    resourceCode: "RES-006",
    resourceName: "气象监测数据",
    applyType: "数据更新",
    applicant: "周八",
    department: "气象事业部",
    version: "v1.0.0",
    reviewTime: "2026-03-17 14:35:09",
    approveStatus: "审批中",
  },
  {
    id: "7",
    applyNo: "DATA-APPLY-202603007",
    resourceCode: "RES-007",
    resourceName: "交通流量数据",
    applyType: "数据查询",
    applicant: "吴九",
    department: "交通事业部",
    version: "v1.0.0",
    reviewTime: "2026-03-18 16:30:37",
    approveStatus: "已返回",
  },
  {
    id: "8",
    applyNo: "DATA-APPLY-202603008",
    resourceCode: "RES-008",
    resourceName: "企业征信数据",
    applyType: "数据导出",
    applicant: "郑十",
    department: "风控部",
    version: "v1.0.0",
    reviewTime: "2026-03-19 16:45:00",
    approveStatus: "已通过",
  },
  {
    id: "9",
    applyNo: "DATA-APPLY-202603009",
    resourceCode: "RES-009",
    resourceName: "能源消耗数据",
    applyType: "数据更新",
    applicant: "冯一",
    department: "能源管理部",
    version: "v1.0.0",
    reviewTime: "2026-03-15 16:20:00",
    approveStatus: "",
  },
  {
    id: "10",
    applyNo: "DATA-APPLY-202603010",
    resourceCode: "RES-010",
    resourceName: "医疗影像数据",
    applyType: "数据查询",
    applicant: "陈二",
    department: "医疗事业部",
    version: "v1.0.0",
    reviewTime: "2026-03-14 10:15:00",
    approveStatus: "已返回",
  },
  {
    id: "11",
    applyNo: "DATA-APPLY-202603011",
    resourceCode: "RES-011",
    resourceName: "政务公开数据",
    applyType: "数据导出",
    applicant: "林三",
    department: "政务事业部",
    version: "v2.1.0",
    reviewTime: "2026-03-13 10:15:00",
    approveStatus: "",
  },
  {
    id: "12",
    applyNo: "DATA-APPLY-202603012",
    resourceCode: "RES-012",
    resourceName: "用户画像数据",
    applyType: "数据更新",
    applicant: "黄四",
    department: "市场部",
    version: "v1.2.0",
    reviewTime: "2026-03-12 09:30:00",
    approveStatus: "审批中",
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
  { label: "研发部", value: "研发部" },
  { label: "运营部", value: "运营部" },
  { label: "供应链部", value: "供应链部" },
  { label: "运维部", value: "运维部" },
  { label: "气象事业部", value: "气象事业部" },
  { label: "交通事业部", value: "交通事业部" },
  { label: "风控部", value: "风控部" },
  { label: "能源管理部", value: "能源管理部" },
  { label: "医疗事业部", value: "医疗事业部" },
  { label: "政务事业部", value: "政务事业部" },
  { label: "市场部", value: "市场部" },
]);

const resourceOptions = ref([
  { label: "全部资源", value: "" },
  { label: "用户行为数据", value: "RES-001" },
  { label: "订单交易明细", value: "RES-002" },
  { label: "产品库存数据", value: "RES-003" },
  { label: "设备运行日志", value: "RES-004" },
  { label: "地理信息数据", value: "RES-005" },
  { label: "气象监测数据", value: "RES-006" },
  { label: "交通流量数据", value: "RES-007" },
  { label: "企业征信数据", value: "RES-008" },
  { label: "能源消耗数据", value: "RES-009" },
  { label: "医疗影像数据", value: "RES-010" },
  { label: "政务公开数据", value: "RES-011" },
  { label: "用户画像数据", value: "RES-012" },
]);

const statusOptions = ref([
  { label: "全部状态", value: "" },
  { label: "待提交", value: "0" },
  { label: "审批中", value: "1" },
  { label: "已通过", value: "2" },
  { label: "已返回", value: "3" },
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
  
  // 申请单号筛选
  if (searchForm.applyNo) {
    list = list.filter((item) => item.applyNo.includes(searchForm.applyNo));
  }
  
  // 部门筛选
  if (searchForm.department) {
    list = list.filter((item) => item.department === searchForm.department);
  }
  
  // 数据资源筛选
  if (searchForm.resource) {
    list = list.filter((item) => item.resourceCode === searchForm.resource);
  }
  
  // 状态筛选
  if (searchForm.componentStatus) {
    const statusMap: Record<string, string> = {
      "0": "",
      "1": "审批中",
      "2": "已通过",
      "3": "已返回",
    };
    const targetStatus = statusMap[searchForm.componentStatus];
    list = list.filter((item) => item.approveStatus === targetStatus);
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
      <div class="page-title">📋 数据申请</div>

      <div class="filter-group">
        <el-input
          v-model="searchForm.applyNo"
          placeholder="申请单号"
          clearable
          style="width: 160px"
        />

        <el-select
          v-model="searchForm.department"
          placeholder="申请部门"
          clearable
          style="width: 140px"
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
          style="width: 160px"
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
          placeholder="审批状态"
          clearable
          style="width: 140px"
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
          placeholder="申请时间"
          clearable
          style="width: 160px"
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
          label="资源编码"
          width="120"
          show-overflow-tooltip
        />
        <el-table-column
          prop="resourceName"
          label="数据资源名称"
          min-width="150"
          show-overflow-tooltip
        />
        <el-table-column prop="applyType" label="申请类型" width="120" />
        <el-table-column prop="applicant" label="申请人" width="100" />
        <el-table-column prop="department" label="所属部门" width="120" />
        <el-table-column prop="version" label="版本号" width="100" />
        <el-table-column
          prop="reviewTime"
          label="申请时间"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column label="审批状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.approveStatus === '已通过'" type="success" size="small">
              {{ row.approveStatus }}
            </el-tag>
            <el-tag v-else-if="row.approveStatus === '审批中'" type="warning" size="small">
              {{ row.approveStatus }}
            </el-tag>
            <el-tag v-else-if="row.approveStatus === '已返回'" type="danger" size="small">
              {{ row.approveStatus }}
            </el-tag>
            <el-tag v-else type="info" size="small">
              待提交
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right" align="center">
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
  flex-wrap: wrap;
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

/* 分页 */
.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  padding: 12px 20px;
  border-top: 1px solid var(--default-border);
}
</style>