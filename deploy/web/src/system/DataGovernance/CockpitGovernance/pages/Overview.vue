<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { CircleCheck, DataLine, Files, Plus, Refresh, Warning } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { GOV_START_DIALOG } from '../components/schemas'

  interface GovDataset {
    name: string
    scene: string
    size: string
    check: string
    stage: string
    status: string
  }

  const datasets = ref<GovDataset[]>([
    { name: '座舱原始数据包', scene: 'SC-2026-1118-03', size: '42.6 GB', check: '结构类 2 项', stage: '接入与体检', status: '待治理' },
    { name: '飞行参数原始集', scene: 'SC-2026-1118-02', size: '8.2 GB', check: '时序类 3 项', stage: '清洗与规整', status: '治理中' },
    { name: '生理信号原始集', scene: 'SC-2026-1117-01', size: '3.4 GB', check: '内容类 1 项', stage: '清洗与规整', status: '治理中' },
    { name: '音视频原始集', scene: 'SC-2026-1118-03', size: '126 GB', check: '通过', stage: '转换与关联', status: '治理中' },
    { name: '空战对抗宽表', scene: 'SC-2026-1117-02', size: '18.9 GB', check: '通过', stage: '归集与版本', status: '已完成' },
    { name: '领域知识文本集', scene: '-', size: '860 MB', check: '通过', stage: '发布与交付', status: '已完成' }
  ])

  const stages = [
    { name: '接入与体检', count: 12, desc: '结构 / 时序 / 内容体检' },
    { name: '清洗与规整', count: 8, desc: '去重 / 校正 / 补缺 / 对齐' },
    { name: '转换与关联', count: 6, desc: '格式 / 单位 / 坐标 / 合并' },
    { name: '归集与版本', count: 4, desc: '统一归集 / 快照版本' },
    { name: '发布与交付', count: 3, desc: '检索 / 导出 / 资产发布' }
  ]

  const checks = [
    { name: '结构类问题', count: 2, desc: '字段缺失、模式不一致、编码异常', level: 'warning' },
    { name: '时序类问题', count: 3, desc: '时标未对齐、采样率不一致、时间缺口', level: 'danger' },
    { name: '内容类问题', count: 1, desc: '重复记录、越界值、长时缺失', level: 'warning' }
  ]

  const recentTasks = [
    { name: '飞行参数原始集 · 标准清洗流水线 V3', time: '10:21:08', state: '执行中' },
    { name: '生理信号原始集 · 生理专用流水线 V2', time: '10:18:44', state: '执行中' },
    { name: '空战对抗宽表 · 宽表流水线 V2', time: '09:52:08', state: '已完成' },
    { name: '领域知识文本集 · 文本治理 V1', time: '09:30:12', state: '已完成' }
  ]

  const statusType = (status: string) =>
    status === '已完成' ? 'success' : status === '治理中' ? 'warning' : 'info'

  const startVisible = ref(false)

  const onSubmit = () => {
    startVisible.value = false
    ElMessage.success('治理任务已创建（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>座舱数据治理总览</h3>
        <p>
          以“采集完成”为起点，按接入与体检、清洗与规整、转换与关联、归集与版本、发布与交付五个阶段推进；
          体检结论决定后续治理算子组合，流水线可被多个数据集复用。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="startVisible = true">
          发起治理
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><Files /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12</div>
          <div class="cc-stat-label">待治理数据集</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">3</div>
          <div class="cc-stat-label">治理中</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">今日完成</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red"><ss:HIcon><Warning /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">5</div>
          <div class="cc-stat-label">体检异常项</div>
        </div>
      </div>
    </div>

    <div class="gov-stages">
      <div v-for="(stage, index) in stages" :key="stage.name" class="gov-stage">
        <div class="gov-stage-index">{{ String(index + 1).padStart(2, '0') }}</div>
        <div class="gov-stage-name">{{ stage.name }}</div>
        <div class="gov-stage-desc">{{ stage.desc }}</div>
        <div class="gov-stage-count">{{ stage.count }} 个数据集</div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>数据集治理状态</h4>
          <span class="cc-card-sub">共 {{ datasets.length }} 个</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="datasets" border height="100%">
            <ss:HGridColumn prop="name" label="数据集" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="scene" label="关联场次" width="140" />
            <ss:HGridColumn prop="size" label="数据量" width="100" align="right" />
            <ss:HGridColumn prop="check" label="体检结论" width="120" />
            <ss:HGridColumn prop="stage" label="当前阶段" width="130" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="90" fixed="right" align="center">
              <template #default>
                <ss:HButton size="small" type="primary" @click="startVisible = true">治理</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>质量体检结果</h4>
          <span class="cc-card-sub">按问题类型分流</span>
        </div>
        <div class="cc-list">
          <div v-for="item in checks" :key="item.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ item.name }} · {{ item.count }} 项</div>
              <div class="cc-list-desc">{{ item.desc }}</div>
            </div>
            <ss:HTag size="small" :type="item.level">{{ item.count }}</ss:HTag>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>最近治理任务</h4>
          <span class="cc-card-sub">今日</span>
        </div>
        <div class="cc-list">
          <div v-for="task in recentTasks" :key="task.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ task.time }}</div>
              <div class="cc-list-desc">{{ task.name }}</div>
            </div>
            <ss:HTag size="small" :type="task.state === '已完成' ? 'success' : 'warning'">
              {{ task.state }}
            </ss:HTag>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>治理约束：</b>
      规则变更必须留痕；归集后的数据集以不可变快照打版本；未登记血缘的数据集不得发布，血缘需细化到字段级。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="startVisible"
      title="发起治理"
      :sections="GOV_START_DIALOG"
      submit-text="创建治理任务"
      @submit="onSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
<style scoped>
  .gov-stages {
    display: grid;
    flex-shrink: 0;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: 12px;
  }

  .gov-stage {
    position: relative;
    padding: 14px 16px;
    background-color: var(--el-bg-color);
    border: 1px solid var(--default-border);
    border-radius: 6px;
  }

  .gov-stage-index {
    font-family: 'SFMono-Regular', Consolas, Menlo, monospace;
    font-size: 11px;
    color: var(--el-color-primary);
  }

  .gov-stage-name {
    margin-top: 4px;
    font-size: 13px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .gov-stage-desc {
    margin-top: 4px;
    font-size: 11px;
    line-height: 1.5;
    color: var(--art-gray-500);
  }

  .gov-stage-count {
    margin-top: 8px;
    font-size: 12px;
    color: var(--art-gray-700);
  }
</style>
