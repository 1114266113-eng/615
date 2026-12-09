<script setup lang="ts">
  import { onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { RefreshLeft, Search } from '@element-plus/icons-vue'
  import request from '@/utils/http'
  import { GeneralDataBrowsing } from '@/api/DIConfig/dataPreviewApi'

  interface DatasetOption {
    id: string
    name: string
  }

  interface TableColumn {
    prop: string
    label: string
  }

  const datasetOptions = ref<DatasetOption[]>([])
  const selectedDatasetId = ref('')
  const optionsLoading = ref(false)
  const loading = ref(false)
  const tableColumns = ref<TableColumn[]>([])
  const tableData = ref<any[]>([])
  const currentPage = ref(1)
  const pageSize = ref(10)
  const total = ref(0)
  const gridRef = ref()

  /** 达梦等数据库返回的字段名可能是大写，这里统一按小写取值，避免表格单元格空白 */
  const lowerCaseKeys = (row: Record<string, any>) => {
    const normalized: Record<string, any> = {}
    Object.keys(row || {}).forEach((key) => {
      normalized[key.toLowerCase()] = row[key]
    })
    return normalized
  }

  /** 加载可选数据集（资料集）列表 */
  const loadDatasets = async () => {
    optionsLoading.value = true
    try {
      const res: any = await request.get({
        url: '/data/GridData.json',
        params: {
          dataId: 'Rescatalog.selectRescatalog',
          start: 1,
          limit: 1000
        }
      })
      const list = res?.data || []
      datasetOptions.value = list
        .map((item: any) => {
          const row = lowerCaseKeys(item)
          return {
            id: String(row.rescatalog_record_id || ''),
            name: row.rescatalog_name || row.rescatalog_code || ''
          }
        })
        .filter((item: DatasetOption) => item.id)
        .sort((a: DatasetOption, b: DatasetOption) => a.name.localeCompare(b.name, 'zh-CN'))
    } catch (error: any) {
      ElMessage.error(error?.message || '加载数据集列表失败')
    } finally {
      optionsLoading.value = false
    }
  }

  /** 根据选中的数据集加载数据 */
  const loadData = async () => {
    if (!selectedDatasetId.value) {
      tableColumns.value = []
      tableData.value = []
      total.value = 0
      return
    }
    loading.value = true
    try {
      const res: any = await GeneralDataBrowsing({
        rescatalog_id: selectedDatasetId.value,
        start: currentPage.value,
        pageNum: currentPage.value,
        pageSize: pageSize.value
      })
      if (!res || res.success === false) {
        tableColumns.value = []
        tableData.value = []
        total.value = 0
        if (res?.message) ElMessage.warning(res.message)
        return
      }
      const rawRows: Record<string, any>[] = Array.isArray(res.data) ? res.data : []
      const rawColumns: any[] = Array.isArray(res.columns) ? res.columns : []
      // 元数据里登记的字段名与注释，仅用于给真实数据列补充中文标签
      const metaLabels = new Map<string, string>()
      rawColumns.forEach((col: any) => {
        const name = String(col.columnName || col.fieldName || col.prop || '')
        if (name) metaLabels.set(name.toLowerCase(), col.remarks || col.comment || name)
      })
      let columns: TableColumn[] = []
      if (rawRows.length) {
        // 以数据集真实返回的列作为表格列，避免元数据登记不全时缺列或出现重复列
        columns = Object.keys(rawRows[0]).map((key) => ({
          prop: key.toLowerCase(),
          label: metaLabels.get(key.toLowerCase()) || key
        }))
      } else {
        // 当前页没有数据时退回元数据字段，保证表头可见
        columns = rawColumns
          .map((col: any) => ({
            prop: String(col.columnName || col.fieldName || col.prop || '').toLowerCase(),
            label: col.remarks || col.comment || col.columnName || col.fieldName || ''
          }))
          .filter((col: TableColumn) => col.prop)
      }
      tableColumns.value = columns
      tableData.value = rawRows.map(lowerCaseKeys)
      total.value = Number(res.totalCount ?? res.count ?? 0)
    } catch (error: any) {
      tableColumns.value = []
      tableData.value = []
      total.value = 0
      ElMessage.error(error?.message || '加载数据集数据失败')
    } finally {
      loading.value = false
    }
  }

  const handleDatasetChange = () => {
    currentPage.value = 1
    loadData()
  }

  const handleCurrentChange = (page: number) => {
    currentPage.value = page
    loadData()
  }

  const handleSizeChange = (size: number) => {
    pageSize.value = size
    currentPage.value = 1
    loadData()
  }

  const handleReset = () => {
    selectedDatasetId.value = ''
    currentPage.value = 1
    tableColumns.value = []
    tableData.value = []
    total.value = 0
  }

  onMounted(loadDatasets)
</script>

<template>
  <div class="access-data-list-container">
    <div class="toolbar">
      <span class="toolbar-label">数据集</span>
      <el-select
        v-model="selectedDatasetId"
        filterable
        clearable
        :loading="optionsLoading"
        placeholder="请选择数据集"
        class="dataset-select"
        @change="handleDatasetChange"
      >
        <el-option v-for="item in datasetOptions" :key="item.id" :label="item.name" :value="item.id" />
      </el-select>
      <ss:HButton type="primary" @click="loadData">
        <ss:HIcon><Search /></ss:HIcon>
        查询
      </ss:HButton>
      <ss:HButton @click="handleReset">
        <ss:HIcon><RefreshLeft /></ss:HIcon>
        重置
      </ss:HButton>
      <span class="toolbar-tip" v-if="selectedDatasetId">共 {{ total }} 条数据</span>
    </div>
    <div class="table-area" v-loading="loading">
      <ss:HGridPanel ref="gridRef" :data="tableData" border stripe>
        <ss:HGridColumn type="index" label="序号" width="60" align="center" />
        <ss:HGridColumn
          v-for="col in tableColumns"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          min-width="140"
          show-overflow-tooltip
        />
        <template #paging>
          <ss:HPagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="total"
            layout="total, prev, pager, next, jumper"
            @current-change="handleCurrentChange"
            @size-change="handleSizeChange"
          />
        </template>
      </ss:HGridPanel>
      <el-empty
        v-if="!selectedDatasetId"
        description="请先选择数据集"
        class="empty-tip"
      />
      <el-empty
        v-else-if="!loading && !tableData.length"
        description="该数据集暂无数据"
        class="empty-tip"
      />
    </div>
  </div>
</template>

<style scoped>
  .access-data-list-container {
    display: flex;
    flex-direction: column;
    gap: 10px;
    height: calc(-119px + 100vh);
    padding: 15px;
    box-sizing: border-box;
  }

  .toolbar {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 10px 12px;
    background: var(--art-main-bg-color, #fff);
    border: 1px solid var(--default-border);
    border-radius: 4px;
  }

  .toolbar-label {
    color: var(--color-g-900);
    font-size: 14px;
  }

  .dataset-select {
    width: 320px;
  }

  .toolbar-tip {
    color: var(--color-g-600, #909399);
    font-size: 13px;
  }

  .table-area {
    position: relative;
    flex: 1;
    min-height: 0;
  }

  .table-area :deep(.h-panel-grid-container) {
    height: 100%;
  }

  .empty-tip {
    position: absolute;
    top: 50%;
    left: 50%;
    transform: translate(-50%, -50%);
    pointer-events: none;
  }
</style>
