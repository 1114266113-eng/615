<script lang="ts" setup>
import { onBeforeUnmount, onMounted } from "vue";
import {
  Monitor,
  Search,
  Refresh,
  WarningFilled,
  CircleCheck,
  Document,
  Bell,
} from "@element-plus/icons-vue";
import {
  alarmRows,
  filteredRows,
  handleAlarm,
  handleQuery,
  handleReset,
  handleResize,
  handleView,
  latencyChartRef,
  renderCharts,
  searchForm,
  stats,
  trendChartRef,
  unLoad,
} from "./index";

onMounted(() => {
  renderCharts();
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(unLoad);
</script>

<template>
  <ss:HViewPort class="service-monitor-viewport" :border="false">
    <div class="monitor-page">
      <header class="monitor-toolbar">
        <div class="toolbar-left">
          <strong class="toolbar-label">服务监控</strong>
          <el-input
            v-model="searchForm.name"
            class="toolbar-input"
            placeholder="服务名称"
            clearable
          />
          <span class="toolbar-text">服务类型</span>
          <el-select
            v-model="searchForm.type"
            class="toolbar-select"
            placeholder="服务类型"
            clearable
          >
            <el-option label="全部类型" value="" />
            <el-option label="12jian" value="12jian" />
            <el-option label="12dint" value="12dint" />
            <el-option label="12tian" value="12tian" />
            <el-option label="12bifon" value="12bifon" />
          </el-select>
          <span class="toolbar-text">运行状态</span>
          <el-select
            v-model="searchForm.status"
            class="toolbar-select toolbar-select--status"
            placeholder="运行状态"
            clearable
          >
            <el-option label="运行中" value="running" />
            <el-option label="异常中" value="error" />
          </el-select>
          <span class="toolbar-text">所属系统</span>
          <el-select
            v-model="searchForm.system"
            class="toolbar-select toolbar-select--system"
            placeholder="所属系统"
            clearable
          >
            <el-option label="全部系统" value="" />
            <el-option label="数据中台" value="data" />
            <el-option label="业务中台" value="business" />
          </el-select>
        </div>
        <h1>服务监控</h1>
        <div class="toolbar-right">
          <span class="toolbar-text">时间范围</span>
          <el-select
            v-model="searchForm.timeRange"
            class="toolbar-select toolbar-select--time"
            placeholder="查询范围"
            clearable
          >
            <el-option label="近7天" value="7" />
            <el-option label="近30天" value="30" />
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

      <div class="monitor-content">
        <main class="monitor-main">
          <section class="stats-grid" aria-label="服务统计">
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
                <el-icon v-if="item.icon === 'service'"><Document /></el-icon>
                <el-icon v-else-if="item.icon === 'running'"><Bell /></el-icon>
                <el-icon v-else-if="item.icon === 'stopped'"
                  ><Monitor
                /></el-icon>
                <el-icon v-else><WarningFilled /></el-icon>
              </span>
            </div>
          </section>

          <section class="charts-grid flex-2">
            <ss:HCard class="monitor-card chart-card" shadow="never">
              <div class="h-full flex flex-col">
                <div class="card-heading">
                  <h2>服务调用趋势</h2>
                  <el-select
                    size="small"
                    model-value="调用"
                    class="chart-filter"
                    ><el-option label="调用" value="调用"
                  /></el-select>
                </div>
                <div
                  ref="trendChartRef"
                  class="chart-box flex-1 mt-[10px]"
                ></div>
              </div>
            </ss:HCard>
            <ss:HCard class="monitor-card chart-card" shadow="never">
              <div class="h-full flex flex-col">
                <div class="card-heading">
                  <h2>接口响应耗时</h2>
                  <el-select
                    size="small"
                    model-value="平均耗时"
                    class="chart-filter"
                    ><el-option label="平均耗时" value="平均耗时"
                  /></el-select>
                </div>
                <div
                  ref="latencyChartRef"
                  class="chart-box flex-1 mt-[10px]"
                ></div>
              </div>
            </ss:HCard>
          </section>

          <ss:HCard class="monitor-card service-table-card" shadow="never">
            <div class="h-full flex flex-col">
              <div class="table-heading">
                <h2>服务实例列表</h2>
                <div class="table-actions">
                  <ss:HButton size="small" @click="handleQuery">查看</ss:HButton
                  ><ss:HButton size="small" type="primary" @click="handleReset"
                    >重启</ss:HButton
                  >
                </div>
              </div>
              <div class="table-wrap mt-[10px]">
                <ss:HGridPanel
                  :data="filteredRows"
                  border
                  stripe
                  highlight-current-row
                >
                  <ss:HGridColumn
                    prop="name"
                    label="服务名称"
                    min-width="145"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    prop="instanceId"
                    label="实例ID"
                    min-width="100"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    prop="type"
                    label="服务类型"
                    min-width="92"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    prop="status"
                    label="运行状态"
                    min-width="88"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    prop="runTime"
                    label="运行状态"
                    min-width="88"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    prop="cpu"
                    label="CPU使用率"
                    min-width="98"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    prop="memory"
                    label="内存使用率"
                    min-width="100"
                    show-overflow-tooltip
                  >
                    <template #default="{ row }"
                      ><ss:HTag
                        :type="row.memory === '异常中' ? 'warning' : 'success'"
                        size="small"
                        >{{ row.memory }}</ss:HTag
                      ></template
                    >
                  </ss:HGridColumn>
                  <ss:HGridColumn
                    prop="health"
                    label="健康检查"
                    min-width="90"
                    show-overflow-tooltip
                  >
                    <template #default="{ row }"
                      ><ss:HTag type="success" size="small"
                        >查看</ss:HTag
                      ></template
                    >
                  </ss:HGridColumn>
                  <ss:HGridColumn
                    prop="report"
                    label="最近上报"
                    min-width="88"
                    show-overflow-tooltip
                  />
                  <ss:HGridColumn
                    label="操作"
                    min-width="130"
                    fixed="right"
                    align="center"
                  >
                    <template #default="{ row }"
                      ><div class="row-actions">
                        <ss:HButton
                          size="small"
                          type="primary"
                          plain
                          @click="handleView(row)"
                          >查看</ss:HButton
                        ><ss:HButton
                          size="small"
                          type="danger"
                          plain
                          @click="handleAlarm(row)"
                          >告警</ss:HButton
                        >
                      </div></template
                    >
                  </ss:HGridColumn>
                </ss:HGridPanel>
              </div>
            </div>
          </ss:HCard>
        </main>

        <aside class="alarm-panel">
          <div class="alarm-heading">
            <h2>今日告警</h2>
            <span>×</span>
          </div>
          <el-input class="alarm-search" placeholder="今日日期" readonly />
          <div
            v-for="item in alarmRows"
            :key="`${item.label}-${item.count}`"
            class="alarm-item"
          >
            <el-checkbox v-model="item.checked" />
            <el-icon :class="`alarm-icon alarm-icon--${item.type}`"
              ><WarningFilled
            /></el-icon>
            <span>{{ item.label }}</span>
            <b>{{ item.count }}</b>
          </div>
          <div class="alarm-summary">
            <el-icon><CircleCheck /></el-icon><span>今日告警已处理 86%</span>
          </div>
        </aside>
      </div>
    </div>
  </ss:HViewPort>
</template>

<style lang="scss" scoped>
.service-monitor-viewport {
  width: 100%;
  height: calc(100vh - 119px);
  min-height: 0;
  background: var(--default-bg-color);
}
.monitor-page {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100%;
  min-height: 0;
  padding: 0 10px 10px;
  box-sizing: border-box;
  color: var(--art-gray-900);
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
  background: var(--default-bg-color);
  overflow: auto;
}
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
  gap: 10px;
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
  width: 125px;
}
.toolbar-select {
  width: 105px;
}
.toolbar-select--status {
  width: 96px;
}
.toolbar-select--system {
  width: 100px;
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
.monitor-content {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 200px;
  gap: 10px;
  flex: 1;
  min-height: 0;
  padding-top: 10px;
}
.monitor-main {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-width: 0;
  min-height: 0;
}
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
  flex-shrink: 0;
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
.stat-card--teal::before {
  background: var(--art-success);
}
.stat-card--purple::before {
  background: #8d83d8;
}
.stat-card--orange::before {
  background: var(--art-warning);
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
.stat-card--teal .stat-card__icon {
  color: var(--art-success);
}
.stat-card--purple .stat-card__icon {
  color: #8c83d8;
}
.stat-card--orange .stat-card__icon {
  color: var(--art-warning);
}
.monitor-card {
  min-width: 0;
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--default-box-color);
  box-shadow: 0 3px 10px rgba(56, 87, 105, 0.05);
}
.monitor-card :deep(.ss-card__body) {
  width: 100%;
  height: 100%;
  padding: 0;
  box-sizing: border-box;
}
.charts-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
  // flex: 0 0 174px;
  min-height: 200px;
}
.chart-card {
  overflow: hidden;
}
.card-heading,
.table-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 10px;
  padding: 0 14px;
  // border-bottom: 1px solid var(--default-border);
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
.chart-filter {
  width: 68px;
}
.chart-filter :deep(.el-select__wrapper) {
  min-height: 24px;
  padding: 0 7px;
  font-size: 10px;
}
.chart-box {
  width: 100%;
  // height: calc(100% - 10px);
  height: 0;
}
.service-table-card {
  display: flex;
  flex: 3;
  flex-direction: column;
  min-height: 185px;
  overflow: hidden;
}
.service-table-card :deep(.ss-card__body) {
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
  // height: 500px;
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
.row-actions {
  display: flex;
  justify-content: center;
  gap: 5px;
}
.row-actions :deep(.ss-button) {
  padding: 3px 7px;
  font-size: 10px;
}
.alarm-panel {
  min-width: 0;
  padding: 10px 10px;
  // border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--default-box-color);
  box-shadow: 0 3px 10px rgba(56, 87, 105, 0.05);
}
.alarm-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 1px 10px;
  // border-bottom: 1px solid var(--default-border);
}
.alarm-heading h2 {
  margin: 0;
  color: var(--art-gray-900);
  font-size: 15px;
}
.alarm-heading span {
  color: var(--art-gray-500);
  font-size: 16px;
}
.alarm-search {
  margin: 10px 0 8px;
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
.alarm-icon--warning {
  color: var(--art-warning);
}
.alarm-icon--danger {
  color: var(--art-danger);
}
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
.service-monitor-viewport section {
  padding: 0;
}
</style>
