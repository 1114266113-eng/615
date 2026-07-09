import { ref, nextTick } from "vue";
import * as echarts from "echarts";
import { getHomePageData } from "@/api/rescatalog/homepage";
import type {
  BusinessSystemCompare,
  HomeStat,
  HomeTableRow,
  HomePageDataResponse
} from "./type";

/** 顶部 4 个统计卡（初始为空，接口返回后回填） */
const stats = ref<HomeStat[]>([
  { label: "来源业务系统数量", value: 0, unit: "个" },
  { label: "总数据条数", value: 0, unit: "条" },
  { label: "总文件数量", value: 0, unit: "个" },
  { label: "总文件大小", value: "0 GB", unit: "" }
]);

/** 业务系统数据来源对比（柱状图，初始为空） */
const compareData = ref<BusinessSystemCompare[]>([]);

/** 业务系统最近采集情况（表格，初始为空） */
const tableData = ref<HomeTableRow[]>([]);

const chartRef = ref<HTMLDivElement | null>(null);
let chartInstance: echarts.ECharts | null = null;

/** 渲染/更新图表：首次调用时初始化，已存在实例则 setOption 增量更新 */
const renderChart = () => {
  if (!chartRef.value) return;
  if (!chartInstance) {
    chartInstance = echarts.init(chartRef.value);
  }
  const categories = compareData.value.map((d) => d.name);
  const subCategories = compareData.value.map((d) => d.subName || "—");
  const dataCounts = compareData.value.map((d) => d.dataCount);
  const fileCounts = compareData.value.map((d) => d.fileCount);
  const fileSizes = compareData.value.map((d) => d.fileSize);

  /** 把大数自动转 K/M/B，提升左 Y 轴可读性 */
  const formatCount = (v: number) => {
    if (v == null) return ""
    const n = Number(v)
    const abs = Math.abs(n)
    if (abs >= 1e9) return (n / 1e9).toFixed(2).replace(/\.?0+$/, "") + "B"
    if (abs >= 1e6) return (n / 1e6).toFixed(2).replace(/\.?0+$/, "") + "M"
    if (abs >= 1e3) return (n / 1e3).toFixed(2).replace(/\.?0+$/, "") + "K"
    return String(n)
  }

  chartInstance.setOption({
    grid: { left: 60, right: 80, top: 80, bottom: 60, containLabel: true },
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow" },
      valueFormatter: (v: any) => {
        if (v == null) return "-"
        return Number(v).toLocaleString()
      }
    },
    legend: { data: ["数据条数", "文件数量", "文件大小"], top: 0, right: 20 },
    xAxis: [
      {
        type: "category",
        data: categories,
        position: "top",
        axisTick: { show: false },
        axisLine: { show: false }
      },
      {
        type: "category",
        data: subCategories,
        position: "bottom",
        axisTick: { show: false },
        axisLine: { show: false }
      }
    ],
    yAxis: [
      {
        // 对数刻度：网格线只在 1/10/100/1K/10K/100K/1M/10M 这些 10 的整数次幂出现
        // 小数据可占据约一半高度，避免被大数压扁
        type: "log",
        logBase: 10,
        min: 1,
        name: "条",
        position: "left",
        splitLine: { lineStyle: { type: "dashed" } },
        axisLabel: { formatter: (v: number) => formatCount(v) }
      },
      {
        type: "value",
        name: "GB",
        position: "right",
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: "数据条数",
        type: "bar",
        data: dataCounts,
        yAxisIndex: 0,
        itemStyle: { color: "#e6a23c", borderRadius: [2, 2, 0, 0] },
        barWidth: 12,
        // 即使 value=0 也能露出 4px，避免被压扁看不见
        barMinHeight: 4
      },
      {
        name: "文件数量",
        type: "bar",
        data: fileCounts,
        yAxisIndex: 0,
        itemStyle: { color: "#409eff", borderRadius: [2, 2, 0, 0] },
        barWidth: 12,
        barMinHeight: 4
      },
      {
        name: "文件大小",
        type: "bar",
        data: fileSizes,
        yAxisIndex: 1,
        itemStyle: { color: "#67c23a", borderRadius: [2, 2, 0, 0] },
        barWidth: 12,
        barMinHeight: 4
      }
    ]
  });
};

/**
 * 拉取首页数据并回填 stats / compareData / tableData，
 * 完成后在 nextTick 触发图表重绘
 */
const loadHomePageData = async () => {
  try {
    const res = (await getHomePageData()) as HomePageDataResponse | null | undefined;
    if (!res) return;

    // 1. 顶部统计卡
    if (res.statistics) {
      const s = res.statistics;
      stats.value = [
        { label: "来源业务系统数量", value: s.totalBusinessSystemCount, unit: "个" },
        { label: "总数据条数", value: s.totalDataCount, unit: "条" },
        { label: "总文件数量", value: s.totalFileCount, unit: "个" },
        { label: "总文件大小", value: s.totalFileSizeFormatted, unit: "" }
      ];
    }

    // 2. 图表数据
    if (Array.isArray(res.chartData)) {
      compareData.value = res.chartData.map((d) => ({
        name: d.businessSystemName,
        subName: "—",
        dataCount: d.dataCount,
        fileCount: d.fileCount,
        fileSize: d.fileSizeGB
      }));
    }

    // 3. 表格数据
    if (Array.isArray(res.tableData)) {
      tableData.value = res.tableData.map((d) => ({
        businessSystemName: d.businessSystemName,
        dataCount: d.dataCount,
        fileCount: d.fileCount,
        fileSize: d.fileSizeGB,
        lastCollectTime: d.operateTime,
        operator: d.operator
      }));
    }

    // 4. 数据回填后再渲染图表
    nextTick(() => renderChart());
  } catch (err) {
    console.error("[homepage] loadHomePageData error:", err);
  }
};

const handleResize = () => chartInstance?.resize();

const handleViewDetail = (row: HomeTableRow) => {
  // 跳转到对应业务系统的详情（占位）
  console.log("查看详情:", row.businessSystemName);
};

const unLoad = () => {
  window.removeEventListener("resize", handleResize);
  chartInstance?.dispose();
  chartInstance = null;
};

export {
  stats,
  chartRef,
  tableData,
  compareData,
  unLoad,
  renderChart,
  loadHomePageData,
  handleResize,
  handleViewDetail
};
