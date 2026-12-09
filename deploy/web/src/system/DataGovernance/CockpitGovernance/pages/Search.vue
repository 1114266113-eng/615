<script setup lang="ts">
  import { reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Coin, DataLine, Download, Files, RefreshLeft, Search, SetUp } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { SEARCH_EXPORT_DIALOG, SEARCH_NUMERIC_DIALOG } from '../components/schemas'

  interface SearchRow {
    scene: string
    channel: string
    period: string
    rows: number
    size: string
  }

  const filter = reactive({
    domain: '',
    dateRange: [],
    period: [],
    person: '',
    device: '',
    task: '',
    subject: '',
    round: '',
    channel: '',
    dataType: '',
    frequency: '',
    unit: ''
  })

  const results = ref<SearchRow[]>([
    { scene: 'SC-2026-1118-03', channel: '飞控数据流', period: '09:20 - 10:40', rows: 18420, size: '1.2 GB' },
    { scene: 'SC-2026-1118-03', channel: '生理数据', period: '09:20 - 10:40', rows: 62800, size: '2.4 GB' },
    { scene: 'SC-2026-1118-02', channel: '传感器数据流', period: '08:00 - 09:10', rows: 9640, size: '0.8 GB' },
    { scene: 'SC-2026-1117-01', channel: '生理数据', period: '14:30 - 15:40', rows: 48200, size: '1.9 GB' },
    { scene: 'SC-2026-1116-01', channel: '武器总线数据', period: '10:00 - 11:20', rows: 4120, size: '0.4 GB' }
  ])

  const numericVisible = ref(false)
  const exportVisible = ref(false)
  const exportInitial = ref<Record<string, any>>({})

  const onNumericSubmit = () => {
    numericVisible.value = false
    ElMessage.success('数值条件已加入筛选（演示数据，未接后端）')
  }

  const openExport = () => {
    exportInitial.value = {
      name: '过载超限-空战对抗-20261118',
      format: 'JSONL',
      scenes: 'SC-2026-1118-03 等 5 个场次',
      rows: '143,180 条',
      background: true,
      recordCondition: true
    }
    exportVisible.value = true
  }

  const onExportSubmit = () => {
    exportVisible.value = false
    ElMessage.success('检索结果已保存为数据集（演示数据，未接后端）')
  }

  const query = () => ElMessage.success('已按条件检索（演示数据，未接后端）')

  const reset = () => {
    Object.keys(filter).forEach((key) => {
      ;(filter as any)[key] = Array.isArray((filter as any)[key]) ? [] : ''
    })
  }
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多维检索与高级筛选</h3>
        <p>
          支持数据标识类（业务领域、实验日期、时段、人员、设备、任务、科目、轮次、条件）与接口元数据类
          （通道、类型、范围、采样率、单位）单条件或组合检索，并可叠加数值条件。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="SetUp" @click="numericVisible = true">
          数值条件
        </ss:HButton>
        <ss:HButton size="small" type="success" :icon="Download" @click="openExport">
          保存为数据集
        </ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Files /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">46</div>
          <div class="cc-stat-label">可检索场次</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><Search /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">16</div>
          <div class="cc-stat-label">检索字段</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">128</div>
          <div class="cc-stat-label">今日检索次数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><Coin /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12.6 GB</div>
          <div class="cc-stat-label">命中数据量</div>
        </div>
      </div>
    </div>

    <div class="cc-card gov-filter">
      <el-form :model="filter" label-width="82px" label-position="left" size="small">
        <div class="gov-filter-grid">
          <el-form-item label="业务领域">
            <el-input v-model="filter.domain" placeholder="如：座舱人机工效" clearable />
          </el-form-item>
          <el-form-item label="实验日期">
            <el-date-picker
              v-model="filter.dateRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="实验时段">
            <el-time-picker
              v-model="filter.period"
              is-range
              value-format="HH:mm"
              format="HH:mm"
              range-separator="至"
              start-placeholder="开始"
              end-placeholder="结束"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="人员信息">
            <el-input v-model="filter.person" placeholder="如：张伟" clearable />
          </el-form-item>
          <el-form-item label="设备信息">
            <el-input v-model="filter.device" placeholder="如：飞行模拟座舱 2 号" clearable />
          </el-form-item>
          <el-form-item label="实验任务">
            <el-input v-model="filter.task" placeholder="如：目标识别" clearable />
          </el-form-item>
          <el-form-item label="实验科目">
            <el-input v-model="filter.subject" placeholder="如：空战对抗" clearable />
          </el-form-item>
          <el-form-item label="实验轮次">
            <el-input v-model="filter.round" placeholder="如：3" clearable />
          </el-form-item>
          <el-form-item label="通道名称">
            <el-input v-model="filter.channel" placeholder="如：飞控数据流" clearable />
          </el-form-item>
          <el-form-item label="数据类型">
            <el-input v-model="filter.dataType" placeholder="如：浮点" clearable />
          </el-form-item>
          <el-form-item label="采样频率">
            <el-input v-model="filter.frequency" placeholder="如：50 Hz" clearable />
          </el-form-item>
          <el-form-item label="物理单位">
            <el-input v-model="filter.unit" placeholder="如：°" clearable />
          </el-form-item>
        </div>
        <div class="gov-filter-actions">
          <ss:HButton size="small" type="primary" :icon="Search" @click="query">检索</ss:HButton>
          <ss:HButton size="small" :icon="RefreshLeft" @click="reset">重置</ss:HButton>
        </div>
      </el-form>
    </div>

    <div class="cc-card" style="flex: 1; min-height: 240px">
      <div class="cc-card-head">
        <h4>检索结果</h4>
        <span class="cc-card-sub">共 {{ results.length }} 条</span>
      </div>
      <div class="cc-table">
        <ss:HGridPanel :data="results" border height="100%">
          <ss:HGridColumn prop="scene" label="场次" width="150" />
          <ss:HGridColumn prop="channel" label="通道" min-width="150" show-overflow-tooltip />
          <ss:HGridColumn prop="period" label="时段" width="150" />
          <ss:HGridColumn prop="rows" label="命中条数" width="110" align="right" />
          <ss:HGridColumn prop="size" label="数据量" width="100" align="right" />
          <ss:HGridColumn label="操作" width="160" fixed="right" align="center">
            <template #default>
              <ss:HButton size="small" @click="query">波形</ss:HButton>
              <ss:HButton size="small" type="primary" style="margin-left: 5px" @click="openExport">
                导出
              </ss:HButton>
            </template>
          </ss:HGridColumn>
        </ss:HGridPanel>
      </div>
    </div>

    <FormDialog
      v-model="numericVisible"
      title="数值筛选条件"
      :sections="SEARCH_NUMERIC_DIALOG"
      submit-text="加入条件"
      @submit="onNumericSubmit"
    />
    <FormDialog
      v-model="exportVisible"
      title="保存为数据集"
      :sections="SEARCH_EXPORT_DIALOG"
      :initial="exportInitial"
      submit-text="保存并导出"
      @submit="onExportSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
<style scoped>
  .gov-filter {
    flex-shrink: 0;
  }

  .gov-filter-grid {
    display: grid;
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 0 16px;
  }

  .gov-filter-actions {
    display: flex;
    justify-content: center;
    gap: 10px;
    padding-top: 2px;
  }

  @media only screen and (width <= 1400px) {
    .gov-filter-grid {
      grid-template-columns: repeat(2, minmax(0, 1fr));
    }
  }
</style>
