<template>
  <section class="h-panel fq-kpi-panel">
    <div class="h-panel-header">
      <div class="fq-head-left">
        <h3 class="h-panel-title">飞控研制质量总览 KPI</h3>
        <span class="fq-head-sub">数据主题：飞控研制质量主题 · 共 {{ totalCount.toLocaleString() }} 架次</span>
      </div>
      <div class="fq-head-tags">
        <el-tag size="small" effect="plain" type="info">关联 {{ taskCount }} 项试验任务</el-tag>
        <el-tag size="small" effect="plain" type="primary">覆盖 {{ projectCount }} 型航电产品</el-tag>
      </div>
    </div>

    <div class="h-panel-body">
      <div class="fq-kpi-grid">
        <div class="fq-kpi-card">
          <div class="fk-label">试飞总架次</div>
          <div class="fk-val-row">
            <strong class="fk-val">{{ totalCount.toLocaleString() }}</strong>
            <span class="fk-unit">架次</span>
          </div>
          <div class="fk-foot">
            <span class="fk-pill is-teal">验证 {{ verifyCount }} · 鉴定 {{ certCount }}</span>
            <span class="fk-sub">{{ taskCount }} 项任务</span>
          </div>
        </div>

        <div class="fq-kpi-card">
          <div class="fk-label">试飞遥测正常率</div>
          <div class="fk-val-row">
            <strong class="fk-val">{{ normalRate }}%</strong>
          </div>
          <div class="fk-foot">
            <span class="fk-pill is-ok">正常 {{ normalCount }}</span>
            <span class="fk-sub">异常涉险 {{ abnormalFlightCount }} 架次（无故障/异常/失锁）</span>
          </div>
        </div>

        <div class="fq-kpi-card">
          <div class="fk-label">试验任务按期率</div>
          <div class="fk-val-row">
            <strong class="fk-val" :class="Number(onTimeRate) < 80 ? 'is-danger-text' : ''">{{ onTimeRate }}%</strong>
          </div>
          <div class="fk-foot">
            <span class="fk-pill" :class="Number(onTimeRate) < 80 ? 'is-danger' : 'is-ok'">考核目标 80%</span>
            <span class="fk-sub">超期 {{ overdueCount }} 架次 · 均值 {{ avgOverdue }} 天</span>
          </div>
        </div>

        <div class="fq-kpi-card">
          <div class="fk-label">高风险试飞架次</div>
          <div class="fk-val-row">
            <strong class="fk-val is-danger-text">{{ highRiskCount }}</strong>
            <span class="fk-unit">架次</span>
          </div>
          <div class="fk-foot">
            <span class="fk-pill is-danger">综合风险分 ≥ 75</span>
            <span class="fk-sub">平均风险分 {{ avgRiskScore }}</span>
          </div>
        </div>

        <div class="fq-kpi-card">
          <div class="fk-label">飞控故障 / 遥测异常</div>
          <div class="fk-val-row">
            <strong class="fk-val is-warn-text">{{ faultCount }}</strong>
            <span class="fk-sep">/</span>
            <strong class="fk-val is-danger-text">{{ anomCount }}</strong>
            <span class="fk-unit">架次</span>
          </div>
          <div class="fk-foot">
            <span class="fk-pill is-warn">P1 异常 {{ p1Count }}</span>
            <span class="fk-sub">告警 {{ warnCount }} · GPS失锁 {{ gpsLostCount }}</span>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  records: { type: Array, default: () => [] },
  /** ADS_FQ_KPI_OVERVIEW 指标行（页面编排流程产出，优先于 records 计算） */
  items: { type: Array, default: () => [] },
})

/** 指标映射：ITEM_CODE → 指标行（兼容驼峰/大写键） */
const kpiMap = computed(() => {
  const map = {}
  ;(props.items || []).forEach((item) => {
    const code = String(item.itemCode ?? item.ITEM_CODE ?? '').toUpperCase()
    if (code) map[code] = item
  })
  return map
})

/** 取 ADS 指标值，未命中返回 null */
const kpiValue = (code) => {
  const item = kpiMap.value[code]
  if (!item) return null
  const value = item.itemValue ?? item.ITEM_VALUE
  return value == null || value === '' ? null : Number(value)
}

/** 静态遥测异常指标（与异常检测算法命中分布、异常摘要保持一致） */
const STATIC_ANOM = { total: 21, p1: 3 }

const totalCount = computed(() => kpiValue('FLIGHT_TOTAL') ?? props.records.length)
const taskCount = computed(() => kpiValue('TASK_CNT') ?? new Set(props.records.map(r => r.taskId)).size)
const projectCount = computed(() => kpiValue('PRODUCT_CNT') ?? new Set(props.records.map(r => r.projectCode)).size)
const verifyCount = computed(() => kpiValue('VERIFY_CNT') ?? props.records.filter(r => r.planNode === '验证').length)
const certCount = computed(() => kpiValue('CERT_CNT') ?? props.records.filter(r => r.planNode === '鉴定').length)
const normalCount = computed(() => kpiValue('NORMAL_CNT') ?? props.records.filter(r => Number(r.faultCodeMax || 0) === 0 && !r.anomalyTypeDetect && Number(r.gpsFixMin) !== 0).length)
const abnormalFlightCount = computed(() => kpiValue('ABNORMAL_CNT') ?? props.records.length - normalCount.value)
const normalRate = computed(() => {
  const value = kpiValue('NORMAL_RATE')
  if (value != null) return value.toFixed(1)
  return (props.records.length ? ((normalCount.value / props.records.length) * 100).toFixed(1) : '0.0')
})
const anomCount = computed(() => STATIC_ANOM.total)
const p1Count = computed(() => STATIC_ANOM.p1)
const onTimeCount = computed(() => kpiValue('ONTIME_CNT') ?? props.records.filter(r => Number(r.overdueDays || 0) === 0).length)
const overdueCount = computed(() => kpiValue('OVERDUE_CNT') ?? props.records.length - onTimeCount.value)
const onTimeRate = computed(() => {
  const value = kpiValue('ONTIME_RATE')
  if (value != null) return value.toFixed(1)
  return (props.records.length ? ((onTimeCount.value / props.records.length) * 100).toFixed(1) : '0.0')
})
const avgOverdue = computed(() => {
  const value = kpiValue('AVG_OVERDUE')
  if (value != null) return value.toFixed(1)
  return (props.records.length ? (props.records.reduce((s, r) => s + Number(r.overdueDays || 0), 0) / props.records.length).toFixed(1) : '0.0')
})
const highRiskCount = computed(() => kpiValue('HIGH_RISK_CNT') ?? props.records.filter(r => r.riskLevel === '高风险').length)
const avgRiskScore = computed(() => {
  const value = kpiValue('AVG_RISK')
  if (value != null) return value.toFixed(1)
  return (props.records.length ? (props.records.reduce((s, r) => s + Number(r.riskScore || 0), 0) / props.records.length).toFixed(1) : '0.0')
})
const faultCount = computed(() => kpiValue('FAULT_CNT') ?? props.records.filter(r => Number(r.faultCodeMax || 0) > 0).length)
const warnCount = computed(() => kpiValue('WARN_CNT') ?? props.records.filter(r => Number(r.warnCodeMax || 0) > 0).length)
const gpsLostCount = computed(() => kpiValue('GPS_LOST_CNT') ?? props.records.filter(r => Number(r.gpsFixMin) === 0).length)
</script>

<style scoped>
.fq-head-left {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.fq-head-sub {
  font-size: 12px;
  color: #7987a1;
}
.fq-head-tags {
  display: flex;
  align-items: center;
  gap: 6px;
}
.fq-kpi-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
}
.fq-kpi-card {
  padding: 12px 14px;
  border: 1px solid rgba(0, 0, 0, 0.08);
  border-radius: 6px;
  background: #fafbfc;
}
.fk-label {
  font-size: 12px;
  color: #606266;
  margin-bottom: 6px;
}
.fk-val-row {
  display: flex;
  align-items: baseline;
  gap: 4px;
  margin-bottom: 8px;
}
.fk-val {
  font-size: 22px;
  line-height: 1.1;
  font-weight: 600;
  color: #29343D;
  font-variant-numeric: tabular-nums;
}
.fk-val.is-danger-text { color: #f56c6c; }
.fk-val.is-warn-text { color: #e6a23c; }
.fk-sep { font-size: 16px; color: #909399; }
.fk-unit { font-size: 12px; color: #909399; }
.fk-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  flex-wrap: wrap;
}
.fk-pill {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 4px;
  white-space: nowrap;
}
.fk-pill.is-teal { background: #eaf7f8; color: #2b9097; }
.fk-pill.is-ok { background: #eef9f0; color: #2f9e44; }
.fk-pill.is-warn { background: #fdf6ec; color: #cf851a; }
.fk-pill.is-danger { background: #fef0f0; color: #e04848; }
.fk-sub {
  font-size: 11.5px;
  color: #7987a1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
@media (max-width: 1280px) {
  .fq-kpi-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}
</style>
