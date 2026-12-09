<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { DataLine, Plus, Refresh, SetUp, Switch } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { TRANSFORM_RULE_DIALOG } from '../components/schemas'

  interface TransformRow {
    name: string
    type: string
    source: string
    target: string
    dataset: string
    version: string
    status: string
  }

  const rules = ref<TransformRow[]>([
    { name: '飞控参数标准化', type: '数据类型转换', source: 'flight_raw', target: 'flight_std', dataset: '飞行参数原始集', version: 'V1.4', status: '已发布' },
    { name: 'JSON 转 Parquet', type: '数据格式转换', source: 'JSON', target: 'Parquet', dataset: '仿真场景数据', version: 'V1.1', status: '已发布' },
    { name: 'GBK 转 UTF-8', type: '字符编码转换', source: 'GBK', target: 'UTF-8', dataset: '领域知识文本集', version: 'V1.0', status: '已发布' },
    { name: '单位量纲统一', type: '物理单位转换', source: '原始单位', target: '标准单位', dataset: '座舱原始数据包', version: 'V1.2', status: '已发布' },
    { name: 'WGS-84 转机体', type: '坐标格式转换', source: 'WGS-84', target: '机体坐标系', dataset: '空战对抗宽表', version: 'V1.3', status: '已发布' },
    { name: '生理信号重采样', type: '数据类型转换', source: '256 Hz', target: '50 Hz', dataset: '生理信号原始集', version: 'V1.0', status: '试运行' }
  ])

  const types = ['数据格式转换', '字符编码转换', '数据类型转换', '物理单位转换', '坐标格式转换']

  const visible = ref(false)
  const initial = ref<Record<string, any>>({})

  const openCreate = () => {
    initial.value = {}
    visible.value = true
  }

  const openEdit = (row: TransformRow) => {
    initial.value = {
      name: row.name,
      type: row.type,
      source: row.source,
      target: row.target,
      dataset: row.dataset,
      expression: 'pitch_deg = pitch_raw * 0.01\naltitude_m = altitude_raw * 0.25',
      version: row.version,
      trial: true
    }
    visible.value = true
  }

  const onSubmit = () => {
    visible.value = false
    ElMessage.success('转换规则已保存（演示数据，未接后端）')
  }

  const trialRun = () => ElMessage.success('转换试运行通过：输出结构与记录条数一致')

  const statusType = (status: string) => (status === '已发布' ? 'success' : 'warning')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>转换规则</h3>
        <p>
          统一定义格式、编码、数据类型、物理单位与坐标格式的转换规则；字段映射配置一次保存为模板，
          供采集、治理与数据集导出复用，避免报文或外部系统结构变更时修改程序。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="openCreate">
          新增转换规则
        </ss:HButton>
        <ss:HButton size="small" :icon="SetUp" @click="trialRun">试运行</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="openCreate">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Switch /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">9</div>
          <div class="cc-stat-label">转换规则</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><SetUp /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">6</div>
          <div class="cc-stat-label">字段映射模板</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">32</div>
          <div class="cc-stat-label">今日转换任务</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><Refresh /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">18</div>
          <div class="cc-stat-label">规则版本</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>转换规则库</h4>
          <span class="cc-card-sub">共 {{ rules.length }} 条</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="rules" border height="100%">
            <ss:HGridColumn prop="name" label="规则名称" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="type" label="转换类型" width="130" />
            <ss:HGridColumn prop="source" label="源格式 / 结构" min-width="120" show-overflow-tooltip />
            <ss:HGridColumn prop="target" label="目标格式 / 结构" min-width="130" show-overflow-tooltip />
            <ss:HGridColumn prop="dataset" label="适用数据集" min-width="130" show-overflow-tooltip />
            <ss:HGridColumn prop="version" label="版本" width="70" align="center" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="openEdit(row)">编辑</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>转换类型</h4>
          <span class="cc-card-sub">不少于 5 种</span>
        </div>
        <div class="cc-list">
          <div v-for="type in types" :key="type" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ type }}</div>
              <div class="cc-list-desc">
                {{ type === '数据格式转换' ? 'JSON / CSV / Parquet / Avro 之间流式互转' : '' }}
                {{ type === '字符编码转换' ? 'UTF-8 / GBK / ASCII 自适应识别与转码' : '' }}
                {{ type === '数据类型转换' ? '整型 / 浮点 / 时间 / 布尔，溢出与精度损失入报告' : '' }}
                {{ type === '物理单位转换' ? '量纲缩放与单位统一，系数可配置' : '' }}
                {{ type === '坐标格式转换' ? 'WGS-84 / ECEF / ENU / 机体 / 气流 / 航迹互转' : '' }}
              </div>
            </div>
          </div>
        </div>
        <div class="cc-tip" style="margin-top: 10px">
          保存前执行一致性检查：源字段存在、目标类型兼容、必填字段不漏映射；规则被流水线引用后原版本锁定。
        </div>
      </div>
    </div>

    <FormDialog
      v-model="visible"
      title="转换规则"
      :sections="TRANSFORM_RULE_DIALOG"
      :initial="initial"
      submit-text="保存规则"
      width="920px"
      @submit="onSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
