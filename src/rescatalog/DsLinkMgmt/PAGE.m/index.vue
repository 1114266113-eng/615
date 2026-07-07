<template>
  <div class="dbconfigcode-container">
    <ss:HViewPort class="h-hbox-demo1-container" :border="false" layout="vbox" :gap="10">
      <template #cell-0>
        <div :style="{ height: '100px' }">
          <ss:HFormPanel :ref="(ref: any) => (formRef = ref)" :form-data="searchForm">
            <ss:HTextField label-width="100px" label="连接名称" v-model="searchForm.connect_name" placeholder="连接名称"
              prop="connect_name" clearable />
            <ss:HFormItem label="存储类型">
              <ss:HSelect label-width="100px" v-model="searchForm.storage_type" placeholder="全部" prop="storage_type"
                clearable>
                <ss:HOption value="">全部</ss:HOption>
                <ss:HOption v-for="item in storageOptions" :key="item.value" :label="item.label" :value="item.value" />
              </ss:HSelect>
            </ss:HFormItem>
            <ss:HFormItem class="form-btn-wrapper">
              <ss:HButton @click="query" type="primary">
                <ss:HIcon>
                  <Search />
                </ss:HIcon>
                查询
              </ss:HButton>
              <ss:HButton @click="reset">
                <ss:HIcon>
                  <RefreshLeft />
                </ss:HIcon>
                重置
              </ss:HButton>
            </ss:HFormItem>
          </ss:HFormPanel>
        </div>
      </template>
      <template #cell-1>
        <div class="cell-inner middle" style="height: 120; background-color: #fff; border: 1px solid #e4e7ed"
          :attrs="{ flex: 2 }">
          <div class="table-header-actions">
            <ss:HButton type="primary" @click="handleAdd">
              <ss:HIcon>
                <Plus />
              </ss:HIcon>
              新增
            </ss:HButton>
          </div>
          <div style="height: calc(100% - 53px); padding: 10px">
            <ss:HGridPanel ref="tableRef" border stripe>
              <ss:HGridColumn type="selection" width="55" />
              <ss:HGridColumn prop="connect_name" label="连接名" width="200" />
              <ss:HGridColumn prop="connect_method" show-overflow-tooltip label="连接方式" width="150" />
              <ss:HGridColumn prop="storage_type" label="存储类型" width="100" />
              <ss:HGridColumn prop="database_name" show-overflow-tooltip label="数据库名" width="100" />
              <ss:HGridColumn prop="db_server_ip" show-overflow-tooltip label="服务器IP" width="150" />
              <ss:HGridColumn prop="db_server_port" show-overflow-tooltip label="端口" width="80" />
              <ss:HGridColumn prop="db_username" show-overflow-tooltip label="用户名" width="150" />
              <ss:HGridColumn prop="db_password" show-overflow-tooltip label="密码" width="150" />
              <ss:HGridColumn prop="database_driver" show-overflow-tooltip label="驱动" width="150" />
              <ss:HGridColumn prop="db_classify" show-overflow-tooltip label="数据库分类" width="150" />
              <ss:HGridColumn prop="database_driver_jar" show-overflow-tooltip label="驱动jar包所在路径" width="150" />
              <ss:HGridColumn prop="url_config" show-overflow-tooltip label="url连接配置" width="150" />
              <ss:HGridColumn label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center">
                    <ss:HIcon class="operate-icon edit" @click="handleEdit(row)">
                      <Edit />
                    </ss:HIcon>
                    <ss:HIcon class="operate-icon delete" @click="handleDelete(row)">
                      <Delete />
                    </ss:HIcon>
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HGridPaging :ref="(ref: any) => (paging = ref)"
                  dataUrl="/sunsheen_system/service/data/GridData.json?dataId=DbConnect.selectConnect" :pagesize="10" />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </template>
    </ss:HViewPort>
    <ss:HDialog v-model="visible" title="数据源连接" width="850px" :close-on-click-modal="false">
      <div style="height: 485px">
        <ss:HFormPanel class="addForm" :ref="(ref: any) => (addFormRef = ref)" :form-data="addForm" label-width="150px">
          <ss:HRow>
            <ss:HCol :span="24">
              <ss:HTextField label="连接名称" label-width="150px" prop="connect_name" v-model="addForm.connect_name"
                placeholder="名称" style="width: 100%" clearable />
            </ss:HCol>
            <!-- <ss:HCol :span="12">
              <ss:HTextField label="连接方式" label-width="150px" prop="connect_method" v-model="addForm.connect_method"
                placeholder="方式" style="width: 100%" clearable />
            </ss:HCol> -->
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HFormItem label="存储类型" label-width="150px" style="width: 100%">
                <ss:HSelect style="width: 100%" prop="storage_type" v-model="addForm.storage_type" placeholder="请选择存储类型"
                  clearable>
                  <ss:HOption v-for="item in storageOptions" :key="item.value" :label="item.label"
                    :value="item.value" />
                </ss:HSelect>
              </ss:HFormItem>
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="数据库名称" label-width="150px" style="width: 100%" prop="database_name"
                v-model="addForm.database_name" placeholder="请输入数据库名称" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField label="数据库类型" label-width="150px" style="width: 100%" prop="database_type"
                v-model="addForm.database_type" placeholder="请输入数据库类型" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="服务器IP" label-width="150px" style="width: 100%" prop="db_server_ip"
                v-model="addForm.db_server_ip" placeholder="请输入服务器IP" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField label="端口" label-width="150px" style="width: 100%" prop="db_server_port"
                v-model="addForm.db_server_port" placeholder="请输入端口" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="用户名" label-width="150px" style="width: 100%" prop="db_username"
                v-model="addForm.db_username" placeholder="请输入用户名" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField label="密码" label-width="150px" style="width: 100%" prop="db_password"
                v-model="addForm.db_password" placeholder="请输入密码" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="数据库分类" label-width="150px" style="width: 100%" prop="db_classify"
                v-model="addForm.db_classify" placeholder="请输入数据库分类" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HTextField label="数据库模式" label-width="150px" style="width: 100%" prop="db_schema"
                v-model="addForm.db_schema" placeholder="请输入数据库模式" clearable />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField label="驱动jar包所在路径" label-width="150px" style="width: 100%" prop="database_driver_jar"
                v-model="addForm.database_driver_jar" placeholder="请输入驱动jar包所在路径" clearable />
            </ss:HCol>
          </ss:HRow>
          <ss:HComboField class="modClass" label="驱动类" label-width="150px" style="width: 100%" prop="database_driver"
            v-model="addForm.database_driver" :options="driverOptions" filterable allow-create default-first-option
            placeholder="请选择驱动类" />
          <ss:HComboField class="modClass" label="url连接配置" label-width="150px" style="width: 100%" prop="url_config"
            v-model="addForm.url_config" :options="urlOptions" filterable allow-create default-first-option
            placeholder="请选择url连接配置" />
        </ss:HFormPanel>
      </div>
      <template #footer>
        <ss:HButton @click="visible = false">取消</ss:HButton>
        <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
      </template>
    </ss:HDialog>
  </div>
</template>
<script lang="ts" setup>
import {
  searchForm,
  handleEdit,
  handleDelete,
  visible,
  handleSave,
  addForm,
  handleAdd,
  fileList,
  paging,
  query,
  reset,
  formRef,
  driverOptions,
  urlOptions,
  addFormRef,
  getSearchOption,
  storageOptions,
} from "./index";
import { onMounted } from "vue";
import { Upload } from "@element-plus/icons-vue";

onMounted(() => {
  getSearchOption();
});

//import * as oper from ''
</script>
<style lang="scss" scoped>
.dbconfigcode-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}

.dbconfigcode-container :deep(.h-panel-body) {
  background-color: transparent;
}

.form-btn-wrapper {
  width: 300px;
}

.table-header-actions {
  padding: 10px;
  display: flex;
}

.operate-icon {
  cursor: pointer;
  margin: 0 4px;
  font-size: 16px;
}

.operate-icon.edit {
  color: #409eff;
}

.operate-icon.delete {
  color: #f56c6c;
}


.addForm {
  :deep() {
    .el-form-item {
      width: fit-content
    }

    .modClass {
      .el-select__wrapper {
        width: 220px;
      }
    }
  }
}
</style>
