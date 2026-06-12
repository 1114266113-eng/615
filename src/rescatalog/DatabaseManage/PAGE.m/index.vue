<script setup lang="ts">
import {
  Plus,
  Search,
  RefreshLeft,
  Edit,
  Delete,
  Connection,
} from "@element-plus/icons-vue";
import {
  searchForm,
  configTableData,
  configTableTotal,
  currentPage,
  pageSize,
  loading,
  visible,
  dialogTitle,
  addForm,
  dbTypeOptions,
  query,
  reset,
  handleAdd,
  handleEdit,
  handleDelete,
  handleSave,
  handleTestConn,
  handleStatusChange,
  handleCurrentChange,
  handleSizeChange,
  getDbTypeTagColor,
} from "./index";
</script>

<template>
  <ss:HViewPort class="h-db-manage-container" :border="false" layout="vbox" :gap="10">
    <!-- 页面标题栏 -->
    <ss:ViewportTitle title="数据库连接管理">
      <template #toolbar>
        <ss:HButton type="primary" :icon="Plus" @click="handleAdd">
          新增连接
        </ss:HButton>
      </template>
    </ss:ViewportTitle>

    <!-- 搜索区域 -->
    <ss:HCard title="搜索条件">
      <ss:HFormPanel :form-data="searchForm" layout="horizontal">
        <ss:HTextField
          label-width="100px"
          label="名称/地址"
          prop="keyword"
          v-model="searchForm.keyword"
          placeholder="请输入搜索关键词"
          clearable
          style="width: 300px"
        />
        <ss:HComboField
          label-width="100px"
          label="数据库类型"
          prop="db_type"
          v-model="searchForm.db_type"
          :options="dbTypeOptions"
          placeholder="全部"
          clearable
          style="width: 250px"
        />
        <ss:HFormItem class="form-btn-wrapper">
          <ss:HButton type="primary" :icon="Search" @click="query">
            查询
          </ss:HButton>
          <ss:HButton :icon="RefreshLeft" @click="reset">
            重置
          </ss:HButton>
        </ss:HFormItem>
      </ss:HFormPanel>
    </ss:HCard>

    <!-- 数据列表 -->
    <ss:HCard title="连接列表">
      <div class="table-wrapper">
        <ss:HGridPanel
          v-loading="loading"
          :data="configTableData"
          border
          stripe
          highlight-current-row
          height="100%"
        >
          <ss:HGridColumn prop="db_name" label="连接名称" width="180" show-overflow-tooltip />
          <ss:HGridColumn prop="db_type" label="数据库类型" width="150">
            <template #default="{ row }">
              <ss:HTag :color="getDbTypeTagColor(row.db_type)">
                {{ dbTypeOptions.find((item: any) => item.value === row.db_type)?.label || row.db_type }}
              </ss:HTag>
            </template>
          </ss:HGridColumn>
          <ss:HGridColumn prop="host" label="主机地址" width="160" show-overflow-tooltip />
          <ss:HGridColumn prop="port" label="端口" width="80" />
          <ss:HGridColumn prop="db_instance" label="数据库实例" width="150" show-overflow-tooltip />
          <ss:HGridColumn prop="username" label="用户名" width="120" />
          <ss:HGridColumn prop="status" label="状态" width="100">
            <template #default="{ row }">
              <ss:HSwitch
                :model-value="row.status === 1"
                active-text="启用"
                inactive-text="禁用"
                @change="handleStatusChange(row)"
              />
            </template>
          </ss:HGridColumn>
          <ss:HGridColumn prop="created_user_name" label="创建人" width="120" />
          <ss:HGridColumn prop="created_date" label="创建时间" width="180" />
          <ss:HGridColumn label="操作" width="260" fixed="right">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 5px">
                <ss:HButton size="small" type="primary" :icon="Edit" @click="handleEdit(row)">
                  编辑
                </ss:HButton>
                <ss:HButton size="small" type="success" :icon="Connection" @click="handleTestConn(row)">
                  测试
                </ss:HButton>
                <ss:HPopConfirm
                  title="确认删除"
                  content="确定删除该数据库连接吗？此操作不可恢复。"
                  @confirm="handleDelete(row)"
                >
                  <ss:HButton size="small" type="danger" :icon="Delete">
                    删除
                  </ss:HButton>
                </ss:HPopConfirm>
              </div>
            </template>
          </ss:HGridColumn>
          <template #paging>
            <ss:HPagination
              v-model:current-page="currentPage"
              v-model:page-size="pageSize"
              :page-sizes="[10, 20, 50, 100]"
              :total="configTableTotal"
              layout="total, sizes, prev, pager, next, jumper"
              @current-change="handleCurrentChange"
              @update:page-size="handleSizeChange"
            />
          </template>
        </ss:HGridPanel>
      </div>
    </ss:HCard>

    <!-- 新增/编辑 表单对话框 -->
    <ss:HDialog
      v-model="visible"
      :title="dialogTitle"
      width="600px"
      :close-on-click-modal="false"
    >
      <div style="max-height: 480px; overflow-y: auto">
        <ss:HFormPanel :form-data="addForm">
          <ss:HTextField
            label-width="120px"
            label="连接名称"
            required
            prop="db_name"
            v-model="addForm.db_name"
            placeholder="请输入连接名称（如：生产库）"
            style="width: 100%"
            clearable
          />
          <ss:HComboField
            label-width="120px"
            label="数据库类型"
            required
            prop="db_type"
            v-model="addForm.db_type"
            :options="dbTypeOptions"
            placeholder="请选择数据库类型"
            style="width: 100%"
          />
          <ss:HTextField
            label-width="120px"
            label="主机地址"
            required
            prop="host"
            v-model="addForm.host"
            placeholder="请输入主机地址"
            style="width: 100%"
            clearable
          />
          <ss:HNumberField
            label-width="120px"
            label="端口"
            required
            prop="port"
            v-model="addForm.port"
            placeholder="请输入端口号"
            style="width: 100%"
            clearable
          />
          <ss:HTextField
            label-width="120px"
            label="数据库实例"
            required
            prop="db_instance"
            v-model="addForm.db_instance"
            placeholder="请输入数据库实例名称"
            style="width: 100%"
            clearable
          />
          <ss:HTextField
            label-width="120px"
            label="用户名"
            required
            prop="username"
            v-model="addForm.username"
            placeholder="请输入用户名"
            style="width: 100%"
            clearable
          />
          <ss:HTextField
            label-width="120px"
            label="密码"
            required
            prop="password"
            v-model="addForm.password"
            placeholder="请输入密码"
            type="password"
            show-password
            style="width: 100%"
            clearable
          />
        </ss:HFormPanel>
      </div>
      <template #footer>
        <ss:HButton @click="visible = false">取消</ss:HButton>
        <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
      </template>
    </ss:HDialog>
  </ss:HViewPort>
</template>

<style scoped>
.h-db-manage-container {
  padding: 15px;
  box-sizing: border-box;
  height: calc(-119px + 100vh) !important;
  background-color: transparent;
}

.h-db-manage-container :deep(.h-panel-body) {
  background-color: transparent;
}

.form-btn-wrapper {
  display: flex;
  gap: 8px;
  align-items: center;
}

.table-wrapper {
  height: calc(100vh - 370px);
  min-height: 300px;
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