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
let chart: echarts.ECharts | null = null;
let resizeObserver: ResizeObserver | null = null;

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
    grid: { left: 130, right: 96, top: 10, bottom: 28 },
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
            barWidth: 22,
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

watch(() => [props.tasks, props.activeId], render, { deep: true });
</script>

<template>
  <div ref="chartRef" class="tes-chart"></div>
</template>

<style scoped>
.tes-chart {
  width: 100%;
  height: 300px;
  cursor: pointer;
}
</style>
