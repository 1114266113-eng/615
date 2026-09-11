<script setup lang="ts">
  import { Plus, Search, Edit, ArrowDown, RefreshLeft, VideoPlay, ArrowUp } from '@element-plus/icons-vue'
  import ConfigModal from '@/system/DIConfigManage/SDatainConfig/components/configModal.vue'
  import {
    publicRow,
    searchForm,
    visible,
    handleAdd,
    loadData,
    loading,
    treeData,
    paging,
    handleNodeClick,
    handleTableRowClick,
    currentPage,
    pageSize,
    configTableTotal,
    modalClose,
    rowDelete,
    rowEdit,
    modalRef,
    query,
    handleReset,
    handleCurrentChange,
    configTableData,
    initDbConfig,
    rescatalogCollasped,
    toggleRescatalogCollasped,
    handleOnline,
    handleOffline,
    selectedTreeNode
  } from './index'

  onMounted(() => {
    loadData()
    initDbConfig()
    paging.value.reload(
      '/sunsheen_system/service/data/GridData.json?dataId=Rescatalog.selectRescatalogAndConfig',
      { id: '' }
    )
  })
</script>

<template>
  <ss:HViewPort
    v-loading="loading"
    class="h-s-datain-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: 260 }" style="height: 100%">
        <header style="padding: 0px 12px 5px; margin-bottom: 5px; border-bottom: 1px solid var(--default-border); color: var(--art-gray-900)">
          资源名称:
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
      <ss:HViewPort class="h-hbox-demo1-container" :border="false" layout="vbox" :gap="10">
        <template #cell-0>
            <div class="cell-header rec-header">
            <div style="color: var(--art-gray-900)">资料集</div>
            <div v-if="rescatalogCollasped" @click="toggleRescatalogCollasped" class="rec-header-link"
              >收起
              <ss:HIcon><ArrowDown/></ss:HIcon>
            </div>
             <div v-else @click="toggleRescatalogCollasped" class="rec-header-link"
              >展开
              <ss:HIcon><ArrowUp/></ss:HIcon>
            </div>
          </div>
          <div :style="{height: rescatalogCollasped ? '250px' : '0px'}" class="re-table">
            <ss:HGridPanel highlight-current-row border @row-click="handleTableRowClick" height="100%">
              <ss:HGridColumn prop="config_status" label="状态" width="120" />
              <ss:HGridColumn
                prop="rescatalog_code"
                label="资料集编码"
                show-overflow-tooltip
                width="200"
              />
              <ss:HGridColumn
                prop="rescatalog_name"
                label="资料集名称"
                show-overflow-tooltip
                width="200"
              />
              <ss:HGridColumn prop="target_table_name" label="绑定表名称" show-overflow-tooltip />
              <ss:HGridColumn prop="memo" label="资料集摘要" show-overflow-tooltip />
              <template #paging>
                <ss:HGridPaging :ref="(ref: any) => (paging = ref)" :pagesize="4" />
              </template>
            </ss:HGridPanel>
          </div>
        </template>
        <template #cell-1>
          <div class="cell-header">采集任务</div>
          <div style="height: 78px">
            <ss:HFormPanel :data="searchForm">
              <!-- <ss:HComboField
                label-width="100px"
                label="任务状态"
                placeholder="全部"
                clearable
                style="width: 250px"
              ></ss:HComboField> -->
              <ss:HTextField
                label-width="100px"
                v-model="searchForm.in_db_config_name"
                prop="in_db_config_name"
                label="配置名称"
                placeholder="请输入配置名称"
                style="width: 250px"
                clearable
              />
              <ss:HComboField
                label-width="100px"
                label="采集方式"
                prop="incremental"
                v-model="searchForm.incremental"
                placeholder="全部"
                style="width: 250px"
                clearable
                :options="[
                  { label: '增量', value: '是' },
                  { label: '全量', value: '否' }
                ]"
              ></ss:HComboField>
              <!-- <ss:HTextField
                label-width="100px"
                label="定时任务名"
                placeholder="请输入定时任务名"
                style="width: 250px"
                clearable
              /> -->
              <ss:HTextField
                label-width="100px"
                prop="rescatalog_name"
                v-model="searchForm.rescatalog_name"
                label="关联资料集"
                placeholder="请输入关联资料集"
                style="width: 250px"
                clearable
              />
              <!-- <ss:HTextField
                label-width="100px"
                prop="created_user_name"
                v-model="searchForm.created_user_name"
                label="创建人"
                placeholder="请输入创建人"
                style="width: 250px"
                clearable
              /> -->
              <ss:HFormItem label-width="100px" prop="created_date" label="创建时间">
                <ss:HDatePicker
                  v-model="searchForm.created_date"
                  placeholder="请选择创建时间"
                  style="width: 250px"
                  type="datetimerange"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  clearable
                />
              </ss:HFormItem>
            </ss:HFormPanel>
          </div>
          <div class="flex-cc">
            <ss:HButton size="small" type="primary" @click="query" :icon="Search">查询</ss:HButton>
            <ss:HButton size="small" :icon="RefreshLeft" @click="handleReset">重置</ss:HButton>
          </div>
          <div class="toolbar">
            <ss:HButton size="small" type="primary" @click="handleAdd" :icon="Plus"
              >新增任务配置</ss:HButton
            >
          </div>
          <div :style="{height: rescatalogCollasped ? 'calc(100vh - 728px)' : 'calc(100vh - 478px)'}" class="re-table">
            <ss:HGridPanel scrollbar-always-on :data="configTableData" border height="100%">
              <ss:HGridColumn prop="in_db_config_name" label="配置名称" show-overflow-tooltip/>
              <ss:HGridColumn prop="incremental" label="采集方式" width="120">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center">
                    {{ row.incremental == '0' ? '增量' : row.incremental == '1' ? '全量' : '-' }}
                  </div>
                </template>
              </ss:HGridColumn>
              <!-- <ss:HGridColumn
                prop="metadata_name"
                label="采集类型"
                width="120"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="定时任务名称"
                width="200"
              /> -->
              <ss:HGridColumn prop="rescatalog_name" label="关联资料集名称" show-overflow-tooltip/>
              <ss:HGridColumn prop="target_table_name" label="关联目标表" show-overflow-tooltip/>
              <ss:HGridColumn prop="created_user_name" label="创建人" width="120" show-overflow-tooltip/>
              <ss:HGridColumn prop="created_date" label="创建时间" width="200" show-overflow-tooltip/>
              <ss:HGridColumn label="操作" width="320" fixed="right">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center">
                    <ss:HButton
                      size="small"
                      :icon="Edit"
                      @click="rowEdit(row)"
                      class="operate-icon edit"
                      type="primary"
                    >
                      编辑
                    </ss:HButton>
                    <ss:HButton
                      size="small"
                      :icon="VideoPlay"
                      type="danger"
                      @click="rowDelete(row)"
                      class="operate-icon delete"
                    >
                      删除
                    </ss:HButton>

                    <ss:HButton
                      type="primary"
                      size="small"
                      :icon="VideoPlay"
                      @click="publicRow(row)"
                    >
                      采集
                    </ss:HButton>
                    <ss:HButton
                      v-if="row.cron_expr && row.publish_state === '0'"
                      type="success"
                      size="small"
                      @click="handleOnline(row)"
                    >
                      上线
                    </ss:HButton>
                    <ss:HButton
                      v-if="row.cron_expr && row.publish_state === '1'"
                      type="warning"
                      size="small"
                      @click="handleOffline(row)"
                    >
                      下线
                    </ss:HButton>
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <!-- <ss:HGridPaging
                  :ref="(ref: any) => (configPaging = ref)"
                  :pagesize="4"
                /> -->
                <ss:HPagination
                  v-model:current-page="currentPage"
                  v-model:page-size="pageSize"
                  :page-sizes="[10, 20, 50, 100]"
                  :total="configTableTotal"
                  layout="total, prev, pager, next, jumper"
                  @current-change="handleCurrentChange"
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
      :selectedTreeNode="selectedTreeNode"
      @close="modalClose"
    />
  </ss:HViewPort>
</template>
<style scoped>
  .h-s-datain-container {
    padding: 15px;
    box-sizing: border-box;
    height: calc(-119px + 100vh) !important;
    background-color: transparent;
  }
  .h-s-datain-container :deep(.h-layout-border-center) {
    padding: 0px;
  }
  .h-s-datain-container :deep(.h-panel-body) {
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

  .toolbar {
    margin-bottom: 10px;
  }

  .delete {
    margin-left: 10px;
  }
  :deep(.el-button--small) {
    padding: 5px;
  }
  .h-s-datain-container :deep(.el-button + .el-button) {
    margin-left: 5px;
  }
  .re-table :deep(.h-vbox-cell) {
    padding: 0px;
    border: none;
  }

  .rec-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .rec-header-link {
    font-size: 14px;
    font-weight: 500;
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap:4px;
    color:#5d87ff
  }
</style>
