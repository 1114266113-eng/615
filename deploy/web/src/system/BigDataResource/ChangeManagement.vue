<script setup lang="ts">
  import { ref, computed, onMounted } from 'vue'
  import { Search, Refresh, RefreshLeft } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  interface OpLogRow {
    logId: string
    tableCode: string
    tableName: string
    rescatalogRecordId: string
    operationType: string
    operationTypeText: string
    operationDesc: string
    columnName: string
    operator: string
    targetConnectId: string
    operationTime: string
  }

  const operationTypes = [
    { label: '创建表', value: 'CREATE_TABLE' },
    { label: '新增字段', value: 'ADD_COLUMN' },
    { label: '删除字段', value: 'DROP_COLUMN' },
    { label: '创建版本快照', value: 'CREATE_VERSION' },
    { label: '撤回发布', value: 'UNPUBLISH' }
  ]

  const loading = ref(false)
  const rows = ref<OpLogRow[]>([])
  const query = ref({ tableCode: '', operationType: '' })
  const applied = ref({ tableCode: '', operationType: '' })

  const filteredRows = computed(() => {
    const tableKeyword = applied.value.tableCode.toLowerCase()
    return rows.value.filter((row) => {
      const matchTable =
        !tableKeyword ||
        `${row.tableCode || ''} ${row.tableName || ''}`.toLowerCase().includes(tableKeyword)
      const matchType =
        !applied.value.operationType || row.operationType === applied.value.operationType
      return matchTable && matchType
    })
  })

  /** 兼容 BIX 不同接口的返回包装（数组 / {data} / {result} / AxiosResponse） */
  const normalizeList = (res: any): any[] => {
    if (Array.isArray(res)) return res
    if (Array.isArray(res?.data)) return res.data
    if (Array.isArray(res?.result)) return res.result
    if (Array.isArray(res?.data?.data)) return res.data.data
    if (Array.isArray(res?.data?.result)) return res.data.result
    return []
  }

  const loadData = async () => {
    loading.value = true
    try {
      const res = await request.get({ url: '/data/TableOperationLogQuery.json' })
      const list = normalizeList(res)
      rows.value = list.map((item: any) => ({
        logId: item.logId,
        tableCode: item.tableCode,
        tableName: item.tableName,
        rescatalogRecordId: item.rescatalogRecordId,
        operationType: item.operationType,
        operationTypeText: item.operationTypeText,
        operationDesc: item.operationDesc,
        columnName: item.columnName,
        operator: item.operator,
        targetConnectId: item.targetConnectId,
        operationTime: item.operationTime
      }))
    } catch (e) {
      rows.value = []
    } finally {
      loading.value = false
    }
  }

  const onSearch = () => {
    applied.value = { ...query.value }
  }

  const resetQuery = () => {
    query.value = { tableCode: '', operationType: '' }
    applied.value = { tableCode: '', operationType: '' }
    loadData()
  }

  const typeTag = (type: string) => {
    switch (type) {
      case 'CREATE_TABLE':
        return 'primary'
      case 'ADD_COLUMN':
        return 'success'
      case 'DROP_COLUMN':
        return 'danger'
      case 'CREATE_VERSION':
        return 'warning'
      default:
        return 'info'
    }
  }

  onMounted(loadData)
</script>

<template>
  <div class="resource-page">
    <div class="page-head">
      <div>
        <h3>变更管理</h3>
        <p>
          记录对数据表的全部操作日志：创建表、字段新增/删除、版本快照生成、撤回发布等，任何表结构变更均可追溯。
        </p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
      </div>
    </div>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="表名称">
          <el-input
            v-model="query.tableCode"
            placeholder="请输入表编码 / 表名"
            clearable
            style="width: 210px"
            @keyup.enter="onSearch"
          />
        </el-form-item>
        <el-form-item label="操作类型">
          <el-select v-model="query.operationType" placeholder="全部" clearable style="width: 170px">
            <el-option
              v-for="item in operationTypes"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <span class="table-title">操作日志列表</span>
          <el-tag size="small" type="info">共 {{ filteredRows.length }} 条</el-tag>
        </div>
        <div class="toolbar-tip">对数据表的发布、字段变更、版本快照等操作会自动记录在此</div>
      </div>

      <el-table
        v-loading="loading"
        :data="filteredRows"
        border
        stripe
        height="calc(100vh - 430px)"
        style="width: 100%"
      >
        <el-table-column prop="operationTypeText" label="操作类型" width="130">
          <template #default="{ row }">
            <el-tag size="small" :type="typeTag(row.operationType)">{{ row.operationTypeText }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tableCode" label="表编码" min-width="180" show-overflow-tooltip />
        <el-table-column prop="tableName" label="表名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="columnName" label="关联字段" width="150" show-overflow-tooltip />
        <el-table-column prop="operationDesc" label="操作描述" min-width="320" show-overflow-tooltip />
        <el-table-column prop="operator" label="操作人" width="100" />
        <el-table-column prop="targetConnectId" label="目标库" width="130" show-overflow-tooltip />
        <el-table-column prop="operationTime" label="操作时间" width="170" />
      </el-table>
    </el-card>
  </div>
</template>

<style scoped>
  .resource-page {
    height: calc(100vh - 119px);
    padding: 15px;
    box-sizing: border-box;
    overflow: auto;
    background-color: #f5f7fa;
  }

  .page-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    margin-bottom: 12px;
  }

  .page-head h3 {
    margin: 0 0 6px;
    font-size: 18px;
    font-weight: 600;
    color: #303133;
  }

  .page-head p {
    margin: 0;
    max-width: 900px;
    font-size: 13px;
    color: #909399;
  }

  .head-actions {
    display: flex;
    gap: 8px;
    flex-shrink: 0;
  }

  .query-card,
  .table-card {
    margin-bottom: 12px;
    border: 1px solid #e4e7ed;
    border-radius: 6px;
  }

  .query-card :deep(.el-card__body) {
    padding: 14px 16px 2px;
  }

  .query-form :deep(.el-form-item) {
    margin-bottom: 12px;
  }

  .table-card :deep(.el-card__body) {
    padding: 0 16px 12px;
  }

  .table-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 0;
  }

  .toolbar-left {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .table-title {
    font-size: 14px;
    font-weight: 600;
    color: #303133;
  }

  .toolbar-tip {
    font-size: 12px;
    color: #909399;
  }
</style>
