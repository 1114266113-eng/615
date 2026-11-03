<script lang="ts" setup>
import { onBeforeUnmount, onMounted, ref, watch } from "vue";
import * as echarts from "echarts";

interface TaskBar {
  id: string;
  name: string;
  /** 成功率 0~1 */
  rate: number;
  color: string;
  projectName: string;
}

const props = defineProps<{
  /** 任务成功率列表 */
  tasks: TaskBar[];
  /** 当前联动的任务 id */
  activeId: string | null;
}>();

const emit = defineEmits<{ select: [id: string] }>();

const chartRef = ref<HTMLElement>();
const wrapRef = ref<HTMLElement>();
let chart: echarts.ECharts | null = null;
let resizeObserver: ResizeObserver | null = null;

/** 绘图区上下留白，与 grid.top / grid.bottom 保持一致 */
const GRID_TOP = 10;
const GRID_BOTTOM = 28;
/** 柱子本体高度 */
const BAR_HEIGHT = 18;
/** 相邻柱子之间的最小间距 */
const BAR_MIN_GAP = 10;
/** 每根柱子占用的最小行高 = 柱高 + 最小间距 */
const ROW_HEIGHT = BAR_HEIGHT + BAR_MIN_GAP;

/** 联动选中任务时，其余柱子降低不透明度 */
const barOpacity = (id: string) =>
  props.activeId && props.activeId !== id ? 0.25 : 0.85;

const buildOption = () => {
  const hasData = props.tasks.length > 0;
  const projectOf = (name: string) =>
    props.tasks.find((task) => task.name === name)?.projectName ?? "";

  return {
    ...(hasData
      ? {}
      : {
          title: {
            text: "请先选择项目",
            left: "center",
            top: "42%",
            textAlign: "center",
            textStyle: { fontSize: 12, fontWeight: 400, color: "#9ca3af" },
          },
        }),
    grid: { left: 130, right: 96, top: GRID_TOP, bottom: GRID_BOTTOM },
    tooltip: {
      trigger: "item",
      formatter: (params: { dataIndex: number }) => {
        const task = props.tasks[params.dataIndex];
        if (!task) return "";
        return `${task.name}<br/>所属项目：${task.projectName}<br/>成功率：${(task.rate * 100).toFixed(1)}%`;
      },
    },
    xAxis: {
      type: "value",
      min: 0,
      max: 100,
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: "#9ca3af", fontSize: 10, formatter: "{value}%" },
      splitLine: { lineStyle: { color: "#f0f2f5", type: "dashed" } },
    },
    yAxis: {
      type: "category",
      inverse: true,
      data: props.tasks.map((task) => task.name),
      axisLine: { lineStyle: { color: "#e5e7eb" } },
      axisTick: { show: false },
      axisLabel: {
        margin: 12,
        formatter: (name: string) => `{name|${name}}\n{project|${projectOf(name)}}`,
        rich: {
          name: { fontSize: 11, color: "#374151", lineHeight: 15 },
          project: { fontSize: 9, color: "#9ca3af", lineHeight: 13 },
        },
      },
    },
    series: hasData
      ? [
          {
            type: "bar",
            barWidth: BAR_HEIGHT,
            cursor: "pointer",
            itemStyle: { borderRadius: [0, 4, 4, 0] },
            label: {
              show: true,
              position: "right",
              fontSize: 11,
              color: "#374151",
              formatter: (params: { value: number }) =>
                `${params.value.toFixed(1)}%`,
            },
            data: props.tasks.map((task) => ({
              id: task.id,
              value: task.rate * 100,
              itemStyle: {
                color: task.color,
                opacity: barOpacity(task.id),
              },
            })),
          },
        ]
      : [],
  };
};

const render = () => {
  chart?.setOption(buildOption(), true);
};

/**
 * 按任务数量撑高画布：每根柱子至少占 ROW_HEIGHT，
 * 任务多到装不下时画布高于容器，由外层容器纵向滚动查看。
 */
const updateSize = () => {
  const wrap = wrapRef.value;
  const el = chartRef.value;
  if (!wrap || !el) return;
  const available = wrap.clientHeight || el.clientHeight;
  const needed = props.tasks.length * ROW_HEIGHT + GRID_TOP + GRID_BOTTOM;
  const height = Math.max(available, needed);
  if (el.style.height !== `${height}px`) el.style.height = `${height}px`;
  chart?.resize();
};

onMounted(() => {
  if (!chartRef.value) return;
  const el = chartRef.value;
  chart = echarts.init(el);
  chart.on("click", (params) => {
    const id = (params.data as { id?: string } | undefined)?.id;
    if (id) emit("select", id);
  });
  updateSize();
  render();
  // 容器尺寸随布局变化（侧边栏折叠、窗口缩放）时自适应
  resizeObserver = new ResizeObserver(() => updateSize());
  resizeObserver.observe(wrapRef.value ?? el);
});

onBeforeUnmount(() => {
  resizeObserver?.disconnect();
  resizeObserver = null;
  chart?.dispose();
  chart = null;
});

watch(
  () => [props.tasks, props.activeId],
  () => {
    updateSize();
    render();
  },
  { deep: true },
);
</script>

<template>
  <div ref="wrapRef" class="tes-chart-wrap">
    <div ref="chartRef" class="tes-chart"></div>
  </div>
</template>

<style scoped>
.tes-chart-wrap {
  width: 100%;
  height: 300px;
  overflow-x: hidden;
  overflow-y: auto;
}

.tes-chart {
  width: 100%;
  height: 300px;
  cursor: pointer;
}
</style>
