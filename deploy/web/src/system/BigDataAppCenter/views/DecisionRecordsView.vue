<template>
  <div class="records-page">
    <!-- 上面板：决策建议单台账 -->
    <section class="h-panel">
      <div class="h-panel-header">
        <h3 class="h-panel-title">数据驱动决策建议台账（共 {{ store.decisionRecords.length }} 条）</h3>
        <el-button class="btn-outline-primary" size="small" icon="Download" @click="exportAllDecisions">
          导出台账
        </el-button>
      </div>
      <div class="h-panel-body">
        <el-table :data="store.decisionRecords" style="width: 100%">
          <el-table-column prop="id" label="建议单号" width="150" />
          <el-table-column prop="priority" label="优先级" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.priority === '高' ? 'danger' : 'warning'" size="small">{{ row.priority }}优先级</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="action" label="建议优化动作" min-width="260" />
          <el-table-column prop="signal" label="依据分析信号" min-width="230" show-overflow-tooltip />
          <el-table-column prop="impact" label="预期业务影响" min-width="210" show-overflow-tooltip />
          <el-table-column prop="status" label="闭环状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === '已完成闭环' ? 'success' : row.status === '已下发执行' ? 'primary' : 'info'" size="small">
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" align="center">
            <template #default="{ row }">
              <el-button
                v-if="row.status !== '已完成闭环'"
                size="small"
                type="primary"
                @click="advanceStatus(row)"
              >
                {{ row.status === '待督办落实' ? '下发执行' : '标记闭环' }}
              </el-button>
              <span v-else style="color: #909399; font-size: 12px;">已归档</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>

    <!-- 下面板：阈值预警响应记录 -->
    <section class="h-panel">
      <div class="h-panel-header">
        <h3 class="h-panel-title">阈值预警信号与确认记录</h3>
      </div>
      <div class="h-panel-body">
        <el-table :data="alerts" style="width: 100%">
          <el-table-column prop="id" label="预警编号" width="110" />
          <el-table-column prop="level" label="级别" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="row.level" size="small">{{ row.level === 'danger' ? '红线告警' : '基线预警' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="title" label="预警事件" min-width="260" />
          <el-table-column prop="detail" label="偏离详情" min-width="280" />
          <el-table-column label="确认状态" width="120" align="center">
            <template #default="{ row }">
              <el-tag :type="store.acknowledgedAlertIds.includes(row.id) ? 'success' : 'warning'" size="small">
                {{ store.acknowledgedAlertIds.includes(row.id) ? '已确认' : '待确认' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="110" align="center">
            <template #default="{ row }">
              <el-button
                size="small"
                :disabled="store.acknowledgedAlertIds.includes(row.id)"
                type="primary"
                @click="store.acknowledgeAlert(row.id)"
              >
                确认预警
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { AIRWORTHINESS_DATA } from '../analysisData'
import { analysisStore } from '../analysisStore'

const store = analysisStore
const alerts = AIRWORTHINESS_DATA.thresholdAlerts

const advanceStatus = (row) => {
  if (row.status === '待督办落实') {
    row.status = '已下发执行'
    ElMessage.success(`建议单 ${row.id} 已下发执行`)
  } else {
    row.status = '已完成闭环'
    ElMessage.success(`建议单 ${row.id} 已完成闭环归档`)
  }
}

const exportAllDecisions = () => {
  const blob = new Blob([JSON.stringify(store.decisionRecords, null, 2)], { type: 'application/json;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '中航机载决策建议台账.json'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出决策建议台账')
}
</script>

<style scoped>
.records-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>
