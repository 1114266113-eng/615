<script setup lang="ts">
  import { ref, computed, onMounted } from 'vue'
  import { Search, Refresh, RefreshLeft } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  interface ChangeItem {
    changeType: string
    changeTypeCode: string
    columnName: string
    dataType?: string
    dataLength?: number
    columnComment?: string
  }

  interface VersionRow {
    versionId: string
    tableCode: string
    tableName: string
    versionNo: number
    currentVersion: string
    versionTableName: string
    changeDesc: string
    changeCount: number
    publishStatus: string
    publisher: string
    publishTime: string
    changes: ChangeItem[]
  }

  const loading = ref(false)
  const rows = ref<VersionRow[]>([])
  const query = ref({ tableCode: '' })
  const appliedQuery = ref('')

  const filteredRows = computed(() => {
    if (!appliedQuery.value) return rows.value
    const keyword = appliedQuery.value.toLowerCase()
    return rows.value.filter((row) =>
      `${row.tableCode || ''} ${row.tableName || ''}`.toLowerCase().includes(keyword)
    )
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
      const res = await request.get({ url: '/data/TableVersionQuery.json' })
      const list = normalizeList(res)
      rows.value = list.map((item: any) => ({
        versionId: item.versionId,
        tableCode: item.tableCode,
        tableName: item.tableName,
        versionNo: item.versionNo,
        currentVersion: item.currentVersion,
        versionTableName: item.versionTableName,
        changeDesc: item.changeDesc,
        changeCount: item.changeCount,
        publishStatus: item.publishStatus,
        publisher: item.publisher,
        publishTime: item.publishTime,
        changes: item.changes || []
      }))
    } catch (e) {
      rows.value = []
    } finally {
      loading.value = false
    }
  }

  const onSearch = () => {
    appliedQuery.value = query.value.tableCode
  }

  const resetQuery = () => {
    query.value.tableCode = ''
    appliedQuery.value = ''
    loadData()
  }

  const statusTagType = (status: string) => (status === '当前版本' ? 'success' : 'info')

  onMounted(loadData)
</script>

<template>
  <div class="resource-page">
    <div class="page-head">
      <div>
        <h3>版本控制</h3>
        <p>
          对数据模型的迭代版本进行全生命周期管理：发布时字段新增/删除会自动生成新版本快照表（v1、v2…）并迁移数据，确保模型变更可追溯。
        </p>
      </div>
      <div class="head-actions">
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
      </div>
    </div>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="模型名称">
          <el-input
            v-model="query.tableCode"
            placeholder="请输入表编码 / 模型名称"
            clearable
            style="width: 210px"
            @keyup.enter="onSearch"
          />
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
          <span class="table-title">模型版本列表</span>
          <el-tag size="small" type="info">共 {{ filteredRows.length }} 条</el-tag>
        </div>
        <div class="toolbar-tip">点击行首箭头可查看字段变更明细</div>
      </div>

      <el-table
        v-loading="loading"
        :data="filteredRows"
        border
        stripe
        height="calc(100vh - 430px)"
        style="width: 100%"
      >
        <el-table-column type="expand">
          <template #default="{ row }">
            <div class="change-detail">
              <div class="change-detail__head">
                <span class="change-detail__title">字段变更明细</span>
                <el-tag size="small" type="info">共 {{ row.changes.length }} 项</el-tag>
                <el-tag size="small" type="warning">版本快照表：{{ row.versionTableName }}</el-tag>
              </div>
              <el-table v-if="row.changes.length" :data="row.changes" size="small" border style="width: 100%">
                <el-table-column label="变更类型" width="120">
                  <template #default="{ row: change }">
                    <el-tag size="small" :type="change.changeTypeCode === 'ADD' ? 'success' : 'danger'">
                      {{ change.changeType }}
                    </el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="columnName" label="字段名" min-width="160" show-overflow-tooltip />
                <el-table-column prop="dataType" label="数据类型" width="130" />
                <el-table-column prop="dataLength" label="长度" width="100" />
                <el-table-column prop="columnComment" label="字段注释" min-width="200" show-overflow-tooltip />
              </el-table>
              <el-empty v-else description="暂无变更明细" :image-size="60" />
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="tableName" label="模型名称" min-width="190" show-overflow-tooltip>
          <template #default="{ row }">{{ row.tableName || row.tableCode }}</template>
        </el-table-column>
        <el-table-column prop="currentVersion" label="当前版本" width="100" />
        <el-table-column prop="versionNo" label="版本号" width="100">
          <template #default="{ row }">v{{ row.versionNo }}</template>
        </el-table-column>
        <el-table-column prop="versionTableName" label="版本表" min-width="200" show-overflow-tooltip />
        <el-table-column prop="publishStatus" label="发布状态" width="110">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.publishStatus)">{{ row.publishStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publisher" label="发布人" width="100" />
        <el-table-column prop="publishTime" label="发布时间" width="170" />
        <el-table-column prop="changeDesc" label="变更说明" min-width="260" show-overflow-tooltip />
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

  .change-detail {
    padding: 12px 16px 16px;
    background-color: #fafbfc;
  }

  .change-detail__head {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 10px;
  }

  .change-detail__title {
    font-size: 13px;
    font-weight: 600;
    color: #303133;
  }
</style>
