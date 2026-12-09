<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { ChatDotRound, CircleCheck, Files, Plus, Refresh, Warning } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { QA_EDIT_DIALOG, QA_TASK_DIALOG } from '../components/schemas'

  interface DocRow {
    file: string
    split: string
    limit: number
    generated: number
    status: string
  }

  const docs = ref<DocRow[]>([
    { file: '飞行手册_第3册.pdf', split: '语义段落', limit: 200, generated: 186, status: '已完成' },
    { file: '航电系统操作手册.docx', split: '语义段落', limit: 200, generated: 174, status: '已完成' },
    { file: '座舱告警说明.pdf', split: '按字数 800', limit: 120, generated: 96, status: '审校中' },
    { file: '武器操作检查单_扫描件.pdf', split: '语义段落', limit: 80, generated: 64, status: '审校中' },
    { file: '训练大纲_2026.docx', split: '按 token 512', limit: 100, generated: 88, status: '已完成' }
  ])

  interface QaRow {
    question: string
    answer: string
    source: string
    duplicate: string
  }

  const qaList = ref<QaRow[]>([
    {
      question: '出现“液压系统低压”告警时应如何处置？',
      answer: '3 秒内确认告警灯状态，将油门收至慢车，断开自动驾驶，按检查单执行应急处置并报告指挥员。',
      source: '飞行手册_第3册.pdf · 4.3 节 · 第 12 页',
      duplicate: '0.08'
    },
    {
      question: '座舱失压后氧气面罩应如何佩戴？',
      answer: '立即下拉氧气面罩罩住口鼻，确认供氧指示正常，保持正压呼吸并下降至安全高度。',
      source: '航电系统操作手册.docx · 5.1 节 · 第 28 页',
      duplicate: '0.12'
    },
    {
      question: '电子对抗开启后应关注哪些座舱指示？',
      answer: '关注告警灯、雷达告警接收机指示与干扰吊舱状态，出现锁定告警时按规避程序机动。',
      source: '座舱告警说明.pdf · 2.4 节 · 第 9 页',
      duplicate: '0.05'
    }
  ])

  const taskVisible = ref(false)
  const editVisible = ref(false)
  const editInitial = ref<Record<string, any>>({})

  const onTaskSubmit = () => {
    taskVisible.value = false
    ElMessage.success('问答对抽取任务已创建（演示数据，未接后端）')
  }

  const openEdit = (row: QaRow) => {
    editInitial.value = {
      question: row.question,
      answer: row.answer,
      tags: '告警处置',
      status: '待审',
      source: row.source,
      duplicate: row.duplicate
    }
    editVisible.value = true
  }

  const onEditSubmit = () => {
    editVisible.value = false
    ElMessage.success('问答对已保存（演示数据，未接后端）')
  }

  const statusType = (status: string) => (status === '已完成' ? 'success' : 'warning')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>问答对智能抽取</h3>
        <p>
          文本经分段、抽取、生成、审校、索引五个环节形成结构化问答对，保留原文出处；
          支持语义段落 / 字数 / token 三种分段方式与单文件抽取上限。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="taskVisible = true">
          新建抽取任务
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="taskVisible = true">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><ss:HIcon><Files /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">342</div>
          <div class="cc-stat-label">知识文档</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><ss:HIcon><CircleCheck /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">280</div>
          <div class="cc-stat-label">已抽取</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><ss:HIcon><ChatDotRound /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12,460</div>
          <div class="cc-stat-label">问答对</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red"><ss:HIcon><Warning /></ss:HIcon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">126</div>
          <div class="cc-stat-label">待审校</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>抽取批次</h4>
          <span class="cc-card-sub">按文档管理</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="docs" border height="100%">
            <ss:HGridColumn prop="file" label="文档" min-width="190" show-overflow-tooltip />
            <ss:HGridColumn prop="split" label="分段方式" width="120" />
            <ss:HGridColumn prop="limit" label="抽取上限" width="100" align="right" />
            <ss:HGridColumn prop="generated" label="已生成" width="90" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default>
                <ss:HButton size="small" @click="taskVisible = true">审校</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>问答对审校</h4>
          <span class="cc-card-sub">保留原文出处与重复度</span>
        </div>
        <div class="cc-list">
          <div v-for="item in qaList" :key="item.question" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ item.question }}</div>
              <div class="cc-list-desc">{{ item.answer }}</div>
              <div class="cc-list-desc" style="margin-top: 4px; color: var(--art-gray-500)">
                {{ item.source }} · 重复度 {{ item.duplicate }}
              </div>
            </div>
            <ss:HButton size="small" @click="openEdit(item)">编辑</ss:HButton>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>抽取流程：</b>
      分段（语义 / 字数 / token）→ 本地大模型抽取 → 生成问答对 → 审校工作台（编辑 / 合并 / 删除）→ 建立原文索引。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="taskVisible"
      title="新建问答对抽取任务"
      :sections="QA_TASK_DIALOG"
      submit-text="开始抽取"
      @submit="onTaskSubmit"
    />
    <FormDialog
      v-model="editVisible"
      title="编辑问答对"
      :sections="QA_EDIT_DIALOG"
      :initial="editInitial"
      submit-text="保存"
      width="820px"
      @submit="onEditSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
