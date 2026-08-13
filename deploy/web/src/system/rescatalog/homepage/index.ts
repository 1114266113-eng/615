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

const barChartRef = ref<HTMLDivElement | null>(null);
const pieChartRef = ref<HTMLDivElement | null>(null);
let barChartInstance: echarts.ECharts | null = null;
let pieChartInstance: echarts.ECharts | null = null;

/** 轮播当前起始索引 */
const currentSlide = ref(0);

/** 当前可见的 3 条数据 */
const visibleCards = ref<HomeTableRow[]>([]);

const updateVisibleCards = () => {
  const start = currentSlide.value;
  visibleCards.value = tableData.value.slice(start, start + 3);
};

const slideLeft = () => {
  if (currentSlide.value > 0) {
    currentSlide.value--;
    updateVisibleCards();
  }
};

const slideRight = () => {
  if (currentSlide.value + 3 < tableData.value.length) {
    currentSlide.value++;
    updateVisibleCards();
  }
};

/** 渲染/更新柱状图 */
const renderBarChart = () => {
  if (!barChartRef.value) return;
  if (!barChartInstance) {
    barChartInstance = echarts.init(barChartRef.value);
  }
  const categories = compareData.value.map((d) => d.name);
  const dataCounts = compareData.value.map((d) => d.dataCount);
  const fileCounts = compareData.value.map((d) => d.fileCount);
  const fileSizes = compareData.value.map((d) => d.fileSize);

  const formatCount = (v: number) => {
    if (v == null) return "";
    const n = Number(v);
    const abs = Math.abs(n);
    if (abs >= 1e9) return (n / 1e9).toFixed(2).replace(/\.?0+$/, "") + "B";
    if (abs >= 1e6) return (n / 1e6).toFixed(2).replace(/\.?0+$/, "") + "M";
    if (abs >= 1e3) return (n / 1e3).toFixed(2).replace(/\.?0+$/, "") + "K";
    return String(n);
  };

  barChartInstance.setOption({
    grid: { left: 50, right: 20, top: 30, bottom: 30, containLabel: true },
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow" },
      backgroundColor: "rgba(0,20,40,0.85)",
      borderColor: "rgba(0,212,255,0.3)",
      textStyle: { color: "#fff", fontSize: 12 },
      valueFormatter: (v: any) => {
        if (v == null) return "-";
        return Number(v).toLocaleString();
      }
    },
    legend: {
      data: ["数据条数", "文件数量", "文件大小"],
      top: 0,
      right: 100,
      textStyle: { color: "rgba(255,255,255,0.7)", fontSize: 11 },
      itemWidth: 12,
      itemHeight: 8
    },
    xAxis: {
      type: "category",
      data: categories,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: "rgba(255,255,255,0.15)" } },
      axisLabel: {
        color: "rgba(255,255,255,0.6)",
        fontSize: 10,
        interval: 0,
        rotate: categories.length > 10 ? 30 : 0
      }
    },
    yAxis: [
      {
        type: "log",
        logBase: 10,
        min: 1,
        name: "条",
        nameTextStyle: { color: "rgba(255,255,255,0.5)", fontSize: 10 },
        position: "left",
        splitLine: { lineStyle: { type: "dashed", color: "rgba(255,255,255,0.08)" } },
        axisLabel: { color: "rgba(255,255,255,0.5)", fontSize: 10, formatter: (v: number) => formatCount(v) }
      },
      {
        type: "value",
        name: "GB",
        nameTextStyle: { color: "rgba(255,255,255,0.5)", fontSize: 10 },
        position: "right",
        splitLine: { show: false },
        axisLabel: { color: "rgba(255,255,255,0.5)", fontSize: 10 }
      }
    ],
    series: [
      {
        name: "数据条数",
        type: "bar",
        data: dataCounts,
        yAxisIndex: 0,
        itemStyle: { color: "#3cb9fb", borderRadius: [2, 2, 0, 0] },
        barWidth: 10,
        barMinHeight: 4
      },
      {
        name: "文件数量",
        type: "bar",
        data: fileCounts,
        yAxisIndex: 0,
        itemStyle: { color: "#71f4fc", borderRadius: [2, 2, 0, 0] },
        barWidth: 10,
        barMinHeight: 4
      },
      {
        name: "文件大小",
        type: "bar",
        data: fileSizes,
        yAxisIndex: 1,
        itemStyle: { color: "#a1fbc1", borderRadius: [2, 2, 0, 0] },
        barWidth: 10,
        barMinHeight: 4
      }
    ]
  });
};

/** 渲染/更新圆环图 */
const renderPieChart = () => {
  if (!pieChartRef.value) return;
  if (!pieChartInstance) {
    pieChartInstance = echarts.init(pieChartRef.value);
  }

  const pieColors = ["#3cb9fb", "#71f4fc", "#a1fbc1"];
  const pieData = compareData.value.map((d, i) => ({
    name: d.name,
    value: 1,
    dataCount: d.dataCount,
    fileCount: d.fileCount,
    fileSize: d.fileSize,
    itemStyle: { color: pieColors[i % pieColors.length] }
  }));

  pieChartInstance.setOption({
    tooltip: {
      trigger: "item",
      backgroundColor: "rgba(0,20,40,0.9)",
      borderColor: "rgba(0,212,255,0.4)",
      textStyle: { color: "#fff", fontSize: 12 },
      formatter: (params: any) => {
        const d = params.data;
        return `<div style="font-weight:600;margin-bottom:6px;color:#00d4ff">${d.name}</div><div>数据条数：${Number(d.dataCount).toLocaleString()}</div><div>文件数量：${Number(d.fileCount).toLocaleString()} 个</div><div>文件大小：${d.fileSize} GB</div>`;
      }
    },
    legend: {
      orient: "vertical",
      right: 10,
      top: "center",
      textStyle: { color: "rgba(255,255,255,0.7)", fontSize: 11 },
      itemWidth: 10,
      itemHeight: 10,
      formatter: (name: string) => {
        const item = compareData.value.find((d) => d.name === name);
        if (!item) return name;
        return `${name}`;
      }
    },
    series: [
      {
        type: "pie",
        radius: ["40%", "70%"],
        center: ["35%", "50%"],
        avoidLabelOverlap: false,
        itemStyle: {
          borderColor: "rgba(0,0,0,0.3)",
          borderWidth: 2
        },
        label: { show: false },
        emphasis: {
          label: { show: false },
          itemStyle: {
            shadowBlur: 10,
            shadowOffsetX: 0,
            shadowColor: "rgba(0,212,255,0.5)"
          }
        },
        data: pieData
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
        businessSystemCode: d.businessSystemCode,
        dataCount: d.dataCount,
        fileCount: d.fileCount,
        fileSize: d.fileSizeGB,
        lastCollectTime: d.operateTime,
        operator: d.operator
      }));
    }

    // 4. 数据回填后再渲染图表和轮播
    nextTick(() => {
      renderBarChart();
      renderPieChart();
      updateVisibleCards();
    });
  } catch (err) {
    console.error("[homepage] loadHomePageData error:", err);
  }
};

const handleResize = () => {
  barChartInstance?.resize();
  pieChartInstance?.resize();
};

const handleViewDetail = (row: HomeTableRow) => {
  console.log("查看详情:", row.businessSystemName);
};

const unLoad = () => {
  window.removeEventListener("resize", handleResize);
  barChartInstance?.dispose();
  pieChartInstance?.dispose();
  barChartInstance = null;
  pieChartInstance = null;
};

export {
  stats,
  barChartRef,
  pieChartRef,
  tableData,
  compareData,
  currentSlide,
  visibleCards,
  unLoad,
  renderBarChart,
  renderPieChart,
  loadHomePageData,
  handleResize,
  handleViewDetail,
  slideLeft,
  slideRight,
  updateVisibleCards
};
