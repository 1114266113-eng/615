<script lang="ts" setup>
  import { computed, ref, watch } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Download, InfoFilled } from '@element-plus/icons-vue'
  import * as XLSX from 'xlsx'
  import type { ResultSetView } from './resultSets'

  const props = withDefaults(
    defineProps<{
      sets?: ResultSetView[]
      nodeName?: string
      nodeId?: string
      writeRows?: number
      rawResult?: any
      theme?: 'slate' | 'dark'
    }>(),
    {
      sets: () => [],
      nodeName: '',
      nodeId: '',
      writeRows: 0,
      rawResult: null,
      theme: 'slate'
    }
  )

  const activeKey = ref<string>('')

  // 监听 nodeId 变化时重置为第一个 tab
  watch(
    () => props.nodeId,
    () => {
      if (props.sets && props.sets.length > 0) {
        activeKey.value = props.sets[0].key
      } else {
        activeKey.value = ''
      }
    }
  )

  // 监听 sets 变化，保持当前选中的 key（轮询 2s 刷新时 key 不变，不会被重置）
  watch(
    () => props.sets,
    (newSets) => {
      if (!newSets || newSets.length === 0) {
        activeKey.value = ''
        return
      }
      const exists = newSets.some((s) => s.key === activeKey.value)
      if (!exists) {
        activeKey.value = newSets[0].key
      }
    },
    { immediate: true }
  )

  const activeResultSet = computed<ResultSetView | null>(() => {
    if (!props.sets || props.sets.length === 0) return null
    return props.sets.find((s) => s.key === activeKey.value) ?? props.sets[0]
  })

  const handleSelectTab = (key: string) => {
    if (props.sets && props.sets.length > 1) {
      activeKey.value = key
    }
  }

  const formatTabCount = (set: ResultSetView) => {
    if (set.truncated && set.rowCount <= set.rows.length) {
      return `${set.rowCount.toLocaleString()}+行`
    }
    return `${set.rowCount.toLocaleString()}行`
  }

  const getTabTitle = (set: ResultSetView) => {
    if (!set.sql) return set.label
    const s = set.sql.trim()
    return s.length > 200 ? s.slice(0, 200) + '...' : s
  }

  const downloadCurrentResultSet = () => {
    const set = activeResultSet.value
    if (!set || !set.rows || !set.rows.length) {
      ElMessage.warning('当前结果集为空，无可下载数据')
      return
    }
    try {
      const ws = XLSX.utils.json_to_sheet(set.rows)
      const wb = XLSX.utils.book_new()
      XLSX.utils.book_append_sheet(wb, ws, `结果${set.index}`)
      const pad = (n: number) => String(n).padStart(2, '0')
      const d = new Date()
      const timeStr = `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}_${pad(d.getHours())}${pad(d.getMinutes())}${pad(d.getSeconds())}`
      const baseName = props.nodeName || '节点运行结果'
      const fileName = `${baseName}_结果${set.index}_${timeStr}.xlsx`
      XLSX.writeFile(wb, fileName)
      ElMessage.success(
        `已导出「${set.label}」${set.rows.length} 条数据${set.truncated ? '（已截断，仅含前 ' + set.rows.length + ' 条预览）' : ''}`
      )
    } catch (err: any) {
      ElMessage.error(`导出 Excel 失败：${err?.message || err}`)
    }
  }

  const formatRawResult = (val: any) => {
    if (typeof val === 'string') return val
    try {
      return JSON.stringify(val, null, 2)
    } catch {
      return String(val)
    }
  }
</script>

<template>
  <div class="od-result-sets-container" :class="{ 'is-theme-dark': theme === 'dark' }">
    <!-- 二级结果集 Tab 条：只要有结果集（>= 1）就始终渲染 -->
    <template v-if="sets && sets.length >= 1">
      <div class="od-sub-tabs-bar">
        <div class="od-sub-tabs-left">
          <div
            v-for="set in sets"
            :key="set.key"
            class="od-sub-tab"
            :class="{
              'is-active': set.key === activeResultSet?.key,
              'is-static': sets.length === 1
            }"
            :title="getTabTitle(set)"
            @click="handleSelectTab(set.key)"
          >
            {{ set.label }} · {{ formatTabCount(set) }}
          </div>
        </div>
        <div class="od-sub-tabs-right">
          <ss:HButton
            size="small"
            type="primary"
            link
            :disabled="!activeResultSet?.rows?.length"
            :title="!activeResultSet?.rows?.length ? '当前结果集为空' : '下载当前结果'"
            @click="downloadCurrentResultSet"
          >
            <ss:HIcon :size="14"><Download /></ss:HIcon>
            下载当前结果
          </ss:HButton>
        </div>
      </div>

      <!-- 截断提示：仅在当前结果集有截断时提示 -->
      <div v-if="activeResultSet?.truncated" class="od-sub-tab-tip">
        <ss:HIcon :size="13"><InfoFilled /></ss:HIcon>
        <span>
          当前结果集共 {{ activeResultSet.rowCount.toLocaleString() }} 行，仅预览前
          {{ activeResultSet.rows.length.toLocaleString() }} 条
        </span>
      </div>

      <!-- 表格展示区 -->
      <div class="od-sub-table-wrap">
        <el-table
          :data="activeResultSet?.rows || []"
          border
          stripe
          size="small"
          height="100%"
          empty-text="查询成功，返回 0 条记录"
          style="width: 100%"
        >
          <el-table-column type="index" label="#" width="50" align="center" />
          <el-table-column
            v-for="col in activeResultSet?.columns || []"
            :key="col.prop"
            :prop="col.prop"
            :label="col.label"
            min-width="120"
            show-overflow-tooltip
          />
        </el-table>
      </div>
    </template>

    <!-- 0 个结果集时的回退状态 -->
    <template v-else>
      <div v-if="Number(writeRows) > 0" class="od-sub-empty">
        执行成功，共影响 {{ Number(writeRows).toLocaleString() }} 行
      </div>
      <div v-else-if="Array.isArray(rawResult) && rawResult.length === 0" class="od-sub-empty">
        查询成功，返回 0 条记录
      </div>
      <pre v-else-if="rawResult !== null && rawResult !== undefined" class="od-sub-raw">{{
        formatRawResult(rawResult)
      }}</pre>
      <div v-else class="od-sub-empty"> 暂无运行结果数据 </div>
    </template>
  </div>
</template>

<style scoped>
  .od-result-sets-container {
    display: flex;
    flex-direction: column;
    height: 100%;
    width: 100%;
    overflow: hidden;
    background-color: inherit;
  }

  /* 二级 Tab 栏 */
  .od-sub-tabs-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 0 16px;
    min-height: 38px;
    border-bottom: 1px solid rgba(255, 255, 255, 0.08);
    background-color: rgba(0, 0, 0, 0.15);
    flex-shrink: 0;
  }

  .od-sub-tabs-left {
    display: flex;
    align-items: center;
    gap: 16px;
    overflow-x: auto;
    overflow-y: hidden;
  }

  .od-sub-tab {
    padding: 8px 0;
    font-size: 12px;
    color: #94a3b8;
    cursor: pointer;
    border-bottom: 2px solid transparent;
    white-space: nowrap;
    transition: all 0.2s;
  }

  .od-sub-tab:hover {
    color: #e2e8f0;
  }

  .od-sub-tab.is-active {
    color: var(--el-color-primary, #409eff);
    font-weight: 500;
    border-bottom-color: var(--el-color-primary, #409eff);
  }

  .od-sub-tab.is-static {
    cursor: default;
    color: var(--el-color-primary, #409eff);
    font-weight: 500;
    border-bottom-color: var(--el-color-primary, #409eff);
  }

  .od-sub-tabs-right {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }

  /* 截断提示条 */
  .od-sub-tab-tip {
    display: flex;
    align-items: center;
    gap: 6px;
    padding: 4px 16px;
    font-size: 12px;
    color: #eab308;
    background-color: rgba(234, 179, 8, 0.1);
    border-bottom: 1px solid rgba(234, 179, 8, 0.15);
    flex-shrink: 0;
  }

  /* 表格容器 */
  .od-sub-table-wrap {
    flex: 1;
    min-height: 0;
    overflow: auto;
    background-color: inherit;
  }

  /* 表格暗色默认（slate #0f172a 风格） */
  .od-sub-table-wrap :deep(.el-table) {
    --el-table-border-color: #334155;
    --el-table-header-bg-color: #1e293b;
    --el-table-header-text-color: #cbd5e1;
    --el-table-row-hover-bg-color: #1e293b;
    --el-table-tr-bg-color: #0f172a;
    --el-table-text-color: #e2e8f0;
    --el-table-bg-color: #0f172a;
    background-color: #0f172a;
    color: #e2e8f0;
  }

  .od-sub-table-wrap :deep(.el-table th.el-table__cell) {
    background-color: #1e293b;
    color: #cbd5e1;
    border-bottom: 1px solid #334155;
    border-right: 1px solid #334155;
  }

  .od-sub-table-wrap :deep(.el-table td.el-table__cell) {
    background-color: #0f172a;
    color: #e2e8f0;
    border-bottom: 1px solid #334155;
    border-right: 1px solid #334155;
  }

  .od-sub-table-wrap
    :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
    background-color: #1e293b;
  }

  .od-sub-table-wrap :deep(.el-table__inner-wrapper::before) {
    background-color: #334155;
  }

  .od-sub-table-wrap :deep(.el-table__border-left-patch) {
    background-color: #334155;
  }

  .od-sub-table-wrap :deep(.el-table--border .el-table__inner-wrapper::after) {
    background-color: #334155;
  }

  .od-sub-table-wrap :deep(.el-table__empty-block) {
    background-color: #0f172a;
  }

  .od-sub-table-wrap :deep(.el-table__empty-text) {
    color: #94a3b8;
  }

  /* 脚本编辑器深色主题风格（dark #22262e） */
  .od-result-sets-container.is-theme-dark .od-sub-tabs-bar {
    background-color: #1a1d24;
    border-bottom-color: #2c313a;
  }

  .od-result-sets-container.is-theme-dark .od-sub-table-wrap :deep(.el-table) {
    --el-table-border-color: #2c313a;
    --el-table-header-bg-color: #1a1d24;
    --el-table-header-text-color: #c9d1d9;
    --el-table-row-hover-bg-color: #2c313c;
    --el-table-tr-bg-color: #22262e;
    --el-table-text-color: #abb2bf;
    --el-table-bg-color: #22262e;
    background-color: #22262e;
    color: #abb2bf;
  }

  .od-result-sets-container.is-theme-dark .od-sub-table-wrap :deep(.el-table th.el-table__cell) {
    background-color: #1a1d24;
    color: #c9d1d9;
    border-bottom: 1px solid #2c313a;
    border-right: 1px solid #2c313a;
  }

  .od-result-sets-container.is-theme-dark .od-sub-table-wrap :deep(.el-table td.el-table__cell) {
    background-color: #22262e;
    color: #abb2bf;
    border-bottom: 1px solid #2c313a;
    border-right: 1px solid #2c313a;
  }

  .od-result-sets-container.is-theme-dark
    .od-sub-table-wrap
    :deep(.el-table--striped .el-table__body tr.el-table__row--striped td.el-table__cell) {
    background-color: #1e2228;
  }

  .od-result-sets-container.is-theme-dark .od-sub-table-wrap :deep(.el-table__empty-block) {
    background-color: #22262e;
  }

  .od-result-sets-container.is-theme-dark .od-sub-table-wrap :deep(.el-table__empty-text) {
    color: #8b949e;
  }

  /* 空状态与原始 JSON */
  .od-sub-empty {
    display: flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    color: #94a3b8;
    font-size: 13px;
    padding: 24px;
  }

  .od-sub-raw {
    margin: 0;
    padding: 12px 16px;
    height: 100%;
    overflow: auto;
    font-family: Consolas, Monaco, 'Courier New', monospace;
    font-size: 12px;
    line-height: 1.6;
    color: #cbd5e1;
    white-space: pre-wrap;
    word-break: break-all;
  }
</style>
