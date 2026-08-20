<script lang="ts" setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import * as echarts from "echarts";
import {
  ArrowDown,
  Bell,
  CircleCheckFilled,
  CircleCloseFilled,
  DataAnalysis,
  Document,
  List,
  Refresh,
  Search,
  Timer,
  UserFilled,
  WarningFilled,
} from "@element-plus/icons-vue";

interface ProcessRow {
  id: number;
  instanceId: string;
  name: string;
  mode: string;
  endTime: string;
  status: "已完成" | "运行中" | "耗时长" | "重试" | "终止";
}

const filters = reactive({
  name: "",
  flowType: "",
  processType: "",
  status: "",
  triggerMode: "",
  timeRange: "",
});

const stats = [
  { label: "总流程数", value: 86, icon: List, color: "blue", ring: 86 },
  { label: "运行中", value: 24, icon: DataAnalysis, color: "green", ring: 28 },
  { label: "已完成", value: 52, icon: CircleCheckFilled, color: "green", ring: 61 },
  { label: "异常失败", value: 10, icon: WarningFilled, color: "red", ring: 16 },
];

const processRows: ProcessRow[] = [
  { id: 1, instanceId: "http/1121225", name: "日度数据同步流程", mode: "已调度", endTime: "日志", status: "已完成" },
  { id: 2, instanceId: "http/1121225", name: "实时数据融合流程", mode: "已调度", endTime: "日志", status: "运行中" },
  { id: 3, instanceId: "http/1121225", name: "实时校验流程", mode: "已结束", endTime: "日志", status: "运行中" },
  { id: 4, instanceId: "http/1121225", name: "批量转换流程", mode: "已结束", endTime: "日志", status: "耗时长" },
  { id: 5, instanceId: "http/1121225", name: "质量检测流程", mode: "已调度", endTime: "重试", status: "重试" },
  { id: 6, instanceId: "http/1121225", name: "指标计算流程", mode: "已调度", endTime: "日志", status: "终止" },
];

const alarmRows = [
  { label: "节点超时", count: 3, type: "warning", icon: Timer },
  { label: "读取缺失", count: 2, type: "success", icon: CircleCheckFilled },
  { label: "规则缺失", count: 1, type: "info", icon: Document },
  { label: "规则冲突", count: 2, type: "primary", icon: DataAnalysis },
  { label: "写入失败", count: 2, type: "danger", icon: CircleCloseFilled },
];

const flowNodes = [
  { label: "字段校验", className: "node--green node--top" },
  { label: "数据接入", className: "node--blue node--left-top" },
  { label: "字段投验", className: "node--blue node--left-middle" },
  { label: "规则转换", className: "node--green node--left-bottom" },
  { label: "结果入库", className: "node--green node--bottom" },
  { label: "质量检测", className: "node--red node--right-top" },
  { label: "结果入库", className: "node--red node--right-bottom" },
];

const flowCenterNodes = [
  { label: "", icon: UserFilled, className: "center-node--blue center-node--first" },
  { label: "", icon: UserFilled, className: "center-node--blue center-node--second" },
  { label: "", icon: Document, className: "center-node--green center-node--document" },
  { label: "成功", icon: CircleCheckFilled, className: "center-node--green center-node--success" },
  { label: "", icon: UserFilled, className: "center-node--red center-node--error" },
];

const filteredProcessRows = computed(() => {
  const keyword = filters.name.trim();
  return processRows.filter((row) => {
    const matchesName = !keyword || row.name.includes(keyword) || row.instanceId.includes(keyword);
    const matchesStatus = !filters.status || row.status === filters.status;
    return matchesName && matchesStatus;
  });
});

const durationChartRef = ref<HTMLDivElement | null>(null);
let durationChart: echarts.ECharts | null = null;

const renderDurationChart = () => {
  if (!durationChartRef.value) return;
  durationChart ??= echarts.init(durationChartRef.value);
  durationChart.setOption({
    animationDuration: 700,
    color: ["#0d86c9", "#8bc6de"],
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "shadow" },
      backgroundColor: "#ffffff",
      borderColor: "#d8e4ea",
      textStyle: { color: "#33434d", fontSize: 11 },
    },
    legend: {
      top: 0,
      right: 4,
      itemWidth: 8,
      itemHeight: 8,
      textStyle: { color: "#7a8a93", fontSize: 10 },
      data: ["长耗时", "短耗时"],
    },
    grid: { top: 25, left: 28, right: 4, bottom: 20, containLabel: true },
    xAxis: {
      type: "category",
      data: ["字段校验", "数据接入", "字段投验", "规则转换", "质量检测", "结果入库"],
      axisLine: { lineStyle: { color: "#dce7eb" } },
      axisTick: { show: false },
      axisLabel: { color: "#83919a", fontSize: 9, interval: 0 },
    },
    yAxis: {
      type: "value",
      splitNumber: 3,
      axisLabel: { color: "#83919a", fontSize: 9 },
      axisLine: { show: false },
      axisTick: { show: false },
      splitLine: { lineStyle: { color: "#edf2f4", type: "dashed" } },
    },
    series: [
      { name: "长耗时", type: "bar", barWidth: 8, data: [26, 34, 28, 33, 27, 30], itemStyle: { borderRadius: [2, 2, 0, 0] } },
      { name: "短耗时", type: "bar", barWidth: 8, data: [16, 24, 18, 23, 17, 21], itemStyle: { borderRadius: [2, 2, 0, 0] } },
    ],
  }, true);
};

const handleResize = () => durationChart?.resize();
const handleQuery = () => undefined;
const handleReset = () => {
  filters.name = "";
  filters.flowType = "";
  filters.processType = "";
  filters.status = "";
  filters.triggerMode = "";
  filters.timeRange = "";
};

onMounted(() => {
  nextTick(renderDurationChart);
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
  window.removeEventListener("resize", handleResize);
  durationChart?.dispose();
  durationChart = null;
});
</script>

<template>
  <ss:HViewPort class="process-monitor-viewport" :border="false">
    <div class="process-monitor-page">
      <header class="filter-toolbar">
        <div class="filter-toolbar__item filter-toolbar__item--active">流程名称</div>
        <el-input v-model="filters.name" class="filter-toolbar__input" placeholder="请输入流程名称" clearable />
        <el-select v-model="filters.flowType" class="filter-toolbar__select" placeholder="流程类型" clearable>
          <el-option label="全部类型" value="" />
          <el-option label="数据同步" value="sync" />
          <el-option label="数据处理" value="process" />
        </el-select>
        <el-select v-model="filters.processType" class="filter-toolbar__select" placeholder="流程类型" clearable>
          <el-option label="全部流程" value="" />
          <el-option label="批处理流程" value="batch" />
          <el-option label="实时流程" value="realtime" />
        </el-select>
        <el-select v-model="filters.status" class="filter-toolbar__select" placeholder="运行状态" clearable>
          <el-option label="全部状态" value="" />
          <el-option label="运行中" value="运行中" />
          <el-option label="已完成" value="已完成" />
          <el-option label="异常" value="耗时长" />
        </el-select>
        <el-select v-model="filters.triggerMode" class="filter-toolbar__select" placeholder="触发方式" clearable>
          <el-option label="全部方式" value="" />
          <el-option label="定时触发" value="timer" />
          <el-option label="手动触发" value="manual" />
        </el-select>
        <el-select v-model="filters.timeRange" class="filter-toolbar__select filter-toolbar__select--time" placeholder="时间范围" clearable>
          <el-option label="近24小时" value="day" />
          <el-option label="近7天" value="week" />
          <el-option label="近30天" value="month" />
        </el-select>
        <el-button class="filter-toolbar__keyword" :icon="Search" circle aria-label="搜索" @click="handleQuery" />
        <el-button class="filter-toolbar__reset" :icon="Refresh" circle aria-label="重置" @click="handleReset" />
      </header>

      <section class="summary-grid" aria-label="流程运行概况">
        <div v-for="item in stats" :key="item.label" class="summary-card" :class="`summary-card--${item.color}`">
          <div class="summary-card__icon"><el-icon><component :is="item.icon" /></el-icon></div>
          <div class="summary-card__body"><span>{{ item.label }}</span><strong>{{ item.value }}</strong><small>较昨日 <b>↑ 6.4%</b></small></div>
          <div class="summary-card__ring" :style="{ '--ring-value': `${item.ring * 3.6}deg` }"><strong>{{ item.value }}</strong></div>
        </div>
      </section>

      <main class="dashboard-layout">
        <ss:HCard class="dashboard-card flow-card" shadow="never">
          <div class="card-heading"><h2>当前流程拓扑</h2><el-icon><ArrowDown /></el-icon></div>
          <div class="flow-content">
            <div class="flow-canvas" aria-label="当前流程拓扑图">
              <svg class="flow-lines" viewBox="0 0 600 300" preserveAspectRatio="none" aria-hidden="true">
                <path d="M120 92 L278 128" />
                <path d="M120 158 L278 145" />
                <path d="M145 224 L278 160" />
                <path d="M318 77 L304 112" />
                <path d="M318 77 L372 138" />
                <path d="M312 146 L372 138" />
                <path d="M312 146 L304 186" />
                <path d="M425 138 L486 112" />
                <path d="M425 150 L486 212" />
                <path d="M304 204 L260 260" />
              </svg>
              <div v-for="node in flowNodes" :key="node.label + node.className" class="flow-node" :class="node.className">{{ node.label }}</div>
              <div v-for="node in flowCenterNodes" :key="node.className" class="flow-center-node" :class="node.className">
                <el-icon v-if="node.icon"><component :is="node.icon" /></el-icon><span v-if="node.label">{{ node.label }}</span>
              </div>
              <span class="flow-alert flow-alert--one">!</span><span class="flow-alert flow-alert--two">!</span>
            </div>
          </div>
        </ss:HCard>

        <ss:HCard class="dashboard-card duration-card" shadow="never">
          <div class="card-heading"><h2>运行耗时统计</h2><span>运行耗时统计</span></div>
          <div class="duration-content" style="height: 200px;">
            <div class="duration-summary">
              <div class="duration-gauge"><span>12.6s</span><small>平均耗时</small></div>
              <div class="duration-metrics"><p><i class="metric-dot metric-dot--blue"></i>平均耗时 <strong>12.6s</strong></p><p><i class="metric-line metric-line--green"></i>长耗时 <strong>48.2s</strong></p><p><i class="metric-line metric-line--gray"></i>短耗时 <strong>3.1s</strong></p></div>
            </div>
            <div style="height: 200px;" ref="durationChartRef" class="duration-chart"></div>
          </div>
        </ss:HCard>

        <div class="bottom-right-grid">
          <ss:HCard class="dashboard-card process-table-card" shadow="never">
            <div class="card-heading"><h2>流程实例列表</h2><el-button text type="primary">查看全部</el-button></div>
            <div class="process-table-wrap">
              <ss:HGridPanel :data="filteredProcessRows" border stripe>
                <ss:HGridColumn prop="id" label="序号" width="48" align="center" />
                <ss:HGridColumn prop="instanceId" label="流程实例ID" min-width="110" show-overflow-tooltip />
                <ss:HGridColumn prop="name" label="流程名称" min-width="120" show-overflow-tooltip />
                <ss:HGridColumn prop="mode" label="流程方式" min-width="72" show-overflow-tooltip>
                  <template #default="{ row }"><span class="table-status table-status--success">{{ row.mode }}</span></template>
                </ss:HGridColumn>
                <ss:HGridColumn prop="endTime" label="结束时间" min-width="72" show-overflow-tooltip />
                <ss:HGridColumn prop="status" label="操作" min-width="70" align="center">
                  <template #default="{ row }"><span class="table-status" :class="`table-status--${row.status === '已完成' ? 'success' : row.status === '运行中' ? 'running' : 'danger'}`">{{ row.status }}</span></template>
                </ss:HGridColumn>
              </ss:HGridPanel>
            </div>
          </ss:HCard>

          <aside class="dashboard-card alarm-card">
            <div class="card-heading"><h2>异常告警</h2><el-icon><Bell /></el-icon></div>
            <div class="alarm-list">
              <div v-for="item in alarmRows" :key="item.label" class="alarm-item"><el-icon :class="`alarm-item__icon alarm-item__icon--${item.type}`"><component :is="item.icon" /></el-icon><span>{{ item.label }}</span><b>{{ item.count }}</b></div>
            </div>
          </aside>
        </div>
      </main>
    </div>
  </ss:HViewPort>
</template>

<style lang="scss" scoped>
.process-monitor-viewport {
  width: 100%;
  height: calc(100vh - 119px);
  min-height: 0;
  background: var(--default-bg-color);
}

.process-monitor-page {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  min-height: 0;
  padding: 0 10px 10px;
  box-sizing: border-box;
  overflow: auto;
  color: var(--art-gray-900);
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
  background: var(--default-bg-color);
}

.filter-toolbar {
  display: flex;
  align-items: center;
  gap: 9px;
  flex-shrink: 0;
  min-height: 39px;
  padding: 0 5px;
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--default-box-color);
}

.filter-toolbar__item {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 24px;
  padding: 0 14px;
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  color: var(--art-gray-600);
  font-size: 11px;
  white-space: nowrap;
}

.filter-toolbar__item--active {
  color: #fff;
  background: var(--theme-color);
  box-shadow: 0 3px 7px color-mix(in srgb, var(--theme-color) 18%, transparent);
}

.filter-toolbar__input { width: 125px; }
.filter-toolbar__select { width: 106px; }
.filter-toolbar__select--time { width: 117px; }
.filter-toolbar__keyword, .filter-toolbar__reset { width: 26px; height: 26px; margin: 0; border: 0; }
.filter-toolbar__keyword { color: var(--theme-color); background: color-mix(in srgb, var(--theme-color) 12%, var(--default-box-color)); }
.filter-toolbar__reset { color: var(--art-gray-600); background: var(--art-gray-200); }
.filter-toolbar :deep(.el-input__wrapper), .filter-toolbar :deep(.el-select__wrapper) { min-height: 26px; padding: 0 8px; border-radius: calc(var(--custom-radius) / 3 + 2px); box-shadow: 0 0 0 1px var(--default-border) inset; }
.filter-toolbar :deep(.el-input__inner), .filter-toolbar :deep(.el-select__selected-item) { color: var(--art-gray-800); font-size: 11px; }
.filter-toolbar :deep(.el-button) { padding: 0; }

.summary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  flex-shrink: 0;
  margin-top: 10px;
}

.summary-card {
  position: relative;
  display: flex;
  align-items: center;
  min-width: 0;
  height: 72px;
  padding: 0 17px;
  overflow: hidden;
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--default-box-color);
  box-shadow: 0 3px 10px rgba(58, 89, 105, 0.06);
}

.summary-card::before { position: absolute; inset: 0 auto 0 0; width: 3px; content: ""; background: var(--theme-color); }
.summary-card--green::before { background: var(--art-success); }
.summary-card--red::before { background: var(--art-danger); }
.summary-card__icon { display: grid; place-items: center; width: 42px; height: 42px; margin-right: 12px; color: var(--theme-color); border-radius: 50%; background: color-mix(in srgb, var(--theme-color) 10%, var(--default-box-color)); }
.summary-card--green .summary-card__icon { color: var(--art-success); background: color-mix(in srgb, var(--art-success) 10%, var(--default-box-color)); }
.summary-card--red .summary-card__icon { color: var(--art-danger); background: color-mix(in srgb, var(--art-danger) 10%, var(--default-box-color)); }
.summary-card__icon :deep(svg) { width: 25px; height: 25px; }
.summary-card__body { display: flex; flex-direction: column; min-width: 0; }
.summary-card__body > span { color: var(--art-gray-600); font-size: 12px; }
.summary-card__body > strong { margin-top: 1px; color: var(--art-gray-900); font-size: 22px; line-height: 1.1; }
.summary-card__body small { margin-top: 3px; color: var(--art-gray-500); font-size: 9px; }
.summary-card__body small b { color: var(--art-success); font-weight: 400; }
.summary-card__ring { --ring-value: 100deg; position: absolute; right: 17px; display: grid; place-items: center; width: 42px; height: 42px; border-radius: 50%; background: conic-gradient(var(--theme-color) var(--ring-value), color-mix(in srgb, var(--theme-color) 16%, var(--default-box-color)) 0); }
.summary-card--green .summary-card__ring { background: conic-gradient(var(--art-success) var(--ring-value), color-mix(in srgb, var(--art-success) 16%, var(--default-box-color)) 0); }
.summary-card--red .summary-card__ring { background: conic-gradient(var(--art-danger) var(--ring-value), color-mix(in srgb, var(--art-danger) 16%, var(--default-box-color)) 0); }
.summary-card__ring::after { position: absolute; width: 34px; height: 34px; border-radius: 50%; content: ""; background: var(--default-box-color); }
.summary-card__ring strong { z-index: 1; color: var(--theme-color); font-size: 15px; font-weight: 500; }
.summary-card--green .summary-card__ring strong { color: var(--art-success); }
.summary-card--red .summary-card__ring strong { color: var(--art-danger); }

.dashboard-layout { display: grid; grid-template-columns: minmax(360px, 0.96fr) minmax(570px, 1.45fr); grid-template-rows: 176px minmax(260px, 1fr); gap: 10px; flex: 1; min-height: 0; margin-top: 10px; }
.dashboard-card { min-width: 0; overflow: hidden; border: 1px solid var(--default-border); border-radius: calc(var(--custom-radius) / 3 + 2px); background: var(--default-box-color); box-shadow: 0 3px 10px rgba(58, 89, 105, 0.05); }
.dashboard-card :deep(.ss-card__body) { width: 100%; height: 100%; padding: 0; box-sizing: border-box; }
.flow-card { grid-row: 1 / 3; }
.card-heading { display: flex; align-items: center; justify-content: space-between; min-height: 37px; padding: 0 13px; border-bottom: 1px solid var(--default-border); }
.card-heading h2 { margin: 0; color: var(--art-gray-900); font-size: 14px; font-weight: 600; }
.card-heading h2::before { display: inline-block; width: 4px; height: 14px; margin-right: 7px; vertical-align: -2px; border-radius: 2px; content: ""; background: var(--theme-color); }
.card-heading > span { color: var(--art-gray-500); font-size: 9px; }
.card-heading > :deep(.el-icon) { color: var(--art-gray-500); }
.card-heading :deep(.el-button) { padding: 0; font-size: 10px; }

.flow-content { height: calc(100% - 37px); padding: 5px 11px 9px; box-sizing: border-box; }
.flow-canvas { position: relative; width: 100%; height: 100%; min-height: 260px; overflow: hidden; }
.flow-lines { position: absolute; inset: 0; width: 100%; height: 100%; overflow: visible; }
.flow-lines path { fill: none; stroke: #8bb2ba; stroke-width: 1.6; vector-effect: non-scaling-stroke; }
.flow-node { position: absolute; display: flex; align-items: center; justify-content: center; width: 105px; height: 35px; border-radius: 20px; color: #fff; font-size: 14px; font-weight: 600; box-shadow: 0 4px 8px color-mix(in srgb, var(--theme-color) 12%, transparent); }
.node--blue { background: var(--theme-color); }
.node--green { background: var(--art-success); }
.node--red { background: var(--art-danger); }
.node--top { top: 8%; left: 51%; transform: translateX(-50%); }
.node--left-top { top: 27%; left: 3%; }
.node--left-middle { top: 49%; left: 0; }
.node--left-bottom { top: 70%; left: 4%; }
.node--bottom { bottom: 4%; left: 28%; }
.node--right-top { top: 32%; right: 1%; }
.node--right-bottom { top: 67%; right: 1%; }
.flow-center-node { position: absolute; display: flex; align-items: center; justify-content: center; width: 44px; height: 44px; border: 3px solid var(--default-box-color); border-radius: 50%; color: #fff; box-shadow: 0 3px 8px color-mix(in srgb, var(--theme-color) 20%, transparent); transform: translate(-50%, -50%); }
.flow-center-node :deep(svg) { width: 23px; height: 23px; }
.center-node--blue { background: var(--theme-color); }
.center-node--green { background: var(--art-success); }
.center-node--red { background: var(--art-danger); }
.center-node--first { top: 31%; left: 54%; }
.center-node--second { top: 54%; left: 56%; }
.center-node--document { top: 42%; left: 75%; }
.center-node--success { top: 76%; left: 57%; width: 43px; height: 43px; font-size: 10px; }
.center-node--error { top: 63%; left: 79%; }
.flow-alert { position: absolute; display: grid; place-items: center; width: 15px; height: 15px; border-radius: 50%; color: #fff; background: var(--art-danger); font-size: 10px; font-weight: 700; }
.flow-alert--one { top: 58%; left: 65%; }
.flow-alert--two { top: 71%; left: 68%; }

.duration-card { overflow: hidden; }
.duration-content { display: flex; height: calc(100% - 37px); padding: 9px 13px 7px; box-sizing: border-box; }
.duration-summary { display: flex; align-items: center; width: 48%; min-width: 250px; border-right: 1px solid var(--default-border); }
.duration-gauge { position: relative; display: flex; flex-direction: column; align-items: center; justify-content: center; width: 87px; height: 87px; margin: 0 16px 0 7px; border: 8px solid color-mix(in srgb, var(--theme-color) 12%, var(--default-box-color)); border-top-color: var(--theme-color); border-right-color: var(--theme-color); border-radius: 50%; transform: rotate(35deg); }
.duration-gauge::after { position: absolute; inset: -8px; border: 2px solid transparent; border-bottom-color: var(--theme-color); border-radius: 50%; content: ""; transform: rotate(40deg); }
.duration-gauge span, .duration-gauge small { transform: rotate(-35deg); }
.duration-gauge span { color: var(--art-gray-900); font-size: 19px; font-weight: 700; }
.duration-gauge small { margin-top: 2px; color: var(--art-gray-600); font-size: 9px; }
.duration-metrics { display: flex; flex-direction: column; gap: 7px; color: var(--art-gray-600); font-size: 9px; }
.duration-metrics p { display: grid; grid-template-columns: 11px auto; align-items: center; gap: 4px; margin: 0; white-space: nowrap; }
.duration-metrics strong { grid-column: 2; color: var(--art-gray-900); font-size: 17px; line-height: 1; }
.metric-dot, .metric-line { display: inline-block; grid-row: 1 / 3; width: 9px; height: 9px; border-radius: 50%; }
.metric-line { width: 15px; height: 3px; border-radius: 0; }
.metric-dot--blue { background: var(--theme-color); } .metric-line--green { background: var(--art-success); } .metric-line--gray { background: var(--art-gray-400); }
.duration-chart { flex: 1; min-width: 0; height: 100%; }

.bottom-right-grid { display: grid; grid-template-columns: minmax(0, 1fr) 178px; gap: 10px; min-width: 0; min-height: 0; }
.process-table-card { display: flex; flex-direction: column; min-height: 0; }
.process-table-card :deep(.ss-card__body) { display: flex; flex-direction: column; min-height: 0; }
.process-table-wrap { flex: 1; min-height: 0; padding: 0 7px 7px; overflow: hidden;height: 500px; }
.process-table-wrap :deep(.el-table) { font-size: 10px; }
.process-table-wrap :deep(.el-table th.el-table__cell) { height: 30px; padding: 0; color: var(--art-gray-700); background: var(--art-gray-200); font-size: 10px; font-weight: 600; }
.process-table-wrap :deep(.el-table td.el-table__cell) { height: 28px; padding: 0; color: var(--art-gray-800); }
.table-status { font-size: 10px; }
.table-status--success { color: var(--art-success); } .table-status--running { color: var(--art-warning); } .table-status--danger { color: var(--art-danger); }

.alarm-card { min-height: 0; }
.alarm-list { padding: 3px 10px; }
.alarm-item { display: flex; align-items: center; gap: 9px; min-height: 37px; color: var(--art-gray-800); border-bottom: 1px solid var(--default-border); font-size: 11px; }
.alarm-item:last-child { border-bottom: 0; }
.alarm-item b { margin-left: auto; color: var(--art-gray-500); font-size: 10px; font-weight: 400; }
.alarm-item__icon { flex-shrink: 0; font-size: 15px; }
.alarm-item__icon--warning { color: var(--art-warning); } .alarm-item__icon--success { color: var(--art-success); } .alarm-item__icon--info { color: var(--theme-color); } .alarm-item__icon--primary { color: var(--theme-color); } .alarm-item__icon--danger { color: var(--art-danger); }

@media (max-width: 1200px) {
  .filter-toolbar { gap: 5px; }
  .filter-toolbar__select { width: 92px; }
  .filter-toolbar__input { width: 105px; }
  .dashboard-layout { grid-template-columns: minmax(320px, 0.88fr) minmax(500px, 1.35fr); }
  .duration-summary { min-width: 225px; }
  .duration-gauge { margin-right: 9px; }
}

@media (max-width: 900px) {
  .process-monitor-page { overflow: auto; }
  .filter-toolbar { flex-wrap: wrap; padding: 6px; }
  .summary-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .dashboard-layout { display: flex; flex-direction: column; min-height: 1050px; }
  .flow-card { min-height: 390px; }
  .duration-card { flex: 0 0 176px; }
  .bottom-right-grid { min-height: 300px; }
}

@media (max-width: 600px) {
  .summary-grid { grid-template-columns: 1fr; }
  .bottom-right-grid { grid-template-columns: 1fr; }
  .alarm-card { min-height: 240px; }
  .duration-summary { min-width: 210px; }
  .duration-gauge { width: 72px; height: 72px; }
}
</style>
