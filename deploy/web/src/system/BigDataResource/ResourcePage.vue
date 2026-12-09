<script setup lang="ts">
  import { computed, ref, watch } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Delete, Edit, Plus, Refresh, RefreshLeft, Search } from '@element-plus/icons-vue'

  const props = defineProps<{ config: any }>()
  const config = props.config
  const emit = defineEmits<{
    (e: 'create'): void
    (e: 'execute', row: any): void
    (e: 'edit', row: any): void
    (e: 'history', row: any): void
    (e: 'delete', row: any): void
  }>()

  const rows = ref<any[]>(JSON.parse(JSON.stringify(config.rows || [])))

  // 列表数据由父组件异步加载时同步刷新
  watch(
    () => props.config.rows,
    (value) => {
      rows.value = JSON.parse(JSON.stringify(value || []))
    },
    { deep: true }
  )
  const query = ref<Record<string, string>>({})
  const page = ref(1)
  const pageSize = ref(10)

  const filteredRows = computed(() =>
    rows.value.filter((row) =>
      (config.queryFields || []).every((field: any) => {
        const value = query.value[field.key]
        if (!value) return true
        if (field.type === 'select') return String(row[field.key] ?? '') === value
        return String(row[field.key] ?? '').includes(value)
      })
    )
  )

  const pagedRows = computed(() => {
    const start = (page.value - 1) * pageSize.value
    return filteredRows.value.slice(start, start + pageSize.value)
  })

  const onSearch = () => {
    page.value = 1
  }

  const resetQuery = () => {
    query.value = {}
    page.value = 1
  }

  const tagType = (value: string) => {
    if (['启用', '已生成', '已完成', '运行中', '已发布', '正常'].includes(value)) return 'success'
    if (['异常', '停用', '已驳回', '失败'].includes(value)) return 'danger'
    if (['生成中', '进行中', '待汇总', '待分配', '草稿', '待执行'].includes(value)) return 'warning'
    return 'info'
  }

  const dialogVisible = ref(false)
  const dialogTitle = ref('')
  const editingIndex = ref(-1)
  const isReadonly = ref(false) // 详情查看模式：弹窗只读
  const form = ref<Record<string, any>>({})

  const openCreate = () => {
    // 自定义新增：交由父组件处理（如打开流程画布）
    if (config.customCreate) {
      emit('create')
      return
    }
    isReadonly.value = false
    dialogTitle.value = config.actionLabel
    editingIndex.value = -1
    const initial: Record<string, any> = {}
    ;(config.dialogFields || []).forEach((field: any) => {
      initial[field.key] = field.type === 'select' ? field.options?.[0] || '' : ''
    })
    form.value = { ...initial, ...(config.createDefaults || {}) }
    dialogVisible.value = true
  }

  const openEdit = (row: any, index: number) => {
    isReadonly.value = false
    dialogTitle.value = `编辑${(config.title || '').replace('管理', '')}`
    editingIndex.value = index
    form.value = { ...row }
    dialogVisible.value = true
  }

  const openDetail = (row: any) => {
    isReadonly.value = true
    dialogTitle.value = `${config.title || ''} · 详情`
    editingIndex.value = -1
    form.value = { ...row }
    dialogVisible.value = true
  }

  const save = () => {
    for (const field of config.dialogFields || []) {
      if (field.required && !String(form.value[field.key] || '').trim()) {
        ElMessage.warning(`请填写${field.label}`)
        return
      }
    }
    if (editingIndex.value >= 0) {
      Object.assign(rows.value[editingIndex.value], form.value)
      ElMessage.success('保存成功')
    } else {
      rows.value.unshift({ ...(config.createDefaults || {}), ...form.value })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
  }

  const handleAction = (action: string, row: any) => {
    if (action === '编辑') {
      if (config.customEdit) {
        emit('edit', row)
        return
      }
      openEdit(row, rows.value.indexOf(row))
      return
    }
    if (action === '删除') {
      if (config.customDelete) {
        emit('delete', row)
        return
      }
      ElMessageBox.confirm(`确认删除「${row[config.nameKey] || row.name}」吗？`, '删除确认', {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning'
      })
        .then(() => {
          const i = rows.value.indexOf(row)
          if (i >= 0) rows.value.splice(i, 1)
          ElMessage.success('已删除')
        })
        .catch(() => {})
      return
    }
    if (action === '执行') {
      if (config.customExecute) {
        emit('execute', row)
        return
      }
      row[config.statusKey] = '运行中'
      ElMessage.success('任务已启动执行')
      return
    }
    if (action === '执行记录') {
      emit('history', row)
      return
    }
    if (action === '查看报告' || action === '查看详情') {
      openDetail(row)
      return
    }
    ElMessage.success(`${action}操作已执行`)
  }
</script>

<template>
  <div class="resource-page">
    <div class="page-head">
      <div>
        <h3>{{ config.title }}</h3>
        <p>{{ config.description }}</p>
      </div>
      <div class="head-actions">
        <el-button v-if="!config.hideCreate" type="primary" :icon="Plus" @click="openCreate">{{ config.actionLabel }}</el-button>
        <el-button :icon="Refresh" @click="resetQuery">刷新</el-button>
      </div>
    </div>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item v-for="field in config.queryFields" :key="field.key" :label="field.label">
          <el-select v-if="field.type === 'select'" v-model="query[field.key]" placeholder="全部" clearable style="width: 170px">
            <el-option v-for="option in field.options" :key="option" :label="option" :value="option" />
          </el-select>
          <el-input v-else v-model="query[field.key]" :placeholder="field.placeholder || `请输入${field.label}`" clearable style="width: 210px" />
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
          <span class="table-title">{{ config.listTitle || config.title }}</span>
          <el-tag size="small" type="info">共 {{ filteredRows.length }} 条</el-tag>
        </div>
        <div class="toolbar-tip">{{ config.tip }}</div>
      </div>

      <el-table :data="pagedRows" border stripe height="calc(100vh - 430px)" style="width: 100%">
        <el-table-column
          v-for="col in config.columns"
          :key="col.key"
          :prop="col.key"
          :label="col.label"
          :width="col.width"
          :min-width="col.minWidth"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <el-tag v-if="col.tag" size="small" :type="col.tagMap ? (col.tagMap[row[col.key]] || 'info') : tagType(row[col.key])">{{ row[col.key] }}</el-tag>
            <span v-else>{{ row[col.key] }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              v-for="action in config.rowActions"
              :key="action"
              link
              :type="action === '删除' ? 'danger' : 'primary'"
              :disabled="action === '执行' && config.executing"
              @click="handleAction(action, row)"
            >
              {{ action }}
            </el-button>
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
          <el-col v-for="field in config.dialogFields" :key="field.key" :span="field.span || 12">
            <el-form-item :label="field.label" :required="!isReadonly && field.required">
              <el-select v-if="field.type === 'select'" v-model="form[field.key]" :disabled="isReadonly" placeholder="请选择" style="width: 100%">
                <el-option v-for="option in field.options" :key="option" :label="option" :value="option" />
              </el-select>
              <el-input
                v-else-if="field.type === 'textarea'"
                v-model="form[field.key]"
                type="textarea"
                :rows="3"
                :disabled="isReadonly"
                :placeholder="field.placeholder || `请输入${field.label}`"
              />
              <el-input
                v-else
                v-model="form[field.key]"
                :disabled="isReadonly"
                :placeholder="field.placeholder || `请输入${field.label}`"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button v-if="isReadonly" @click="dialogVisible = false">关闭</el-button>
        <template v-else>
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="save">保存</el-button>
        </template>
      </template>
    </el-dialog>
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
