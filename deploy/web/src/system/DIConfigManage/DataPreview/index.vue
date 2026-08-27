<script lang="ts" setup>
import { Search, RefreshLeft, Plus, Document } from "@element-plus/icons-vue";

import {
  treeData,
  searchForm,
  handleNodeClick,
  query,
  handleReset,
  handleSelectionChange,
  formItemArray,
  loadNode,
  visible,
  mateGridRef,
  open,
  dialogOpen,
  handleSave,
  handleDownload,
  removeItem,
  clearFormItem,
  currentPage,
  total,
  pageSize,
  handleCurrentChange,
  formRef,
  gridColArray,
  gridData,
  gridRef,
  root_id,
  target_connect_id,
  showGraph,
  labelList,
  selectedRescatalog,
  copyApiUrl,
} from "./index";
import { Fold, Expand } from "@element-plus/icons-vue";

import KnowledgeGraph from './kgraph.vue'

const isExpanded = ref(true)

const toggleExpand = () => {
  isExpanded.value = !isExpanded.value
}

onMounted(() => {});
</script>

<template>
  <ss:HViewPort
    class="h-filein-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: isExpanded ? 260 : 60 }" style="height: 100%">
        <header
          :style="{
            padding: isExpanded ? '0px 12px 5px' : '30px 12px 5px',
            marginBottom: '5px',
            borderBottom: '1px solid var(--default-border)',
          }"
          class="header-title"
        >
          资源目录树
          <div class="icon-wrapper" @click="toggleExpand">
            <el-icon><Fold v-if="isExpanded" /> <Expand v-else /></el-icon>
          </div>
        </header>
        <div v-show="isExpanded" style="height: calc(100% - 30px)">
          <ss:HTreePanel
            filterable
            lazy
            :treeData="treeData"
            :treeProps="{
              label: 'text',
              children: 'children',
              isLeaf: 'isLeaf',
            }"
            @node-click="handleNodeClick"
            :load="loadNode"
          ></ss:HTreePanel>
        </div>
      </div>
    </template>
    <div class="main-content">
      <knowledge-graph v-if="showGraph" 
        :rescatalog_id="selectedRescatalog"
        :target_connect_id="target_connect_id"
        :labelList="labelList"
      />
      <ss:HViewPort
        v-else
        class="h-vbox-demo1-container"
        :border="false"
        layout="vbox"
        :gap="10"
      >
        <template #cell-0>
          <div class="cell-header">
            <div>查询条件</div>
            <div>
              <ss:HButton :icon="Plus" @click="open"> 添加条件</ss:HButton>
            </div>
          </div>
          <div class="form-container">
            <ss:HFormPanel
              v-if="formItemArray.length > 0"
              ref="formRef"
              :model="searchForm"
            >
              <ss:HFormItem
                v-for="item in formItemArray"
                :key="item.prop"
                :label="item.label"
                :prop="item.prop"
                label-width="120px"
              >
                <div style="display: flex; gap: 5px; align-items: center">
                  <ss:HInput
                    v-if="item.type === 'text'"
                    v-model="searchForm[item.prop]"
                  />
                  <ss:HInputNumber
                    v-else-if="item.type === 'number'"
                    v-model="searchForm[item.prop]"
                    :type="item.type"
                  ></ss:HInputNumber>
                  <ss:HDatePicker
                    v-else
                    v-model="searchForm[item.prop]"
                    :type="item.type"
                  ></ss:HDatePicker>
                  <el-icon @click="removeItem(item.prop)"><Close /></el-icon>
                </div>
              </ss:HFormItem>
            </ss:HFormPanel>
            <div v-else class="no-condition">
              <div></div>
              暂无查询条件，点击右上角"添加条件"按钮开始
            </div>
          </div>
          <div class="button-group">
            <ss:HButton
              size="small"
              type="primary"
              :icon="Search"
              @click="query"
              >查询</ss:HButton
            >
            <ss:HButton size="small" :icon="RefreshLeft" @click="handleReset"
              >重置</ss:HButton
            >
            <ss:HButton size="small" :icon="RefreshLeft" @click="clearFormItem"
              >清空条件</ss:HButton
            >
            <ss:HButton size="small" :icon="Document" @click="copyApiUrl"
              >复制URL</ss:HButton
            >
          </div>
        </template>
        <template #cell-1>
          <div class="cell-header">采集配置</div>

          <div class="re-table" style="height: calc(100vh - 390px)">
            <ss:HGridPanel :data="gridData" border highlight-current-row>
              <ss:HGridColumn
                type="index"
                label="序号"
                width="60"
                align="center"
              />
              <ss:HGridColumn
                v-for="item in gridColArray"
                :key="item.prop"
                :prop="item.prop"
                :label="item.label"
                width="130"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                label="操作"
                width="200"
                align="center"
                fixed="right"
                v-if="root_id=='D'"
              >
                <template #default="{ row }">
                  <div
                    style="
                      display: flex;
                      align-items: center;
                      justify-content: center;
                    "
                  >
                    <ss:HButton
                      size="small"
                      type="primary"
                      @click="handleDownload(row)"
                      >下载</ss:HButton
                    >
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HPagination
                  v-model:current-page="currentPage"
                  v-model:page-size="pageSize"
                  :page-sizes="[10, 20, 50, 100]"
                  :total="total"
                  layout="total, prev, pager, next, jumper"
                  @current-change="handleCurrentChange"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </template>
      </ss:HViewPort>
    </div>
    <ss:HDialog
      v-model="visible"
      title="选择查询字段"
      width="1000px"
      :close-on-click-modal="false"
      @open="dialogOpen"
    >
      <div style="height: 512px">
        <ss:HGridPanel
          @selection-change="handleSelectionChange"
          row-key="metadata_id"
          border
          ref="gridRef"
          highlight-current-row
        >
          <ss:HGridColumn
            type="selection"
            reserve-selection
            width="60"
            align="center"
          />
          <ss:HGridColumn
            prop="in_file_config_name"
            label="状态"
            min-width="80"
            show-overflow-tooltip
          />
          <ss:HGridColumn
            prop="metadata_code"
            label="字段名"
            min-width="120"
            show-overflow-tooltip
          />
          <ss:HGridColumn
            prop="metadata_name"
            label="中文名"
            min-width="120"
            show-overflow-tooltip
          />
          <ss:HGridColumn
            prop="metadata_name_en"
            label="英文名"
            min-width="120"
            show-overflow-tooltip
          />
          <ss:HGridColumn
            prop="metadata_type"
            label="分类"
            min-width="100"
            show-overflow-tooltip
          />
          <ss:HGridColumn
            prop="data_type"
            label="数据类型"
            min-width="100"
            show-overflow-tooltip
          />
          <ss:HGridColumn
            prop="data_length"
            label="数据长度"
            min-width="120"
            show-overflow-tooltip
          />
          <template #paging>
            <ss:HGridPaging :ref="(ref: any) => (mateGridRef = ref)" />
          </template>
        </ss:HGridPanel>
      </div>
      <template #footer>
        <ss:HButton @click="visible = false">取消</ss:HButton>
        <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
      </template>
    </ss:HDialog>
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

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--art-gray-900);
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
    border-color: var(--el-border-color);
    .el-icon {
      transform: scale(1.2);
    }
  }

  .el-icon {
    transition: all .3s ease-in-out;
  }
}

.main-content {
  :deep() {
    .h-vbox-cell {
      background-color: var(--el-bg-color);
      padding: 15px 15px 0px;
    }
  }
}

.no-condition {
  color: var(--art-gray-600);
}

.cell-header {
  font-weight: 600;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--el-border-color);
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: var(--art-gray-900);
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
</style>
