<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Coin, Connection, DataBoard, DataLine, Plus, Refresh, SetUp } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { MERGE_TASK_DIALOG, STORAGE_TIER_DIALOG } from '../components/schemas'

  interface MergeRow {
    scene: string
    keys: string
    channels: number
    rate: string
    rows: number
    status: string
  }

  const tasks = ref<MergeRow[]>([
    { scene: 'SC-2026-1118-03', keys: '场次 + 通道 + 时标', channels: 6, rate: '50 Hz', rows: 184200, status: '已完成' },
    { scene: 'SC-2026-1118-02', keys: '场次 + 通道 + 时标', channels: 4, rate: '50 Hz', rows: 126800, status: '已完成' },
    { scene: 'SC-2026-1117-01', keys: '场次 + 通道 + 时标', channels: 5, rate: '100 Hz', rows: 252400, status: '已完成' },
    { scene: 'SC-2026-1117-02', keys: '场次 + 通道 + 时标', channels: 6, rate: '50 Hz', rows: 168600, status: '合并中' },
    { scene: 'SC-2026-1116-01', keys: '场次 + 通道 + 时标', channels: 3, rate: '25 Hz', rows: 86400, status: '已完成' }
  ])

  const stores = [
    { name: '时序数据库', content: '时序参数 / 生理波形', usage: 72, desc: '按时间条件查询，热数据本地高速盘' },
    { name: '对象存储', content: '音视频 / 文档 / 场景包', usage: 58, desc: '大文件，按场次前缀组织' },
    { name: '关系数据库', content: '结构化主数据 / 元数据', usage: 41, desc: '统一访问接口，屏蔽引擎差异' },
    { name: '向量数据库', content: '知识向量 / 问答索引', usage: 36, desc: '支撑语义检索与问答' }
  ]

  const tiers = [
    { name: '热数据', desc: '近期使用的场次，本地高速盘读写', value: '18.6 TB' },
    { name: '温数据', desc: '保留索引，查询时按需回读', value: '42.4 TB' },
    { name: '冷数据', desc: '压缩归档，取用需提交申请', value: '86.2 TB' }
  ]

  const mergeVisible = ref(false)
  const tierVisible = ref(false)

  const onMergeSubmit = () => {
    mergeVisible.value = false
    ElMessage.success('关联合并任务已创建（演示数据，未接后端）')
  }

  const onTierSubmit = () => {
    tierVisible.value = false
    ElMessage.success('分层迁移已提交（演示数据，未接后端）')
  }

  const preview = (row: MergeRow) =>
    ElMessage.info(`「${row.scene}」宽表预览：${row.rows.toLocaleString()} 行 × ${row.channels} 列，基准 ${row.rate}`)

  const statusType = (status: string) => (status === '已完成' ? 'success' : 'warning')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多维数据关联与合并</h3>
        <p>
          以场次编号、通道标识与统一时标三键关联，按基准频率把多路数据合并为宽表；
          时序、对象、关系与向量数据按形态归集到对应引擎，统一以场次编码组织。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="mergeVisible = true">
          新建关联合并
        </ss:HButton>
        <ss:HButton size="small" :icon="SetUp" @click="tierVisible = true">分层迁移</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="mergeVisible = true">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Connection /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">46</div>
          <div class="cc-stat-label">关联场次</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12</div>
          <div class="cc-stat-label">合并宽表</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><Coin /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">4</div>
          <div class="cc-stat-label">存储引擎</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><ss:HIcon><DataBoard /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">68%</div>
          <div class="cc-stat-label">存储池水位</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>关联合并任务</h4>
          <span class="cc-card-sub">三键关联 + 四级合并</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="tasks" border height="100%">
            <ss:HGridColumn prop="scene" label="场次" width="150" />
            <ss:HGridColumn prop="keys" label="关联键" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="channels" label="通道数" width="80" align="right" />
            <ss:HGridColumn prop="rate" label="基准频率" width="90" align="right" />
            <ss:HGridColumn prop="rows" label="宽表行数" width="110" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="preview(row)">预览</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>统一归集与存储</h4>
          <span class="cc-card-sub">按数据形态分配引擎</span>
        </div>
        <div class="cc-list">
          <div v-for="store in stores" :key="store.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ store.name }} · {{ store.usage }}%</div>
              <div class="cc-list-desc">{{ store.content }} · {{ store.desc }}</div>
              <el-progress
                :percentage="store.usage"
                :stroke-width="6"
                :show-text="false"
                style="margin-top: 6px"
              />
            </div>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>冷热分层</h4>
          <ss:HButton size="small" type="primary" @click="tierVisible = true">迁移</ss:HButton>
        </div>
        <div class="cc-list">
          <div v-for="tier in tiers" :key="tier.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ tier.name }}</div>
              <div class="cc-list-desc">{{ tier.desc }}</div>
            </div>
            <span class="cc-card-sub">{{ tier.value }}</span>
          </div>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="mergeVisible"
      title="新建关联合并"
      :sections="MERGE_TASK_DIALOG"
      submit-text="创建合并任务"
      width="920px"
      @submit="onMergeSubmit"
    />
    <FormDialog
      v-model="tierVisible"
      title="数据分层迁移"
      :sections="STORAGE_TIER_DIALOG"
      submit-text="提交迁移"
      @submit="onTierSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
