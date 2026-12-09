<template>
  <div class="fq-page" v-loading="dataLoading" element-loading-text="正在执行页面编排流程并加载分析结果...">
    <!-- 顶部标题栏 -->
    <section class="art-card fq-toolbar">
      <div class="fqt-top">
        <div class="fqt-title-group">
          <h2 class="fqt-title">飞控航电研制质量分析</h2>
          <el-tag size="small" type="primary" effect="plain">飞控研制质量主题</el-tag>
          <span class="fqt-meta">
            数据批次 {{ store.flightQualityData?.etlBatchId || 'ETL-20261207-001' }} ·
            更新于 {{ store.flightQualityData?.etlTime || '2026-12-07 17:30:00' }} ·
            融合研发任务进度与飞控试飞遥测数据
          </span>
          <el-tag v-if="flowId" size="small" type="success" effect="plain">页面编排流程</el-tag>
        </div>
        <div class="fqt-actions">
          <el-button size="small" class="btn-outline-primary" @click="router.push('/bdac_analysis/bdac_app_configurator')">页面配置</el-button>
          <el-button size="small" class="btn-outline-primary" @click="router.push('/bdac_analysis/bdac_app_decisions')">决策台账</el-button>
          <el-button size="small" type="primary" icon="Download" @click="exportSummaryReport">导出分析报告</el-button>
        </div>
      </div>
    </section>

    <!-- 上方：全局统计总览 -->
    <FqKpiOverview :records="allRecords" :items="adsKpi" />

    <!-- 中间：分维度对比与异常分布分析 -->
    <div class="fq-two-col">
      <FqProjectUnitCompare :records="allRecords" :dims="adsCompare" />
      <FqCleanAnomalyDist :records="allRecords" :dists="adsAnomaly" />
    </div>

    <!-- 下方：月度质量趋势预测与优化建议 -->
    <FqTrendDecision :records="allRecords" :trend="adsTrend" @dispatch-decision="onDispatchDecision" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElNotification } from 'element-plus'
import { analysisStore } from '#bdac-demo/stores/analysisStore'
import { appCenterApi } from '#bdac-demo/api/appCenterApi'
import FqKpiOverview from '#bdac-demo/components/flightQuality/FqKpiOverview.vue'
import FqProjectUnitCompare from '#bdac-demo/components/flightQuality/FqProjectUnitCompare.vue'
import FqCleanAnomalyDist from '#bdac-demo/components/flightQuality/FqCleanAnomalyDist.vue'
import FqTrendDecision from '#bdac-demo/components/flightQuality/FqTrendDecision.vue'

const router = useRouter()
const store = analysisStore

const allRecords = computed(() => store.flightQualityData?.records || [])

// 页面编排流程产出：4 张 ADS 结果表数据（优先用于组件渲染）
const ads = computed(() => store.flightQualityAds || null)
const adsKpi = computed(() => ads.value?.kpi || [])
const adsCompare = computed(() => ads.value?.compare || [])
const adsAnomaly = computed(() => ads.value?.anomaly || [])
const adsTrend = computed(() => ads.value?.trend || [])

// 应用页面配置中绑定的页面编排流程
const flowId = ref('')
const dataLoading = ref(false)

/** 从页面配置中读取绑定的页面编排流程 */
const flowIdOf = (cfg) => cfg?.result?.orchestrationFlowId || cfg?.orchestrationFlowId || ''

/** 判断应用是否为飞控质量分析页面（按名称或结果页区块组件识别） */
const isFlightQualityApp = (app, cfg) => {
  if (String(app?.app_name || '').includes('飞控')) return true
  const slots = cfg?.result?.slots || []
  return slots.some(slot => String(slot.componentId || '').startsWith('cmp_fq'))
}

/**
 * 解析页面编排流程：
 * 1. 优先读取飞控应用自身的页面配置；
 * 2. 其次在「应用与页面配置」维护的应用清单中查找飞控质量页面已绑定的流程。
 */
const resolveBoundFlowId = async () => {
  try {
    const cfg = await appCenterApi.pageGet({ app_id: 'app_flight_rnd_quality' })
    const id = flowIdOf(cfg)
    if (id) return id
  } catch {
    // 应用尚未保存页面配置时继续扫描其他应用
  }
  try {
    const apps = await appCenterApi.apps({})
    const rows = Array.isArray(apps) ? apps : []
    rows.sort((a, b) => {
      const score = (app) => (String(app.app_id || '') === 'app_flight_rnd_quality'
        ? 2 : String(app.app_name || '').includes('飞控') ? 1 : 0)
      return score(b) - score(a)
    })
    for (const app of rows) {
      try {
        const cfg = await appCenterApi.pageGet({ app_id: app.app_id })
        const id = flowIdOf(cfg)
        if (id && isFlightQualityApp(app, cfg)) return id
      } catch {
        // 该应用暂无页面配置，继续下一个
      }
    }
  } catch (err) {
    console.warn('[飞控质量] 应用清单加载失败：', err?.message || err)
  }
  return ''
}

/** 加载页面配置绑定的编排流程：有流程则执行并刷新 ADS 结果，否则读取已有结果 */
const loadPageData = async () => {
  const boundFlowId = await resolveBoundFlowId()
  flowId.value = boundFlowId
  if (boundFlowId) {
    dataLoading.value = true
    try {
      await store.runPageFlowAndRefresh(boundFlowId)
      ElMessage.success('页面编排流程执行完成，已加载分析结果')
    } catch (err) {
      ElMessage.error(`页面编排流程执行失败：${err?.message || err}`)
    } finally {
      dataLoading.value = false
    }
    return
  }
  await store.ensureFlightQualityAds()
}

onMounted(loadPageData)

const onDispatchDecision = (recs = []) => {
  if (!recs.length) return
  const created = store.saveRecommendationsToRecords(
    recs,
    '飞控研制质量主题',
    recs[0]?.targetUnit || '航电研发中心',
    {
      datasetId: 'ds_flight_rnd_quality',
      datasetType: 'extended',
      timeRange: '12m',
      threshold: 75,
      metadata: ['项目编号', '计划节点', '责任单位', '综合风险分', '飞控故障码', '遥测异常类型'],
    },
  )
  ElNotification({
    title: '优化建议已下发至决策台账',
    message: `已生成 ${created?.length || recs.length} 条建议单，可前往「决策建议与优化」开展督办与成效复盘。`,
    type: 'success',
    duration: 3800,
  })
}

const exportSummaryReport = () => {
  const rows = allRecords.value
  const n = rows.length || 1
  const normal = rows.filter(r => Number(r.faultCodeMax || 0) === 0 && !r.anomalyTypeDetect && Number(r.gpsFixMin) !== 0).length
  const onTime = rows.filter(r => Number(r.overdueDays || 0) === 0).length
  const high = rows.filter(r => r.riskLevel === '高风险').length
  const fault = rows.filter(r => Number(r.faultCodeMax || 0) > 0).length
  const anom = rows.filter(r => !!r.anomalyTypeDetect).length
  const lines = [
    '# 飞控航电研制质量分析报告（飞控研制质量主题）',
    '',
    `- 生成时间：${new Date().toLocaleString('zh-CN', { hour12: false })}`,
    `- 覆盖架次：${rows.length} 架次（关联 ${new Set(rows.map(r => r.taskId)).size} 项试验任务）`,
    `- 试飞遥测正常率：${((normal / n) * 100).toFixed(1)}%（正常 ${normal} / 异常涉险 ${rows.length - normal}）`,
    `- 试验按期率：${((onTime / n) * 100).toFixed(1)}%（考核目标 80%）`,
    `- 高风险试飞架次：${high} 架次（综合风险分 ≥ 75）`,
    `- 飞控故障与遥测异常：故障 ${fault} 架次 / 异常检测 ${anom} 架次`,
  ]
  const blob = new Blob(['\ufeff' + lines.join('\n')], { type: 'text/markdown;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '飞控航电研制质量分析报告.md'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出分析报告')
}
</script>

<style scoped>
.fq-page {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.fq-toolbar {
  padding: 12px 14px;
}
.fqt-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}
.fqt-title-group {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.fqt-title {
  margin: 0;
  font-size: 15.5px;
  font-weight: 600;
  color: #29343D;
}
.fqt-meta {
  font-size: 12px;
  color: #7987a1;
}
.fqt-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}
.fq-two-col {
  display: grid;
  grid-template-columns: 1fr 1.12fr;
  gap: 10px;
}
@media (max-width: 1220px) {
  .fq-two-col {
    grid-template-columns: 1fr;
  }
}
</style>
