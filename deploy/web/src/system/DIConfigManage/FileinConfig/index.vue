<script lang="ts" setup>
import {
  Search,
  RefreshLeft,
  Plus,
  Edit,
  Delete,
  VideoPlay,
} from "@element-plus/icons-vue";
import ConfigModal from "./components/index.vue";
import {
  treeData,
  visible,
  searchForm,
  handleAdd,
  loadData,
  handleNodeClick,
  paging,
  modalRef,
  modalClose,
  rowDelete,
  rowEdit,
  handleCollect,
  handleBatchEdit,
  handleBatchDelete,
  query,
  handleReset,
  rescatalogList,
  collection,
  formRef,
  loading,
  formatFileSize,
  handleFileView,
  handleFileDelete
} from "./index";


onMounted(() => {
  loadData();

  paging.value.reload(
    "/sunsheen_system/service/data/SelectUnstructureConfig.json?dataId=FileInGather.selectUnstructureConfig",
    { rescatalog_type_id: "ALL" },
  );
});
</script>

<template>
  <ss:HViewPort
  v-loading="loading"
    class="h-filein-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: 260 }" style="height: 100%">
        <header
          style="
            padding: 0px 12px 5px;
            margin-bottom: 5px;
            border-bottom: 1px solid var(--default-border);
            color: var(--art-gray-900);
          "
        >
          资源目录树:
        </header>
        <div style="height: calc(100% - 30px)">
          <ss:HTreePanel
            filterable
            :treeData="treeData"
            :props="{ label: 'text', children: 'children' }"
            @node-click="handleNodeClick"
          ></ss:HTreePanel>
        </div>
      </div>
    </template>
    <div class="main-content">
      <ss:HViewPort
        class="h-vbox-demo1-container"
        :border="false"
        layout="vbox"
        :gap="10"
      >
        <template #cell-0>
          <div class="cell-header">查询条件</div>
          <div style="height: 160px">
            <ss:HFormPanel ref="formRef" :model="searchForm">
            <ss:HRow>
              <ss:HCol :span="12">
                <ss:HTextField
                  label-width="100px"
                  prop="in_file_config_name"
                  v-model="searchForm.in_file_config_name"
                  label="配置名称"
                  placeholder="请输入"
                  style="width: 250px"
                  clearable
                />
              </ss:HCol>
              <ss:HCol :span="12">
                <ss:HTextField
                  label-width="100px"
                  prop="rescatalog_name"
                  v-model="searchForm.rescatalog_name"
                  label="资料集名称"
                  placeholder="请输入"
                  style="width: 250px"
                  clearable
                />
              </ss:HCol>
            </ss:HRow>
              <!-- <ss:HTextField
                label-width="100px"
                prop="task_name"
                label="定时任务名称"
                placeholder="请输入"
                style="width: 250px"
                clearable
              /> -->
              <!-- <ss:HComboField
                label-width="100px"
                label="采集方式"
                prop="collect_method"
                placeholder="请选择"
                style="width: 250px"
                clearable
                :options="[
                  { label: '全量', value: 'full' },
                  { label: '增量', value: 'incremental' },
                ]"
              ></ss:HComboField> -->
              <!-- <ss:HTextField
                label-width="100px"
                prop="created_user_name"
                label="创建者"
                placeholder="请输入"
                style="width: 250px"
                clearable
              /> -->
              <ss:HFormItem
                style="width: 508px"
                label-width="100px"
                label="开始时间"
                prop="created_date"
              >
                <ss:HDatePicker
                  label="开始时间"
                  type="datetimerange"
                  v-model="searchForm.created_date"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  range-separator="到"
                  start-placeholder="开始时间"
                  end-placeholder="结束时间"
                />
              </ss:HFormItem>
            </ss:HFormPanel>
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
          </div>
        </template>
        <template #cell-1>
          <div class="cell-header">采集配置</div>
          <div class="toolbar">
            <ss:HButton
              size="small"
              type="primary"
              :icon="Plus"
              @click="handleAdd"
              >新增配置</ss:HButton
            >
           
          </div>
          <div class="re-table" style="height: calc(100vh - 510px)">
            <ss:HGridPanel border highlight-current-row>
              <ss:HGridColumn
                type="index"
                label="序号"
                width="60"
                align="center"
              />
              <ss:HGridColumn
                prop="in_file_config_name"
                label="配置名称"
                min-width="140"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="rescatalog_name"
                label="资料集名称"
                min-width="120"
                show-overflow-tooltip
              >
              <template #default="{ row }">
                {{ rescatalogList.find((item) => item.value === row.rescatalog_id)?.label || row.rescatalog_name || '-' }}
              </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="inway"
                label="采集方式"
                width="100"
                align="center"
              >
              <template #default="{ row }">
                {{    collection.find((item) => item.value === row.inway)?.label || '-' }}
              </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="source_file_path"
                label="采集路径"
                min-width="140"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="file_type"
                label="类型"
                width="80"
                align="center"
              />
              <ss:HGridColumn
                prop="origin_file_name"
                label="名称"
                min-width="150"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="file_download_url"
                label="地址"
                min-width="180"
                show-overflow-tooltip
              />
              <ss:HGridColumn
                prop="file_size"
                label="大小"
                width="100"
                align="right"
              >
                <template #default="{ row }">
                  {{ formatFileSize(row.file_size) }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="created_user_name"
                label="创建者"
                width="80"
                align="center"
              />
              <ss:HGridColumn
                prop="creation_date"
                label="创建时间"
                width="160"
                align="center"
              />
              <ss:HGridColumn
                label="文件操作"
                width="140"
                align="center"
                fixed="right"
              >
                <template #default="{ row }">
                  <ss:HButton
                    size="small"
                    type="primary"
                    :disabled="!row.file_id"
                    @click="handleFileView(row)"
                    >查看</ss:HButton
                  >
                  <ss:HButton
                    size="small"
                    type="danger"
                    :disabled="!row.file_id"
                    @click="handleFileDelete(row)"
                    style="margin-left: 5px"
                    >删除</ss:HButton
                  >
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                label="操作"
                width="200"
                align="center"
                fixed="right"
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
                      @click="rowEdit(row)"
                      >修改</ss:HButton
                    >
                    <ss:HButton
                      size="small"
                      type="danger"
                      @click="rowDelete(row)"
                      style="margin-left: 5px"
                      >删除</ss:HButton
                    >
                    <ss:HButton
                      size="small"
                      type="success"
                      :icon="VideoPlay"
                      @click="handleCollect(row)"
                      style="margin-left: 5px"
                      >采集</ss:HButton
                    >
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HGridPaging
                  :ref="(paginationRef: any) => (paging = paginationRef)"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </template>
      </ss:HViewPort>
    </div>
    <ConfigModal
      :ref="(ref: any) => (modalRef = ref)"
      v-model="visible"
      :treeData="treeData"
      @close="modalClose"
    />
  </ss:HViewPort>
</template>

<style scoped>
.h-filein-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}
.h-filein-container :deep(.h-layout-border-center) {
  padding: 0px;
}
.h-filein-container :deep(.h-panel-body) {
  background-color: transparent;
}

.main-content :deep(.h-vbox-cell) {
  background-color: var(--el-bg-color);
  padding: 15px 15px 0px;
}

.cell-header {
  font-weight: 600;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid var(--default-border);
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
</style>
