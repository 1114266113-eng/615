<template>
  <section class="h-panel widget-panel" :class="{ 'is-preview-slot': previewMode }">
    <div class="h-panel-header">
      <h3 class="h-panel-title">
        <span>{{ slotConfig.customTitle || compMeta.name }}</span>
        <el-tag size="small" style="background:#eaf7f8;border-color:#c2e8eb;color:#2b9097;">
          {{ compMeta.category }}
        </el-tag>
      </h3>
      <div class="header-actions">
        <span class="ds-chip" v-if="!previewMode">
          {{ datasetName }} · {{ slotConfig.metadataKeys?.length || 0 }} 字段
        </span>
        <el-button
          v-if="!previewMode && slotConfig.componentId === 'cmp_air_anomaly'"
          size="small"
          class="btn-outline-primary"
          @click="$emit('view-all-risks')"
        >
          查看全部 ({{ airData.highRiskObjects.length }})
        </el-button>
        <el-button
          v-if="!previewMode && slotConfig.componentId === 'cmp_air_pattern'"
          size="small"
          class="btn-outline-primary"
          @click="$emit('open-insight-config')"
        >
          配置洞察
        </el-button>
      </div>
    </div>

    <div class="h-panel-body">
      <!-- 1. 适航态势总览 -->
      <template v-if="slotConfig.componentId === 'cmp_air_situation'">
        <div class="kpi-row">
          <el-tooltip v-for="kpi in airData.kpis" :key="kpi.key" :content="kpi.formula" placement="top">
            <div class="kpi-card">
              <div class="kpi-label">{{ kpi.label }}</div>
              <div class="kpi-value-line">
                <span class="kpi-value">{{ kpi.value }}</span>
                <span v-if="kpi.unit" class="kpi-unit">{{ kpi.unit }}</span>
              </div>
              <div class="kpi-meta">
                <span :class="['kpi-delta', `is-${kpi.deltaType}`]">{{ kpi.delta }}</span>
                <span v-if="kpi.threshold || kpi.target" class="kpi-target">{{ kpi.threshold || kpi.target }}</span>
              </div>
            </div>
          </el-tooltip>
        </div>

        <div class="situation-charts">
          <div class="chart-subbox">
            <div class="subbox-header">
              <span>问题等级 × 研制阶段分布</span>
              <el-button
                v-if="clauseFilter !== '全部'"
                size="small"
                text
                type="primary"
                @click="clauseFilter = '全部'"
              >
                恢复全部
              </el-button>
            </div>
            <EChartBox :option="stageSeverityOption" :height="previewMode ? '190px' : '235px'" />
          </div>
          <div class="chart-subbox">
            <div class="subbox-header">
              <span>条款类别占比（点击扇区联动）</span>
            </div>
            <EChartBox :option="clauseDonutOption" :height="previewMode ? '190px' : '235px'" @chart-click="onDonutClick" />
          </div>
        </div>
      </template>

      <!-- 2. 适航高风险审查对象与阈值预警 -->
      <template v-else-if="slotConfig.componentId === 'cmp_air_anomaly'">
        <div class="anomaly-body">
          <div class="anomaly-left">
            <el-table
              v-if="slotConfig.chartType !== 'riskBar'"
              :data="airData.highRiskObjects.slice(0, previewMode ? 5 : 7)"
              highlight-current-row
              style="width: 100%"
            >
              <el-table-column prop="targetName" label="审查对象 / 批次" min-width="180" show-overflow-tooltip />
              <el-table-column prop="riskScore" label="风险评分" width="88" align="center">
                <template #default="{ row }">
                  <strong :style="{ color: row.riskScore >= 75 ? '#f56c6c' : '#e6a23c' }">{{ row.riskScore }}</strong>
                </template>
              </el-table-column>
              <el-table-column prop="riskLevel" label="等级" width="80" align="center">
                <template #default="{ row }">
                  <el-tag :type="row.riskLevel === '高风险' ? 'danger' : row.riskLevel === '中风险' ? 'warning' : 'info'" size="small">
                    {{ row.riskLevel }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="ruleCount" label="规则数" width="72" align="center" />
            </el-table>
            <EChartBox v-else :option="riskBarOption" :height="previewMode ? '220px' : '310px'" />
          </div>

          <div class="anomaly-alerts">
            <div class="alerts-heading">阈值预警信号</div>
            <div
              v-for="alert in airData.thresholdAlerts.slice(0, previewMode ? 2 : 3)"
              :key="alert.id"
              class="alert-card"
              :class="[`is-${alert.level}`, { 'is-ack': store.acknowledgedAlertIds.includes(alert.id) }]"
            >
              <div class="alert-top">
                <el-tag :type="alert.level" size="small">{{ alert.level === 'danger' ? '红线告警' : '基线预警' }}</el-tag>
                <span class="alert-time">{{ alert.time }}</span>
              </div>
              <div class="alert-title">{{ alert.title }}</div>
              <div class="alert-ops" v-if="!previewMode">
                <el-button
                  size="small"
                  :type="store.acknowledgedAlertIds.includes(alert.id) ? 'info' : 'primary'"
                  :disabled="store.acknowledgedAlertIds.includes(alert.id)"
                  @click="ackAlert(alert)"
                >
                  {{ store.acknowledgedAlertIds.includes(alert.id) ? '已确认' : '确认' }}
                </el-button>
                <el-button size="small" class="btn-outline-primary" @click="$emit('jump-to-risk', alert.targetObjId)">
                  跳转明细
                </el-button>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- 3. 模式发现（热力矩阵 + 散点聚类 + 智能洞察） -->
      <template v-else-if="slotConfig.componentId === 'cmp_air_pattern'">
        <div class="pattern-three-cols">
          <div class="chart-subbox">
            <div class="subbox-header"><span>C1. 关联判别模式（条款 × 等级）</span></div>
            <EChartBox v-if="slotConfig.chartType !== 'matrixTable'" :option="heatmapOption" :height="previewMode ? '210px' : '265px'" />
            <el-table v-else :data="heatmapTableRows" border style="width: 100%">
              <el-table-column prop="clause" label="条款类别" min-width="110" />
              <el-table-column prop="obs" label="观察项" align="center" />
              <el-table-column prop="normal" label="一般不符合" align="center" />
              <el-table-column prop="severe" label="严重不符合" align="center" />
            </el-table>
          </div>

          <div class="chart-subbox">
            <div class="subbox-header">
              <span>C2. 群体聚类（整改周期 × 风险分）</span>
              <el-button v-if="clusterFilter" size="small" text type="primary" @click="clusterFilter = ''">
                清除过滤
              </el-button>
            </div>
            <EChartBox :option="scatterOption" :height="previewMode ? '210px' : '265px'" @chart-click="onScatterClick" />
          </div>

          <div class="chart-subbox">
            <div class="subbox-header"><span>C3. 智能洞察结论（可溯源）</span></div>
            <div class="insights-list">
              <div v-for="ins in filteredInsights" :key="ins.id" class="insight-item">
                <div class="insight-head">
                  <el-tag size="small" style="background:#eaf7f8;border-color:#c2e8eb;color:#2b9097;">{{ ins.type }}</el-tag>
                  <span class="insight-strength">{{ ins.strength }}</span>
                  <el-button v-if="!previewMode" size="small" class="btn-outline-primary" @click="$emit('inspect-basis', ins)">
                    查看依据
                  </el-button>
                </div>
                <div class="insight-conclusion">{{ ins.conclusion }}</div>
                <div class="insight-action">建议：{{ ins.action }}</div>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- 4. 监测性趋势与结构诊断决策卡 -->
      <template v-else-if="slotConfig.componentId === 'cmp_air_trend'">
        <div class="trend-three-cols">
          <div class="chart-subbox">
            <div class="subbox-header"><span>D1. 严重不符合监测趋势（含基线区间）</span></div>
            <EChartBox :option="trendOption" :height="previewMode ? '205px' : '250px'" />
          </div>

          <div class="chart-subbox">
            <div class="subbox-header">
              <span>D2. 近 6 月条款结构演变</span>
              <el-radio-group v-model="areaScope" size="small">
                <el-radio-button value="all">全阶段</el-radio-button>
                <el-radio-button value="verify">验证阶段</el-radio-button>
              </el-radio-group>
            </div>
            <EChartBox :option="structureAreaOption" :height="previewMode ? '205px' : '250px'" />
          </div>

          <div class="chart-subbox">
            <div class="subbox-header"><span>D3. 结构性诊断与决策闭环</span></div>
            <div class="diagnosis-card">
              <div class="diag-block">
                <div class="diag-badge">薄弱环节定位</div>
                <p class="diag-text">{{ airData.diagnosisText.summary }}</p>
              </div>
              <div class="diag-block">
                <div class="diag-badge is-secondary">协同治理聚焦</div>
                <p class="diag-text">{{ airData.diagnosisText.focus }}</p>
              </div>
              <div class="diag-footer">
                <el-button type="primary" icon="MagicStick" @click="$emit('open-decision')">生成决策建议</el-button>
                <span class="diag-hint">{{ airData.diagnosisText.recommendations.length }} 条可行动策略</span>
              </div>
            </div>
          </div>
        </div>
      </template>

      <!-- 5. 制造过程 KPI 总览 -->
      <template v-else-if="slotConfig.componentId === 'cmp_mfg_kpi'">
        <div class="kpi-row">
          <el-tooltip v-for="kpi in mfgData.kpis" :key="kpi.key" :content="kpi.formula" placement="top">
            <div class="kpi-card">
              <div class="kpi-label">{{ kpi.label }}</div>
              <div class="kpi-value-line">
                <span class="kpi-value">{{ kpi.value }}</span>
                <span v-if="kpi.unit" class="kpi-unit">{{ kpi.unit }}</span>
              </div>
              <div class="kpi-meta">
                <span :class="['kpi-delta', `is-${kpi.deltaType}`]">{{ kpi.delta }}</span>
                <span class="kpi-target">{{ kpi.threshold || kpi.target || '受控' }}</span>
              </div>
            </div>
          </el-tooltip>
        </div>
      </template>

      <!-- 6. 制造工艺参数漂移图 -->
      <template v-else-if="slotConfig.componentId === 'cmp_mfg_drift'">
        <EChartBox :option="mfgDriftOption" :height="previewMode ? '220px' : '280px'" />
      </template>

      <!-- 7. 设备前兆异常表 -->
      <template v-else-if="slotConfig.componentId === 'cmp_mfg_equip'">
        <el-table :data="mfgData.equipSummary" style="width: 100%">
          <el-table-column prop="equip_id" label="设备编号" width="110" />
          <el-table-column prop="op_code" label="受控工序" min-width="145" />
          <el-table-column prop="cpk" label="Cpk" width="75" align="center" />
          <el-table-column prop="precursor" label="前兆异常序列" min-width="170" />
          <el-table-column prop="riskLevel" label="状态" width="84" align="center">
            <template #default="{ row }">
              <el-tag :type="row.riskLevel === '高风险' ? 'danger' : row.riskLevel === '中风险' ? 'warning' : 'success'" size="small">
                {{ row.riskLevel }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <!-- 8. 供应链单价偏离与交付风险图 -->
      <template v-else-if="slotConfig.componentId === 'cmp_sup_kpi_chart'">
        <EChartBox :option="supRiskChartOption" :height="previewMode ? '210px' : '265px'" />
      </template>

      <!-- 9. 供应链高风险采购清单 -->
      <template v-else-if="slotConfig.componentId === 'cmp_sup_risk_list'">
        <el-table :data="supData.supplierPoints" style="width: 100%">
          <el-table-column prop="name" label="配套供应商" min-width="160" show-overflow-tooltip />
          <el-table-column prop="material" label="物料类别" width="100" />
          <el-table-column prop="priceDev" label="价格偏离" width="90" align="center">
            <template #default="{ row }">
              <strong :style="{ color: row.priceDev > 20 ? '#f56c6c' : '#303133' }">{{ row.priceDev > 0 ? `+${row.priceDev}%` : `${row.priceDev}%` }}</strong>
            </template>
          </el-table-column>
          <el-table-column prop="otd" label="准时交付" width="90" align="center">
            <template #default="{ row }">{{ row.otd }}%</template>
          </el-table-column>
          <el-table-column prop="flag" label="风险信号" min-width="125">
            <template #default="{ row }">
              <el-tag :type="row.riskScore >= 75 ? 'danger' : row.riskScore >= 50 ? 'warning' : 'success'" size="small">
                {{ row.flag }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <!-- 10. 机载研云共性工具效能 -->
      <template v-else-if="slotConfig.componentId === 'cmp_cloud_usage'">
        <EChartBox v-if="slotConfig.chartType !== 'cloudTable'" :option="cloudUsageOption" :height="previewMode ? '210px' : '265px'" />
        <el-table v-else :data="supData.cloudModules" style="width: 100%">
          <el-table-column prop="module" label="共性工具模块" min-width="160" />
          <el-table-column prop="calls" label="周调用" width="85" align="center" />
          <el-table-column prop="reuse" label="复用率" width="85" align="center">
            <template #default="{ row }">{{ row.reuse }}%</template>
          </el-table-column>
          <el-table-column prop="status" label="资源投放评估" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === '长期闲置' ? 'danger' : 'success'" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </template>

      <!-- 11. 主题综合诊断与优化决策卡 -->
      <template v-else-if="slotConfig.componentId === 'cmp_topic_diagnosis'">
        <div class="diagnosis-card">
          <div class="diag-block">
            <div class="diag-badge">采购风险主动预警</div>
            <p class="diag-text">配套供应商A、C 存在采购单价偏离基线 +24%~38.5% 且准时交付率低于 85% 的高风险信号，建议冻结单一来源直接续签并启动备选寻源。</p>
          </div>
          <div class="diag-block">
            <div class="diag-badge is-secondary">共性技术资源精准投放</div>
            <p class="diag-text">DO-178C 证据链套件（复用率 78.4%）与构型基线协同库需求旺盛，建议优先扩容；旧版离线转换器周调用仅 19 次，建议下线归并。</p>
          </div>
          <div class="diag-footer">
            <el-button type="primary" icon="MagicStick" @click="saveSupplyCloudDecision">生成协同与资源优化建议</el-button>
          </div>
        </div>
      </template>
    </div>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import EChartBox from './EChartBox.vue'
import {
  COMPONENT_LIBRARY,
  DATASET_CATALOG,
  AIRWORTHINESS_DATA,
  MANUFACTURING_DATA,
  SUPPLY_CLOUD_DATA
} from './analysisData'
import { analysisStore } from './analysisStore'

const props = defineProps({
  slotConfig: { type: Object, required: true },
  previewMode: { type: Boolean, default: false },
  enabledInsightTypes: { type: Array, default: () => ['判别模式', '序列模式', '关联模式'] }
})

const emit = defineEmits(['inspect-basis', 'view-all-risks', 'open-decision', 'open-insight-config', 'jump-to-risk'])

const store = analysisStore
const airData = AIRWORTHINESS_DATA
const mfgData = MANUFACTURING_DATA
const supData = SUPPLY_CLOUD_DATA

const clauseFilter = ref('全部')
const clusterFilter = ref('')
const areaScope = ref('all')

const compMeta = computed(() => COMPONENT_LIBRARY.find(c => c.id === props.slotConfig.componentId) || COMPONENT_LIBRARY[0])
const datasetName = computed(() => DATASET_CATALOG.find(d => d.id === props.slotConfig.datasetId)?.name || '默认数据集')

const filteredInsights = computed(() =>
  airData.insights.filter(ins =>
    props.enabledInsightTypes.includes(ins.type) &&
    (!clusterFilter.value || ins.cluster === clusterFilter.value)
  )
)

const heatmapTableRows = computed(() =>
  airData.heatmapData.yLabels.map((clause, yIdx) => {
    const pick = xIdx => {
      const v = airData.heatmapData.values.find(item => item[0] === xIdx && item[1] === yIdx)
      return v ? `${v[2]} (${v[3]})` : '-'
    }
    return { clause, obs: pick(0), normal: pick(1), severe: pick(2) }
  })
)

const stageSeverityOption = computed(() => {
  const source = airData.stageSeverityByClause[clauseFilter.value] || airData.stageSeverityByClause['全部']
  const isStacked = props.slotConfig.chartType !== 'groupedBar'
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    legend: { top: 0, textStyle: { color: '#606266', fontSize: 12 } },
    grid: { left: 40, right: 16, top: 34, bottom: 26 },
    xAxis: { type: 'category', data: source.stages, axisLabel: { color: '#606266' } },
    yAxis: { type: 'value', splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '观察项', type: 'bar', stack: isStacked ? 'total' : undefined, barMaxWidth: 26, itemStyle: { color: '#9ad9de' }, data: source['观察项'] },
      { name: '一般不符合', type: 'bar', stack: isStacked ? 'total' : undefined, barMaxWidth: 26, itemStyle: { color: '#36B4BD' }, data: source['一般不符合'] },
      { name: '严重不符合', type: 'bar', stack: isStacked ? 'total' : undefined, barMaxWidth: 26, itemStyle: { color: '#f56c6c' }, data: source['严重不符合'] }
    ]
  }
})

const clauseDonutOption = computed(() => {
  const colors = ['#36B4BD', '#72cad0', '#e6a23c', '#949eb7']
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} 条 ({d}%)' },
    legend: { bottom: 0, textStyle: { color: '#606266', fontSize: 11 } },
    series: [{
      type: 'pie',
      radius: ['46%', '68%'],
      center: ['50%', '43%'],
      itemStyle: { borderRadius: 4, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data: airData.clauseDistribution.map((d, i) => ({
        ...d,
        itemStyle: { color: colors[i], opacity: clauseFilter.value === '全部' || clauseFilter.value === d.name ? 1 : 0.35 }
      }))
    }],
    graphic: [{
      type: 'text', left: 'center', top: '39%',
      style: { text: '1,086\n问题总数', textAlign: 'center', fill: '#303133', fontSize: 13, fontWeight: 600, lineHeight: 18 }
    }]
  }
})

const riskBarOption = computed(() => {
  const top8 = airData.highRiskObjects.slice(0, 8).slice().reverse()
  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 160, right: 24, top: 12, bottom: 24 },
    xAxis: { type: 'value', max: 100, splitLine: { lineStyle: { color: '#ebeef5' } } },
    yAxis: { type: 'category', data: top8.map(o => o.targetName.slice(0, 16) + '…'), axisLabel: { fontSize: 11 } },
    series: [{
      type: 'bar', barWidth: 15,
      data: top8.map(o => ({ value: o.riskScore, itemStyle: { color: o.riskScore >= 75 ? '#f56c6c' : '#e6a23c', borderRadius: [0, 4, 4, 0] } }))
    }]
  }
})

const heatmapOption = computed(() => ({
  tooltip: {
    position: 'top',
    formatter: p => `${airData.heatmapData.yLabels[p.value[1]]} × ${airData.heatmapData.xLabels[p.value[0]]}<br/>样本：<b>${p.value[2]}</b>（${airData.heatmapData.values[p.dataIndex][3]}）`
  },
  grid: { left: 108, right: 16, top: 16, bottom: 34 },
  xAxis: { type: 'category', data: airData.heatmapData.xLabels, splitArea: { show: true }, axisLabel: { color: '#606266' } },
  yAxis: { type: 'category', data: airData.heatmapData.yLabels, splitArea: { show: true }, axisLabel: { color: '#606266' } },
  visualMap: { min: 0, max: 210, show: false, inRange: { color: ['#eaf7f8', '#9ad9de', '#36B4BD', '#206c71'] } },
  series: [{
    type: 'heatmap',
    data: airData.heatmapData.values.map(v => [v[0], v[1], v[2]]),
    label: { show: true, formatter: p => `${p.value[2]}`, color: '#303133', fontWeight: 600 },
    itemStyle: { borderColor: '#fff', borderWidth: 2 }
  }]
}))

const scatterOption = computed(() => ({
  tooltip: {
    trigger: 'item',
    formatter: p => `${p.seriesName}<br/><b>${p.data[2]}</b><br/>周期：${p.data[0]} 天 | 风险分：${p.data[1]}`
  },
  legend: { bottom: 0, itemWidth: 10, itemHeight: 10, itemGap: 8, textStyle: { color: '#606266', fontSize: 11 } },
  grid: { left: 42, right: 52, top: 34, bottom: 64 },
  xAxis: { name: '周期(天)', nameTextStyle: { color: '#909399', fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
  yAxis: { name: '风险分', min: 30, max: 100, nameTextStyle: { color: '#909399', fontSize: 11 }, splitLine: { lineStyle: { color: '#ebeef5' } } },
  series: airData.scatterClusters.map(c => ({
    name: c.name, type: 'scatter', symbolSize: 10,
    itemStyle: { color: c.color, opacity: !clusterFilter.value || clusterFilter.value === c.name ? 0.9 : 0.25 },
    data: c.points
  }))
}))

const trendOption = computed(() => {
  const t = airData.monthlyTrend
  const bandDiff = t.baselineHigh.map((h, i) => h - t.baselineLow[i])
  const actualData = t.actual.map((v, i) => ({ value: v, itemStyle: v > t.baselineHigh[i] ? { color: '#f56c6c' } : { color: '#36B4BD' } }))
  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, data: ['基线安全区间', '严重不符合发生数'], textStyle: { color: '#606266', fontSize: 12 } },
    grid: { left: 36, right: 24, top: 44, bottom: 26 },
    xAxis: { type: 'category', data: t.months, axisLabel: { color: '#606266', fontSize: 11 } },
    yAxis: { type: 'value', max: 30, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '历史基线下界', type: 'line', stack: 'baseline', symbol: 'none', lineStyle: { opacity: 0 }, data: t.baselineLow, silent: true },
      { name: '基线安全区间', type: 'line', stack: 'baseline', symbol: 'none', lineStyle: { opacity: 0 }, areaStyle: { color: 'rgba(54, 180, 189, 0.14)' }, data: bandDiff, silent: true },
      {
        name: '严重不符合发生数',
        type: props.slotConfig.chartType === 'barTrend' ? 'bar' : 'line',
        barMaxWidth: 18,
        symbolSize: 8,
        lineStyle: { color: '#36B4BD', width: 2.4 },
        data: actualData,
        markPoint: { symbolSize: 44, label: { fontSize: 10 }, data: [{ coord: ['26-11', 25], value: '偏离', itemStyle: { color: '#f56c6c' } }] }
      }
    ]
  }
})

const structureAreaOption = computed(() => {
  const s = airData.structureArea
  const factor = areaScope.value === 'verify' ? [4, 0, -2, -2] : [0, 0, 0, 0]
  const shift = (arr, d) => arr.map(v => Math.max(2, v + d))
  return {
    tooltip: { trigger: 'axis', valueFormatter: val => `${val}%` },
    legend: { top: 0, textStyle: { color: '#606266', fontSize: 11 } },
    grid: { left: 40, right: 16, top: 36, bottom: 26 },
    xAxis: { type: 'category', boundaryGap: false, data: s.months },
    yAxis: { type: 'value', max: 100, axisLabel: { formatter: '{value}%' }, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [
      { name: '设计特征一致性', type: 'line', stack: 'pct', areaStyle: { opacity: 0.72 }, itemStyle: { color: '#36B4BD' }, data: shift(s['设计特征一致性'], factor[0]) },
      { name: '文档完整性', type: 'line', stack: 'pct', areaStyle: { opacity: 0.65 }, itemStyle: { color: '#72cad0' }, data: shift(s['文档完整性'], factor[1]) },
      { name: '过程符合性', type: 'line', stack: 'pct', areaStyle: { opacity: 0.6 }, itemStyle: { color: '#e6a23c' }, data: shift(s['过程符合性'], factor[2]) },
      { name: '其他', type: 'line', stack: 'pct', areaStyle: { opacity: 0.5 }, itemStyle: { color: '#949eb7' }, data: shift(s['其他'], factor[3]) }
    ]
  }
})

const mfgDriftOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, textStyle: { color: '#606266', fontSize: 12 } },
  grid: { left: 45, right: 76, top: 36, bottom: 26 },
  xAxis: { type: 'category', data: mfgData.opTrend.batches },
  yAxis: { type: 'value', min: 11.5, max: 15.5, splitLine: { lineStyle: { color: '#ebeef5' } } },
  series: [{
    name: '实测扭矩 (N·m)',
    type: props.slotConfig.chartType === 'driftBar' ? 'bar' : 'line',
    barMaxWidth: 22,
    symbolSize: 8,
    lineStyle: { color: '#36B4BD', width: 2.5 },
    data: mfgData.opTrend.torque.map(v => ({ value: v, itemStyle: { color: v > mfgData.opTrend.upperLimit ? '#f56c6c' : '#36B4BD' } })),
    markLine: {
      silent: true,
      data: [
        { yAxis: mfgData.opTrend.upperLimit, lineStyle: { color: '#f56c6c', type: 'dashed' }, label: { position: 'end', formatter: '上限 14.5', color: '#f56c6c' } },
        { yAxis: mfgData.opTrend.lowerLimit, lineStyle: { color: '#909399', type: 'dashed' }, label: { position: 'end', formatter: '下限 12.0', color: '#909399' } }
      ]
    }
  }]
}))

const supRiskChartOption = computed(() => {
  if (props.slotConfig.chartType === 'supBar') {
    return {
      tooltip: { trigger: 'axis' },
      grid: { left: 130, right: 24, top: 18, bottom: 26 },
      xAxis: { type: 'value', axisLabel: { formatter: '{value}%' }, splitLine: { lineStyle: { color: '#ebeef5' } } },
      yAxis: { type: 'category', data: supData.supplierPoints.map(s => s.name.slice(0, 9)), axisLabel: { fontSize: 11 } },
      series: [{
        type: 'bar', barWidth: 16,
        data: supData.supplierPoints.map(s => ({ value: s.priceDev, itemStyle: { color: s.priceDev > 20 ? '#f56c6c' : '#36B4BD' } }))
      }]
    }
  }
  return {
    tooltip: { trigger: 'item', formatter: p => `<b>${p.data[2]}</b><br/>准时交付率：${p.data[0]}%<br/>价格偏离：+${p.data[1]}%` },
    grid: { left: 48, right: 24, top: 30, bottom: 42 },
    xAxis: { name: '准时交付率 (%)', nameLocation: 'middle', nameGap: 24, nameTextStyle: { color: '#909399', fontSize: 11 }, min: 70, max: 100, splitLine: { lineStyle: { color: '#ebeef5' } } },
    yAxis: { name: '价格偏离%', nameTextStyle: { color: '#909399', fontSize: 11 }, min: -10, max: 45, splitLine: { lineStyle: { color: '#ebeef5' } } },
    series: [{
      type: 'scatter',
      symbolSize: p => Math.max(12, p[3] / 3.5),
      data: supData.supplierPoints.map(s => ({
        value: [s.otd, s.priceDev, s.name, s.riskScore],
        itemStyle: { color: s.riskScore >= 75 ? '#f56c6c' : s.riskScore >= 50 ? '#e6a23c' : '#36B4BD' }
      }))
    }]
  }
})

const cloudUsageOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { top: 0, textStyle: { fontSize: 11 } },
  grid: { left: 46, right: 46, top: 34, bottom: 38 },
  xAxis: { type: 'category', data: supData.cloudModules.map(m => m.module.slice(0, 7)), axisLabel: { fontSize: 11, rotate: 12 } },
  yAxis: [
    { type: 'value', name: '周调用', splitLine: { lineStyle: { color: '#ebeef5' } } },
    { type: 'value', name: '复用率%', max: 100, splitLine: { show: false } }
  ],
  series: [
    { name: '周调用频次', type: 'bar', barMaxWidth: 22, itemStyle: { color: '#36B4BD' }, data: supData.cloudModules.map(m => m.calls) },
    { name: '资源复用率%', type: 'line', yAxisIndex: 1, itemStyle: { color: '#e6a23c' }, data: supData.cloudModules.map(m => m.reuse) }
  ]
}))

const onDonutClick = (p) => {
  if (p?.name) clauseFilter.value = clauseFilter.value === p.name ? '全部' : p.name
}

const onScatterClick = (p) => {
  if (p?.seriesName) clusterFilter.value = clusterFilter.value === p.seriesName ? '' : p.seriesName
}

const ackAlert = (alert) => {
  store.acknowledgeAlert(alert.id)
  ElMessage.success(`已确认预警：${alert.title}`)
}

const saveSupplyCloudDecision = () => {
  store.saveRecommendationsToRecords([
    {
      priority: '高',
      action: '对配套供应商 A/C 高价偏离采购单启动比价复核，并导入备选供应商分担交付',
      signal: '采购单价偏离 +24%~38.5% 且准时交付率低于 85%',
      impact: '事前拦截高价违规采购风险，提升配套件齐套率'
    },
    {
      priority: '中',
      action: '聚焦扩容 DO-178C 证据链套件，下线周调用低于 20 次的旧版转换模块',
      signal: '机载研云 23 家单位使用效能证据（78.4% 高复用 vs 6.5% 闲置）',
      impact: '消除低水平重复建设，提升共性研发经费投入产出比'
    }
  ], '供应链与共性研云专题数据')
  ElMessage.success('已生成供应链与研云资源优化建议，并写入决策建议台账')
}
</script>

<style scoped>
.widget-panel {
  height: 100%;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ds-chip {
  font-size: 12px;
  color: #7987a1;
  background: #fafbfc;
  padding: 2px 8px;
  border-radius: 4px;
  border: 1px solid var(--el-border-color-lighter);
}

.kpi-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-bottom: 12px;
}

.kpi-card {
  padding: 10px 12px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background-color: #fafbfc;
}

.kpi-label { font-size: 12px; color: #7987a1; margin-bottom: 4px; }
.kpi-value-line { display: flex; align-items: baseline; gap: 4px; margin-bottom: 4px; }
.kpi-value { font-size: 20px; font-weight: 600; color: #303133; }
.kpi-unit { font-size: 12px; color: #909399; }
.kpi-meta { display: flex; justify-content: space-between; font-size: 12px; }
.kpi-delta.is-up { color: #36B4BD; font-weight: 500; }
.kpi-delta.is-danger { color: #f56c6c; font-weight: 500; }
.kpi-delta.is-warning { color: #e6a23c; font-weight: 500; }
.kpi-target { color: #909399; }

.situation-charts {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 10px;
}

.chart-subbox {
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  padding: 10px 12px;
  background-color: #ffffff;
}

.subbox-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  font-weight: 500;
  color: #323251;
  margin-bottom: 6px;
}

.anomaly-body {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 10px;
}

.anomaly-alerts {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.alerts-heading {
  font-size: 13px;
  font-weight: 500;
  color: #323251;
}

.alert-card {
  padding: 8px 10px;
  border-radius: 6px;
  border: 1px solid var(--el-border-color-lighter);
  background-color: #fafbfc;
}

.alert-card.is-danger { border-left: 3px solid #f56c6c; background-color: #fef0f0; }
.alert-card.is-warning { border-left: 3px solid #e6a23c; background-color: #fdf6ec; }
.alert-card.is-ack { opacity: 0.72; background-color: #f9fafb; }

.alert-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.alert-time { font-size: 11px; color: #909399; }
.alert-title { font-size: 12px; font-weight: 500; color: #303133; margin-bottom: 6px; line-height: 1.4; }
.alert-ops { display: flex; gap: 6px; }

.pattern-three-cols,
.trend-three-cols {
  display: grid;
  grid-template-columns: 1fr 1fr 1.05fr;
  gap: 10px;
}

.insights-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 265px;
  overflow-y: auto;
}

.insight-item {
  padding: 8px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  background-color: #fafbfc;
}

.insight-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-bottom: 4px;
}

.insight-strength { font-size: 11px; color: #7987a1; flex: 1; }
.insight-conclusion { font-size: 12px; color: #303133; line-height: 1.45; margin-bottom: 3px; }
.insight-action { font-size: 12px; color: #2b9097; }

.diagnosis-card {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 8px;
}

.diag-block {
  padding: 8px 10px;
  border-radius: 6px;
  background-color: #fafbfc;
  border: 1px solid var(--el-border-color-lighter);
}

.diag-badge {
  display: inline-block;
  font-size: 11px;
  font-weight: 500;
  color: #f56c6c;
  background-color: #fef0f0;
  border: 1px solid #fde2e2;
  padding: 1px 8px;
  border-radius: 4px;
  margin-bottom: 4px;
}

.diag-badge.is-secondary {
  color: #2b9097;
  background-color: #eaf7f8;
  border-color: #c2e8eb;
}

.diag-text { margin: 0; font-size: 12px; line-height: 1.5; color: #303133; }
.diag-footer { display: flex; align-items: center; justify-content: space-between; margin-top: 2px; }
.diag-hint { font-size: 12px; color: #909399; }

/* 配置工作台预览模式：窄槽位自适应堆叠，避免拥挤与文字遮挡 */
.is-preview-slot .kpi-row {
  grid-template-columns: repeat(2, 1fr);
}
.is-preview-slot .situation-charts,
.is-preview-slot .anomaly-body {
  grid-template-columns: 1fr;
}
.is-preview-slot .pattern-three-cols,
.is-preview-slot .trend-three-cols {
  grid-template-columns: 1fr 1fr;
}
</style>

