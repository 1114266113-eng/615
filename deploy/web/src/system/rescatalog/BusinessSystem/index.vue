<template>
  <div class="dbconfigcode-container">
    <ss:HViewPort class="h-hbox-demo1-container" :border="false" layout="vbox" :gap="10">
      <template #cell-0>
        <div :style="{ height: '100px' }">
          <ss:HFormPanel :ref="(ref: any) => (formRef = ref)" :form-data="searchForm">
            <ss:HTextField label-width="100px" label="业务系统名称" v-model="searchForm.business_system_name"
              placeholder="业务系统名称" prop="business_system_name" clearable />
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
              <ss:HGridColumn prop="business_system_name" label="业务系统名" />
              <ss:HGridColumn prop="created_user_name" label="创建用户" width="100" />
              <ss:HGridColumn prop="created_date" show-overflow-tooltip label="创建时间" />
              <ss:HGridColumn prop="last_updated_date" show-overflow-tooltip label="更新时间" />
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
                  dataUrl="/sunsheen_system/service/data/GridData.json?dataId=businessSystem.selectBusinessSystem"
                  :pagesize="10" />
              </template>
            </ss:HGridPanel>
          </div>
        </div>
      </template>
    </ss:HViewPort>
    <ss:HDialog v-model="visible" :title="type == 'add' ? '新增业务系统' : '编辑业务系统'" width="850px"
      :close-on-click-modal="false">
      <div style="height: 150px">
        <ss:HFormPanel class="addForm" :ref="(ref: any) => (addFormRef = ref)" :model="addForm" label-width="150px"
          :formRules="formRules">
          <ss:HTextField v-model="addForm.business_system_name" label="业务系统名称" label-width="150px" required
            style="width: 100%" prop="business_system_name" placeholder="请输入业务系统名称" clearable />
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
  paging,
  query,
  reset,
  formRef,
  addFormRef,
  type,
  formRules,
} from "./index";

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
