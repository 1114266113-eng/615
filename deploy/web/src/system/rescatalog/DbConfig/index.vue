<script lang="ts" setup>
import { onMounted } from "vue";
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
  formRules,
  dbOptions,
  getDbOptions,
  handleChange,
} from "./index";

onMounted(() => {
  getDbOptions();
});
import { Upload } from "@element-plus/icons-vue";
//import * as oper from ''
</script>
<template>
  <div class="dbconfigcode-container">
    <ss:HViewPort
      class="h-hbox-demo1-container"
      :border="false"
      layout="vbox"
      :gap="10"
    >
      <template #cell-0>
        <div :style="{ height: '100px' }">
          <ss:HFormPanel
            :ref="(ref: any) => (formRef = ref)"
            :form-data="searchForm"
          >
            <ss:HTextField
              label-width="100px"
              label="名称"
              v-model="searchForm.text"
              placeholder="名称"
              prop="text"
              clearable
            />
            <ss:HTextField
              label-width="100px"
              label="备注"
              v-model="searchForm.memo"
              placeholder="备注"
              prop="memo"
              clearable
            />
            <ss:HFormItem class="form-btn-wrapper">
              <ss:HButton @click="query" type="primary">
                <ss:HIcon><Search /></ss:HIcon>
                查询
              </ss:HButton>
              <ss:HButton @click="reset">
                <ss:HIcon><RefreshLeft /></ss:HIcon>
                重置
              </ss:HButton>
            </ss:HFormItem>
          </ss:HFormPanel>
        </div>
      </template>
      <template #cell-1>
        <div
          class="cell-inner middle"
          style="height: 120; background-color: #fff; border: 1px solid #e4e7ed"
          :attrs="{ flex: 2 }"
        >
          <div class="table-header-actions" >
            <ss:HButton type="primary" @click="handleAdd">
              <ss:HIcon><Plus /></ss:HIcon>
              新增
            </ss:HButton>
          </div>
          <div style="height: calc(100% - 53px); padding: 10px">
            <ss:HGridPanel ref="tableRef" border stripe>
              <ss:HGridColumn type="selection" width="55" />
              <ss:HGridColumn prop="text" label="名称" width="100">
              </ss:HGridColumn>
              <ss:HGridColumn prop="memo" label="备注"> </ss:HGridColumn>
              <ss:HGridColumn
                prop="database_driver_jar"
                show-overflow-tooltip
                label="驱动包路径"
                width="150"
              />
              <ss:HGridColumn
                prop="database_driver"
                show-overflow-tooltip
                label="数据库驱动"
                width="180"
              />
              <ss:HGridColumn
                prop="database_driver_jar_name"
                show-overflow-tooltip
                label="驱动包名称"
                width="150"
              />
              <ss:HGridColumn
                prop="url_config"
                show-overflow-tooltip
                label="url连接配置"
                width="150"
              />
              <ss:HGridColumn
                prop="sequence"
                show-overflow-tooltip
                label="排序"
                width="150"
              />
              <ss:HGridColumn label="操作" width="120" fixed="right">
                <template #default="{ row }">
                  <div style="display: flex; align-items: center">
                    <ss:HIcon
                      class="operate-icon edit"
                      @click="handleEdit(row)"
                    >
                      <Edit />
                    </ss:HIcon>
                    <ss:HIcon
                      class="operate-icon delete"
                      @click="handleDelete(row)"
                    >
                      <Delete />
                    </ss:HIcon>
                  </div>
                </template>
              </ss:HGridColumn>
              <template #paging>
                <ss:HGridPaging
                  :ref="(ref: any) => (paging = ref)"
                  dataUrl="/sunsheen_system/service/data/GridData.json?dataId=DbConfig.selectDbConfig"
                  :pagesize="10"
                />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </template>
    </ss:HViewPort>
    <ss:HDialog
      v-model="visible"
      title="数据库驱动"
      width="650px"
      :close-on-click-modal="false"
    >
      <div style="height: 485px">
        <ss:HFormPanel
          :ref="(ref: any) => (addFormRef = ref)"
          :model="addForm"
          :formRules="formRules"
        >
          <ss:HTextField
            prop="text"
            label="名称"
            label-width="110px"
            v-model.trim="addForm.text"
            placeholder="名称"
            style="width: 100%"
            clearable
          />

          <ss:HComboField label="数据源类型" label-width="110px" style="width: 100%" prop="storage_type"
            v-model="addForm.storage_type" :options="dbOptions" placeholder="请选择数据源类型" filterable clearable @change="handleChange" />

          <ss:HTextField
            label="备注"
            label-width="110px"
            style="width: 100%"
            prop="memo"
            v-model="addForm.memo"
            placeholder="请输入备注"
            clearable
          />
          <!-- <ss:HTextField
            label="驱动包名称"
            label-width="110px"
            style="width: 100%"
            required
            prop="database_driver_jar_name"
            v-model="addForm.database_driver_jar_name"
            placeholder="请输入驱动包名称"
            clearable
          /> -->
          <ss:HComboField
            label="驱动类"
            label-width="110px"
            style="width: 100%"
            prop="database_driver"
            v-model="addForm.database_driver"
            :options="driverOptions"
            filterable
            allow-create
            default-first-option
            placeholder="请输入驱动类"
          />
          <ss:HComboField
            label="url连接配置"
            label-width="110px"
            style="width: 100%"
            prop="url_config"
            v-model="addForm.url_config"
            :options="urlOptions"
            filterable
            allow-create
            default-first-option
            placeholder="请输入url连接配置"
          />

          <!-- <ss:HTextField
          label="驱动类"
          label-width="110px"
          style="width: 100%"
          required
          prop="database_driver"
          v-model="addForm.database_driver"
          placeholder="请输入驱动类"
          clearable
        />
        <ss:HTextField
          label="url连接配置"
          label-width="110px"
          style="width: 100%"
          required
          prop="url_config"
          v-model="addForm.url_config"
          placeholder="请输入url连接配置"
          clearable
        /> -->
          <ss:HNumberField
            label="排序"
            label-width="110px"
            prop="sequence"
            v-model="addForm.sequence"
            placeholder="排序"
            clearable
            style="width: 100%"
          />

          <ss:HFormItem
            label="数据库驱动包"
            style="width: 100%"
            label-width="110px"
          >
            <ss:HUpload
              :auto-upload="false"
              :limit="1"
              v-model:file-list="fileList"
            >
              <ss:HButton :icon="Upload"> 上传 </ss:HButton>
            </ss:HUpload>
          </ss:HFormItem>
        </ss:HFormPanel>
      </div>
      <template #footer>
        <ss:HButton @click="visible = false">取消</ss:HButton>
        <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
      </template>
    </ss:HDialog>
  </div>
</template>

<style scoped>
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
</style>
