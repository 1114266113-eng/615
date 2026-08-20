<script lang="ts" setup>
import { ref, onMounted, onBeforeUnmount } from "vue";
import { Search, Download, QuestionFilled } from "@element-plus/icons-vue";
import * as echarts from "echarts";

// ========== 顶部筛选表单 ==========
const searchForm = ref({
  reportCycle: "",
  dataObjectType: "",
  qualityTab: "report",
  generateTime: "",
});

const cycleOptions = [
  { label: "近7天", value: "7d" },
  { label: "近30天", value: "30d" },
  { label: "本月", value: "month" },
];
const objectTypeOptions = [
  { label: "全部类型", value: "" },
  { label: "结构化数据", value: "struct" },
  { label: "非结构化数据", value: "unstruct" },
];

// ========== 统计卡片数据 ==========
const statCards = ref([
  { title: "数据质量评分", mainValue: "92.8", subValue: "+2.1分", color: "#00a896" },
  { title: "校验规则总数", mainValue: "156", subValue: "+12条", color: "#1890ff" },
  { title: "异常记录数", mainValue: "47", subValue: "-8条", color: "#fa8c16" },
  { title: "整改完成率", mainValue: "87%", subValue: "+5%", color: "#52c41a", hasBtn: true },
]);

// ========== 图表实例 ==========
let trendChart: echarts.ECharts | null = null;
let distributeChart: echarts.ECharts | null = null;
const trendChartRef = ref<HTMLElement>();
const distributeChartRef = ref<HTMLElement>();

// 质量趋势图
const initTrendChart = () => {
  if (!trendChartRef.value) return;
  trendChart = echarts.init(trendChartRef.value);
  const option = {
    grid: { left: 30, right: 20, top: 30, bottom: 30 },
    tooltip: { trigger: "axis" },
    legend: {
      data: ["质量评分"],
      right: 20,
      top: 0,
      textStyle: { fontSize: 12, color: "#666" },
    },
    xAxis: {
      type: "category",
      data: ["8/12", "8/13", "8/14", "8/15", "8/16", "8/17", "8/18"],
      axisLine: { lineStyle: { color: "#e5e7eb" } },
      axisLabel: { color: "#909399", fontSize: 11 },
    },
    yAxis: {
      type: "value",
      min: 60,
      max: 100,
      axisLine: { show: false },
      splitLine: { lineStyle: { color: "#f0f2f5" } },
      axisLabel: { color: "#909399", fontSize: 11 },
    },
    series: [
      {
        name: "质量评分",
        type: "line",
        smooth: true,
        symbol: "circle",
        symbolSize: 6,
        itemStyle: { color: "#1890ff" },
        lineStyle: { color: "#1890ff", width: 2 },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: "rgba(24, 144, 255, 0.25)" },
            { offset: 1, color: "rgba(24, 144, 255, 0.02)" },
          ]),
        },
        data: [78, 82, 79, 85, 88, 86, 92],
      },
    ],
  };
  trendChart.setOption(option);
};

// 规则命中分布图
const initDistributeChart = () => {
  if (!distributeChartRef.value) return;
  distributeChart = echarts.init(distributeChartRef.value);
  const option = {
    tooltip: { trigger: "item" },
    legend: {
      orient: "vertical",
      right: 20,
      top: "center",
      itemWidth: 10,
      itemHeight: 10,
      textStyle: { fontSize: 12, color: "#666" },
    },
    series: [
      {
        name: "规则命中分布",
        type: "pie",
        radius: ["50%", "75%"],
        center: ["35%", "50%"],
        avoidLabelOverlap: false,
        label: {
          show: true,
          position: "center",
          formatter: "规则命\n中分布",
          fontSize: 14,
          color: "#333",
          lineHeight: 20,
        },
        labelLine: { show: false },
        data: [
          { value: 42, name: "非空校验", itemStyle: { color: "#e74c3c" } },
          { value: 28, name: "格式校验", itemStyle: { color: "#1890ff" } },
          { value: 18, name: "值域校验", itemStyle: { color: "#f39c12" } },
          { value: 8, name: "唯一性校验", itemStyle: { color: "#2ecc71" } },
          { value: 4, name: "关联校验", itemStyle: { color: "#9b59b6" } },
        ],
      },
    ],
  };
  distributeChart.setOption(option);
};

// ========== 异常明细表格 ==========
interface ExceptionRow {
  id: number;
  dataTable: string;
  fieldName: string;
  exceptionType: string;
  exceptionValue: string;
  recordCount: number;
  riskLevel: "high" | "medium" | "low" | "fixed";
  handleStatus: string;
}

const tableData = ref<ExceptionRow[]>([
  {
    id: 1,
    dataTable: "user_info",
    fieldName: "phone",
    exceptionType: "格式异常",
    exceptionValue: "非11位数字",
    recordCount: 23,
    riskLevel: "high",
    handleStatus: "待处理",
  },
  {
    id: 2,
    dataTable: "order_detail",
    fieldName: "amount",
    exceptionType: "空值异常",
    exceptionValue: "字段为空",
    recordCount: 15,
    riskLevel: "high",
    handleStatus: "复核中",
  },
  {
    id: 3,
    dataTable: "product_info",
    fieldName: "price",
    exceptionType: "值域异常",
    exceptionValue: "超出合理范围",
    recordCount: 9,
    riskLevel: "medium",
    handleStatus: "处理中",
  },
  {
    id: 4,
    dataTable: "user_info",
    fieldName: "email",
    exceptionType: "格式异常",
    exceptionValue: "邮箱格式错误",
    recordCount: 6,
    riskLevel: "medium",
    handleStatus: "已复核",
  },
  {
    id: 5,
    dataTable: "inventory",
    fieldName: "stock",
    exceptionType: "空值异常",
    exceptionValue: "字段为空",
    recordCount: 4,
    riskLevel: "low",
    handleStatus: "已修复",
  },
]);

const currentPage = ref(1);
const total = ref(57);

// 风险等级配置
const riskConfig = {
  high: { type: "danger" as const, text: "高风险" },
  medium: { type: "warning" as const, text: "中风险" },
  low: { type: "info" as const, text: "低风险" },
  fixed: { type: "success" as const, text: "已修复" },
};

// ========== 右侧高风险列表 ==========
const highRiskList = ref([
  { name: "用户信息表(user_info)", count: "23条" },
  { name: "订单明细表(order_detail)", count: "15条" },
  { name: "产品信息表(product_info)", count: "9条" },
  { name: "库存表(inventory)", count: "7条" },
  { name: "交易记录表(transaction)", count: "6条" },
  { name: "客户反馈表(feedback)", count: "4条" },
  { name: "日志表(log_info)", count: "3条" },
  { name: "配置表(config)", count: "2条" },
]);

// 整改建议
const suggestList = ref([
  { title: "优先处理高风险异常数据", expand: true },
  { title: "建立字段格式校验规则", expand: false },
  { title: "完善空值默认值策略", expand: false },
  { title: "定期重跑质量评估任务", expand: false },
]);

// ========== 生命周期 ==========
onMounted(() => {
  initTrendChart();
  initDistributeChart();
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  trendChart?.dispose();
  distributeChart?.dispose();
});

const handleResize = () => {
  trendChart?.resize();
  distributeChart?.resize();
};
</script>

<template>
  <div class="quality-overview-page">
    <!-- 顶部筛选栏 -->
    <div class="filter-bar">
      <el-form :model="searchForm" inline class="filter-form">
        <el-form-item label="报告周期">
          <el-select v-model="searchForm.reportCycle" placeholder="请选择" clearable style="width: 180px">
            <el-option v-for="item in cycleOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>

        <el-form-item label="数据对象类型">
          <el-select v-model="searchForm.dataObjectType" placeholder="请选择" clearable style="width: 180px">
            <el-option v-for="item in objectTypeOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>

        <el-form-item label="质量报表">
          <el-radio-group v-model="searchForm.qualityTab">
            <el-radio-button label="report">质量报表</el-radio-button>
            <el-radio-button label="rule">质量规则</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="生成时间">
          <el-select v-model="searchForm.generateTime" placeholder="请选择" clearable style="width: 160px">
            <el-option label="近7天" value="7d" />
            <el-option label="近30天" value="30d" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button plain>生成报告</el-button>
        </el-form-item>
      </el-form>

      <div class="filter-btns">
        <el-button class="btn-outline">
          <el-icon><Download /></el-icon>
          导出PDF
        </el-button>
        <el-button type="primary" class="btn-primary-solid">
          <el-icon><Search /></el-icon>
          查询
        </el-button>
      </div>
    </div>

    <div class="main-content">
      <!-- 左侧主内容区 -->
      <div class="left-panel">
        <!-- 统计卡片行 -->
        <div class="stat-card-row">
          <div v-for="card in statCards" :key="card.title" class="stat-card">
            <div class="card-title">
              {{ card.title }}
              <el-icon class="help-icon"><QuestionFilled /></el-icon>
            </div>
            <div class="card-value">
              <span class="main-value">{{ card.mainValue }}</span>
              <span class="sub-value">{{ card.subValue }}</span>
            </div>
            <el-button v-if="card.hasBtn" type="primary" size="small" class="card-btn">查看详情</el-button>
          </div>
        </div>

        <!-- 图表行 -->
        <div class="chart-row">
          <div class="chart-card">
            <div class="chart-title">质量趋势</div>
            <div ref="trendChartRef" class="chart-box"></div>
          </div>
          <div class="chart-card">
            <div class="chart-title">规则命中分布</div>
            <div ref="distributeChartRef" class="chart-box"></div>
          </div>
        </div>

        <!-- 异常明细表格 -->
        <div class="table-card">
          <div class="table-title">异常明细报告</div>
          <el-table :data="tableData" border stripe style="width: 100%">
            <el-table-column prop="dataTable" label="数据表" width="140" />
            <el-table-column prop="fieldName" label="字段名称" width="110" />
            <el-table-column prop="exceptionType" label="异常类型" width="110" />
            <el-table-column prop="exceptionValue" label="异常详情" width="140" />
            <el-table-column prop="recordCount" label="记录数" width="80" align="center" />
            <el-table-column label="风险等级" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="riskConfig[row.riskLevel].type" effect="light">
                  {{ riskConfig[row.riskLevel].text }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="handleStatus" label="处理状态" width="100" align="center" />
            <el-table-column label="操作" width="100" align="center">
              <template #default="{ row }">
                <el-button type="primary" link size="small">处理</el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <div class="table-pagination">
            <el-pagination
              v-model:current-page="currentPage"
              :total="total"
              layout="prev, pager, next, jumper"
              :page-size="10"
              small
            />
          </div>
        </div>
      </div>

      <!-- 右侧边栏 -->
      <div class="right-panel">
        <!-- 高风险异常 -->
        <div class="side-card">
          <div class="side-card-header">
            <span class="side-title">🔴 高风险异常表</span>
          </div>
          <div class="side-sub-title">需要优先处理</div>
          <div class="risk-list">
            <div v-for="(item, idx) in highRiskList" :key="idx" class="risk-item">
              <span class="risk-index">{{ idx + 1 }}</span>
              <span class="risk-name">{{ item.name }}</span>
              <span class="risk-count">{{ item.count }}</span>
            </div>
          </div>
        </div>

        <!-- 整改建议 -->
        <div class="side-card">
          <div class="side-card-header">
            <span class="side-title">💡 整改建议</span>
          </div>
          <div class="suggest-list">
            <div v-for="(item, idx) in suggestList" :key="idx" class="suggest-item">
              <span class="dot"></span>
              <span class="suggest-text">{{ item.title }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.quality-overview-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow-y: auto;
  background: var(--default-bg-color);
}

/* 顶部筛选 */
.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 18px;
  background: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  border: 1px solid var(--default-border);
  margin-bottom: 16px;
}
.filter-form :deep(.el-form-item) {
  margin-bottom: 0;
}
.filter-btns {
  display: flex;
  gap: 10px;
}
.btn-outline {
  border-color: var(--theme-color);
  color: var(--theme-color);
}
.btn-primary-solid {
  background: var(--theme-color);
  border-color: var(--theme-color);
}

/* 主内容布局 */
.main-content {
  display: flex;
  gap: 16px;
}
.left-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.right-panel {
  width: 320px;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 统计卡片 */
.stat-card-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}
.stat-card {
  background: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  padding: 18px 20px;
  border: 1px solid var(--default-border);
  position: relative;
}
.card-title {
  font-size: 14px;
  color: var(--art-gray-600);
  margin-bottom: 12px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.help-icon {
  color: var(--art-gray-500);
  font-size: 14px;
  cursor: pointer;
}
.card-value {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.main-value {
  font-size: 32px;
  font-weight: 600;
  color: var(--art-gray-900);
}
.sub-value {
  font-size: 16px;
  font-weight: 500;
  color: var(--theme-color);
}
.card-btn {
  position: absolute;
  right: 20px;
  bottom: 18px;
}

/* 图表卡片 */
.chart-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.chart-card {
  background: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  border: 1px solid var(--default-border);
  padding: 14px 18px;
}
.chart-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--art-gray-900);
  margin-bottom: 10px;
}
.chart-box {
  width: 100%;
  height: 220px;
}

/* 表格卡片 */
.table-card {
  background: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  border: 1px solid var(--default-border);
  padding: 14px 18px;
}
.table-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--art-gray-900);
  margin-bottom: 12px;
}
.table-pagination {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  padding-top: 12px;
}

/* 右侧边栏卡片 */
.side-card {
  background: var(--default-box-color);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  border: 1px solid var(--default-border);
  padding: 14px 16px;
}
.side-card-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
}
.side-title {
  font-size: 15px;
  font-weight: 500;
  color: var(--art-gray-900);
}
.side-sub-title {
  font-size: 13px;
  color: var(--art-gray-500);
  margin-bottom: 12px;
  padding-left: 4px;
}

/* 风险列表 */
.risk-list {
  max-height: 320px;
  overflow-y: auto;
}
.risk-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 4px;
  font-size: 13px;
  color: var(--art-gray-600);
  border-bottom: 1px solid var(--default-border);
}
.risk-item:last-child {
  border-bottom: none;
}
.risk-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: var(--theme-color);
  color: #fff;
  font-size: 11px;
  font-weight: 500;
}
.risk-name {
  flex: 1;
}
.risk-count {
  color: var(--theme-color);
  font-weight: 500;
  font-size: 12px;
}

/* 建议列表 */
.suggest-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.suggest-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: var(--art-gray-900);
  padding: 6px 4px;
}
.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--theme-color);
}
.suggest-text {
  flex: 1;
}
</style>