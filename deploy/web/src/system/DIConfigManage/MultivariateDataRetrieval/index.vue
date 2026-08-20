<script setup lang="ts">
import { computed, ref } from "vue";
import {
  ArrowRight,
  Collection,
  DataAnalysis,
  Document,
  Expand,
  Fold,
  FolderOpened,
  Search,
} from "@element-plus/icons-vue";

interface DataRow {
  id: string;
  title: string;
  type: string;
  source: string;
  updated: string;
  action: string;
}

const isExpanded = ref(true);
const keyword = ref("");
const activeId = ref("1");

const dataRows = ref<DataRow[]>([
  {
    id: "1",
    title: "企业经营指标表",
    type: "DOCX",
    source: "业务系统",
    updated: "2026-03-18",
    action: "查看",
  },
  {
    id: "2",
    title: "用户行为日志",
    type: "DOCX",
    source: "用户中心",
    updated: "2026-03-17",
    action: "查看",
  },
  {
    id: "3",
    title: "用户行为日志",
    type: "PPX",
    source: "业务系统",
    updated: "2026-03-15",
    action: "查看",
  },
  {
    id: "4",
    title: "合同文档集合",
    type: "XLSX",
    source: "档案系统",
    updated: "2026-03-12",
    action: "查看",
  },
  {
    id: "5",
    title: "合品销售清单",
    type: "XCSX",
    source: "供应链平台",
    updated: "2026-03-10",
    action: "查看",
  },
  {
    id: "6",
    title: "产品销用清单",
    type: "日志",
    source: "业务系统",
    updated: "2026-03-09",
    action: "下载",
  },
  {
    id: "7",
    title: "接口调用记录",
    type: "收藏",
    source: "开放服务",
    updated: "2026-03-08",
    action: "收藏",
  },
  {
    id: "8",
    title: "影像元数据文件",
    type: "收藏",
    source: "影像平台",
    updated: "2026-03-06",
    action: "收藏",
  },
]);

const selectedData = computed(() => {
  return (
    dataRows.value.find((item) => item.id === activeId.value) ||
    dataRows.value[0]
  );
});

const filteredRows = computed(() => {
  const value = keyword.value.trim().toLowerCase();
  if (!value) return dataRows.value;
  return dataRows.value.filter((item) =>
    [item.title, item.type, item.source].some((field) =>
      field.toLowerCase().includes(value),
    ),
  );
});

const selectData = (row: DataRow) => {
  activeId.value = row.id;
};

const toggleExpand = () => {
  isExpanded.value = !isExpanded.value;
};

const handleAction = (row: DataRow) => {
  activeId.value = row.id;
};

const rowClassName = ({ row }: { row: DataRow }) =>
  row.id === activeId.value ? "active-data-row" : "";
</script>

<template>
  <ss:HViewPort
    class="multivariate-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: isExpanded ? 440 : 62 }" class="catalog-panel">
        <header class="catalog-header">
          <div class="catalog-title">
            <span class="title-mark"></span>
            多元数据检索
          </div>
          <button
            class="collapse-button"
            type="button"
            aria-label="折叠目录"
            @click="toggleExpand"
          >
            <el-icon><Fold v-if="isExpanded" /><Expand v-else /></el-icon>
          </button>
        </header>

        <div v-show="isExpanded" class="catalog-content">
          <div class="search-bar">
            <ss:HInput
              v-model="keyword"
              clearable
              placeholder="请输入关键词、文件名称、数据编码或来源系统"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </ss:HInput>
            <ss:HButton type="primary" :icon="Search">搜索</ss:HButton>
          </div>

          <div class="list-card">
            <div class="section-heading">
              <span>数据标题</span>
              <div class="heading-actions">
                <ss:HButton size="small" type="primary" :icon="Search"
                  >检索</ss:HButton
                >
                <ss:HButton size="small" plain>高级筛选</ss:HButton>
              </div>
            </div>
            <div class="list-table">
              <ss:HGridPanel
                :data="filteredRows"
                border
                highlight-current-row
                :row-class-name="rowClassName"
                @row-click="selectData"
                height="100%"
              >
                <ss:HGridColumn
                  type="index"
                  label="序号"
                  width="56"
                  align="center"
                />
                <ss:HGridColumn
                  prop="title"
                  label="数据类型"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="type"
                  label="文源系统"
                  align="center"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="updated"
                  label="更新时间"
                  align="center"
                  show-overflow-tooltip
                />
                <ss:HGridColumn
                  prop="action"
                  label="操作"
                  width="60"
                  align="center"
                >
                  <template #default="{ row }">
                    <span
                      class="table-action"
                      @click.stop="handleAction(row)"
                      >{{ row.action }}</span
                    >
                  </template>
                </ss:HGridColumn>

                <template #paging>
                  <ss:HGridPaging dataUrl="" :total="8"/>
                </template>
              </ss:HGridPanel>
            </div>
          </div>
        </div>
      </div>
    </template>

    <div class="main-content">
      <div class="page-heading">
        <div>
          <h1>多元数据检索</h1>
        </div>
        <span class="heading-status"><i></i> 数据服务在线</span>
      </div>

      <div class="detail-card">
        <div class="section-heading detail-heading">
          <div>
            <span>数据详情</span>
            <small>已选择 {{ selectedData.title }}</small>
          </div>
          <div class="heading-actions">
            <ss:HButton size="small" type="primary" :icon="Search"
              >检索</ss:HButton
            >
            <ss:HButton size="small" plain>高级筛选</ss:HButton>
          </div>
        </div>

        <div class="data-overview">
          <div class="data-code-block">
            <div class="data-code-icon">
              <ss:HIcon><Document /></ss:HIcon>
            </div>
            <div>
              <span>数据编码</span>
              <strong>DATA-2026-0318</strong>
            </div>
          </div>
          <div class="data-title-block">
            <span>数据标题</span>
            <strong>{{ selectedData.title }}</strong>
          </div>
          <ss:HTag type="success" effect="light">已发布</ss:HTag>
        </div>

        <div class="metadata-grid">
          <div class="metadata-item">
            <span>数据格式</span><strong>XLSX</strong>
          </div>
          <div class="metadata-item">
            <span>数据类型</span><strong>结构化数据</strong>
          </div>
          <div class="metadata-item">
            <span>文件格式</span><strong>XLSX</strong>
          </div>
          <div class="metadata-item">
            <span>来源系统</span><strong>业务系统</strong>
          </div>
          <div class="metadata-item">
            <span>更新时间</span><strong>2026-03-18 14:30:00</strong>
          </div>
          <div class="metadata-item">
            <span>数据平台</span><strong>业务系统</strong>
          </div>
          <div class="metadata-item">
            <span>文件容量</span><strong>2.4 MB</strong>
          </div>
          <div class="metadata-item metadata-item--wide">
            <span>标签</span><strong>经营、指标、季度、汇总</strong>
          </div>
        </div>

        <div class="preview-area">
          <div class="preview-chart" aria-label="数据预览图表">
            <div class="chart-y-label">数量</div>
            <div class="chart-gridline line-1"></div>
            <div class="chart-gridline line-2"></div>
            <div class="chart-gridline line-3"></div>
            <div class="chart-bars">
              <span style="height: 27%"></span><span style="height: 48%"></span
              ><span style="height: 35%"></span>
              <span style="height: 74%"></span><span style="height: 57%"></span
              ><span style="height: 86%"></span>
              <span style="height: 63%"></span><span style="height: 76%"></span>
            </div>
            <div class="chart-x-labels">
              <span>一季度</span><span>二季度</span><span>三季度</span
              ><span>四季度</span>
            </div>
          </div>
          <div class="preview-copy">
            <div class="preview-copy-title">
              <span class="title-mark"></span>数据摘要
            </div>
            <p>
              企业经营指标数据汇总，包含各业务线的经营情况、季度目标完成情况及趋势变化，可用于经营分析与决策支持。
            </p>
            <div class="tag-line">
              <span>标签：</span><ss:HTag size="small">经营</ss:HTag
              ><ss:HTag size="small">指标</ss:HTag
              ><ss:HTag size="small">季度</ss:HTag
              ><ss:HTag size="small">汇总</ss:HTag>
            </div>
          </div>
        </div>
      </div>

      <section class="related-section">
        <div class="related-heading">
          <h2>相关数据资源</h2>
          <span>基于当前数据智能推荐</span>
        </div>
        <div class="resource-grid">
          <div
            class="resource-card"
            v-for="resource in [
              {
                title: '相关数据监测',
                desc: '同业务领域的指标数据',
                icon: 'folder',
              },
              {
                title: '内开用记录',
                desc: '经营指标调用记录',
                icon: 'analysis',
              },
              {
                title: '内部数据',
                desc: '内部共享数据资源',
                icon: 'collection',
              },
            ]"
            :key="resource.title"
            @click="activeId = activeId"
          >
            <div class="resource-icon">
              <ss:HIcon v-if="resource.icon === 'folder'"
                ><FolderOpened
              /></ss:HIcon>
              <ss:HIcon v-else-if="resource.icon === 'analysis'"
                ><DataAnalysis
              /></ss:HIcon>
              <ss:HIcon v-else><Collection /></ss:HIcon>
            </div>
            <div class="resource-copy">
              <strong>{{ resource.title }}</strong
              ><span>{{ resource.desc }}</span>
            </div>
            <el-icon class="resource-link"><ArrowRight /></el-icon>
          </div>
        </div>
      </section>
    </div>
  </ss:HViewPort>
</template>

<style scoped lang="scss">
.multivariate-container {
  --page-bg: var(--default-bg-color);
  --panel-bg: var(--default-box-color);
  --line: var(--default-border);
  --line-light: var(--default-border);
  --text: var(--art-gray-900);
  --muted: var(--art-gray-600);
  --blue: var(--theme-color);
  --blue-dark: var(--theme-color);
  box-sizing: border-box;
  height: calc(100vh - 119px) !important;
  min-height: 560px;
  padding: 15px;
  color: var(--text);
  background: var(--page-bg);
  font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
}

.multivariate-container :deep(.h-layout-border-center),
.multivariate-container :deep(.h-panel-body) {
  padding: 0;
  background: transparent;
}

.catalog-panel {
  height: 100%;
  overflow: hidden;
//   border: 1px solid var(--line);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--panel-bg);
  transition: width 0.25s ease;
}

.catalog-header {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 48px;
  padding: 0 15px;
  border-bottom: 1px solid var(--line);
}

.catalog-title,
.page-heading h1 {
  color: var(--text);
  font-size: 19px;
  font-weight: 700;
}

.title-mark {
  display: inline-block;
  width: 4px;
  height: 18px;
  margin-right: 8px;
  vertical-align: -2px;
  border-radius: 3px;
  background: var(--blue);
}

.collapse-button {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  padding: 0;
  border: 0;
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  color: var(--muted);
  background: transparent;
  cursor: pointer;
}

.collapse-button:hover {
  color: var(--blue);
  background: color-mix(in srgb, var(--theme-color) 10%, var(--default-box-color));
}

.catalog-content {
  height: calc(100% - 49px);
  padding: 10px;
  box-sizing: border-box;
  overflow: hidden;
}

.search-bar {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 10px;
}

.search-bar :deep(.h-input),
.search-bar :deep(.el-input) {
  flex: 1;
  min-width: 0;
}

.search-bar :deep(.el-input__wrapper) {
  box-shadow: 0 0 0 1px var(--line) inset;
}

.search-bar :deep(.el-button) {
  height: 32px;
  padding: 0 16px;
}

.list-card,
.detail-card {
  border: 1px solid var(--line);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--panel-bg);
}

.list-card {
  height: calc(100% - 42px);
  overflow: hidden;
}

.section-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 48px;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
  color: var(--text);
  font-size: 15px;
  font-weight: 700;
}

.heading-actions {
  display: flex;
  gap: 7px;
  align-items: center;
}

.heading-actions :deep(.el-button + .el-button) {
  margin-left: 0;
}

.heading-actions :deep(.el-button) {
  padding: 6px 10px;
}

.list-table {
  height: calc(100% - 48px);
  overflow: hidden;
}

.list-table :deep(.el-table) {
  height: 100%;
  color: var(--text);
  font-size: 13px;
}

.list-table :deep(.el-table th.el-table__cell) {
  color: var(--art-gray-700);
  background: var(--art-gray-200);
  font-weight: 600;
}

.list-table :deep(.el-table td.el-table__cell),
.list-table :deep(.el-table th.el-table__cell) {
  padding: 9px 0;
}

.list-table :deep(.active-data-row td.el-table__cell) {
  color: var(--blue-dark);
  background: color-mix(in srgb, var(--theme-color) 10%, var(--default-box-color));
}

.table-action {
  color: var(--blue-dark);
  cursor: pointer;
}

.table-action:hover {
  text-decoration: underline;
}

.list-footer {
  display: flex;
  align-items: center;
  height: 42px;
  gap: 9px;
  padding: 0 13px;
  box-sizing: border-box;
  border-top: 1px solid var(--line);
  color: var(--muted);
  font-size: 12px;
}

.page-arrow,
.page-number {
  display: grid;
  place-items: center;
  width: 25px;
  height: 25px;
  padding: 0;
  border: 1px solid var(--line);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  color: var(--muted);
  background: var(--default-box-color);
}

.page-arrow {
  margin-left: auto;
  cursor: pointer;
}

.page-number.active {
  color: #fff;
  border-color: var(--blue);
  background: var(--blue);
}

.page-total,
.page-size {
  color: var(--art-gray-500);
}

.main-content {
  display: flex;
  min-width: 0;
  height: 100%;
  flex-direction: column;
  gap: 10px;
  overflow: auto;
}

.page-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 48px;
  padding: 0 16px;
  border: 1px solid var(--line);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--panel-bg);
}

.page-heading h1 {
  display: inline-block;
  margin: 0;
  font-size: 20px;
}

.heading-kicker {
  display: block;
  margin-bottom: 1px;
  color: var(--art-gray-500);
  font-size: 9px;
  letter-spacing: 1.6px;
}

.heading-status {
  color: var(--art-success);
  font-size: 12px;
}

.heading-status i {
  display: inline-block;
  width: 7px;
  height: 7px;
  margin-right: 4px;
  border-radius: 50%;
  background: var(--art-success);
}

.detail-card {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 450px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(53, 87, 111, 0.04);
}

.detail-heading {
  min-height: 54px;
}

.detail-heading small {
  margin-left: 12px;
  color: var(--muted);
  font-size: 12px;
  font-weight: 400;
}

.data-overview {
  display: flex;
  align-items: center;
  gap: 30px;
  min-height: 67px;
  padding: 0 25px;
  border-bottom: 1px solid var(--line-light);
}

.data-code-block,
.data-title-block {
  display: flex;
  align-items: center;
  gap: 10px;
}

.data-code-icon {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  color: var(--blue);
  background: color-mix(in srgb, var(--theme-color) 10%, var(--default-box-color));
}

.data-code-block span,
.data-title-block span,
.metadata-item span {
  display: block;
  margin-bottom: 4px;
  color: var(--muted);
  font-size: 11px;
}

.data-code-block strong,
.data-title-block strong,
.metadata-item strong {
  display: block;
  color: var(--text);
  font-size: 13px;
  font-weight: 500;
}

.data-overview :deep(.el-tag) {
  margin-left: auto;
}

.metadata-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0;
  margin: 0 25px;
  padding: 13px 0 7px;
  border-bottom: 1px solid var(--line-light);
}

.metadata-item {
  min-height: 42px;
  padding: 0 18px 0 0;
}

.metadata-item strong {
  white-space: nowrap;
}

.metadata-item--wide {
  grid-column: span 2;
}

.preview-area {
  flex: 1;
  display: flex;
  align-items: stretch;
  gap: 24px;
  min-height: 150px;
  margin: 13px 25px 17px;
  padding: 14px;
  border: 1px solid var(--line-light);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: linear-gradient(110deg, var(--art-gray-100), var(--default-box-color));
}

.preview-chart {
  position: relative;
  flex: 0 0 42%;
  min-height: 128px;
  overflow: hidden;
  border: 1px solid var(--default-border);
  background: var(--default-box-color);
}

.chart-y-label {
  position: absolute;
  top: 7px;
  left: 9px;
  color: var(--art-gray-500);
  font-size: 9px;
}

.chart-gridline {
  position: absolute;
  right: 12px;
  left: 30px;
  height: 1px;
  border-top: 1px dashed var(--default-border);
}

.line-1 {
  top: 28%;
}
.line-2 {
  top: 51%;
}
.line-3 {
  top: 74%;
}

.chart-bars {
  position: absolute;
  right: 18px;
  bottom: 22px;
  left: 38px;
  display: flex;
  align-items: flex-end;
  justify-content: space-around;
  height: 72%;
}

.chart-bars span {
  width: 8%;
  min-height: 10px;
  border-radius: 2px 2px 0 0;
  background: linear-gradient(color-mix(in srgb, var(--theme-color) 78%, var(--default-box-color)), var(--theme-color));
}

.chart-bars span:nth-child(even) {
  background: color-mix(in srgb, var(--theme-color) 40%, var(--default-box-color));
}

.chart-x-labels {
  position: absolute;
  right: 12px;
  bottom: 5px;
  left: 30px;
  display: flex;
  justify-content: space-around;
  color: var(--art-gray-500);
  font-size: 9px;
}

.preview-copy {
  flex: 1;
  padding: 10px 5px;
}

.preview-copy-title {
  margin-bottom: 12px;
  color: var(--text);
  font-size: 14px;
  font-weight: 600;
}

.preview-copy-title .title-mark {
  height: 13px;
  margin-right: 6px;
}

.preview-copy p {
  margin: 0 0 12px;
  color: var(--art-gray-600);
  font-size: 12px;
  line-height: 1.75;
}

.tag-line {
  display: flex;
  align-items: center;
  gap: 5px;
  color: var(--muted);
  font-size: 11px;
}

.tag-line :deep(.el-tag) {
  height: 22px;
  border-color: color-mix(in srgb, var(--theme-color) 30%, transparent);
  color: var(--blue-dark);
  background: color-mix(in srgb, var(--theme-color) 10%, var(--default-box-color));
}

.related-section {
  flex: none;
  padding: 0 2px 2px;
}

.related-heading {
  display: flex;
  align-items: baseline;
  gap: 10px;
  padding: 0 8px 8px;
}

.related-heading h2 {
  margin: 0;
  color: var(--text);
  font-size: 16px;
}

.related-heading span {
  color: var(--art-gray-500);
  font-size: 11px;
}

.resource-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.resource-card {
  display: flex;
  align-items: center;
  min-height: 68px;
  padding: 11px 15px;
  box-sizing: border-box;
  border: 1px solid var(--line);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  background: var(--panel-bg);
  box-shadow: 0 4px 11px rgba(53, 87, 111, 0.04);
  cursor: pointer;
  transition: all 0.2s ease;
}

.resource-card:hover {
  border-color: color-mix(in srgb, var(--theme-color) 40%, transparent);
  box-shadow: 0 6px 16px color-mix(in srgb, var(--theme-color) 12%, transparent);
  transform: translateY(-1px);
}

.resource-icon {
  display: grid;
  flex: none;
  place-items: center;
  width: 42px;
  height: 42px;
  margin-right: 12px;
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  color: var(--blue);
  background: color-mix(in srgb, var(--theme-color) 10%, var(--default-box-color));
}

.resource-icon :deep(svg) {
  width: 25px;
  height: 25px;
}

.resource-copy {
  min-width: 0;
  flex: 1;
}

.resource-copy strong,
.resource-copy span {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.resource-copy strong {
  margin-bottom: 5px;
  color: var(--text);
  font-size: 13px;
}

.resource-copy span {
  color: var(--art-gray-500);
  font-size: 10px;
}

.resource-link {
  flex: none;
  margin-left: 8px;
  color: var(--art-gray-500);
}
</style>
