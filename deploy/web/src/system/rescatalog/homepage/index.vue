<script lang="ts" setup>
import { onMounted, onBeforeUnmount, nextTick } from "vue";
import {
    stats,
    unLoad,
    chartRef,
    tableData,
    compareData,
    handleResize,
    handleViewDetail,
    loadHomePageData,
} from "./index";


onMounted(() => {
    loadHomePageData()
    window.addEventListener("resize", handleResize);
});

onBeforeUnmount(() => {
    unLoad()
});
</script>

<template>
    <div class="homepage-container">
        <ss:HViewPort :border="false" layout="vbox" :gap="12">
            <!-- 顶部 4 个统计卡 -->
            <template #cell-0>
                <ss:HViewPort :border="false" layout="grid" :rows="1" :cols="4" :gap="12">
                    <template v-for="(item, idx) in stats" :key="idx" #[`cell-0-${idx}`]>
                        <div class="stat-card">
                            <div class="stat-card__label">{{ item.label }}</div>
                            <div class="stat-card__value">
                                <span class="stat-card__num">{{ item.value }}</span>
                                <span class="stat-card__unit" v-if="item.unit">{{ item.unit }}</span>
                            </div>
                        </div>
                    </template>
                </ss:HViewPort>
            </template>

            <!-- 业务系统数据来源对比（柱状图） -->
            <template #cell-1>
                <ss:HPanel class="chart-panel" :attrs="{ flex: 1.5 }">
                    <template #default>
                        <div class="chart-panel__header">
                            <span class="chart-panel__title">业务系统数据来源对比</span>
                            <!-- <ss:HButton size="small" type="primary" plain>导出报表</ss:HButton> -->
                        </div>
                        <div ref="chartRef" class="chart-container"></div>
                    </template>
                </ss:HPanel>
            </template>

            <!-- 业务系统最近采集情况（表格） -->
            <template #cell-2>
                <ss:HPanel class="table-panel" :bodyPadding="0" :attrs="{ flex: 1 }">
                    <ss:HGridPanel :data="tableData">
                        <ss:HGridColumn prop="businessSystemName" label="业务系统名称">
                            <template #default="{ row }">
                                <span class="dot" :style="{ background: '#67c23a' }"></span>
                                {{ row.businessSystemName }}
                            </template>
                        </ss:HGridColumn>
                        <ss:HGridColumn prop="dataCount" label="数据条数" width="140" />
                        <ss:HGridColumn prop="fileCount" label="文件数量" width="140" />
                        <ss:HGridColumn prop="fileSize" label="文件大小" width="140" />
                        <ss:HGridColumn prop="lastCollectTime" label="最近采集时间" width="180">
                            <template #default="{ row }">
                                <span class="time-text">{{ row.lastCollectTime }}</span>
                            </template>
                        </ss:HGridColumn>
                        <ss:HGridColumn prop="operator" label="操作人" width="100" />
                        <ss:HGridColumn label="操作" width="120" fixed="right">
                            <template #default="{ row }">
                                <a class="link" @click="handleViewDetail(row)">查看详情</a>
                            </template>
                        </ss:HGridColumn>
                    </ss:HGridPanel>
                </ss:HPanel>
            </template>
        </ss:HViewPort>
    </div>
</template>

<style lang="scss" scoped>
.homepage-container {
    padding: 15px;
    box-sizing: border-box;
    height: calc(-119px + 100vh) !important;
    background-color: #F0FEFE;

    :deep() {
        .h-vbox-cell {
            border: none;
        }

        .h-panel-body {
            background-color: transparent;
        }
    }
}



/* ===== 顶部统计卡：浅蓝底 ===== */
.stat-card {
    background: #F7FFFF;
    border: 1px solid #cce6f5;
    border-radius: 6px;
    padding: 16px 20px;
    display: flex;
    flex-direction: column;
    justify-content: center;
    height: 100%;

    &__label {
        font-size: 13px;
        color: #5b7a8f;
        margin-bottom: 8px;
    }

    &__value {
        display: flex;
        align-items: baseline;
        gap: 4px;
    }

    &__num {
        font-size: 26px;
        font-weight: 700;
        color: #1f3a52;
        line-height: 1.2;
    }

    &__unit {
        font-size: 13px;
        color: #5b7a8f;
    }
}

/* ===== 图表区 ===== */
.chart-panel {
    padding: 14px 16px 0;
    :deep(.h-panel-body) {
        background: #FFF;
        border: 1px solid transparent;
        border-radius: 12px;
        box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
        box-sizing: border-box;
    }
}

.chart-panel__header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding-bottom: 8px;
}

.chart-panel__title {
    font-size: 16px;
    font-weight: 600;
    color: #1d3557;
}

.chart-container {
    width: 100%;
    height: calc(100% - 40px);
    min-height: 320px;
}

/* ===== 表格区：深蓝表头 + 白字 ===== */
.table-panel {
    :deep(.el-table) {
        border: none;
    }

    :deep(.el-table__header-wrapper) {

        /* 表头：深蓝底白字 */
        th.el-table__cell {
            background-color: #005876 !important;
            color: #ffffff !important;
            font-weight: 500;
            border-bottom: 1px solid #005876;
        }

        /* 表头单元内容：白色 */
        .cell {
            color: #ffffff;
        }

        .el-table__header {
            border-top-left-radius: 6px;
            border-top-right-radius: 6px;
            overflow: hidden;
        }
    }


    /* 表格行 hover 浅蓝 */
    :deep(.el-table__body-wrapper) {
        tr:hover>td.el-table__cell {
            background-color: #f0f8fc !important;
        }
    }
}

.dot {
    display: inline-block;
    width: 8px;
    height: 8px;
    border-radius: 50%;
    margin-right: 6px;
    vertical-align: middle;
}

/* 最近采集时间：青色高亮 */
.time-text {
    color: #26c6da;
    font-weight: 500;
}

/* 查看详情链接 */
.link {
    color: #409eff;
    cursor: pointer;
    text-decoration: none;

    &:hover {
        text-decoration: underline;
    }
}
</style>
