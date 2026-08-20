<template>
  <div class="access-record-page">
    <div class="page-header">
      <h2 class="page-title">📊 数据访问记录</h2>
      <p class="page-desc">查看和管理敏感数据的访问、查询与导出行为</p>
    </div>

    <!-- 查询筛选区域 -->
    <el-form :model="searchForm" inline class="search-form">
      <el-form-item label="时间范围">
        <el-select v-model="searchForm.timeRange" placeholder="全部时间" clearable style="width:150px">
          <el-option label="近1小时" value="1h" />
          <el-option label="近24小时" value="24h" />
          <el-option label="近7天" value="7d" />
          <el-option label="近30天" value="30d" />
          <el-option label="自定义" value="custom" />
        </el-select>
      </el-form-item>
      <el-form-item label="访问类型">
        <el-select v-model="searchForm.accessType" placeholder="全部类型" clearable style="width:140px">
          <el-option label="查询" value="query" />
          <el-option label="导出" value="export" />
          <el-option label="下载" value="download" />
          <el-option label="预览" value="preview" />
        </el-select>
      </el-form-item>
      <el-form-item label="风险等级">
        <el-select v-model="searchForm.riskLevel" placeholder="全部风险" clearable style="width:140px">
          <el-option label="高风险" value="high" />
          <el-option label="中风险" value="medium" />
          <el-option label="低风险" value="low" />
          <el-option label="正常" value="normal" />
        </el-select>
      </el-form-item>
      <el-form-item label="访问状态">
        <el-select v-model="searchForm.status" placeholder="全部状态" clearable style="width:120px">
          <el-option label="成功" value="success" />
          <el-option label="失败" value="failed" />
          <el-option label="拦截" value="blocked" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">
          <el-icon><Search /></el-icon>查询
        </el-button>
        <el-button @click="handleReset">
          <el-icon><Refresh /></el-icon>重置
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table :data="tableData" border stripe style="width:100%">
      <el-table-column type="selection" width="55" />
      <el-table-column label="访问时间" prop="accessTime" min-width="160" />
      <el-table-column label="访问用户" prop="accessUser" width="100" />
      <el-table-column label="所属部门" prop="dept" width="120" />
      <el-table-column label="数据对象" prop="dataObj" min-width="150" />
      <el-table-column label="访问类型" prop="accessType" width="100" />
      <el-table-column label="来源IP" prop="ip" width="140" />
      <el-table-column label="风险等级" prop="riskLevel" width="110" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.riskTag" :type="row.riskTagType" effect="light">
            {{ row.riskTag }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="row.statusType" size="small">
            {{ row.statusText }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right" width="150" align="center">
        <template #default="{ row }">
          <el-button link type="primary" @click="handleView(row)">查看</el-button>
          <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="page.current"
        v-model:page-size="page.size"
        :total="page.total"
        layout="prev, pager, next"
        @current-change="handlePageChange"
      />
      <div class="page-jump">
        <span>前往</span>
        <el-input v-model.number="page.current" style="width:60px" @change="handlePageChange" />
        <span>页</span>
      </div>
      <div class="page-total">共 {{ page.total }} 条记录</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'

// 数据行类型定义
interface AccessRecord {
  id: string
  accessTime: string
  accessUser: string
  dept: string
  dataObj: string
  accessType: string
  ip: string
  riskLevel: string
  riskTag: string
  riskTagType: 'danger' | 'warning' | 'info' | 'success'
  status: string
  statusText: string
  statusType: 'success' | 'danger' | 'warning' | 'info'
}

// 搜索表单
const searchForm = reactive({
  timeRange: '',
  accessType: '',
  riskLevel: '',
  status: ''
})

// 分页
const page = reactive({
  current: 1,
  size: 10,
  total: 1247
})

// 表格数据
const tableData = ref<AccessRecord[]>([
  {
    id: '1',
    accessTime: '2026-08-19 14:32:18',
    accessUser: '张伟',
    dept: '研发部',
    dataObj: '用户信息表 (user_info)',
    accessType: '查询',
    ip: '192.168.1.105',
    riskLevel: 'high',
    riskTag: '高风险',
    riskTagType: 'danger',
    status: 'blocked',
    statusText: '已拦截',
    statusType: 'danger'
  },
  {
    id: '2',
    accessTime: '2026-08-19 14:20:05',
    accessUser: '李明',
    dept: '风控部',
    dataObj: '客户交易明细 (transaction)',
    accessType: '导出',
    ip: '192.168.1.88',
    riskLevel: 'high',
    riskTag: '高风险',
    riskTagType: 'danger',
    status: 'success',
    statusText: '成功',
    statusType: 'success'
  },
  {
    id: '3',
    accessTime: '2026-08-19 13:45:22',
    accessUser: '王芳',
    dept: '运营部',
    dataObj: '用户行为数据 (behavior_log)',
    accessType: '查询',
    ip: '192.168.1.120',
    riskLevel: 'medium',
    riskTag: '中风险',
    riskTagType: 'warning',
    status: 'success',
    statusText: '成功',
    statusType: 'success'
  },
  {
    id: '4',
    accessTime: '2026-08-19 12:10:33',
    accessUser: '赵强',
    dept: '市场部',
    dataObj: '客户画像数据 (customer_profile)',
    accessType: '下载',
    ip: '10.128.3.45',
    riskLevel: 'medium',
    riskTag: '中风险',
    riskTagType: 'warning',
    status: 'blocked',
    statusText: '已拦截',
    statusType: 'danger'
  },
  {
    id: '5',
    accessTime: '2026-08-19 11:28:09',
    accessUser: '刘静',
    dept: '数据分析部',
    dataObj: '订单汇总表 (order_summary)',
    accessType: '查询',
    ip: '192.168.1.67',
    riskLevel: 'low',
    riskTag: '低风险',
    riskTagType: 'info',
    status: 'success',
    statusText: '成功',
    statusType: 'success'
  },
  {
    id: '6',
    accessTime: '2026-08-19 10:55:41',
    accessUser: '陈涛',
    dept: '研发部',
    dataObj: 'API接口日志 (api_log)',
    accessType: '预览',
    ip: '192.168.1.200',
    riskLevel: 'normal',
    riskTag: '正常',
    riskTagType: 'success',
    status: 'success',
    statusText: '成功',
    statusType: 'success'
  },
  {
    id: '7',
    accessTime: '2026-08-19 09:40:15',
    accessUser: '孙丽',
    dept: '财务部',
    dataObj: '财务报表 (financial_report)',
    accessType: '导出',
    ip: '10.128.3.78',
    riskLevel: 'low',
    riskTag: '低风险',
    riskTagType: 'info',
    status: 'failed',
    statusText: '失败',
    statusType: 'warning'
  },
  {
    id: '8',
    accessTime: '2026-08-19 08:30:00',
    accessUser: '周磊',
    dept: '运维部',
    dataObj: '服务器日志 (server_log)',
    accessType: '查询',
    ip: '192.168.1.150',
    riskLevel: 'normal',
    riskTag: '正常',
    riskTagType: 'success',
    status: 'success',
    statusText: '成功',
    statusType: 'success'
  }
])

// 查询
const handleSearch = () => {
  ElMessage.success('查询完成')
  page.current = 1
}

// 重置
const handleReset = () => {
  searchForm.timeRange = ''
  searchForm.accessType = ''
  searchForm.riskLevel = ''
  searchForm.status = ''
  page.current = 1
  ElMessage.info('已重置筛选条件')
}

// 分页切换
const handlePageChange = () => {
  // 实际项目中这里会重新请求数据
  ElMessage.info(`切换到第 ${page.current} 页`)
}

// 查看
const handleView = (row: AccessRecord) => {
  ElMessage.info(`查看记录：${row.accessUser} - ${row.dataObj}`)
}

// 删除
const handleDelete = (row: AccessRecord) => {
  ElMessageBox.confirm(`确认删除该条访问记录吗？`, '提示', {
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
.access-record-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow-y: auto;
  background: var(--default-bg-color);
}

.page-header {
  margin-bottom: 16px;
}

.page-title {
  margin: 0 0 4px 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--art-gray-900);
}

.page-desc {
  margin: 0;
  color: var(--art-gray-600);
  font-size: 14px;
}

.search-form {
  margin-bottom: 16px;
  padding: 16px 18px;
  flex-wrap: wrap;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}

.search-form :deep(.el-form-item) {
  margin-bottom: 0;
}

.pagination-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 16px;
  padding: 12px 0;
  flex-wrap: wrap;
}

.page-jump {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--art-gray-600);
}

.page-jump .el-input {
  width: 60px;
}

.page-total {
  margin-left: auto;
  color: var(--art-gray-600);
  font-size: 14px;
}
</style>