<script setup lang="ts">
  import { computed, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Delete, Edit, Plus, Refresh, RefreshLeft, Search } from '@element-plus/icons-vue'

  interface ConfigRow {
    id: number
    name: string
    source: string
    mode: string
    target: string
    schedule: string
    status: '启用' | '停用' | '草稿'
    updated: string
  }

  const rows = ref<ConfigRow[]>([
    {
      id: 1,
      name: '航电总线实时采集配置',
      source: '航电总线 UDP',
      mode: '实时采集',
      target: 'ODS_COCKPIT_AVIONICS',
      schedule: '实时常驻',
      status: '启用',
      updated: '2026-11-20 09:12'
    },
    {
      id: 2,
      name: '飞控参数增量采集配置',
      source: '飞控参数库',
      mode: '增量采集',
      target: 'ODS_COCKPIT_FLIGHT',
      schedule: '每 5 分钟',
      status: '启用',
      updated: '2026-11-20 08:40'
    },
    {
      id: 3,
      name: '座舱音视频采集配置',
      source: '音视频文件服务',
      mode: '全量采集',
      target: 'ODS_COCKPIT_MEDIA',
      schedule: '每日 02:00',
      status: '启用',
      updated: '2026-11-19 18:25'
    },
    {
      id: 4,
      name: '生理信号实时采集配置',
      source: '生理监测 UDP',
      mode: '实时采集',
      target: 'ODS_COCKPIT_PHYSIO',
      schedule: '实时常驻',
      status: '启用',
      updated: '2026-11-19 16:08'
    },
    {
      id: 5,
      name: '仿真场景离线采集配置',
      source: '仿真场景文件',
      mode: '全量采集',
      target: 'ODS_COCKPIT_SIM',
      schedule: '手动触发',
      status: '停用',
      updated: '2026-11-18 11:32'
    },
    {
      id: 6,
      name: '领域知识文件采集配置',
      source: '领域知识目录',
      mode: '增量采集',
      target: 'ODS_COCKPIT_KNOWLEDGE',
      schedule: '每小时',
      status: '启用',
      updated: '2026-11-18 10:15'
    },
    {
      id: 7,
      name: '武器操控事件采集配置',
      source: '武器操控总线',
      mode: '实时采集',
      target: 'ODS_COCKPIT_WEAPON',
      schedule: '实时常驻',
      status: '草稿',
      updated: '2026-11-17 15:46'
    },
    {
      id: 8,
      name: '试飞数据补录配置',
      source: '试飞数据目录',
      mode: '全量采集',
      target: 'ODS_COCKPIT_FLIGHT',
      schedule: '手动触发',
      status: '停用',
      updated: '2026-11-16 09:05'
    }
  ])

  const query = ref({
    name: '',
    source: '',
    mode: '',
    status: ''
  })
  const page = ref(1)
  const pageSize = ref(10)

  const sourceOptions = ['航电总线 UDP', '飞控参数库', '音视频文件服务', '生理监测 UDP', '仿真场景文件', '领域知识目录', '武器操控总线', '试飞数据目录']
  const modeOptions = ['实时采集', '增量采集', '全量采集']
  const statusOptions = ['启用', '停用', '草稿']

  const filteredRows = computed(() =>
    rows.value.filter((row) => {
      return (
        (!query.value.name || row.name.includes(query.value.name)) &&
        (!query.value.source || row.source === query.value.source) &&
        (!query.value.mode || row.mode === query.value.mode) &&
        (!query.value.status || row.status === query.value.status)
      )
    })
  )

  const pagedRows = computed(() => {
    const start = (page.value - 1) * pageSize.value
    return filteredRows.value.slice(start, start + pageSize.value)
  })

  const onSearch = () => {
    page.value = 1
  }

  const resetQuery = () => {
    query.value = { name: '', source: '', mode: '', status: '' }
    page.value = 1
  }

  const statusType = (status: ConfigRow['status']) =>
    status === '启用' ? 'success' : status === '草稿' ? 'warning' : 'info'

  const dialogVisible = ref(false)
  const dialogTitle = ref('新增采集配置')
  const form = ref({
    id: 0,
    name: '',
    source: '',
    mode: '',
    target: '',
    schedule: '',
    params: '',
    status: '启用' as ConfigRow['status']
  })

  const openCreate = () => {
    dialogTitle.value = '新增采集配置'
    form.value = {
      id: 0,
      name: '',
      source: '',
      mode: '实时采集',
      target: '',
      schedule: '',
      params: '{\n  "batchSize": 500,\n  "timeoutMs": 3000\n}',
      status: '草稿'
    }
    dialogVisible.value = true
  }

  const openEdit = (row: ConfigRow) => {
    dialogTitle.value = '编辑采集配置'
    form.value = {
      id: row.id,
      name: row.name,
      source: row.source,
      mode: row.mode,
      target: row.target,
      schedule: row.schedule,
      params: '{\n  "batchSize": 500,\n  "timeoutMs": 3000\n}',
      status: row.status
    }
    dialogVisible.value = true
  }

  const saveConfig = () => {
    if (!form.value.name.trim()) {
      ElMessage.warning('请填写配置名称')
      return
    }
    if (!form.value.source) {
      ElMessage.warning('请选择数据源')
      return
    }
    if (!form.value.target.trim()) {
      ElMessage.warning('请填写目标资料集')
      return
    }
    if (form.value.id) {
      const row = rows.value.find((item) => item.id === form.value.id)
      if (row) {
        Object.assign(row, {
          name: form.value.name,
          source: form.value.source,
          mode: form.value.mode,
          target: form.value.target,
          schedule: form.value.schedule,
          status: form.value.status,
          updated: '2026-11-21 10:20'
        })
      }
      ElMessage.success('采集配置已更新')
    } else {
      rows.value.unshift({
        id: Date.now(),
        name: form.value.name,
        source: form.value.source,
        mode: form.value.mode,
        target: form.value.target,
        schedule: form.value.schedule || '手动触发',
        status: form.value.status,
        updated: '2026-11-21 10:20'
      })
      ElMessage.success('采集配置已创建')
    }
    dialogVisible.value = false
  }

  const toggleStatus = (row: ConfigRow) => {
    const next: ConfigRow['status'] = row.status === '启用' ? '停用' : '启用'
    ElMessageBox.confirm(`确认${next}「${row.name}」吗？`, '变更采集配置状态', {
      confirmButtonText: `确认${next}`,
      cancelButtonText: '取消',
      type: 'warning'
    })
      .then(() => {
        row.status = next
        ElMessage.success(`已${next}`)
      })
      .catch(() => {})
  }

  const removeRow = (row: ConfigRow) => {
    ElMessageBox.confirm(`删除后该采集配置不可恢复，确认删除「${row.name}」吗？`, '删除采集配置', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
      .then(() => {
        rows.value = rows.value.filter((item) => item.id !== row.id)
        ElMessage.success('已删除')
      })
      .catch(() => {})
  }
</script>

<template>
  <div class="collect-config-page">
    <div class="page-head">
      <div>
        <h3>采集配置管理</h3>
        <p>维护采集配置名称、数据源、采集方式、目标资料集、调度周期与执行参数，形成可复用的采集配置。</p>
      </div>
      <div class="head-actions">
        <el-button type="primary" :icon="Plus" @click="openCreate">新增配置</el-button>
        <el-button :icon="Refresh" @click="resetQuery">刷新</el-button>
      </div>
    </div>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="配置名称">
          <el-input v-model="query.name" placeholder="请输入配置名称" clearable style="width: 210px" />
        </el-form-item>
        <el-form-item label="数据源">
          <el-select v-model="query.source" placeholder="全部" clearable style="width: 180px">
            <el-option v-for="item in sourceOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="采集方式">
          <el-select v-model="query.mode" placeholder="全部" clearable style="width: 150px">
            <el-option v-for="item in modeOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="item in statusOptions" :key="item" :label="item" :value="item" />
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
          <span class="table-title">采集配置列表</span>
          <el-tag size="small" type="info">共 {{ filteredRows.length }} 条</el-tag>
        </div>
        <div class="toolbar-tip">配置保存后可在采集任务中引用，启用状态即时生效</div>
      </div>

      <el-table :data="pagedRows" border stripe height="calc(100vh - 430px)" style="width: 100%">
        <el-table-column prop="name" label="配置名称" min-width="200" show-overflow-tooltip />
        <el-table-column prop="source" label="数据源" width="170" show-overflow-tooltip />
        <el-table-column prop="mode" label="采集方式" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.mode === '实时采集' ? 'success' : row.mode === '增量采集' ? 'warning' : 'info'">
              {{ row.mode }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="target" label="目标资料集" min-width="200" show-overflow-tooltip />
        <el-table-column prop="schedule" label="调度周期" width="130" align="center" />
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="statusType(row.status)">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="updated" label="更新时间" width="160" align="center" />
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="toggleStatus(row)">{{ row.status === '启用' ? '停用' : '启用' }}</el-button>
            <el-button link type="danger" :icon="Delete" @click="removeRow(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="page"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          :total="filteredRows.length"
          background
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="680px" destroy-on-close>
      <el-form :model="form" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="配置名称" required>
              <el-input v-model="form.name" placeholder="请输入配置名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="数据源" required>
              <el-select v-model="form.source" placeholder="请选择数据源" style="width: 100%">
                <el-option v-for="item in sourceOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="采集方式">
              <el-select v-model="form.mode" style="width: 100%">
                <el-option v-for="item in modeOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option v-for="item in statusOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="目标资料集" required>
              <el-input v-model="form.target" placeholder="例如 ODS_COCKPIT_AVIONICS" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="调度周期">
              <el-input v-model="form.schedule" placeholder="实时常驻 / 每 5 分钟 / 每日 02:00 / 手动触发" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="执行参数">
              <el-input v-model="form.params" type="textarea" :rows="4" placeholder="以 JSON 形式填写批量大小、超时时间等参数" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="saveConfig">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
  .collect-config-page {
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

  .pagination-wrap {
    display: flex;
    justify-content: flex-end;
    padding-top: 12px;
  }
</style>
