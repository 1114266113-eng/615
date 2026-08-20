import { computed, nextTick, ref } from "vue";
import * as echarts from "echarts";

interface ServiceRow {
  id: number;
  name: string;
  instanceId: string;
  type: string;
  status: string;
  runTime: string;
  cpu: string;
  memory: string;
  health: string;
  report: string;
}

const searchForm = ref({
  name: "",
  type: "",
  status: "",
  system: "",
  timeRange: "",
});

const appliedKeyword = ref("");

const stats = [
  { label: "服务总数", value: 128, icon: "service", color: "blue" },
  { label: "运行中", value: 112, icon: "running", color: "teal" },
  { label: "已停止", value: 10, icon: "stopped", color: "purple" },
  { label: "异常告警", value: 6, icon: "warning", color: "orange" },
];

const serviceRows = ref<ServiceRow[]>([
  { id: 1, name: "用户认证服务", instanceId: "实例ID", type: "12jian", status: "302:13", runTime: "2024.06", cpu: "2026.08", memory: "运行中", health: "运行中", report: "查看" },
  { id: 2, name: "订单服务", instanceId: "订单服务", type: "12dint", status: "203:63", runTime: "2034.03", cpu: "2023.63", memory: "运行中", health: "运行中", report: "日志" },
  { id: 3, name: "数据同步服务", instanceId: "文件服务", type: "12tian", status: "123:32", runTime: "数据服务", cpu: "2025.53", memory: "运行中", health: "运行中", report: "日志" },
  { id: 4, name: "消息队列服务", instanceId: "文件服务", type: "12bifon", status: "233:62", runTime: "文件服务", cpu: "2025.33", memory: "异常中", health: "运行中", report: "查看" },
  { id: 5, name: "统一文件服务", instanceId: "文件服务", type: "12bifon", status: "145:20", runTime: "文件服务", cpu: "2025.18", memory: "运行中", health: "运行中", report: "日志" },
]);

const alarmRows = ref([
  { label: "接口超时", count: 3, type: "warning", checked: true },
  { label: "内存占用过高", count: 2, type: "danger", checked: false },
  { label: "内存占用过高", count: 1, type: "danger", checked: false },
  { label: "健康检查失败", count: 1, type: "danger", checked: false },
]);

const filteredRows = computed(() => {
  const keyword = appliedKeyword.value.trim().toLowerCase();
  return serviceRows.value.filter((row) => {
    const matchesKeyword = !keyword || row.name.toLowerCase().includes(keyword);
    const matchesType = !searchForm.value.type || row.type === searchForm.value.type;
    const matchesStatus = !searchForm.value.status || (searchForm.value.status === "running" ? row.memory === "运行中" : row.memory === "异常中");
    return matchesKeyword && matchesType && matchesStatus;
  });
});

const trendChartRef = ref<HTMLDivElement | null>(null);
const latencyChartRef = ref<HTMLDivElement | null>(null);
let trendChart: echarts.ECharts | null = null;
let latencyChart: echarts.ECharts | null = null;

const chartColors = {
  blue: "#238ec5",
  blueLight: "rgba(35, 142, 197, 0.16)",
  teal: "#57b6ce",
  grid: "#eef3f6",
  text: "#89959d",
};

const makeLineOption = (series: Array<{ name: string; data: number[]; color: string }>) => ({
  tooltip: { trigger: "axis" },
  legend: {
    top: 2,
    right: 0,
    itemWidth: 9,
    itemHeight: 6,
    textStyle: { color: chartColors.text, fontSize: 10 },
    data: series.map((item) => item.name),
  },
  grid: { top: 28, left: 38, right: 8, bottom: 22, containLabel: true },
  xAxis: {
    type: "category",
    boundaryGap: false,
    data: ["4-3", "4-4", "4-5", "4-6", "4-7", "4-8", "4-9", "4-10", "4-11", "4-12", "4-13"],
    axisLine: { lineStyle: { color: "#dce5e9" } },
    axisTick: { show: false },
    axisLabel: { color: chartColors.text, fontSize: 9 },
  },
  yAxis: {
    type: "value",
    splitNumber: 3,
    axisLine: { show: false },
    axisTick: { show: false },
    axisLabel: { color: chartColors.text, fontSize: 9 },
    splitLine: { lineStyle: { color: chartColors.grid, type: "dashed" } },
  },
  series: series.map((item, index) => ({
    name: item.name,
    type: "line",
    smooth: true,
    symbol: "none",
    data: item.data,
    lineStyle: { color: item.color, width: 2 },
    itemStyle: { color: item.color },
    areaStyle: index === 0 ? { color: chartColors.blueLight } : undefined,
  })),
});

const renderCharts = () => {
  setTimeout(() => {
    if (trendChartRef.value) {
      trendChart ??= echarts.init(trendChartRef.value);
      trendChart.setOption(makeLineOption([
        { name: "调用次数", color: chartColors.blue, data: [72, 116, 102, 154, 132, 96, 210, 168, 195, 142, 174] },
        { name: "成功次数", color: chartColors.teal, data: [55, 85, 72, 105, 93, 75, 152, 118, 145, 108, 130] },
      ]), true);
    }
    if (latencyChartRef.value) {
      latencyChart ??= echarts.init(latencyChartRef.value);
      latencyChart.setOption(makeLineOption([
        { name: "平均耗时", color: chartColors.blue, data: [82, 110, 96, 166, 130, 94, 238, 168, 198, 144, 182] },
        { name: "P95耗时", color: chartColors.teal, data: [55, 78, 72, 112, 96, 76, 156, 116, 142, 108, 132] },
      ]), true);
    }
  }, 50);
};

const handleResize = () => {
  trendChart?.resize();
  latencyChart?.resize();
};

const handleQuery = () => {
  appliedKeyword.value = searchForm.value.name;
};

const handleReset = () => {
  searchForm.value = { name: "", type: "", status: "", system: "", timeRange: "" };
  appliedKeyword.value = "";
};

const handleView = (row: ServiceRow) => {
  console.info(`[ServiceMonitoring] 查看${row.name}`);
};

const handleRestart = (row: ServiceRow) => {
  row.status = "重启中";
  window.setTimeout(() => { row.status = "302:13"; }, 800);
};

const handleAlarm = (row: ServiceRow) => {
  row.memory = row.memory === "异常中" ? "运行中" : "异常中";
};

const unLoad = () => {
  window.removeEventListener("resize", handleResize);
  trendChart?.dispose();
  latencyChart?.dispose();
  trendChart = null;
  latencyChart = null;
};

export {
  searchForm,
  stats,
  filteredRows,
  alarmRows,
  trendChartRef,
  latencyChartRef,
  renderCharts,
  handleResize,
  handleQuery,
  handleReset,
  handleView,
  handleRestart,
  handleAlarm,
  unLoad,
};
