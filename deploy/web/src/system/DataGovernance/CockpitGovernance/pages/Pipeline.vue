<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { DataLine, Operation, Plus, Refresh, SetUp, Warning } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { MAPPING_DIALOG, PIPELINE_DIALOG } from '../components/schemas'

  interface PipelineItem {
    name: string
    dataset: string
    stages: string
    operators: number
    version: string
    status: string
  }

  const pipelines = ref<PipelineItem[]>([
    { name: '标准清洗流水线', dataset: '座舱原始数据包', stages: '去重 / 校正 / 补缺 / 对齐 / 重采样 / 转换', operators: 6, version: 'V3', status: '已发布' },
    { name: '生理信号专用流水线', dataset: '生理信号原始集', stages: '去重 / 校正 / 对齐 / 重采样', operators: 4, version: 'V2', status: '已发布' },
    { name: '音视频特征流水线', dataset: '音视频原始集', stages: '转换 / 关联', operators: 3, version: 'V1', status: '试运行' },
    { name: '空战对抗宽表流水线', dataset: '飞行参数原始集', stages: '对齐 / 转换 / 关联', operators: 5, version: 'V2', status: '已发布' },
    { name: '文本治理流水线', dataset: '领域知识文本集', stages: '校正 / 转换', operators: 2, version: 'V1', status: '草稿' },
    { name: '电子对抗专用流水线', dataset: '电子对抗数据', stages: '去重 / 校正', operators: 2, version: 'V1', status: '草稿' }
  ])

  const operators = [
    { name: '重复数据去重', rule: '去重规则 R2', param: '时间窗 200 ms' },
    { name: '错误数据校正', rule: '校正规则 C3', param: '值域 + 变化率 + 关联' },
    { name: '缺失数据补全', rule: '插值规则 I1', param: '线性 / PCHIP' },
    { name: '时间戳同步对齐', rule: '对齐规则 T2', param: '10 ms 网格' },
    { name: '重采样', rule: '重采样规则 S1', param: '50 Hz · PCHIP' },
    { name: '单位与坐标转换', rule: '转换规则 U4', param: 'WGS-84 → 机体' }
  ]

  const trial = {
    input: 1000,
    output: 986,
    blocked: 14,
    cost: '2.3 s',
    result: '通过'
  }

  const pipelineVisible = ref(false)
  const mappingVisible = ref(false)
  const initial = ref<Record<string, any>>({})

  const openCreate = () => {
    initial.value = {}
    pipelineVisible.value = true
  }

  const openEdit = (row: PipelineItem) => {
    initial.value = {
      name: row.name,
      dataset: row.dataset,
      stages: row.stages.split(' / '),
      operators: operators.map((item, index) => `${index + 1}. ${item.name}（${item.rule}）`).join(' → '),
      sampleSize: 1000,
      version: row.version,
      autoRun: false
    }
    pipelineVisible.value = true
  }

  const onSubmit = () => {
    pipelineVisible.value = false
    ElMessage.success('流水线已保存（演示数据，未接后端）')
  }

  const onMappingSubmit = () => {
    mappingVisible.value = false
    ElMessage.success('字段映射模板已保存（演示数据，未接后端）')
  }

  const trialRun = () => ElMessage.success('试运行通过：输入 1000 条，输出 986 条，拦截 14 条')

  const publish = (row: PipelineItem) => {
    row.status = '已发布'
    ElMessage.success(`「${row.name}」已发布（演示数据，未接后端）`)
  }

  const statusType = (status: string) =>
    status === '已发布' ? 'success' : status === '试运行' ? 'warning' : 'info'
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>清洗转换流水线</h3>
        <p>
          把去重、校正、补缺、对齐、重采样、转换、关联等治理动作拆分为可配置算子，按顺序编排为流水线；
          支持样本试运行、版本发布与字段映射模板复用。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="openCreate">
          新建流水线
        </ss:HButton>
        <ss:HButton size="small" :icon="SetUp" @click="mappingVisible = true">字段映射模板</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="trialRun">试运行</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Operation /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">6</div>
          <div class="cc-stat-label">治理流水线</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><SetUp /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">18</div>
          <div class="cc-stat-label">可配置算子</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">24</div>
          <div class="cc-stat-label">今日执行</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red"><ss:HIcon><Warning /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1</div>
          <div class="cc-stat-label">执行失败</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>流水线列表</h4>
          <span class="cc-card-sub">共 {{ pipelines.length }} 条</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="pipelines" border height="100%">
            <ss:HGridColumn prop="name" label="流水线名称" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="dataset" label="适用数据集" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="stages" label="治理阶段" min-width="220" show-overflow-tooltip />
            <ss:HGridColumn prop="operators" label="算子数" width="80" align="right" />
            <ss:HGridColumn prop="version" label="版本" width="70" align="center" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="150" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="openEdit(row)">编辑</ss:HButton>
                <ss:HButton size="small" type="primary" style="margin-left: 5px" @click="publish(row)">
                  发布
                </ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>算子编排</h4>
          <span class="cc-card-sub">标准清洗流水线 V3</span>
        </div>
        <div class="cc-list">
          <div v-for="(item, index) in operators" :key="item.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ String(index + 1).padStart(2, '0') }} · {{ item.name }}</div>
              <div class="cc-list-desc">{{ item.rule }} · {{ item.param }}</div>
            </div>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>试运行结果</h4>
          <ss:HTag size="small" type="success">{{ trial.result }}</ss:HTag>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">输入 / 输出</span>
          <span class="cc-kv-value">{{ trial.input }} 条 → {{ trial.output }} 条</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">拦截记录</span>
          <span class="cc-kv-value">{{ trial.blocked }} 条</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">耗时</span>
          <span class="cc-kv-value">{{ trial.cost }}</span>
        </div>

        <div class="cc-tip" style="margin-top: 10px">
          字段映射支持重命名、类型转换、多字段拼接、时标格式化、量纲缩放与常量填充；保存前执行一致性检查。
        </div>
      </div>
    </div>

    <FormDialog
      v-model="pipelineVisible"
      title="治理流水线"
      :sections="PIPELINE_DIALOG"
      :initial="initial"
      submit-text="保存流水线"
      width="920px"
      @submit="onSubmit"
    />
    <FormDialog
      v-model="mappingVisible"
      title="字段映射模板"
      :sections="MAPPING_DIALOG"
      submit-text="保存模板"
      width="920px"
      @submit="onMappingSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
