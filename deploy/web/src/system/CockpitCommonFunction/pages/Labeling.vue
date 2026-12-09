<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { CircleCheck, DataLine, Download, Plus, PriceTag, Refresh, Warning } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { LABEL_EXPORT_DIALOG, LABEL_REVIEW_DIALOG, LABEL_TASK_DIALOG } from '../components/schemas'

  interface BatchRow {
    batch: string
    dataset: string
    channels: number
    labels: number
    annotator: string
    kappa: string
    status: string
  }

  const batches = ref<BatchRow[]>([
    { batch: 'LB-2026-1118-01', dataset: '座舱原始数据包', channels: 3, labels: 1240, annotator: '张伟', kappa: '0.88', status: '待审核' },
    { batch: 'LB-2026-1118-02', dataset: '生理信号原始集', channels: 2, labels: 860, annotator: '李娜', kappa: '0.84', status: '待审核' },
    { batch: 'LB-2026-1117-01', dataset: '空战对抗宽表', channels: 5, labels: 2180, annotator: '王强', kappa: '0.91', status: '已通过' },
    { batch: 'LB-2026-1117-02', dataset: '音视频原始集', channels: 2, labels: 640, annotator: '张伟', kappa: '0.79', status: '已退回' },
    { batch: 'LB-2026-1116-01', dataset: '飞行参数原始集', channels: 4, labels: 1520, annotator: '李娜', kappa: '0.87', status: '已通过' }
  ])

  const tagGroups = [
    { name: '机动动作', tags: ['爬升', '盘旋', '筋斗', '大迎角', '横滚'] },
    { name: '座舱事件', tags: ['目标出现', '告警', '锁定', '发射'] },
    { name: '生理负荷等级', tags: ['低', '中', '高'] },
    { name: '气象环境', tags: ['云', '雨', '能见度'] }
  ]

  const taskVisible = ref(false)
  const reviewVisible = ref(false)
  const exportVisible = ref(false)
  const reviewInitial = ref<Record<string, any>>({})

  const onTaskSubmit = () => {
    taskVisible.value = false
    ElMessage.success('标注任务已创建（演示数据，未接后端）')
  }

  const openReview = (row: BatchRow) => {
    reviewInitial.value = {
      batch: row.batch,
      kappa: row.kappa,
      conflicts: row.status === '已退回' ? 12 : 2,
      annotator: row.annotator,
      conclusion: row.status === '已通过' ? '通过' : row.status === '已退回' ? '退回' : '通过',
      arbitrator: '',
      opinion: ''
    }
    reviewVisible.value = true
  }

  const onReviewSubmit = () => {
    reviewVisible.value = false
    ElMessage.success('审核结论已提交（演示数据，未接后端）')
  }

  const openExport = () => {
    exportVisible.value = true
  }

  const onExportSubmit = () => {
    exportVisible.value = false
    ElMessage.success('标准数据集已导出（演示数据，未接后端）')
  }

  const statusType = (status: string) =>
    status === '已通过' ? 'success' : status === '已退回' ? 'danger' : 'warning'
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多模态时序标定</h3>
        <p>
          对多通道时序数据做区间与事件标注，支持标签树维护、AI 辅助标注、双人盲审与专家仲裁；
          审核通过后导出为训练标准数据集。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="taskVisible = true">
          新建标注任务
        </ss:HButton>
        <ss:HButton size="small" type="success" :icon="Download" @click="openExport">
          导出数据集
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="taskVisible = true">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><PriceTag /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">36</div>
          <div class="cc-stat-label">标签节点</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">标注批次</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><DataLine /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">0.86</div>
          <div class="cc-stat-label">平均 Kappa</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red"><ss:HIcon><Warning /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">2</div>
          <div class="cc-stat-label">待审核批次</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>标注批次</h4>
          <span class="cc-card-sub">共 {{ batches.length }} 个</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="batches" border height="100%">
            <ss:HGridColumn prop="batch" label="批次" width="150" />
            <ss:HGridColumn prop="dataset" label="数据集" min-width="150" show-overflow-tooltip />
            <ss:HGridColumn prop="channels" label="通道数" width="80" align="right" />
            <ss:HGridColumn prop="labels" label="标注条数" width="100" align="right" />
            <ss:HGridColumn prop="annotator" label="标注人" width="90" align="center" />
            <ss:HGridColumn prop="kappa" label="Kappa" width="80" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="90" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="openReview(row)">审核</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>标签树</h4>
          <span class="cc-card-sub">唯一编号 · 停用不影响历史</span>
        </div>
        <div v-for="group in tagGroups" :key="group.name" class="gov-tag-group">
          <div class="gov-tag-title">{{ group.name }}</div>
          <div class="cc-inline-tags">
            <ss:HTag v-for="tag in group.tags" :key="tag" size="small" type="primary">{{ tag }}</ss:HTag>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>AI 辅助标注</h4>
          <span class="cc-card-sub">算法插件化 + 人机协同</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">GT 规则学习</span>
          <span class="cc-kv-value">从历史标注提取波形原型，生成可复用规则</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">多通道复制</span>
          <span class="cc-kv-value">主通道标注一键复制到其余通道</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">质量审核</span>
          <span class="cc-kv-value">格式完整性、跨标注人一致性、冲突检测、抽样复核</span>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="taskVisible"
      title="新建标注任务"
      :sections="LABEL_TASK_DIALOG"
      submit-text="创建任务"
      width="920px"
      @submit="onTaskSubmit"
    />
    <FormDialog
      v-model="reviewVisible"
      title="标注质量审核"
      :sections="LABEL_REVIEW_DIALOG"
      :initial="reviewInitial"
      submit-text="提交审核"
      @submit="onReviewSubmit"
    />
    <FormDialog
      v-model="exportVisible"
      title="导出标准数据集"
      :sections="LABEL_EXPORT_DIALOG"
      submit-text="导出"
      @submit="onExportSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
<style scoped>
  .gov-tag-group {
    margin-bottom: 10px;
  }

  .gov-tag-title {
    margin-bottom: 6px;
    font-size: 12px;
    font-weight: 600;
    color: var(--art-gray-700);
  }
</style>
