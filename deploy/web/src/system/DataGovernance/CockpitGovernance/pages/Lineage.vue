<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Connection, DataBoard, Files, Refresh, Share } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { LINEAGE_COMPARE_DIALOG, LINEAGE_FIELD_DIALOG } from '../components/schemas'

  interface VersionRow {
    dataset: string
    version: string
    source: string
    process: string
    time: string
    status: string
  }

  const versions = ref<VersionRow[]>([
    {
      dataset: '空战对抗宽表',
      version: 'V20261118.03',
      source: 'SC-2026-1118-03 / 快照 03',
      process: 'R2 · I1 · T2 · U4',
      time: '2026-11-18 10:24',
      status: '已发布'
    },
    {
      dataset: '飞行参数清洗集',
      version: 'V20261118.02',
      source: 'SC-2026-1118-02 / 快照 02',
      process: 'R2 · C3 · T2',
      time: '2026-11-18 09:48',
      status: '已发布'
    },
    {
      dataset: '生理信号切片集',
      version: 'V20261117.05',
      source: 'SC-2026-1117-01 / 快照 05',
      process: 'R2 · I1 · S1',
      time: '2026-11-17 16:12',
      status: '已发布'
    },
    {
      dataset: '空战对抗标注集',
      version: 'V20261117.04',
      source: 'V20261117.03 / 标注 LB-1117-01',
      process: 'R2 · I1 · U4 · LB',
      time: '2026-11-17 15:36',
      status: '已发布'
    },
    {
      dataset: '领域知识问答集',
      version: 'V20261116.01',
      source: '领域知识文本集 / 快照 01',
      process: 'C3 · U4 · QA',
      time: '2026-11-16 11:20',
      status: '草稿'
    }
  ])

  const chain = [
    { name: '采集入库', desc: 'SC-2026-1118-03 · 座舱原始数据包', time: '10:24:31' },
    { name: '清洗（去重 / 插补 / 对齐）', desc: 'R2 · I1 · T2 · 规则版本 V3', time: '10:25:02' },
    { name: '转换（单位 / 坐标）', desc: 'U4 · WGS-84 → 机体', time: '10:25:18' },
    { name: '合并宽表', desc: '基准 50 Hz · 6 通道 · 184,200 行', time: '10:25:36' },
    { name: '标注与审核', desc: 'LB-2026-1118-01 · Kappa 0.88', time: '10:28:44' },
    { name: '发布资产', desc: 'V20261118.03', time: '10:30:00' }
  ]

  const compareVisible = ref(false)
  const fieldVisible = ref(false)
  const fieldInitial = ref<Record<string, any>>({})

  const onCompareSubmit = () => {
    compareVisible.value = false
    ElMessage.success('版本对比报告已生成（演示数据，未接后端）')
  }

  const openField = () => {
    fieldInitial.value = {
      field: 'pitch_deg',
      dataset: '空战对抗宽表 V20261118.03',
      upstream: '座舱原始数据包 · FLT-CH01',
      downstream: '评估指标 / 模型训练集',
      operator: '单位与坐标转换 U4',
      paramVersion: '转换规则 V4 / 标定 C3',
      path: '采集 FLT-CH01 → 去重 R2 → 校正 C3 → 插补 I1 → 对齐 T2 → 转换 U4 → 宽表 pitch_deg'
    }
    fieldVisible.value = true
  }

  const statusType = (status: string) => (status === '已发布' ? 'success' : 'info')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>版本控制与追踪</h3>
        <p>
          版本标识由源数据版本、处理流程版本与产出标识三部分构成；每次处理记录输入版本、算子参数版本、
          输出版本与执行人，处理链只追加不删除，支持字段级血缘与版本差异比对。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Share" @click="compareVisible = true">
          版本对比
        </ss:HButton>
        <ss:HButton size="small" :icon="Connection" @click="openField">字段血缘</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="compareVisible = true">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Files /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">128</div>
          <div class="cc-stat-label">资产版本</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><Connection /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">64</div>
          <div class="cc-stat-label">处理链</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><Share /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1,240</div>
          <div class="cc-stat-label">字段级血缘</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><DataBoard /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">6</div>
          <div class="cc-stat-label">版本对比</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>资产版本</h4>
          <span class="cc-card-sub">版本号系统生成，不可手工修改</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="versions" border height="100%">
            <ss:HGridColumn prop="dataset" label="数据集" min-width="150" show-overflow-tooltip />
            <ss:HGridColumn prop="version" label="版本号" width="130" />
            <ss:HGridColumn prop="source" label="源数据版本" min-width="170" show-overflow-tooltip />
            <ss:HGridColumn prop="process" label="处理流程版本" width="140" />
            <ss:HGridColumn prop="time" label="产出时间" width="140" />
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default>
                <ss:HButton size="small" @click="openField">血缘</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>处理链</h4>
          <span class="cc-card-sub">空战对抗宽表 V20261118.03</span>
        </div>
        <div class="cc-list">
          <div v-for="(step, index) in chain" :key="step.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">
                {{ String(index + 1).padStart(2, '0') }} · {{ step.name }}
              </div>
              <div class="cc-list-desc">{{ step.desc }}</div>
            </div>
            <span class="cc-card-sub">{{ step.time }}</span>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>版本规则</h4>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">版本标识</span>
          <span class="cc-kv-value">源数据版本 + 处理流程版本 + 产出标识</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">追踪</span>
          <span class="cc-kv-value">由训练集可上溯采集设备，下查引用任务</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">变更</span>
          <span class="cc-kv-value">只追加不删除，更正另记说明并保留历史</span>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="compareVisible"
      title="版本对比"
      :sections="LINEAGE_COMPARE_DIALOG"
      submit-text="生成对比报告"
      @submit="onCompareSubmit"
    />
    <FormDialog
      v-model="fieldVisible"
      title="字段级血缘"
      :sections="LINEAGE_FIELD_DIALOG"
      :initial="fieldInitial"
      readonly
    />
  </div>
</template>

<style scoped src="../common.css"></style>
