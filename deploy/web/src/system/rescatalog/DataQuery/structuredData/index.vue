<script lang="ts" setup>
import { ElMessage } from "element-plus";

import {
    treeData,
    handleNodeClick,
    loadNode,
    handleDownload,
    currentPage,
    total,
    pageSize,
    handleCurrentChange,
    gridColArray,
    gridData,
    root_id,
} from "./index";
import { Fold, Expand } from "@element-plus/icons-vue";

const isExpanded = ref(true)

const toggleExpand = () => {
    isExpanded.value = !isExpanded.value
}

// ===== 详情（占位数据，后续可对接所选资料集/选中行的元信息） =====
const dbInstance = ref("ods")
const dataset = ref("xxxx")
const identifier = ref("tos_data1")
const fieldList = ref([
    { en_name: "sex", cn_name: "性别", type: "varchar" },
    { en_name: "name", cn_name: "姓名", type: "varchar" }
])

// ===== 数据查询 =====
interface QueryItem {
    type: string
    dataId: string
    sql: string
}

/** 随机生成 dataId，形如 xxxx.abcde */
const generateDataId = () => {
    const random = Math.random().toString(36).substring(2, 7)
    return `xxxx.${random}`
}

const queryList = ref<QueryItem[]>([
    {
        type: "database",
        dataId: generateDataId(),
        sql: "select * from tos_data1"
    }
])

const handleAddQuery = () => {
    queryList.value.push({
        type: "database",
        dataId: generateDataId(),
        sql: ""
    })
}

const handleSaveQuery = () => {
    // TODO: 对接保存接口
    ElMessage.success("保存成功")
}

const handleExecute = (query: QueryItem) => {
    // TODO: 对接执行接口
    ElMessage.info(`执行查询：${query.dataId}`)
}

const handleCopyUrl = async (query: QueryItem) => {
    const baseUrl = window.location.origin
    const url = `${baseUrl}/api/dataQuery/execute?dataId=${encodeURIComponent(
        query.dataId
    )}&sql=${encodeURIComponent(query.sql)}`
    try {
        await navigator.clipboard.writeText(url)
        ElMessage.success("URL 已复制到剪贴板")
    } catch {
        ElMessage.warning("复制失败，请手动复制")
    }
}

const handleDeleteQuery = (idx: number) => {
    queryList.value.splice(idx, 1)
}

onMounted(() => { });
</script>
<template>
    <ss:HViewPort class="h-filein-container" :gap="10" layout="border" :border="false">
        <template #west>
            <div :attrs="{ width: isExpanded ? 260 : 60 }" style="height: 100%">
                <header :style="{
                    padding: isExpanded ? '0px 12px 5px' : '30px 12px 5px',
                    marginBottom: '5px',
                    borderBottom: '1px solid var(--default-border)',
                    color: 'var(--color-g-900)'
                }">
                    资源目录树
                    <div class="icon-wrapper" @click="toggleExpand">
                        <el-icon>
                            <Fold v-if="isExpanded" />
                            <Expand v-else />
                        </el-icon>
                    </div>
                </header>
                <div v-show="isExpanded" style="height: calc(100% - 30px)">
                    <ss:HTreePanel filterable lazy :treeData="treeData" :treeProps="{
                        label: 'text',
                        children: 'children',
                        isLeaf: 'isLeaf',
                    }" @node-click="handleNodeClick" :load="loadNode"></ss:HTreePanel>
                </div>
            </div>
        </template>
        <div class="main-content">
            <!-- 数据列表 -->
            <div class="content-wrapper">
                <div class="cell-header">数据列表</div>
                <div class="re-table" style="height: 100%">
                    <ss:HGridPanel :data="gridData" border highlight-current-row>
                        <ss:HGridColumn type="index" label="序号" width="60" align="center" />
                        <ss:HGridColumn v-for="item in gridColArray" :key="item.prop" :prop="item.prop"
                            :label="item.label" width="130" show-overflow-tooltip />
                        <ss:HGridColumn label="操作" width="200" align="center" fixed="right" v-if="root_id == 'D'">
                            <template #default="{ row }">
                                <div style="
                                        display: flex;
                                        align-items: center;
                                        justify-content: center;
                                        ">
                                    <ss:HButton size="small" type="primary" @click="handleDownload(row)">下载
                                    </ss:HButton>
                                </div>
                            </template>
                        </ss:HGridColumn>
                        <template #paging>
                            <ss:HPagination v-model:current-page="currentPage" v-model:page-size="pageSize"
                                :page-sizes="[10, 20, 50, 100]" :total="total"
                                layout="total, prev, pager, next, jumper" @current-change="handleCurrentChange" />
                        </template>
                    </ss:HGridPanel>
                </div>
            </div>
        </div>
        <template #south>
            <!-- 详情 + 数据查询 -->
            <ss:HViewPort :attrs="{ height: 400 }" class="h-details-container" :border="false" :gap="10" layout="border">
                <!-- 左侧：详情 -->
                <template #west>
                    <div :attrs="{ width: 340 }" class="details-panel" style="width: 320px">
                        <div class="cell-header">详情</div>
                        <div class="details-info">
                            <div class="info-row">数据库实例：<span>{{ dbInstance }}</span></div>
                            <div class="info-row">资料集：<span>{{ dataset }}</span></div>
                            <div class="info-row">标识：<span>{{ identifier }}</span></div>
                        </div>
                        <div class="details-table">
                            <ss:HGridPanel :data="fieldList" border size="small" style="height: 100%">
                                <ss:HGridColumn prop="en_name" label="字段英文名称" />
                                <ss:HGridColumn prop="cn_name" label="字段中文名称" />
                                <ss:HGridColumn prop="type" label="类型" width="80" />
                            </ss:HGridPanel>
                        </div>
                    </div>
                </template>
                <!-- 右侧：数据查询 -->
                <div class="query-panel">
                    <div class="cell-header cell-header--query">
                        <div class="cell-header__buttons">
                            <ss:HButton type="primary" size="small" @click="handleAddQuery">增加查询</ss:HButton>
                            <ss:HButton type="primary" size="small" @click="handleSaveQuery">保存</ss:HButton>
                        </div>
                    </div>
                    <div class="query-content">
                        <div v-for="(query, idx) in queryList" :key="query.dataId" class="query-item">
                            <div class="query-type-info">
                                类型：{{ query.type }}，数据库实例：{{ dbInstance }}&nbsp;&nbsp;dataId：{{ query.dataId
                                }}<span class="random-hint">（随机生成）</span>
                            </div>
                            <div class="query-row">
                                <el-input type="textarea" v-model="query.sql" :rows="3" placeholder="请输入 SQL 语句"
                                    class="query-textarea" />
                                <div class="query-actions">
                                    <ss:HButton type="primary" size="small" @click="handleExecute(query)">执行
                                    </ss:HButton>
                                    <ss:HButton type="primary" size="small" @click="handleCopyUrl(query)">url
                                    </ss:HButton>
                                    <ss:HButton type="danger" size="small" @click="handleDeleteQuery(idx)">删除
                                    </ss:HButton>
                                </div>
                            </div>
                        </div>
                        <div v-if="queryList.length === 0" class="query-empty">
                            暂无查询，点击"增加查询"开始添加
                        </div>
                    </div>
                </div>
            </ss:HViewPort>
        </template>
    </ss:HViewPort>
</template>
<style scoped lang="scss">
.h-filein-container {
    padding: 15px;
    box-sizing: border-box;
    height: calc(-160px + 100vh) !important;
    background-color: transparent;
}

.h-filein-container :deep(.h-layout-border-center) {
    padding: 0px;
}

.h-filein-container :deep(.h-panel-body) {
    background-color: transparent;
}

header {
    position: relative;
}

.icon-wrapper {
    width: fit-content;
    padding: 4px;
    border-radius: 4px;
    display: flex;
    align-items: center;
    justify-content: center;
    cursor: pointer;
    border: 1px solid transparent;
    position: absolute;
    top: 0px;
    right: 0px;
    transition: all .3s ease-in-out;

    &:hover {
        border-color: #333;

        .el-icon {
            transform: scale(1.2);
        }
    }

    .el-icon {
        transition: all .3s ease-in-out;
    }
}

.main-content {
    height: 100%;

    :deep() {
        .h-vbox-cell {
            background-color: var(--el-bg-color);
            padding: 15px 15px 0px;
        }

        .el-table--fit {
            height: 100%;
        }
    }

    .content-wrapper {
        display: flex;
        flex-direction: column;
        height: 100%;
        overflow: hidden;
    }
}

.cell-header {
    font-weight: 600;
    margin-bottom: 10px;
    padding-bottom: 8px;
    border-bottom: 1px solid var(--default-border);
    color: var(--color-g-900);
    display: flex;
    align-items: center;
    justify-content: space-between;
}

.button-group {
    text-align: center;
    margin-bottom: 10px;
}

.toolbar {
    margin-bottom: 10px;
}

.re-table :deep(.h-vbox-cell) {
    padding: 0px;
    border: none;
}

.status-configured {
    color: #67c23a;
}

.status-unconfigured {
    color: #909399;
}

.form-container :deep(.h-layout-border-center) {
    position: relative;
}

/* ===== 详情面板 ===== */
.details-panel,
.query-panel {
    padding: 15px;
    height: 100%;
    overflow: auto;
    // background: #fff;
    display: flex;
    flex-direction: column;
    box-sizing: border-box;
}

.details-info {
    margin-bottom: 12px;
    font-size: 13px;
    line-height: 1.8;
    color: #606266;
}

.info-row {
    color: var(--el-text-color-regular);
}

.details-info .info-row span {
    color: var(--el-text-color-secondary);
    font-weight: 500;
}

.details-table {
    flex: 1;
    min-height: 0;
}

/* ===== 数据查询面板 ===== */
.cell-header--query {
    justify-content: flex-end;
}

.cell-header__buttons {
    display: flex;
    gap: 8px;
}

.query-content {
    flex: 1;
    overflow: auto;
    padding-top: 8px;
}

.query-item {
    margin-bottom: 12px;
    border: 1px solid var(--default-border);
    border-radius: 4px;
    padding: 10px;
    // background: #fafbfc;
}

.query-type-info {
    font-size: 13px;
    margin-bottom: 8px;
    color: var(--el-text-color-regular);
}

.random-hint {
    color: #f56c6c;
    font-size: 12px;
    margin-left: 4px;
}

.query-row {
    display: flex;
    gap: 10px;
    align-items: stretch;
}

.query-textarea {
    flex: 1;
}

.query-actions {
    display: flex;
    flex-direction: column;
    gap: 6px;
    flex-shrink: 0;
    min-width: 80px;
}

.query-empty {
    padding: 30px 0;
    text-align: center;
    color: #c0c4cc;
    font-size: 13px;
}
</style>
