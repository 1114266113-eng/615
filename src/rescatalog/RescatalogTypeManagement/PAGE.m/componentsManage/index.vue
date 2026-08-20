<template>
  <div class="component-manage-page">
    <div class="page-header">
      <h2 class="page-title">🧩 构件管理</h2>
      <div class="search-bar">
        <el-input
          v-model="searchForm.name"
          placeholder="构件名称"
          clearable
          style="width:150px"
        />
        <el-input
          v-model="searchForm.code"
          placeholder="构件编码"
          clearable
          style="width:150px"
        />
        <el-select
          v-model="searchForm.type"
          placeholder="构件类型"
          clearable
          style="width:150px"
        >
          <el-option label="UI组件" value="ui" />
          <el-option label="业务组件" value="business" />
          <el-option label="工具组件" value="tool" />
          <el-option label="数据组件" value="data" />
        </el-select>
        <el-select
          v-model="searchForm.package"
          placeholder="所属构件包"
          clearable
          style="width:160px"
        >
          <el-option label="基础组件库" value="base" />
          <el-option label="业务组件库" value="business" />
          <el-option label="数据组件库" value="data" />
          <el-option label="工具组件库" value="tool" />
        </el-select>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>搜索
        </el-button>
        <el-button @click="handleReset">重置</el-button>
      </div>
      <div class="header-buttons">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon>添加
        </el-button>
      </div>
    </div>

    <el-table :data="tableData" border stripe style="width:100%" class="component-table">
      <el-table-column label="构件名称" prop="componentName" min-width="140" show-overflow-tooltip />
      <el-table-column label="构件编码" prop="componentCode" width="140" />
      <el-table-column label="构件类型" prop="componentType" width="120" />
      <el-table-column label="版本号" prop="version" width="110" />
      <el-table-column label="所属构件包" prop="componentPackage" width="150" show-overflow-tooltip />
      <el-table-column label="上传人" prop="uploadUser" width="100" />
      <el-table-column label="上传时间" prop="uploadTime" min-width="160" />
      <el-table-column label="状态" prop="status" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.statusType" size="small">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="160" align="center">
        <template #default="{ row }">
          <el-button size="small" type="primary" @click="handleEdit(row)">编辑</el-button>
          <el-button size="small" type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="page.current"
        v-model:page-size="page.size"
        :total="page.total"
        layout="total, prev, pager, next, jumper"
        :page-sizes="[10, 20, 50]"
        background
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { Plus, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

// 构件数据类型
interface ComponentRecord {
  id: string
  componentName: string
  componentCode: string
  componentType: string
  version: string
  componentPackage: string
  uploadUser: string
  uploadTime: string
  status: string
  statusType: 'success' | 'warning' | 'danger' | 'info'
}

// 搜索表单
const searchForm = reactive({
  name: '',
  code: '',
  type: '',
  package: ''
})

// 分页
const page = reactive({
  current: 1,
  size: 10,
  total: 56
})

// 表格数据
const tableData = ref<ComponentRecord[]>([
  {
    id: '1',
    componentName: '基础按钮组件',
    componentCode: 'COM-UI-001',
    componentType: 'UI组件',
    version: 'v2.3.1',
    componentPackage: '基础组件库',
    uploadUser: '张三',
    uploadTime: '2026-08-19 14:30:00',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '2',
    componentName: '数据表格组件',
    componentCode: 'COM-UI-008',
    componentType: 'UI组件',
    version: 'v3.1.0',
    componentPackage: '基础组件库',
    uploadUser: '李四',
    uploadTime: '2026-08-18 16:45:22',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '3',
    componentName: '树形菜单组件',
    componentCode: 'COM-UI-012',
    componentType: 'UI组件',
    version: 'v1.5.2',
    componentPackage: '基础组件库',
    uploadUser: '王五',
    uploadTime: '2026-08-18 10:20:15',
    status: '审核中',
    statusType: 'warning'
  },
  {
    id: '4',
    componentName: '表单验证组件',
    componentCode: 'COM-BIZ-003',
    componentType: '业务组件',
    version: 'v2.0.0',
    componentPackage: '业务组件库',
    uploadUser: '赵六',
    uploadTime: '2026-08-17 09:15:33',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '5',
    componentName: '图表展示组件',
    componentCode: 'COM-BIZ-007',
    componentType: '业务组件',
    version: 'v1.8.4',
    componentPackage: '业务组件库',
    uploadUser: '孙七',
    uploadTime: '2026-08-16 13:50:08',
    status: '已下架',
    statusType: 'danger'
  },
  {
    id: '6',
    componentName: '文件上传组件',
    componentCode: 'COM-TOOL-002',
    componentType: '工具组件',
    version: 'v3.2.0',
    componentPackage: '工具组件库',
    uploadUser: '周八',
    uploadTime: '2026-08-16 11:25:40',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '7',
    componentName: '数据导出组件',
    componentCode: 'COM-DATA-004',
    componentType: '数据组件',
    version: 'v2.1.3',
    componentPackage: '数据组件库',
    uploadUser: '吴九',
    uploadTime: '2026-08-15 17:00:12',
    status: '审核中',
    statusType: 'warning'
  },
  {
    id: '8',
    componentName: '日志监控组件',
    componentCode: 'COM-TOOL-009',
    componentType: '工具组件',
    version: 'v1.2.1',
    componentPackage: '工具组件库',
    uploadUser: '郑十',
    uploadTime: '2026-08-15 08:45:55',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '9',
    componentName: '权限管理组件',
    componentCode: 'COM-BIZ-015',
    componentType: '业务组件',
    version: 'v4.0.0',
    componentPackage: '业务组件库',
    uploadUser: '冯一',
    uploadTime: '2026-08-14 14:20:30',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '10',
    componentName: '消息推送组件',
    componentCode: 'COM-TOOL-016',
    componentType: '工具组件',
    version: 'v2.0.5',
    componentPackage: '工具组件库',
    uploadUser: '陈二',
    uploadTime: '2026-08-14 10:10:18',
    status: '已下架',
    statusType: 'danger'
  },
  {
    id: '11',
    componentName: '报表生成组件',
    componentCode: 'COM-DATA-008',
    componentType: '数据组件',
    version: 'v1.9.2',
    componentPackage: '数据组件库',
    uploadUser: '林三',
    uploadTime: '2026-08-13 16:35:45',
    status: '已发布',
    statusType: 'success'
  },
  {
    id: '12',
    componentName: '流程引擎组件',
    componentCode: 'COM-BIZ-020',
    componentType: '业务组件',
    version: 'v3.1.0',
    componentPackage: '业务组件库',
    uploadUser: '黄四',
    uploadTime: '2026-08-13 09:00:00',
    status: '审核中',
    statusType: 'warning'
  }
])

// 搜索
const handleSearch = () => {
  ElMessage.success('搜索完成')
  page.current = 1
}

// 重置
const handleReset = () => {
  searchForm.name = ''
  searchForm.code = ''
  searchForm.type = ''
  searchForm.package = ''
  page.current = 1
  ElMessage.info('已重置搜索条件')
}

// 添加
const handleAdd = () => {
  ElMessage.info('打开添加构件弹窗')
}

// 编辑
const handleEdit = (row: ComponentRecord) => {
  ElMessage.info(`编辑构件：${row.componentName}`)
}

// 删除
const handleDelete = (row: ComponentRecord) => {
  ElMessageBox.confirm(`确认删除构件"${row.componentName}"吗？`, '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning'
  }).then(() => {
    const index = tableData.value.findIndex(item => item.id === row.id)
    if (index > -1) {
      tableData.value.splice(index, 1)
      page.total -= 1
      ElMessage.success('删除成功')
    }
  }).catch(() => {})
}
</script>

<style scoped>
.component-manage-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow-y: auto;
  background: var(--default-bg-color);
}

.page-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
  padding: 14px 18px;
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--art-gray-900);
  flex-shrink: 0;
}

.search-bar {
  display: flex;
  gap: 10px;
  flex: 1;
  flex-wrap: wrap;
  align-items: center;
}

.search-bar :deep(.el-form-item) {
  margin-bottom: 0;
}

.header-buttons {
  display: flex;
  gap: 8px;
  flex-shrink: 0;
}

.component-table {
  background: var(--default-box-color);
}

.component-table :deep(.el-table th.el-table__cell) {
  background: var(--art-gray-200);
  color: var(--art-gray-900);
  font-weight: 500;
}

:deep(.el-table .el-button--small) {
  margin: 0 4px;
}

.pagination-wrap {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
  padding: 12px 18px;
  background: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}
</style>