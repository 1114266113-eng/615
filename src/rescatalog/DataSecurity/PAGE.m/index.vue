<template>
  <div class="access-record-page">
    <div class="page-header">
      <h2 class="page-title">数据访问记录</h2>
      <p class="page-desc">查看和管理敏感数据的访问、查询与导出行为</p>
    </div>

    <!-- 查询筛选区域 -->
    <el-form inline class="search-form">
      <el-form-item label="时间范围">
        <el-select v-model="searchForm.timeRange" placeholder="全部" clearable style="width:100px"/>
      </el-form-item>
      <el-form-item label="访问类型">
        <el-select v-model="searchForm.accessType" placeholder="访问风险等级" clearable  style="width:140px"/>
      </el-form-item>
      <el-form-item label="来访状态">
        <el-select v-model="searchForm.statusSelect" placeholder="全部" clearable style="width:100px"/>
      </el-form-item>
      <el-form-item>
        <el-button type="primary">
          <el-icon><Search /></el-icon>查询
        </el-button>
        <el-button>
          <el-icon><Refresh /></el-icon>重置
        </el-button>
      </el-form-item>
    </el-form>

    <!-- 表格 -->
    <el-table :data="tableData" border stripe style="width:100%">
      <el-table-column type="selection" width="55" />
      <el-table-column label="访问时间" prop="accessTime" />
      <el-table-column label="访问用户" prop="accessUser" />
      <el-table-column label="所属部门" prop="dept" />
      <el-table-column label="数据对象" prop="dataObj" />
      <!-- <el-table-column label="IP地址" prop="ip" /> -->
      <el-table-column label="风险等级" prop="riskLevel">
        <template #default="{ row }">
          <el-tag v-if="row.riskTag" :type="row.riskTagType">{{ row.riskTag }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="status">
        <template #default="{ row }">
          <el-switch v-model="row.switchVal" />
        </template>
      </el-table-column>
      <el-table-column label="操作" fixed="right">
        <template #default>
          <el-button link type="primary">查看</el-button>
          <el-button link type="danger">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <div class="pagination-wrap">
      <el-pagination
        v-model:current-page="page.current"
        :page-size="page.size"
        :total="page.total"
        layout="prev, pager, next"
      />
      <div class="page-jump">
        <span>前往</span>
        <el-input v-model="page.current" style="width:60px" />
        <span>页</span>
      </div>
      <div class="page-total">共 {{ page.total }} / 共条记录</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'

const searchForm = reactive({
  timeRange: '',
  accessType: '',
  statusInput: '',
  statusSelect: ''
})

const page = reactive({
  current: 1,
  size: 10,
  total: 1247
})

const tableData = ref([
  {
    accessTime: '2026‑06‑02 10:18:22',
    accessUser: '李明',
    dept: '风控部',
    dataObj: '查看',
    ip: 'date',
    riskLevel: '',
    riskTag: '高风险',
    riskTagType: 'danger',
    switchVal: true
  },
  {
    accessTime: '2026‑06‑02 10:18:22',
    accessUser: '李明',
    dept: '风控部',
    dataObj: '客户链表表',
    ip: 'vercher',
    riskLevel: '50',
    riskTag: '中风险',
    riskTagType: 'warning',
    switchVal: true
  },
  {
    accessTime: '2026‑06‑02 10:18:22',
    accessUser: '李明',
    dept: '客户手机号表',
    dataObj: '查询',
    ip: 'vercher',
    riskLevel: '50',
    riskTag: '正常',
    riskTagType: 'success',
    switchVal: true
  },
  {
    accessTime: '10.128.3.45',
    accessUser: '中风险',
    dept: '查看',
    dataObj: '详情',
    ip: 'vercher',
    riskLevel: '50',
    riskTag: '',
    riskTagType: '',
    switchVal: true
  },
  {
    accessTime: '2026‑06‑02 10:18:22',
    accessUser: '中风险',
    dept: '查看',
    dataObj: '详情',
    ip: 'int',
    riskLevel: '10',
    riskTag: '',
    riskTagType: '',
    switchVal: true
  },
  {
    accessTime: '10.128.3.45',
    accessUser: '中风险',
    dept: '已拦截',
    dataObj: '已拦截',
    ip: 'int',
    riskLevel: '10',
    riskTag: '',
    riskTagType: '',
    switchVal: true
  }
])
</script>

<style scoped>
.access-record-page {
  box-sizing: border-box;
  padding: 16px;
  height: calc(100vh - 119px);
  overflow-y: auto;
}
.page-title {
  margin: 0 0 4px 0;
  font-size: 20px;
  font-weight: 600;
  color: var(--art-gray-900);
}
.page-desc {
  margin: 0 0 12px 0;
  color: var(--art-gray-600);
}
.search-form {
  margin-bottom: 16px;
  padding: 12px 16px;
  flex-wrap: wrap;
  background-color: var(--default-box-color);
  border: 1px solid var(--default-border);
  border-radius: calc(var(--custom-radius) / 3 + 2px);
}
.pagination-wrap {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-top: 16px;
  flex-wrap: wrap;
}
.page-jump {
  display: flex;
  align-items: center;
  gap: 6px;
}
.page-total {
  margin-left: auto;
  color: var(--art-gray-600);
}
</style>