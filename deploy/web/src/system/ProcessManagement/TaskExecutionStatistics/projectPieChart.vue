<script lang="ts" setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from "vue";
import * as echarts from "echarts";

interface ProjectStat {
  id: string;
  name: string;
  color: string;
  execCount: number;
}

const props = defineProps<{
  /** 各项目执行次数汇总 */
  stats: ProjectStat[];
  /** 当前联动的项目 id */
  activeId: string | null;
}>();

const emit = defineEmits<{ select: [id: string] }>();

/** 圆心坐标：环形图的 center 与中心文字共用，保证文字落在圆心上 */
const CENTER_X = "50%";
const CENTER_Y = "42%";

const chartRef = ref<HTMLElement>();
let chart: echarts.ECharts | null = null;
let resizeObserver: ResizeObserver | null = null;

const total = computed(() => props.stats.reduce((sum, item) => sum + item.execCount, 0));

/** 联动选中项目时，其余扇区降低不透明度 */
const sliceOpacity = (id: string) =>
  props.activeId && props.activeId !== id ? 0.3 : 1;

const buildOption = () => {
  const hasData = total.value > 0;
  return {
    tooltip: {
      trigger: "item",
      formatter: "{b}: {c} 次 ({d}%)",
    },
    legend: {
      show: hasData,
      bottom: 0,
      left: "center",
      icon: "roundRect",
      itemWidth: 10,
      itemHeight: 10,
      itemGap: 12,
      textStyle: { fontSize: 11, color: "#374151" },
      formatter: (name: string) => {
        const item = props.stats.find((stat) => stat.name === name);
        return `${name} (${item?.execCount ?? 0})`;
      },
    },
    series: hasData
      ? [
          {
            type: "pie",
            radius: ["52%", "74%"],
            center: [CENTER_X, CENTER_Y],
            avoidLabelOverlap: true,
            label: { show: false },
            labelLine: { show: false },
            emphasis: { scale: false },
            cursor: "pointer",
            data: props.stats.map((item) => ({
              id: item.id,
              name: item.name,
              value: item.execCount,
              itemStyle: { color: item.color, opacity: sliceOpacity(item.id) },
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

watch(() => [props.stats, props.activeId], render, { deep: true });
</script>

<template>
  <div class="tes-chart">
    <div ref="chartRef" class="tes-chart-canvas"></div>
    <!-- 中心文字用 DOM 绘制并以圆心定位，避免 canvas 文本测量导致偏移 -->
    <div class="tes-chart-center" :style="{ left: CENTER_X, top: CENTER_Y }">
      <template v-if="total > 0">
        <span class="tes-chart-total">{{ total }}</span>
        <span class="tes-chart-caption">总执行数</span>
      </template>
      <span v-else class="tes-chart-empty">暂无数据</span>
    </div>
  </div>
</template>

<style scoped>
.tes-chart {
  position: relative;
  width: 100%;
  height: 300px;
  cursor: pointer;
}

.tes-chart-canvas {
  width: 100%;
  height: 100%;
}

.tes-chart-center {
  position: absolute;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  transform: translate(-50%, -50%);
  pointer-events: none;
  white-space: nowrap;
}

.tes-chart-total {
  font-size: 20px;
  font-weight: 700;
  line-height: 1;
  color: #111827;
}

.tes-chart-caption {
  font-size: 11px;
  line-height: 1.4;
  color: #6b7280;
}

.tes-chart-empty {
  font-size: 12px;
  color: #9ca3af;
}
</style>
