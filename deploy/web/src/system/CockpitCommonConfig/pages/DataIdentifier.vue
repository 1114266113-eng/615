<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { CircleCheck, Connection, Plus, PriceTag, Refresh } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { IDENTIFIER_DIALOG } from '../components/schemas'

  interface IdentifierRow {
    name: string
    code: string
    dataType: string
    unit: string
    range: string
    channel: string
    version: string
    status: string
  }

  const identifiers = ref<IdentifierRow[]>([
    { name: '飞控俯仰角', code: 'FLT-PITCH', dataType: '浮点', unit: '°', range: '-90 ~ 90', channel: '飞控数据流', version: 'V1.2', status: '启用' },
    { name: '飞控滚转角', code: 'FLT-ROLL', dataType: '浮点', unit: '°', range: '-180 ~ 180', channel: '飞控数据流', version: 'V1.2', status: '启用' },
    { name: '气压高度', code: 'FLT-ALT', dataType: '整型', unit: 'm', range: '0 ~ 20000', channel: '飞控数据流', version: 'V1.1', status: '启用' },
    { name: '脑电信号', code: 'PHYS-EEG', dataType: '浮点', unit: 'μV', range: '-100 ~ 100', channel: '生理数据', version: 'V1.0', status: '启用' },
    { name: '心率', code: 'PHYS-HR', dataType: '整型', unit: 'bpm', range: '30 ~ 220', channel: '生理数据', version: 'V1.0', status: '启用' },
    { name: '杆量', code: 'BEH-STICK', dataType: '浮点', unit: '-', range: '-1 ~ 1', channel: '飞行员行为数据', version: 'V1.0', status: '启用' },
    { name: '仿真场景编号', code: 'SIM-SCENE', dataType: '字符串', unit: '-', range: '-', channel: '仿真场景数据', version: 'V1.1', status: '启用' },
    { name: '前视视频', code: 'VID-FRONT', dataType: '字符串', unit: '-', range: '-', channel: '音视频原始集', version: 'V1.0', status: '草稿' }
  ])

  const visible = ref(false)
  const initial = ref<Record<string, any>>({})

  const openCreate = () => {
    initial.value = {}
    visible.value = true
  }

  const openEdit = (row: IdentifierRow) => {
    initial.value = {
      name: row.name,
      code: row.code,
      dataType: row.dataType,
      unit: row.unit,
      range: row.range,
      channel: row.channel,
      domain: '航电飞控',
      version: row.version,
      status: row.status,
      remark: ''
    }
    visible.value = true
  }

  const onSubmit = () => {
    visible.value = false
    ElMessage.success('数据标识已保存（演示数据，未接后端）')
  }

  const statusType = (status: string) =>
    status === '启用' ? 'success' : status === '停用' ? 'info' : 'warning'
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>数据标识管理</h3>
        <p>
          统一维护参数标识的名称、编码、数据类型、量程与单位，作为采集、解析、治理、检索共用的元数据基线；
          标识变更生成新版本，历史数据按当时版本解释。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="openCreate">
          新增标识
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="openCreate">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><PriceTag /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">128</div>
          <div class="cc-stat-label">标识总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">112</div>
          <div class="cc-stat-label">已启用</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><Plus /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">本月新增</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><Connection /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">96</div>
          <div class="cc-stat-label">被接口引用</div>
        </div>
      </div>
    </div>

    <div class="cc-card" style="flex: 1; min-height: 260px">
      <div class="cc-card-head">
        <h4>标识清单</h4>
        <span class="cc-card-sub">共 {{ identifiers.length }} 个</span>
      </div>
      <div class="cc-table">
        <ss:HGridPanel :data="identifiers" border height="100%">
          <ss:HGridColumn prop="name" label="标识名称" min-width="130" show-overflow-tooltip />
          <ss:HGridColumn prop="code" label="标识编码" width="130" />
          <ss:HGridColumn prop="dataType" label="数据类型" width="90" align="center" />
          <ss:HGridColumn prop="unit" label="单位" width="70" align="center" />
          <ss:HGridColumn prop="range" label="数据范围" width="120" />
          <ss:HGridColumn prop="channel" label="关联通道" min-width="130" show-overflow-tooltip />
          <ss:HGridColumn prop="version" label="版本" width="70" align="center" />
          <ss:HGridColumn prop="status" label="状态" width="80" align="center">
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

    <div class="cc-tip">
      <b>说明：</b>
      标识编码全局唯一；修改名称不影响编码；标识被采集、解析、治理、检索共同引用，修改后新数据按新版本处理，历史数据不回溯。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="visible"
      title="数据标识"
      :sections="IDENTIFIER_DIALOG"
      :initial="initial"
      submit-text="保存标识"
      @submit="onSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
