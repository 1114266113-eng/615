<script setup lang="ts">
const treeData = ref([{ id: "root", text: "111" }]);
import {
  Plus,
  DArrowLeft,
  DArrowRight,
  Search,
  Edit,
  Delete,
  RefreshLeft,
  Cpu,
  Upload,
  Download,
  CircleCheck,
  CircleClose,
} from "@element-plus/icons-vue";
import ConfigModal from "@/system/DIConfigManage/SDatainConfig/components/configModal.vue";
import {visible,handleAdd} from './index'
</script>
<template>
  <ss:HViewPort
    class="h-s-datain-container"
    :gap="10"
    layout="border"
    :border="false"
  >
    <template #west>
      <div :attrs="{ width: 360 }" style="height: 100%">
        <div>资源名称:</div>
        <div style="height: calc(100% - 30px);">
          <ss:HTreePanel
            filterable
            :treeData="treeData"
            :props="{ label: 'text', children: 'children' }"
          ></ss:HTreePanel>
        </div>
      </div>
    </template>
    <div class="main-content">
      <ss:HViewPort
        class="h-hbox-demo1-container"
        :border="false"
        layout="vbox"
        :gap="10"
      >
        <template #cell-0>
          <div class="cell-header">资料集</div>
          <div style="height: 300px">
            <ss:HGridPanel>
              <ss:HGridColumn prop="metadata_name" label="状态" width="120" />
              <ss:HGridColumn
                prop="metadata_name"
                label="资料集编码"
                width="200"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="资料集名称"
                width="200"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="绑定表名称"
                width="200"
              />
              <ss:HGridColumn prop="metadata_name" label="资料集摘要" />
            </ss:HGridPanel>
          </div>
        </template>
        <template #cell-1>
          <div class="cell-header">采集任务</div>
          <div>
            <ss:HButton size="small" type="primary" :icon="Search">查询</ss:HButton>
            <ss:HButton size="small" :icon="RefreshLeft">重置</ss:HButton>
          </div>
          <div style="height: 160px">
            <ss:HFormPanel>
              <ss:HComboField
                label-width="100px"
                label="任务状态"
                placeholder="全部"
                clearable
              ></ss:HComboField>
              <ss:HTextField
                label-width="100px"
                label="配置名称"
                placeholder="请输入配置名称"
                clearable
              />
              <ss:HComboField
                label-width="100px"
                label="采集方式"
                placeholder="全部"
                clearable
              ></ss:HComboField>
              <ss:HTextField
                label-width="100px"
                label="定时任务名"
                placeholder="请输入定时任务名"
                clearable
              />
              <ss:HTextField
                label-width="100px"
                label="关联资料集"
                placeholder="请输入关联资料集"
                clearable
              />
              <ss:HTextField
                label-width="100px"
                label="创建人"
                placeholder="请输入创建人"
                clearable
              />
              <ss:HTextField
                label-width="100px"
                label="创建时间"
                placeholder="请输入创建时间"
                clearable
              />
            </ss:HFormPanel>
          </div>
          <div class="toolbar">
            <ss:HButton size="small" type="text" link @click="handleAdd" :icon="Plus">新增任务配置</ss:HButton>
          </div>
          <div style="height: 200px">
            <ss:HGridPanel>
              <ss:HGridColumn prop="metadata_name" label="状态" width="120" />
              <ss:HGridColumn
                prop="metadata_name"
                label="配置名称"
                width="200"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="采集方式"
                width="120"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="采集类型"
                width="120"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="定时任务名称"
                width="200"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="关联资料集名称	"
                width="200"
              />
              <ss:HGridColumn
                prop="metadata_name"
                label="关联目标表"
                width="200"
              />
              <ss:HGridColumn prop="metadata_name" label="创建人" width="120" />
              <ss:HGridColumn
                prop="metadata_name"
                label="创建时间"
                width="200"
              />
              <ss:HGridColumn label="操作" width="180" fixed="right">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center">
                    <ss:HIcon class="operate-icon edit">
                      <Edit />
                    </ss:HIcon>
                    <ss:HIcon class="operate-icon delete">
                      <Delete />
                    </ss:HIcon>
                  </div>
                </template>
              </ss:HGridColumn>
            </ss:HGridPanel>
          </div>
        </template>
      </ss:HViewPort>
    </div>
  </ss:HViewPort>
  <ConfigModal v-model="visible" />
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
  background-color: #fff;
  padding: 15px;
}

.cell-header {
  font-weight: 600;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #eee;
}

.toolbar{
     margin-bottom: 10px;
}
</style>
