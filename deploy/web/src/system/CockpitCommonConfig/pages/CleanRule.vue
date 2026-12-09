<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { CircleCheck, MagicStick, Plus, Refresh, VideoPlay } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { CLEAN_RULE_DIALOG } from '../components/schemas'

  interface RuleRow {
    name: string
    type: string
    channels: string
    params: string
    version: string
    status: string
  }

  const rules = ref<RuleRow[]>([
    { name: '缺失值线性插补', type: '缺失值插补', channels: '飞控 / 传感器', params: '窗口 5，连续量线性', version: 'V1.3', status: '已发布' },
    { name: '状态量前值保持', type: '缺失值插补', channels: '飞控数据流', params: '开关量前值保持', version: 'V1.1', status: '已发布' },
    { name: '一阶差分毛刺过滤', type: '滤波', channels: '传感器数据流', params: '变化率阈值 3σ', version: 'V1.2', status: '已发布' },
    { name: 'PTP 时标对齐', type: '时间戳同步', channels: '全部通道', params: '10 ms 网格，偏移补偿', version: 'V2.0', status: '已发布' },
    { name: '三键冗余去重', type: '冗余数据去重', channels: '全部通道', params: '场次+通道+时标，200 ms 窗', version: 'V2.1', status: '已发布' },
    { name: '单位写法规范化', type: '文本规范化', channels: '全部通道', params: '全半角 / 单位大小写', version: 'V1.0', status: '试运行' },
    { name: '值域越界校正', type: '异常值校正', channels: '飞控数据流', params: '上下限 + 邻点平滑', version: 'V1.4', status: '已发布' }
  ])

  const visible = ref(false)
  const initial = ref<Record<string, any>>({})

  const openCreate = () => {
    initial.value = {}
    visible.value = true
  }

  const openEdit = (row: RuleRow) => {
    initial.value = {
      name: row.name,
      type: row.type,
      channels: row.channels.includes('/') ? ['飞控数据流', '传感器数据流'] : [row.channels],
      params: `参数摘要：${row.params}`,
      sampleSize: 1000,
      version: row.version,
      autoPublish: row.status === '已发布'
    }
    visible.value = true
  }

  const onSubmit = () => {
    visible.value = false
    ElMessage.success('清洗规则已保存（演示数据，未接后端）')
  }

  const trialRun = () => ElMessage.success('试运行通过：输入 1000 条，拦截 12 条，输出 988 条')

  const publish = (row: RuleRow) => {
    row.status = '已发布'
    ElMessage.success(`「${row.name}」已发布（演示数据，未接后端）`)
  }

  const statusType = (status: string) => (status === '已发布' ? 'success' : 'warning')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>清洗规则</h3>
        <p>
          统一维护缺失值插补、滤波、时间戳同步、冗余去重、文本规范化、异常校正、单位换算等清洗规则；
          规则支持参数配置、样本试运行、版本发布，供采集与治理流水线引用。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="openCreate">
          新增清洗规则
        </ss:HButton>
        <ss:HButton size="small" :icon="VideoPlay" @click="trialRun">试运行</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="openCreate">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><MagicStick /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">7</div>
          <div class="cc-stat-label">内置清洗规则</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12</div>
          <div class="cc-stat-label">自定义规则</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><VideoPlay /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">48</div>
          <div class="cc-stat-label">今日执行</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><Refresh /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">26</div>
          <div class="cc-stat-label">规则版本</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>清洗规则库</h4>
          <span class="cc-card-sub">共 {{ rules.length }} 条</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="rules" border height="100%">
            <ss:HGridColumn prop="name" label="规则名称" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="type" label="清洗类型" width="120" />
            <ss:HGridColumn prop="channels" label="适用通道" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="params" label="参数摘要" min-width="180" show-overflow-tooltip />
            <ss:HGridColumn prop="version" label="版本" width="70" align="center" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="140" fixed="right" align="center">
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
          <h4>内置规则说明</h4>
          <span class="cc-card-sub">满足 7 种清洗规则要求</span>
        </div>
        <div class="cc-list">
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">缺失值插补</div><div class="cc-list-desc">短时线性 / PCHIP，状态量前值保持，长时默认值或无效区间</div></div></div>
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">滤波</div><div class="cc-list-desc">滑动平均、Butterworth 低通，按通道配置截止频率</div></div></div>
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">时间戳同步</div><div class="cc-list-desc">PTP / GPS / 北斗母钟，偏移与漂移补偿，统一 UTC</div></div></div>
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">冗余数据去重</div><div class="cc-list-desc">场次 + 通道 + 时标三键判重，滑动时间窗哈希索引</div></div></div>
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">文本规范化</div><div class="cc-list-desc">全半角、编码、单位写法、时间格式统一</div></div></div>
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">异常值校正</div><div class="cc-list-desc">值域、变化率、关联校验与 IQR / Z 值统计判据</div></div></div>
          <div class="cc-list-item"><div class="cc-list-main"><div class="cc-list-title">单位换算</div><div class="cc-list-desc">量纲缩放与单位统一，换算系数可配置</div></div></div>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="visible"
      title="清洗规则"
      :sections="CLEAN_RULE_DIALOG"
      :initial="initial"
      submit-text="保存规则"
      width="920px"
      @submit="onSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
