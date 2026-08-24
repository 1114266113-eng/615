<script lang="ts" setup>
import { ref, reactive, onMounted, onBeforeUnmount } from "vue";
import {
  Plus,
  Search,
  ArrowDown,
  ArrowUp,
  ArrowRight,
} from "@element-plus/icons-vue";
import * as echarts from "echarts";

// ========== 左侧分类数据 ==========
const activeCategory = ref("4");
const categoryList = ref([
  { id: "1", name: "医疗类" },
  { id: "2", name: "气象类" },
  { id: "3", name: "政务类" },
  { id: "4", name: "企业资源类" },
]);
const searchKeyword = ref("");

// ========== 顶部筛选表单 ==========
const searchForm = reactive({
  status: "",
  dataObjectType: "",
  businessDomain: "",
  updateTime: "",
  keyword: "",
});

const objectTypeOptions = [
  { label: "全部类型", value: "" },
  { label: "数据表", value: "table" },
  { label: "字段", value: "field" },
  { label: "接口", value: "api" },
];

// ========== 血缘图谱 ==========
const chartRef = ref<HTMLElement>();
let chartInstance: echarts.ECharts | null = null;

const initLineageChart = () => {
  if (!chartRef.value) return;
  chartInstance = echarts.init(chartRef.value);

  const option = {
    tooltip: {
      trigger: "item",
      formatter: "{b}",
    },
    series: [
      {
        type: "graph",
        layout: "force",
        roam: true,
        draggable: true,
        focusNodeAdjacency: true,
        // 节点图形：圆角矩形（胶囊样式，匹配截图）
        symbol: "roundRect",
        symbolSize: [80, 42],
        label: {
          show: true,
          position: "inside",
          fontSize: 13,
          color: "#007a8a",
          fontWeight: 500,
        },
        edgeSymbol: ["none", "arrow"],
        edgeSymbolSize: [0, 10],
        lineStyle: {
          color: "#1890ff",
          width: 2,
          curveness: 0.2,
          opacity: 0.8,
        },
        itemStyle: {
          color: "#ffffff",
          borderColor: "#1890ff",
          borderWidth: 2,
        },
        force: {
          repulsion: 450,
          edgeLength: 140,
          gravity: 0.08,
          layoutAnimation: true,
        },
        // 节点数据：每个节点分配唯一 id，name 仅用于显示
        data: [
          // 中心节点
          {
            id: "center",
            name: "拍摄",
            symbolSize: [90, 50],
            itemStyle: { borderWidth: 3, borderColor: "#007a8a" },
            label: { fontSize: 15, fontWeight: 600 },
          },

          // 上游左侧节点
          { id: "up_table_1", name: "数据表" },
          { id: "up_table_2", name: "数据表" },
          { id: "up_datasource", name: "数据源" },
          { id: "up_field_1", name: "字段" },
          { id: "up_table_3", name: "数据表" },
          { id: "up_api_1", name: "接口" },
          { id: "up_api_2", name: "接口" },
          { id: "up_app", name: "应用系统" },
          { id: "up_field_2", name: "字段" },

          // 下游右侧节点
          { id: "down_reset", name: "重置" },
          { id: "down_field_1", name: "字段" },
          { id: "down_sync", name: "同移" },
          { id: "down_task_1", name: "任务" },
          { id: "down_upstream", name: "上游" },
          { id: "down_api", name: "接口" },
          { id: "down_task_2", name: "任务" },
          { id: "down_task_3", name: "任务" },
          { id: "down_time", name: "时间" },
        ],
        // 连线：全部使用 id 关联，彻底避免重名匹配错误
        links: [
          // 上游链路
          { source: "up_table_1", target: "up_table_2" },
          { source: "up_table_2", target: "up_datasource" },
          { source: "up_datasource", target: "center" },

          { source: "up_table_3", target: "up_field_1" },
          { source: "up_field_1", target: "center" },

          { source: "up_api_1", target: "up_api_2" },
          { source: "up_api_2", target: "center" },

          { source: "up_app", target: "up_field_2" },
          { source: "up_field_2", target: "center" },

          // 下游链路
          { source: "center", target: "down_reset" },
          { source: "center", target: "down_field_1" },
          { source: "down_field_1", target: "down_sync" },

          { source: "center", target: "down_task_1" },
          { source: "down_task_1", target: "down_upstream" },

          { source: "center", target: "down_api" },
          { source: "down_task_2", target: "down_api" },

          { source: "center", target: "down_task_3" },
          { source: "center", target: "down_time" },
        ],
      },
    ],
  };

  chartInstance.setOption(option);
};

// ========== 右侧详情面板 ==========
const detailCheckList = ref([
  { label: "字段级别血缘", checked: false },
  { label: "字段级别血缘", checked: false },
  { label: "影响范围", checked: false },
  { label: "上游来源", checked: false },
  { label: "上游来源", checked: false },
  { label: "下游消费方", checked: false },
  { label: "下游消费方", checked: false },
  { label: "最近更新时间", checked: false },
]);

const lineageTypeList = ref([
  { name: "直接血缘", expand: false },
  { name: "间接血缘", expand: false },
  { name: "字段血缘", expand: false },
  { name: "字段映射", expand: false },
  { name: "任务依赖", expand: false },
]);

// ========== 底部状态栏 ==========
const statusStat = ref([
  { label: "已同步", count: 3, active: true },
  { label: "限变", count: 6, active: false },
]);
const totalCount = ref(25);
const currentPage = ref(1);

// ========== 方法 ==========
const handleQuery = () => {
  console.log("查询血缘关系:", searchForm);
};
const handleReset = () => {
  Object.assign(searchForm, {
    status: "",
    dataObjectType: "",
    businessDomain: "",
    updateTime: "",
    keyword: "",
  });
};

const handleExpandAll = () => {
  console.log("全部展开");
};
const handleCollapseAll = () => {
  console.log("全部折叠");
};

// ========== 生命周期 ==========
onMounted(() => {
  initLineageChart();
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  chartInstance?.dispose();
});

const handleResize = () => {
  chartInstance?.resize();
};
</script>

<template>
  <div class="lineage-page">
    <!-- 左侧分类栏 -->
    <aside class="left-sidebar">
      <div class="sidebar-header">
        <el-button type="primary" class="btn-add">
          <el-icon><Plus /></el-icon>
          新增分类
        </el-button>
        <div class="header-btns">
          <el-button size="small" @click="handleExpandAll">
            <el-icon><ArrowDown /></el-icon>
            全部展开
          </el-button>
          <el-button size="small" @click="handleCollapseAll">
            <el-icon><ArrowUp /></el-icon>
            全部折叠
          </el-button>
        </div>
      </div>

      <el-input
        v-model="searchKeyword"
        placeholder="元数据血缘分析"
        clearable
        class="search-input"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
      </el-input>

      <div class="category-list">
        <div
          v-for="item in categoryList"
          :key="item.id"
          class="category-item"
          :class="{ active: activeCategory === item.id }"
          @click="activeCategory = item.id"
        >
          {{ item.name }}
        </div>
      </div>
    </aside>

    <!-- 中间主内容 -->
    <main class="main-content">
      <!-- 顶部筛选 -->
      <div class="filter-bar">
        <el-form :model="searchForm" inline>
          <el-form-item label="状态">
            <el-select
              v-model="searchForm.dataObjectType"
              placeholder="数据对象类型"
              clearable
              style="width: 180px"
            >
              <el-option
                v-for="opt in objectTypeOptions"
                :key="opt.value"
                :label="opt.label"
                :value="opt.value"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="业务域">
            <el-input
              v-model="searchForm.updateTime"
              placeholder="更新时间范围"
              clearable
              style="width: 200px"
            />
          </el-form-item>

          <el-form-item label="关键字搜索">
            <el-input
              v-model="searchForm.keyword"
              placeholder="请输入关键字"
              clearable
              style="width: 180px"
            />
          </el-form-item>

          <el-form-item style="margin-left: auto">
            <el-button @click="handleReset">查询</el-button>
            <el-button type="primary" @click="handleQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 血缘图谱画布 -->
      <div class="chart-container">
        <div ref="chartRef" class="lineage-chart"></div>

        <!-- 底部状态栏 -->
        <div class="bottom-status">
          <!-- <div class="status-items">
            <div
              v-for="(item, idx) in statusStat"
              :key="idx"
              class="status-item"
              :class="{ active: item.active }"
            >
              <span class="dot"></span>
              <span>{{ item.label }}</span>
              <span class="count">{{ item.count }}</span>
            </div>
            <div class="status-item">
              <span class="count">{{ totalCount }}</span>
              <el-icon><ArrowRight /></el-icon>
            </div>
          </div> -->
          <div class="pagination-info">
            <span>前往</span>
            <el-input size="small" style="width: 60px" placeholder="1"/>
            <span>任务</span>
            <span>第</span>
            <span class="page-num">{{ currentPage }}</span>
            <span>页</span>
          </div>
        </div>
      </div>
    </main>

    <!-- 右侧详情面板 -->
    <aside class="right-panel">
      <div class="panel-section">
        <div class="panel-title">血缘详情</div>
        <div class="check-list">
          <div
            v-for="(item, idx) in detailCheckList"
            :key="idx"
            class="check-item"
          >
            <el-checkbox v-model="item.checked" />
            <span>{{ item.label }}</span>
          </div>
        </div>
      </div>

      <div class="panel-section">
        <div class="lineage-type-list">
          <div
            v-for="(item, idx) in lineageTypeList"
            :key="idx"
            class="lineage-type-item"
          >
            <span>{{ item.name }}</span>
            <el-icon class="arrow-icon">
              <component :is="item.expand ? ArrowUp : ArrowDown" />
            </el-icon>
          </div>
        </div>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.lineage-page {
  display: flex;
  height: calc(100vh - 119px);
  background: var(--default-bg-color);
  box-sizing: border-box;
  overflow: hidden;
}

/* ========== 左侧边栏 ========== */
.left-sidebar {
  width: 280px;
  background: var(--default-box-color);
  border-right: 1px solid var(--default-border);
  display: flex;
  flex-direction: column;
  padding: 16px;
  box-sizing: border-box;
}

.sidebar-header {
  margin-bottom: 14px;
}
.btn-add {
  width: 100%;
  margin-bottom: 10px;
  background: var(--theme-color);
  border-color: var(--theme-color);
}
.header-btns {
  display: flex;
  gap: 8px;
}
.header-btns .el-button {
  flex: 1;
}

.search-input {
  margin-bottom: 16px;
}

.category-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.category-item {
  padding: 10px 12px;
  font-size: 15px;
  color: var(--art-gray-800);
  cursor: pointer;
  border-radius: 4px;
  transition: all 0.2s;
}
.category-item:hover {
  background: var(--art-hover-color);
  color: var(--theme-color);
}
.category-item.active {
  color: var(--theme-color);
  font-weight: 500;
  background: color-mix(in srgb, var(--theme-color) 10%, transparent);
  border-left: 3px solid var(--theme-color);
}

/* ========== 中间主内容 ========== */
.main-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 16px;
  box-sizing: border-box;
  gap: 12px;
  overflow: hidden;
}

.filter-bar {
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  padding: 12px 16px;
}
.filter-bar :deep(.el-form-item) {
  margin-bottom: 0;
}

.chart-container {
  flex: 1;
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.lineage-chart {
  flex: 1;
  width: 100%;
}

.bottom-status {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 20px;
  border-top: 1px solid var(--default-border);
  background: var(--default-bg-color);
}
.status-items {
  display: flex;
  align-items: center;
  gap: 18px;
}
.status-item {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  color: var(--art-gray-600);
  cursor: pointer;
}
.status-item.active {
  color: var(--theme-color);
  font-weight: 500;
}
.status-item .dot {
  width: 12px;
  height: 12px;
  border-radius: 4px;
  background: var(--theme-color);
}
.status-item .count {
  font-weight: 600;
  color: var(--art-gray-900);
}
.pagination-info {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--art-gray-600);
}
.page-num {
  font-weight: 600;
  color: var(--theme-color);
}

/* ========== 右侧详情面板 ========== */
.right-panel {
  width: 300px;
  background: var(--default-box-color);
  border-left: 1px solid var(--default-border);
  display: flex;
  flex-direction: column;
  box-sizing: border-box;
}

.panel-section {
  padding: 16px;
  border-bottom: 1px solid var(--default-border);
}
.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--art-gray-900);
  margin-bottom: 14px;
}

.check-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.check-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--art-gray-600);
}

.lineage-type-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.lineage-type-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 10px;
  font-size: 14px;
  color: var(--art-gray-900);
  cursor: pointer;
  border-radius: 4px;
  transition: background 0.2s;
}
.lineage-type-item:hover {
  background: var(--art-hover-color);
}
.arrow-icon {
  color: var(--art-gray-500);
  font-size: 12px;
}
</style>