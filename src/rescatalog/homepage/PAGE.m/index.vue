<script lang="ts" setup>
import { onBeforeUnmount, onMounted } from "vue";
import { Document, Files, FolderOpened, Tickets } from "@element-plus/icons-vue";
import {
  assetChanges,
  assetDistribution,
  assetPieRef,
  handleResize,
  handleViewDetail,
  renderCharts,
  riskRows,
  serviceCards,
  stats,
  barChartRef,
  outputLineRef,
  unLoad,
  handleClick,
} from "./index";

onMounted(() => {
  renderCharts();
  window.addEventListener("resize", handleResize);
});

onBeforeUnmount(unLoad);
</script>

<template>
  <ss:HViewPort class="homepage-container">
    <div class="w-full h-full flex flex-col p-[10px]">
      <div class="stat-grid" aria-label="核心资产统计">
        <div v-for="item in stats" :key="item.label" class="stat-card" :class="[item?.clickType ? 'cursor-pointer' : '']" shadow="never" @click="handleClick(item?.clickType)">
          <div class="stat-card__icon" :class="`stat-card__icon--${item.icon}`">
            <ss:HIcon v-if="item.icon === 'layers'"><Files /></ss:HIcon>
            <ss:HIcon v-else-if="item.icon === 'book'"><Document /></ss:HIcon>
            <ss:HIcon v-else-if="item.icon === 'project'"><FolderOpened /></ss:HIcon>
            <ss:HIcon v-else><Tickets /></ss:HIcon>
          </div>
          <div class="stat-card__body">
            <div class="stat-card__value-line">
              <strong>{{ item.value }}</strong>
              <span>{{ item.suffix }}</span>
            </div>
            <span class="stat-card__label">{{ item.label }}</span>
            <!-- <span class="stat-card__trend">较上月 {{ item.trend }}</span> -->
          </div>
          <span class="stat-card__corner" aria-hidden="true"></span>
        </div>
      </div>

      <div class="dashboard-grid flex-3">
        <ss:HCard class="dashboard-panel dashboard-panel--overview " shadow="never">
          <div class="h-full w-full flex flex-col">
            <header class="panel-heading">
            <div>
              <!-- <span class="panel-heading__eyebrow">ASSET CENTER</span> -->
              <h2><i></i>核心资产概览</h2>
            </div>
            <!-- <span class="panel-heading__more">实时统计</span> -->
            </header>
          <div class="overview-content">
            <div class="chart-block chart-block--asset">
              <!-- <div class="chart-title">
                <span class="title-dot"></span>项目一名称
              </div> -->
              <div class="asset-summary">
                <div class="asset-chart-wrap">
                  <div ref="assetPieRef" class="chart chart--asset"></div>
                  <div class="chart-center-label">
                    <strong>2,146</strong><span>总资产</span>
                  </div>
                </div>
                <ul class="chart-legend chart-legend--asset">
                  <li v-for="item in assetDistribution" :key="item.name">
                    <span :style="{ background: item.color }"></span>{{ item.name
                    }}<b>{{ item.value }}</b>
                  </li>
                </ul>
              </div>
            </div>
            <div class="chart-block chart-block--bar">
              <div class="chart-title">
                <span class="title-dot"></span>行业规范
              </div>
              <div ref="barChartRef" class="chart chart--bar"></div>
            </div>
          </div>
          </div>
        </ss:HCard>

        <ss:HCard class="dashboard-panel dashboard-panel--output" shadow="never">
          <div class="h-full w-full flex flex-col">
            <header class="panel-heading">
            <div>
              <!-- <span class="panel-heading__eyebrow">PROJECT OUTPUT</span> -->
              <h2><i></i>项目与文档产出</h2>
            </div>
            <!-- <span class="panel-heading__more">近 7 个月</span> -->
          </header>
          <div class="output-content">
            <div class="chart-block chart-block--line">
              <div class="chart-title">
                <span class="title-dot"></span>产出趋势
              </div>
              <div ref="outputLineRef" class="chart chart--line"></div>
            </div>
          </div>
          </div>
        </ss:HCard>
      </div>

      <div class="service-grid" aria-label="资源服务入口">
        <ss:HCard
          v-for="card in serviceCards"
          :key="card.title"
          class="service-card"
          :class="`service-card--${card.color}`"
          shadow="never"
        >
          <div class="service-card__top">
            <div>
              <h3>{{ card.title }}</h3>
              <p>{{ card.description }}</p>
            </div>
            <span
              class="service-card__icon"
              :class="`service-card__icon--${card.icon}`"
            >
              <ss:HIcon v-if="card.icon === 'layers'"><Files /></ss:HIcon>
              <ss:HIcon v-else-if="card.icon === 'book'"><Document /></ss:HIcon>
              <ss:HIcon v-else-if="card.icon === 'project'"><FolderOpened /></ss:HIcon>
              <ss:HIcon v-else><Tickets /></ss:HIcon>
            </span>
          </div>
          <div class="service-card__bottom">
            <div>
              <!-- <strong>{{ card.count }}</strong
              ><span>{{ card.unit }}</span> -->
            </div>
            <ss:HButton
              class="service-card__enter"
              type="primary"
              plain
              size="small"
              @click="handleViewDetail(card.title)"
            >
              进入 <span>→</span>
            </ss:HButton>
          </div>
        </ss:HCard>
      </div>

      <div class="tables-grid flex-2">
        <ss:HCard class="dashboard-panel table-panel" shadow="never">
          <div class="h-full w-full flex flex-col">
            <header class="panel-heading">
            <div>
              <!-- <span class="panel-heading__eyebrow">ACTIVITY LOG</span> -->
              <h2><i></i>资产变更动态列表</h2>
            </div>
            <!-- <ss:HButton link type="primary" class="table-link">查看全部 →</ss:HButton> -->
          </header>
          <div class="table-scroll">
            <ss:HGridPanel
              :data="assetChanges"
              border
              stripe
              class="dashboard-grid-panel"
            >
              <ss:HGridColumn prop="time" label="变更时间" width="150" show-overflow-tooltip />
              <ss:HGridColumn prop="project" label="项目名称" show-overflow-tooltip />
              <ss:HGridColumn prop="asset" label="构件名称" show-overflow-tooltip />
              <ss:HGridColumn prop="type" label="变更类型" width="120" show-overflow-tooltip>
                <template #default="{ row }">
                  <ss:HTag type="info" size="small">{{ row.type }}</ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="operator" label="操作人" width="100" show-overflow-tooltip />
              <ss:HGridColumn prop="status" label="状态" width="100" show-overflow-tooltip>
                <template #default="{ row }">
                  <ss:HTag
                    :type="row.status === '已完成' ? 'success' : 'warning'"
                    size="small"
                  >
                    {{ row.status }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
            </ss:HGridPanel>
          </div>
          </div>
        </ss:HCard>

        <ss:HCard class="dashboard-panel table-panel" shadow="never">
          <div class="h-full w-full flex flex-col">
            <header class="panel-heading">
            <div>
              <!-- <span class="panel-heading__eyebrow">RISK MONITOR</span> -->
              <h2><i></i>风险点列表</h2>
            </div>
            <!-- <ss:HButton link type="primary" class="table-link">风险看板 →</ss:HButton> -->
          </header>
          <div class="table-scroll">
            <ss:HGridPanel
              :data="riskRows"
              border
              stripe
              class="dashboard-grid-panel"
            >
              <ss:HGridColumn prop="level" label="风险等级" show-overflow-tooltip>
                <template #default="{ row }">
                  <ss:HTag
                    :type="row.level === '高' ? 'danger' : row.level === '中' ? 'warning' : 'success'"
                    size="small"
                  >
                    {{ row.level }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn prop="project" label="项目名称" show-overflow-tooltip />
              <ss:HGridColumn prop="message" label="缺失信息" show-overflow-tooltip />
              <ss:HGridColumn prop="status" label="处理状态" show-overflow-tooltip>
                <template #default="{ row }" show-overflow-tooltip>
                  <ss:HTag
                    :type="row.status === '已完成' ? 'success' : 'warning'"
                    size="small"
                  >
                    {{ row.status }}
                  </ss:HTag>
                </template>
              </ss:HGridColumn>
            </ss:HGridPanel>
          </div>
          </div>
        </ss:HCard>
      </div>
    </div>
  </ss:HViewPort>
</template>

<style lang="scss" scoped>
.homepage-container {
  --dashboard-bg: #f5f8fc;
  --panel-bg: rgba(255, 255, 255, 0.96);
  --panel-border: #dfe8f1;
  --text-main: #1e2b3c;
  --text-secondary: #718096;
  --text-light: #9aa9b8;
  --blue: #3b82f6;
  width: 100%;
  height: 100%;
  min-height: 0;
  // min-height: calc(100vh - 119px);
  box-sizing: border-box;
  // padding: 20px 24px 28px;
  overflow: auto;
  color: var(--text-main);
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
  background:
    radial-gradient(circle at 8% 0%, rgba(216, 237, 255, 0.7), transparent 29%),
    var(--dashboard-bg);
}
.homepage-container > div {
  min-height: 0;
}
.dark .homepage-container {
  --dashboard-bg: #091d29;
  --panel-bg: rgba(15, 46, 61, 0.94);
  --panel-border: rgba(93, 172, 190, 0.22);
  --text-main: #d9f4fa;
  --text-secondary: #91b5c0;
  --text-light: #6c909c;
}
.dashboard-grid,
.service-grid,
.tables-grid {
  display: grid;
  gap: 16px;
}
.stat-grid {
  gap: 5%;
  display: flex;
  justify-content: space-between;
}
.stat-card {
  flex: 1;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100px;
  padding: 17px 20px 17px 24px;
  overflow: hidden;
  border: 1px solid var(--panel-border);
  border-radius: 12px;
  background: var(--panel-bg);
  box-shadow: 0 8px 24px rgba(67, 93, 117, 0.08);
  transition:
    transform 0.2s,
    box-shadow 0.2s;
}
.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(67, 93, 117, 0.13);
}
.stat-card::before {
  position: absolute;
  inset: 0 auto 0 0;
  width: 4px;
  content: "";
  background: var(--blue);
}
.stat-card:nth-child(2)::before {
  background: #21b6a8;
}
.stat-card:nth-child(3)::before {
  background: #8b7cf6;
}
.stat-card:nth-child(4)::before {
  background: #f4b740;
}
.stat-card__icon {
  display: grid;
  flex: none;
  place-items: center;
  width: 56px;
  height: 56px;
  // margin-left: 18px;
  color: var(--blue);
  border-radius: 16px;
  background: #eaf2ff;
  box-shadow: inset 0 0 0 1px rgba(59, 130, 246, 0.06);
}
.stat-card__icon :deep(svg),
.service-card__icon :deep(svg) {
  width: 30px;
  height: 30px;
  fill: currentColor;
}
.stat-card :deep(.ss-card__body),
.dashboard-panel :deep(.ss-card__body),
.service-card :deep(.ss-card__body) {
  width: 100%;
  height: 100%;
  padding: 0;
  box-sizing: border-box;
}
.stat-card__icon--book {
  color: #21b6a8;
  background: #e6faf7;
  box-shadow: inset 0 0 0 1px rgba(33, 182, 168, 0.06);
}
.stat-card__icon--project {
  color: #8b7cf6;
  background: #f0edff;
  box-shadow: inset 0 0 0 1px rgba(139, 124, 246, 0.06);
}
.stat-card__icon--file {
  color: #e4a41b;
  background: #fff6df;
  box-shadow: inset 0 0 0 1px rgba(228, 164, 27, 0.08);
}
.stat-card__body {
  display: flex;
  // flex: 1;
  // min-width: 0;
  margin-left: 20%;
  flex-direction: column;
  justify-content: space-between;
  // align-items: center;
}
.stat-card__label {
  display: block;
  // margin-bottom: 6px;
  overflow: hidden;
  color: var(--text-secondary);
  font-size: 14px;
  // line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.stat-card__value-line {
  display: flex;
  align-items: baseline;
  gap: 7px;
}
.stat-card__value-line strong {
  color: var(--text-main);
  font-size: 30px;
  font-weight: 700;
  line-height: 1.05;
  letter-spacing: 0.5px;
}
.stat-card__value-line span {
  color: var(--text-secondary);
  font-size: 13px;
}
.stat-card__trend {
  display: block;
  margin-top: 6px;
  color: #20a77e;
  font-size: 11px;
}
.stat-card__corner {
  position: absolute;
  right: -24px;
  bottom: -27px;
  width: 82px;
  height: 82px;
  border: 1px solid rgba(59, 130, 246, 0.13);
  border-radius: 50%;
}
.dashboard-grid {
  grid-template-columns: minmax(0, 1.65fr) minmax(420px, 1fr);
  flex: 3 1 0%;
  min-height: 0;
  margin-top: 16px;
}
.dashboard-panel {
  position: relative;
  min-width: 0;
  border: 1px solid var(--panel-border);
  border-radius: 12px;
  background: var(--panel-bg);
  box-shadow: 0 7px 20px rgba(67, 93, 117, 0.06);
}
.dashboard-grid > .dashboard-panel {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  overflow: visible;
}
.dashboard-grid > .dashboard-panel :deep(.ss-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
  height: auto;
  min-height: 0;
  overflow: visible;
}
.dashboard-panel::after {
  position: absolute;
  top: -1px;
  left: 22px;
  width: 54px;
  height: 3px;
  border-radius: 0 0 4px 4px;
  content: "";
  background: var(--blue);
}
.panel-heading {
  display: flex;
  flex-shrink: 0;
  align-items: flex-start;
  justify-content: space-between;
  min-height: 65px;
  padding: 16px 20px 7px;
  border-bottom: 1px solid #edf2f6;
}
.dark .panel-heading {
  border-color: rgba(93, 172, 190, 0.13);
}
.panel-heading h2 {
  display: flex;
  align-items: center;
  margin: 3px 0 0;
  color: var(--text-main);
  font-size: 18px;
  font-weight: 700;
}
.panel-heading h2 i {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 9px;
  transform: rotate(45deg);
  border-radius: 1px;
  background: var(--blue);
}
.panel-heading__eyebrow {
  color: var(--text-light);
  font-size: 9px;
  letter-spacing: 1.6px;
}
.panel-heading__more,
.table-link {
  color: var(--text-light);
  font-size: 11px;
}
.table-link {
  padding: 3px 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}
.overview-content,
.output-content {
  display: flex;
  flex: 1;
  height: 0;
  padding: 16px 20px 18px;
}
.chart-block {
  display: flex;
  flex-direction: column;
  min-width: 0;
  height: 100%;
}
.chart-block--asset {
  width: 43%;
  border-right: 1px solid #edf2f6;
}
.chart-block--bar {
  flex: 1;
  padding-left: 22px;
}
.chart-block--line {
  flex: 1;
}
.dark .chart-block--asset {
  border-color: rgba(93, 172, 190, 0.13);
}
.chart-title {
  display: flex;
  // flex-shrink: 0;
  align-items: center;
  color: var(--text-main);
  font-size: 13px;
  font-weight: 600;
}
.title-dot {
  width: 8px;
  height: 8px;
  margin-right: 8px;
  border-radius: 50%;
  background: var(--blue);
  box-shadow: 0 0 0 4px rgba(59, 130, 246, 0.1);
}
.chart {
  display: block;
  flex: 1;
  width: 100%;
  min-height: 0;
  height: 0;
}

// .chart--asset {
//   height: auto;
// }
.asset-summary {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  min-width: 0;
  min-height: 0;
  height: 0;
  margin: 0 20px;
}
.asset-chart-wrap {
  position: relative;
  flex: 0 0 62%;
  width: 100%;
  min-width: 0;
  height: 100%;
  display: flex;
  flex-direction: column;
}
.chart-center-label {
  position: absolute;
  top: 50%;
  left: 50%;
  display: flex;
  flex-direction: column;
  align-items: center;
  transform: translate(-50%, -50%);
  pointer-events: none;
}
.chart-center-label strong {
  color: var(--text-main);
  font-size: 20px;
  line-height: 1.2;
}
.chart-center-label span {
  margin-top: 4px;
  color: var(--text-light);
  font-size: 10px;
  white-space: nowrap;
}
.chart-legend {
  display: grid;
  gap: 6px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.chart-legend li {
  display: flex;
  align-items: center;
  color: var(--text-secondary);
  font-size: 11px;
}
.chart-legend li > span {
  width: 7px;
  height: 7px;
  margin-right: 7px;
  border-radius: 50%;
}
.chart-legend li b {
  margin-left: auto;
  color: var(--text-main);
  font-size: 11px;
  font-weight: 600;
}
.chart-legend--asset {
  flex: 1;
  grid-template-columns: 1fr;
  gap: 10px;
  padding: 0 0 0 12px;
}
.chart--line {
  height: 100%;
}
.service-grid {
  grid-template-columns: repeat(4, minmax(0, 1fr));
  margin-top: 16px;
}
.service-card {
  min-width: 0;
  padding: 18px 20px 14px;
  border: 1px solid var(--panel-border);
  border-radius: 12px;
  background: var(--panel-bg);
  box-shadow: 0 7px 20px rgba(67, 93, 117, 0.06);
}
.service-card__top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  min-height: 58px;
}
.service-card h3 {
  margin: 0 0 7px;
  color: var(--text-main);
  font-size: 17px;
}
.service-card p {
  max-width: 220px;
  margin: 0;
  overflow: hidden;
  color: var(--text-light);
  font-size: 11px;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.service-card__icon {
  display: grid;
  flex: none;
  place-items: center;
  width: 39px;
  height: 39px;
  color: var(--blue);
  border: 1px solid currentColor;
  border-radius: 9px;
  background: #f1f6ff;
}
.service-card__icon :deep(svg) {
  width: 23px;
  height: 23px;
}
.service-card--teal .service-card__icon {
  color: #21b6a8;
  background: #effbf9;
}
.service-card--purple .service-card__icon {
  color: #8b7cf6;
  background: #f5f2ff;
}
.service-card--orange .service-card__icon {
  color: #e4a41b;
  background: #fffaf0;
}
.service-card__bottom {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed #e4ebf1;
}
.dark .service-card__bottom {
  border-color: rgba(93, 172, 190, 0.15);
}
.service-card__bottom strong {
  color: var(--text-main);
  font-size: 21px;
}
.service-card__bottom span {
  margin-left: 4px;
  color: var(--text-light);
  font-size: 11px;
}
.service-card__enter {
  padding: 5px 14px;
  color: var(--blue);
  border-color: #b9d1f8;
  border-radius: 15px;
  background: transparent;
  font-size: 11px;
}
.service-card__enter:hover {
  color: #fff;
  border-color: var(--blue);
  background: var(--blue);
}
.tables-grid {
  grid-template-columns: minmax(0, 1.1fr) minmax(0, 1fr);
  flex: 2 1 0%;
  min-height: 0;
  margin-top: 16px;
}
.table-panel :deep(.ss-card__body) {
  display: flex;
  flex-direction: column;
  // min-height: 244px;
}
.table-scroll {
  flex: 1;
  height: 0;
  padding: 0 13px 13px;
}
.dashboard-grid-panel {
  height: 100%;
}

:deep(.el-card__body) {
  padding: 0;
}
</style>
