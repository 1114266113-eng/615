<script lang="ts" setup>
import {
  searchForm,
  handleEdit,
  handleDelete,
  visible,
  handleSave,
  addForm,
  handleAdd,
  paging,
  query,
  reset,
  formRef,
  storageOptions,
  addFormRef,
  loadStorageOptions,
  formRules
} from "./index";

onMounted(() => {
  loadStorageOptions();
  paging.value.reload("/sunsheen_system/service/data/GridData.json", {
    dataId: "fileConnect.selectFileConnect",
  });
});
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
            :model="searchForm"
          >
            <ss:HTextField
              label-width="100px"
              label="名称"
              v-model="searchForm.storage_name"
              placeholder="名称"
              prop="storage_name"
              clearable
            />
            <ss:HComboField
              :options="storageOptions"
              filterable
              allow-create
              label="存储类别"
              label-width="100px"
              prop="storage_type"
              v-model="searchForm.storage_type"
              placeholder="存储类别"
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
          <div class="table-header-actions">
            <ss:HButton type="primary" @click="handleAdd">
              <ss:HIcon><Plus /></ss:HIcon>
              新增
            </ss:HButton>
          </div>
          <div style="height: calc(100% - 53px); padding: 10px">
            <ss:HGridPanel ref="tableRef" border stripe>
              <ss:HGridColumn prop="storage_name" label="名称" width="150">
              </ss:HGridColumn>
              <ss:HGridColumn prop="storage_type" label="存储类别">
                <template #default="{ row }">
                    {{    storageOptions.find((item:any) => item.value === row.storage_type)?.label || '-' }}
                </template>
              </ss:HGridColumn>
              <ss:HGridColumn
                prop="storage_server_ip"
                show-overflow-tooltip
                label="服务器IP"
                width="150"
              />
              <ss:HGridColumn
                prop="storage_server_port"
                show-overflow-tooltip
                label="服务器端口"
                width="180"
              />
              <ss:HGridColumn
                prop="storage_username"
                show-overflow-tooltip
                label="用户名"
                width="180"
              />
              <ss:HGridColumn
                prop="storage_password"
                show-overflow-tooltip
                label="服务器端口"
                width="180"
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
      <div style="height: 415px">
        <ss:HFormPanel :ref="(ref: any) => (addFormRef = ref)" :model="addForm"  :formRules="formRules">
          <ss:HTextField
            label="名称"
            label-width="110px"
            required
            prop="storage_name"
            v-model="addForm.storage_name"
            placeholder="请输入存储名称"
            style="width: 100%"
            clearable
          />

          <ss:HComboField
            required
            :options="storageOptions"
            filterable
            label="存储类别"
            label-width="110px"
            style="width: 100%"
            prop="storage_type"
            v-model="addForm.storage_type"
            placeholder="存储类别"
            clearable
          />
          <ss:HTextField
            label="服务器IP"
            label-width="110px"
            style="width: 100%"
            required
            prop="storage_server_ip"
            v-model="addForm.storage_server_ip"
            placeholder="请输入服务器IP"
            clearable
          />
          <ss:HTextField
            label="服务器端口"
            label-width="110px"
            style="width: 100%"
            required
            prop="storage_server_port"
            v-model="addForm.storage_server_port"
            placeholder="请输入服务器端口"
            clearable
          />
          <ss:HTextField
            label="用户名"
            label-width="110px"
            style="width: 100%"
            required
            prop="storage_username"
            v-model="addForm.storage_username"
            placeholder="请输入用户名"
            clearable
          />
          <ss:HTextField
            label="密码"
            label-width="110px"
            style="width: 100%"
            required
            prop="storage_password"
            v-model="addForm.storage_password"
            placeholder="请输入密码"
            show-password
            clearable
          />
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
