import { computed, nextTick, ref, watch } from "vue";
import * as echarts from "echarts";
import { useSettingStore } from "@/store/modules/setting";

const settingStore = useSettingStore();
const { isDark } = storeToRefs(settingStore);

const assetDistribution = [
  { name: "基础构件", value: 782, color: "#3b82f6" },
  { name: "业务构件", value: 516, color: "#21b6a8" },
  { name: "服务构件", value: 468, color: "#f4b740" },
  { name: "数据构件", value: 380, color: "#8b7cf6" },
];

const assetTotal = assetDistribution.reduce((total, item) => total + item.value, 0);

const stats = ref([
  { label: "构件资产总览", value: String(assetTotal), suffix: "项", icon: "layers", clickType: "overview" },
  { label: "标准规范文档", value: "36", suffix: "份", icon: "book" },
  { label: "项目台账总数", value: "89", suffix: "个", icon: "project" },
  { label: "需求与设计文档", value: "56", suffix: "份", icon: "file" },
]);

const serviceCards = [
  { title: "构件资产库", description: "沉淀可复用构件，统一管理资产生命周期", count: "2,146", unit: "资产", icon: "layers", color: "blue" },
  { title: "标准规范库", description: "汇聚企业标准，支撑研发流程规范化", count: "36", unit: "规范", icon: "book", color: "teal" },
  { title: "项目管理中心", description: "项目全周期跟踪，掌握交付与产出进展", count: "89", unit: "项目", icon: "project", color: "purple" },
  { title: "文档检索中心", description: "快速查找需求、设计及交付相关文档", count: "2,417", unit: "文档", icon: "file", color: "orange" },
];

const assetChanges = [
  { time: "2026-08-19 10:24", project: "智慧园区管理平台", asset: "统一认证组件", type: "新增", operator: "李明", status: "已完成" },
  { time: "2026-08-18 16:40", project: "企业数据中台", asset: "数据交换服务", type: "版本升级", operator: "王芳", status: "已完成" },
  { time: "2026-08-18 09:15", project: "移动办公平台", asset: "消息通知组件", type: "配置变更", operator: "赵磊", status: "处理中" },
  { time: "2026-08-17 14:32", project: "客户服务系统", asset: "工单流程组件", type: "新增", operator: "陈晨", status: "已完成" },
];

const riskRows = [
  { level: "高", project: "智慧园区管理平台", message: "核心接口文档缺失", status: "待处理" },
  { level: "中", project: "企业数据中台", message: "数据标准待补充", status: "处理中" },
  { level: "中", project: "移动办公平台", message: "设计文档版本不一致", status: "待处理" },
  { level: "低", project: "客户服务系统", message: "组件说明更新提醒", status: "已完成" },
];

const barChartRef = ref<HTMLDivElement | null>(null);
const assetPieRef = ref<HTMLDivElement | null>(null);
const outputLineRef = ref<HTMLDivElement | null>(null);

let barChart: echarts.ECharts | null = null;
let assetPieChart: echarts.ECharts | null = null;
let outputLineChart: echarts.ECharts | null = null;

const chartColors = computed(() => {
  const dark = isDark.value;
  return {
    text: dark ? "#d9f4fa" : "#1e2b3c",
    secondary: dark ? "#8eb4c0" : "#6f7f92",
    axis: dark ? "#315667" : "#dbe5ee",
    split: dark ? "rgba(90, 170, 190, .14)" : "#edf1f5",
    tooltipBg: dark ? "#103143" : "#ffffff",
    tooltipBorder: dark ? "#2d8092" : "#dce6ef",
  };
});

const makePieOption = (data: Array<{ name: string; value: number; color: string }>, center: [string, string]) => {
  const colors = chartColors.value;
  return {
    title: {
      text: "资产分布",
      subtext: "2146",
      textStyle: { color: colors.text, fontSize: 18 },
      subtextStyle: { color: colors.secondary, fontSize: 14 },
      left: "center",
      top: "center",
    },
    tooltip: {
      trigger: "item",
      backgroundColor: colors.tooltipBg,
      borderColor: colors.tooltipBorder,
      textStyle: { color: colors.text, fontSize: 12 },
      formatter: "{b}<br/>数量：{c}（{d}%）",
    },
    series: [{
      type: "pie",
      radius: ["52%", "76%"],
      center,
      startAngle: 90,
      avoidLabelOverlap: true,
      label: { show: false },
      itemStyle: { borderColor: isDark.value ? "#102b3a" : "#ffffff", borderWidth: 3 },
      emphasis: { scale: true, scaleSize: 4, label: { show: false } },
      data: data.map((item) => ({ ...item, itemStyle: { color: item.color } })),
    }],
  };
};

const renderAssetPie = () => {
  if (!assetPieRef.value) return;
  assetPieChart ??= echarts.init(assetPieRef.value);
  assetPieChart.setOption(makePieOption(assetDistribution, ["50%", "50%"]), true);
};

const renderBarChart = () => {
  if (!barChartRef.value) return;
  barChart ??= echarts.init(barChartRef.value);
  const colors = chartColors.value;
  barChart.setOption({
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow" },
      backgroundColor: colors.tooltipBg,
      borderColor: colors.tooltipBorder,
      textStyle: { color: colors.text, fontSize: 12 },
    },
    legend: {
      top: 0,
      right: 10,
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: colors.secondary, fontSize: 11 },
      data: ["已发布", "待完善"],
    },
    grid: { top: 36, left: 42, right: 14, bottom: 30, containLabel: true },
    xAxis: {
      type: "category",
      data: ["数据标准", "接口规范", "技术规范", "安全规范", "管理规范", "行业标准"],
      axisLine: { lineStyle: { color: colors.axis } },
      axisTick: { show: false },
      axisLabel: { color: colors.secondary, fontSize: 10, interval: 0 },
    },
    yAxis: {
      type: "value",
      splitNumber: 4,
      axisLabel: { color: colors.secondary, fontSize: 10 },
      axisLine: { show: false },
      axisTick: { show: false },
      splitLine: { lineStyle: { color: colors.split, type: "dashed" } },
    },
    series: [
      { name: "已发布", type: "bar", barWidth: 15, data: [5, 3, 1, 4, 7, 8], itemStyle: { color: "#3b82f6", borderRadius: [3, 3, 0, 0] } },
      { name: "待完善", type: "bar", barWidth: 15, data: [1, 1, 2, 1, 1, 1], itemStyle: { color: "#c6d1dd", borderRadius: [3, 3, 0, 0] } },
    ],
  }, true);
};

const renderOutputLine = () => {
  if (!outputLineRef.value) return;
  outputLineChart ??= echarts.init(outputLineRef.value);
  const colors = chartColors.value;
  outputLineChart.setOption({
    tooltip: {
      trigger: "axis",
      backgroundColor: colors.tooltipBg,
      borderColor: colors.tooltipBorder,
      textStyle: { color: colors.text, fontSize: 12 },
    },
    legend: { top: 0, right: 0, itemWidth: 9, itemHeight: 9, textStyle: { color: colors.secondary, fontSize: 11 }, data: ["项目文档"] },
    grid: { top: 34, left: 34, right: 10, bottom: 24, containLabel: true },
    xAxis: { type: "category", boundaryGap: false, data: ["1月", "2月", "3月", "4月", "5月", "6月", "7月"], axisLine: { lineStyle: { color: colors.axis } }, axisTick: { show: false }, axisLabel: { color: colors.secondary, fontSize: 10 } },
    yAxis: { type: "value", splitNumber: 3, axisLabel: { color: colors.secondary, fontSize: 10 }, axisLine: { show: false }, axisTick: { show: false }, splitLine: { lineStyle: { color: colors.split, type: "dashed" } } },
    series: [
      { name: "项目文档", type: "line", smooth: true, symbol: "circle", symbolSize: 6, data: [8, 6, 9, 5, 7, 10, 11], lineStyle: { width: 2, color: "#21b6a8" }, itemStyle: { color: "#21b6a8" } },
      // { name: "标准规范", type: "line", smooth: true, symbol: "circle", symbolSize: 6, data: [6, 4, 3, 5, 8, 9, 4], lineStyle: { width: 2, color: "#21b6a8" }, itemStyle: { color: "#def0eeff" } },
    ],
  }, true);
};

const renderCharts = () => {
  setTimeout(() => {
    renderAssetPie();
    renderBarChart();
    renderOutputLine();
  }, 50);
};

const handleResize = () => {
  barChart?.resize();
  assetPieChart?.resize();
  outputLineChart?.resize();
};

const handleViewDetail = (title: string) => {
  console.info(`[homepage] 静态演示：打开${title}`);
};

const stopThemeWatch = watch(isDark, renderCharts);

const unLoad = () => {
  stopThemeWatch();
  window.removeEventListener("resize", handleResize);
  [barChart, assetPieChart, outputLineChart].forEach((chart) => chart?.dispose());
  barChart = null;
  assetPieChart = null;
  outputLineChart = null;
};

const handleClick = (clickType: string) => {
  if (clickType === "overview") {
    window.open("http://portal.it.sunsheen.cn/artifact-center/", "_blank");
  }
};

export {
  stats,
  assetDistribution,
  assetTotal,
  serviceCards,
  assetChanges,
  riskRows,
  barChartRef,
  assetPieRef,
  outputLineRef,
  renderCharts,
  handleResize,
  handleViewDetail,
  unLoad,
  handleClick,
};
