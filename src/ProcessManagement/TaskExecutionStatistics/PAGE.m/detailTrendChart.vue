<script lang="ts" setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import * as echarts from "echarts";

interface TrendPoint {
  batchId: string;
  task: string;
  status: "success" | "failed";
  /** 耗时（秒） */
  duration: number;
  startTime: string;
}

const props = defineProps<{
  /** 执行明细点（最近 N 条） */
  points: TrendPoint[];
  /** 当前联动的批次 id */
  activeId: string | null;
}>();

const emit = defineEmits<{ select: [id: string] }>();

const chartRef = ref<HTMLElement>();
let chart: echarts.ECharts | null = null;
let resizeObserver: ResizeObserver | null = null;

const failCount = computed(
  () => props.points.filter((item) => item.status === "failed").length,
);

/** 纵轴上限：不低于 600s，避免耗时过小时曲线贴底 */
const maxDur = computed(() =>
  Math.max(...props.points.map((item) => item.duration), 600),
);

const axisLabel = (item: TrendPoint) => item.startTime.slice(5, 16);

const pointColor = (item: TrendPoint) =>
  item.status === "failed" ? "#ef4444" : "#10b981";

const buildOption = () => {
  const hasData = props.points.length > 0;
  return {
    ...(hasData
      ? {
          title: {
            text: `${props.points.length} 次执行 · ${failCount.value} 次失败`,
            left: 0,
            top: 0,
            textStyle: { fontSize: 11, fontWeight: "normal", color: "#6b7280" },
          },
        }
      : {
          title: {
            text: "暂无执行记录",
            left: "center",
            top: "42%",
            textAlign: "center",
            textStyle: { fontSize: 12, fontWeight: "normal", color: "#9ca3af" },
          },
        }),
    grid: { left: 56, right: 24, top: 28, bottom: 52 },
    tooltip: {
      trigger: "item",
      formatter: (params: { dataIndex: number }) => {
        const point = props.points[params.dataIndex];
        if (!point) return "";
        return `${point.batchId}<br/>${point.task}<br/>${
          point.status === "failed" ? "失败" : "成功"
        } · ${Math.round(point.duration)}s<br/>${point.startTime}`;
      },
    },
    xAxis: {
      type: "category",
      data: props.points.map((item) => axisLabel(item)),
      boundaryGap: false,
      axisLine: { lineStyle: { color: "#e5e7eb" } },
      axisTick: { show: false },
      axisLabel: { color: "#9ca3af", fontSize: 10, hideOverlap: true },
    },
    yAxis: {
      type: "value",
      max: hasData ? maxDur.value : undefined,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: "#9ca3af", fontSize: 10, formatter: "{value}s" },
      splitLine: { lineStyle: { color: "#f0f2f5", type: "dashed" } },
    },
    dataZoom: hasData
      ? [
          { type: "inside", xAxisIndex: 0, filterMode: "none", zoomOnMouseWheel: true },
          {
            type: "slider",
            xAxisIndex: 0,
            filterMode: "none",
            height: 16,
            bottom: 8,
            brushSelect: false,
            borderColor: "transparent",
            fillerColor: "rgba(37, 99, 235, 0.12)",
            handleSize: "80%",
            handleStyle: { color: "#2563eb" },
            moveHandleStyle: { color: "#bfdbfe" },
            textStyle: { fontSize: 10, color: "#9ca3af" },
          },
        ]
      : [],
    series: hasData
      ? [
          {
            // 折线只作趋势背景，不参与交互，点击由散点响应
            type: "line",
            name: "耗时",
            silent: true,
            symbol: "none",
            z: 1,
            lineStyle: { color: "#2563eb", width: 1.5, opacity: 0.5 },
            data: props.points.map((item) => Math.round(item.duration)),
          },
          {
            type: "scatter",
            name: "执行明细",
            z: 2,
            cursor: "pointer",
            symbolSize: (value: number, params: { dataIndex: number }) => {
              const point = props.points[params.dataIndex];
              if (props.activeId && props.activeId === point?.batchId) return 14;
              return point?.status === "failed" ? 11 : 7;
            },
            itemStyle: {
              borderColor: "#fff",
              borderWidth: 1,
            },
            emphasis: { scale: 1.4 },
            data: props.points.map((item) => ({
              value: Math.round(item.duration),
              itemStyle: {
                color: pointColor(item),
                borderColor:
                  props.activeId === item.batchId ? "#1e40af" : "#fff",
                borderWidth: props.activeId === item.batchId ? 2 : 1,
              },
            })),
          },
        ]
      : [],
  };
};

const render = () => {
  chart?.setOption(buildOption(), true);
  chart?.resize();
};

onMounted(() => {
  if (!chartRef.value) return;
  const el = chartRef.value;
  chart = echarts.init(el);
  chart.on("click", (params) => {
    if (params.componentType !== "series") return;
    const point = props.points[params.dataIndex];
    if (point) emit("select", point.batchId);
  });
  render();
  // 容器尺寸随布局变化（侧边栏折叠、窗口缩放）时自适应
  resizeObserver = new ResizeObserver(() => chart?.resize());
  resizeObserver.observe(el);
});

onBeforeUnmount(() => {
  resizeObserver?.disconnect();
  resizeObserver = null;
  chart?.dispose();
  chart = null;
});

watch(() => [props.points, props.activeId], render, { deep: true });
</script>

<template>
  <div ref="chartRef" class="tes-chart"></div>
</template>

<style scoped>
.tes-chart {
  width: 100%;
  height: 260px;
}
</style>
