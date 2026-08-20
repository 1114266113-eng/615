<script lang="ts" setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from "vue";
import * as echarts from "echarts";
import {
  ArrowDown,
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
  { label: "总流程数", value: 86, icon: List, color: "blue" },
  { label: "运行中", value: 24, icon: DataAnalysis, color: "green" },
  { label: "已完成", value: 52, icon: CircleCheckFilled, color: "purple" },
  { label: "异常失败", value: 10, icon: WarningFilled, color: "red" },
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
  { label: "节点超时", count: 3, type: "warning", icon: Timer, checked: false },
  { label: "读取缺失", count: 2, type: "success", icon: CircleCheckFilled, checked: false },
  { label: "规则缺失", count: 1, type: "info", icon: Document, checked: false },
  { label: "规则冲突", count: 2, type: "primary", icon: DataAnalysis, checked: false },
  { label: "写入失败", count: 2, type: "danger", icon: CircleCloseFilled, checked: false },
];

const statusTagType = (
  status: ProcessRow["status"]
): "success" | "primary" | "warning" | "danger" =>
  status === "已完成"
    ? "success"
    : status === "运行中"
      ? "primary"
      : status === "终止"
        ? "danger"
        : "warning";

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
  setTimeout(renderDurationChart, 50);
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
      <header class="monitor-toolbar">
        <div class="toolbar-left">
          <strong class="toolbar-label">流程名称</strong>
          <el-input
            v-model="filters.name"
            class="toolbar-input"
            placeholder="流程名称"
            clearable
          />
          <span class="toolbar-text">流程类型</span>
          <el-select
            v-model="filters.flowType"
            class="toolbar-select"
            placeholder="流程类型"
            clearable
          >
            <el-option label="全部类型" value="" />
            <el-option label="数据同步" value="sync" />
            <el-option label="数据处理" value="process" />
          </el-select>
          <span class="toolbar-text">流程分类</span>
          <el-select
            v-model="filters.processType"
            class="toolbar-select"
            placeholder="流程分类"
            clearable
          >
            <el-option label="全部流程" value="" />
            <el-option label="批处理流程" value="batch" />
            <el-option label="实时流程" value="realtime" />
          </el-select>
          <span class="toolbar-text">运行状态</span>
          <el-select
            v-model="filters.status"
            class="toolbar-select toolbar-select--status"
            placeholder="运行状态"
            clearable
          >
            <el-option label="全部状态" value="" />
            <el-option label="运行中" value="运行中" />
            <el-option label="已完成" value="已完成" />
            <el-option label="异常" value="耗时长" />
          </el-select>
        </div>
        <h1>流程操作监控</h1>
        <div class="toolbar-right">
          <span class="toolbar-text">触发方式</span>
          <el-select
            v-model="filters.triggerMode"
            class="toolbar-select toolbar-select--mode"
            placeholder="触发方式"
            clearable
          >
            <el-option label="全部方式" value="" />
            <el-option label="定时触发" value="timer" />
            <el-option label="手动触发" value="manual" />
          </el-select>
          <span class="toolbar-text">时间范围</span>
          <el-select
            v-model="filters.timeRange"
            class="toolbar-select toolbar-select--time"
            placeholder="时间范围"
            clearable
          >
            <el-option label="近24小时" value="day" />
            <el-option label="近7天" value="week" />
            <el-option label="近30天" value="month" />
          </el-select>
          <ss:HButton
            type="primary"
            size="small"
            :icon="Search"
            @click="handleQuery"
            >查询</ss:HButton
          >
          <ss:HButton size="small" :icon="Refresh" @click="handleReset"
            >重置</ss:HButton
          >
        </div>
      </header>

      <section class="stats-grid" aria-label="流程运行概况">
        <div
          v-for="item in stats"
          :key="item.label"
          class="stat-card"
          :class="`stat-card--${item.color}`"
        >
          <div class="stat-card__title">
            <span class="stat-card__help">?</span>{{ item.label }}<i></i>
          </div>
          <strong>{{ item.value }}</strong>
          <span class="stat-card__icon">
            <el-icon><component :is="item.icon" /></el-icon>
          </span>
        </div>
      </section>

      <main class="dashboard-layout">
        <ss:HCard class="dashboard-card flow-card" shadow="never">
          <div class="card-heading"><h2>当前流程拓扑</h2></div>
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
          <div class="h-full flex flex-col">
            <div class="card-heading"><h2>运行耗时统计</h2><span>运行耗时统计</span></div>
          <div class="duration-content">
            <div class="duration-summary">
              <div class="duration-gauge"><span>12.6s</span><small>平均耗时</small></div>
              <div class="duration-metrics"><p><i class="metric-dot metric-dot--blue"></i>平均耗时 <strong>12.6s</strong></p><p><i class="metric-line metric-line--green"></i>长耗时 <strong>48.2s</strong></p><p><i class="metric-line metric-line--gray"></i>短耗时 <strong>3.1s</strong></p></div>
            </div>
            <div ref="durationChartRef" class="duration-chart"></div>
          </div>
          </div>
        </ss:HCard>

        <div class="bottom-right-grid">
          <ss:HCard class="dashboard-card process-table-card" shadow="never">
            <div class="h-full flex flex-col">
              <div class="table-heading">
              <h2>流程实例列表</h2>
              <div class="table-actions">
                <ss:HButton size="small" @click="handleQuery">查看</ss:HButton>
                <ss:HButton size="small" type="primary" @click="handleReset">重启</ss:HButton>
              </div>
            </div>
            <div class="table-wrap flex-1 h-0 mt-[10px]">
              <ss:HGridPanel :data="filteredProcessRows" border stripe>
                <ss:HGridColumn prop="id" label="序号" width="48" align="center" />
                <ss:HGridColumn prop="instanceId" label="流程实例ID" min-width="110" show-overflow-tooltip />
                <ss:HGridColumn prop="name" label="流程名称" min-width="120" show-overflow-tooltip />
                <ss:HGridColumn prop="mode" label="流程方式" min-width="72" show-overflow-tooltip />
                <ss:HGridColumn prop="endTime" label="结束时间" min-width="72" show-overflow-tooltip />
                <ss:HGridColumn prop="status" label="运行状态" min-width="72" align="center">
                  <template #default="{ row }">
                    <ss:HTag :type="statusTagType(row.status)" size="small">{{ row.status }}</ss:HTag>
                  </template>
                </ss:HGridColumn>
              </ss:HGridPanel>
            </div>
            </div>
          </ss:HCard>

          <aside class="dashboard-card alarm-card">
            <div class="alarm-heading"><h2>异常告警</h2><span>×</span></div>
            <div class="alarm-panel">
              <el-input class="alarm-search" placeholder="今日日期" readonly />
              <div v-for="item in alarmRows" :key="item.label" class="alarm-item">
                <el-checkbox v-model="item.checked" />
                <el-icon :class="`alarm-icon alarm-icon--${item.type}`"><component :is="item.icon" /></el-icon>
                <span>{{ item.label }}</span>
                <b>{{ item.count }}</b>
              </div>
              <div class="alarm-summary">
                <el-icon><CircleCheckFilled /></el-icon><span>今日告警已处理 86%</span>
              </div>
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

.process-monitor-viewport section {
  padding: 0;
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

/* ---------- 工具栏（仿服务监控） ---------- */
.monitor-toolbar {
  display: flex;
  position: relative;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
  min-height: 50px;
  padding: 0 4px 0 8px;
  border-bottom: 1px solid var(--default-border);
  background: var(--default-box-color);
}
.monitor-toolbar h1 {
  position: absolute;
  left: 50%;
  margin: 0;
  transform: translateX(-50%);
  color: var(--art-gray-900);
  font-size: 24px;
  letter-spacing: 1px;
}
.toolbar-left,
.toolbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.toolbar-right {
  padding-left: 8px;
}
.toolbar-label {
  flex-shrink: 0;
  color: var(--art-gray-900);
  font-size: 16px;
}
.toolbar-text {
  flex-shrink: 0;
  color: var(--art-gray-600);
  font-size: 12px;
}
.toolbar-input {
  width: 110px;
}
.toolbar-select {
  width: 96px;
}
.toolbar-select--status {
  width: 90px;
}
.toolbar-select--mode {
  width: 96px;
}
.toolbar-select--time {
  width: 145px;
}
.monitor-toolbar :deep(.el-input__wrapper),
.monitor-toolbar :deep(.el-select__wrapper) {
  min-height: 29px;
  border-radius: 4px;
  box-shadow: 0 0 0 1px var(--default-border) inset;
}
.monitor-toolbar :deep(.ss-button) {
  min-width: 56px;
}

/* ---------- 统计卡片（仿服务监控） ---------- */
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  flex-shrink: 0;
  margin-top: 10px;
}
.stat-card {
  position: relative;
  min-height: 88px;
  padding: 14px 18px;
  overflow: hidden;
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--default-box-color);
  box-shadow: 0 3px 10px rgba(56, 87, 105, 0.06);
}
.stat-card::before {
  position: absolute;
  inset: 0 auto 0 0;
  width: 3px;
  content: "";
  background: var(--theme-color);
}
.stat-card--green::before {
  background: var(--art-success);
}
.stat-card--purple::before {
  background: #8d83d8;
}
.stat-card--red::before {
  background: var(--art-danger);
}
.stat-card__title {
  display: flex;
  align-items: center;
  gap: 7px;
  color: var(--art-gray-600);
  font-size: 15px;
}
.stat-card__title i {
  position: absolute;
  right: -25px;
  bottom: -35px;
  width: 82px;
  height: 82px;
  border: 1px solid color-mix(in srgb, var(--theme-color) 14%, transparent);
  border-radius: 50%;
}
.stat-card__help {
  display: grid;
  place-items: center;
  width: 17px;
  height: 17px;
  color: var(--theme-color);
  border: 1px solid color-mix(in srgb, var(--theme-color) 45%, transparent);
  border-radius: 50%;
  font-size: 11px;
}
.stat-card > strong {
  display: block;
  margin: 7px 0 0 26px;
  color: var(--art-gray-900);
  font-size: 29px;
  line-height: 1;
}
.stat-card__icon {
  position: absolute;
  top: 19px;
  right: 23px;
  display: grid;
  place-items: center;
  width: 43px;
  height: 43px;
  color: var(--theme-color);
  border-radius: 12px;
  background: linear-gradient(
    135deg,
    color-mix(in srgb, var(--theme-color) 12%, var(--default-box-color)),
    color-mix(in srgb, var(--theme-color) 8%, var(--default-box-color))
  );
}
.stat-card__icon :deep(svg) {
  width: 27px;
  height: 27px;
}
.stat-card--green .stat-card__icon {
  color: var(--art-success);
}
.stat-card--purple .stat-card__icon {
  color: #8c83d8;
}
.stat-card--red .stat-card__icon {
  color: var(--art-danger);
}

/* ---------- 内容区 ---------- */
.dashboard-layout {
  display: grid;
  grid-template-columns: minmax(360px, 0.96fr) minmax(570px, 1.45fr);
  grid-template-rows: 176px minmax(260px, 1fr);
  gap: 10px;
  flex: 1;
  min-height: 0;
  margin-top: 10px;
}
.dashboard-card {
  min-width: 0;
  overflow: hidden;
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--default-box-color);
  box-shadow: 0 3px 10px rgba(56, 87, 105, 0.05);
}
.dashboard-card :deep(.ss-card__body) {
  width: 100%;
  height: 100%;
  padding: 0;
  box-sizing: border-box;
}
.flow-card {
  grid-row: 1 / 3;
}
.flow-card :deep(.ss-card__body),
.duration-card :deep(.ss-card__body) {
  display: flex;
  flex-direction: column;
  min-height: 0;
}

/* ---------- 卡片标题（仿服务监控） ---------- */
.card-heading,
.table-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 10px;
  padding: 0 14px;
}
.card-heading h2,
.table-heading h2 {
  margin: 0;
  color: var(--art-gray-900);
  font-size: 15px;
  font-weight: 600;
}
.card-heading h2::before,
.table-heading h2::before {
  display: inline-block;
  width: 4px;
  height: 15px;
  margin-right: 8px;
  vertical-align: -2px;
  border-radius: 2px;
  content: "";
  background: var(--theme-color);
}
.card-heading > span {
  color: var(--art-gray-500);
  font-size: 9px;
}
.card-heading > :deep(.el-icon) {
  color: var(--art-gray-500);
}

/* ---------- 流程拓扑 ---------- */
.flow-content {
  flex: 1;
  min-height: 0;
  padding: 5px 11px 9px;
  box-sizing: border-box;
}
.flow-canvas {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 260px;
  overflow: hidden;
}
.flow-lines {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: visible;
}
.flow-lines path {
  fill: none;
  stroke: #8bb2ba;
  stroke-width: 1.6;
  vector-effect: non-scaling-stroke;
}
.flow-node {
  position: absolute;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 105px;
  height: 35px;
  border-radius: 20px;
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  box-shadow: 0 4px 8px color-mix(in srgb, var(--theme-color) 12%, transparent);
}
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
.flow-center-node {
  position: absolute;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44px;
  height: 44px;
  border: 3px solid var(--default-box-color);
  border-radius: 50%;
  color: #fff;
  box-shadow: 0 3px 8px color-mix(in srgb, var(--theme-color) 20%, transparent);
  transform: translate(-50%, -50%);
}
.flow-center-node :deep(svg) {
  width: 23px;
  height: 23px;
}
.center-node--blue { background: var(--theme-color); }
.center-node--green { background: var(--art-success); }
.center-node--red { background: var(--art-danger); }
.center-node--first { top: 31%; left: 54%; }
.center-node--second { top: 54%; left: 56%; }
.center-node--document { top: 42%; left: 75%; }
.center-node--success { top: 76%; left: 57%; width: 43px; height: 43px; font-size: 10px; }
.center-node--error { top: 63%; left: 79%; }
.flow-alert {
  position: absolute;
  display: grid;
  place-items: center;
  width: 15px;
  height: 15px;
  border-radius: 50%;
  color: #fff;
  background: var(--art-danger);
  font-size: 10px;
  font-weight: 700;
}
.flow-alert--one { top: 58%; left: 65%; }
.flow-alert--two { top: 71%; left: 68%; }

/* ---------- 运行耗时 ---------- */
.duration-card {
  overflow: hidden;
}
.duration-content {
  display: flex;
  flex: 1;
  min-height: 0;
  padding: 9px 13px 7px;
  box-sizing: border-box;
}
.duration-summary {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48%;
  min-width: 250px;
  border-right: 1px solid var(--default-border);
}
.duration-gauge {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 87px;
  height: 87px;
  margin-right: 10%;
  border: 8px solid color-mix(in srgb, var(--theme-color) 12%, var(--default-box-color));
  border-top-color: var(--theme-color);
  border-right-color: var(--theme-color);
  border-radius: 50%;
  transform: rotate(35deg);
}
.duration-gauge::after {
  position: absolute;
  inset: -8px;
  border: 2px solid transparent;
  border-bottom-color: var(--theme-color);
  border-radius: 50%;
  content: "";
  transform: rotate(40deg);
}
.duration-gauge span,
.duration-gauge small {
  transform: rotate(-35deg);
}
.duration-gauge span {
  color: var(--art-gray-900);
  font-size: 19px;
  font-weight: 700;
}
.duration-gauge small {
  margin-top: 2px;
  color: var(--art-gray-600);
  font-size: 9px;
}
.duration-metrics {
  display: flex;
  flex-direction: column;
  gap: 7px;
  color: var(--art-gray-600);
  font-size: 9px;
}
.duration-metrics p {
  display: grid;
  grid-template-columns: 11px auto;
  align-items: center;
  gap: 4px;
  margin: 0;
  white-space: nowrap;
}
.duration-metrics strong {
  grid-column: 2;
  color: var(--art-gray-900);
  font-size: 17px;
  line-height: 1;
}
.metric-dot,
.metric-line {
  display: inline-block;
  grid-row: 1 / 3;
  width: 9px;
  height: 9px;
  border-radius: 50%;
}
.metric-line {
  width: 15px;
  height: 3px;
  border-radius: 0;
}
.metric-dot--blue { background: var(--theme-color); }
.metric-line--green { background: var(--art-success); }
.metric-line--gray { background: var(--art-gray-400); }
.duration-chart {
  flex: 1;
  min-width: 0;
  height: 100%;
}

/* ---------- 流程实例列表（仿服务监控表格） ---------- */
.bottom-right-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 200px;
  gap: 10px;
  min-width: 0;
  min-height: 0;
}
.process-table-card {
  display: flex;
  flex-direction: column;
  min-height: 0;
}
.process-table-card :deep(.ss-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-height: 0;
}
.table-actions {
  display: flex;
  gap: 8px;
}
.table-actions :deep(.ss-button) {
  min-width: 49px;
}
.table-wrap {
  flex: 1;
  min-height: 0;
  padding: 0 8px 8px;
  overflow: hidden;
}
.table-wrap :deep(.el-table) {
  font-size: 11px;
}
.table-wrap :deep(.el-table th.el-table__cell) {
  height: 31px;
  padding: 0;
  color: var(--art-gray-700);
  background: var(--art-gray-200);
  font-weight: 600;
}
.table-wrap :deep(.el-table td.el-table__cell) {
  height: 31px;
  padding: 0;
  color: var(--art-gray-800);
}

/* ---------- 异常告警（仿服务监控右侧面板） ---------- */
.alarm-card {
  min-height: 0;
  overflow-y: auto;
}
.alarm-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 10px;
  padding: 0 14px;
}
.alarm-heading h2 {
  margin: 0;
  color: var(--art-gray-900);
  font-size: 15px;
}
.alarm-heading h2::before {
  display: inline-block;
  width: 4px;
  height: 15px;
  margin-right: 8px;
  vertical-align: -2px;
  border-radius: 2px;
  content: "";
  background: var(--theme-color);
}
.alarm-heading span {
  color: var(--art-gray-500);
  font-size: 16px;
}
.alarm-panel {
  padding: 10px;
}
.alarm-search {
  margin: 0 0 8px;
}
.alarm-search :deep(.el-input__wrapper) {
  min-height: 25px;
  background: var(--art-gray-200);
  box-shadow: none;
}
.alarm-search :deep(.el-input__inner) {
  font-size: 10px;
}
.alarm-item {
  display: flex;
  align-items: center;
  min-height: 35px;
  gap: 5px;
  color: var(--art-gray-800);
  font-size: 12px;
  border-bottom: 1px solid var(--default-border);
}
.alarm-item b {
  margin-left: auto;
  color: var(--art-gray-500);
  font-size: 11px;
  font-weight: 400;
}
.alarm-item :deep(.el-checkbox) {
  margin-right: 0;
}
.alarm-icon {
  flex-shrink: 0;
  font-size: 15px;
}
.alarm-icon--warning { color: var(--art-warning); }
.alarm-icon--danger { color: var(--art-danger); }
.alarm-icon--success { color: var(--art-success); }
.alarm-icon--info { color: var(--theme-color); }
.alarm-icon--primary { color: var(--theme-color); }
.alarm-summary {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 16px;
  padding: 8px 6px;
  color: var(--art-success);
  border-radius: 4px;
  background: color-mix(
    in srgb,
    var(--art-success) 12%,
    var(--default-box-color)
  );
  font-size: 10px;
}
.alarm-summary :deep(svg) {
  font-size: 14px;
}

/* ---------- 响应式 ---------- */
@media (max-width: 1300px) {
  .monitor-toolbar h1 {
    display: none;
  }
}
@media (max-width: 1200px) {
  .toolbar-select {
    width: 92px;
  }
  .toolbar-input {
    width: 105px;
  }
  .dashboard-layout {
    grid-template-columns: minmax(320px, 0.88fr) minmax(500px, 1.35fr);
  }
  .duration-summary {
    min-width: 225px;
  }
  .duration-gauge {
    margin-right: 9px;
  }
}
@media (max-width: 900px) {
  .process-monitor-page {
    overflow: auto;
  }
  .monitor-toolbar {
    flex-wrap: wrap;
    padding: 6px 8px;
    row-gap: 6px;
  }
  .stats-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .dashboard-layout {
    display: flex;
    flex-direction: column;
    min-height: 1050px;
  }
  .flow-card {
    min-height: 390px;
  }
  .duration-card {
    flex: 0 0 176px;
  }
  .bottom-right-grid {
    min-height: 300px;
  }
}
@media (max-width: 600px) {
  .stats-grid {
    grid-template-columns: 1fr;
  }
  .bottom-right-grid {
    grid-template-columns: 1fr;
  }
  .alarm-card {
    min-height: 240px;
  }
  .duration-summary {
    min-width: 210px;
  }
  .duration-gauge {
    width: 72px;
    height: 72px;
  }
}
</style>
