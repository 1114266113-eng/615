<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    CircleCheck,
    Document,
    Files,
    Refresh,
    Tickets,
    Upload
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { DOC_DETAIL_DIALOG, DOC_DIALOG } from '../components/schemas'

  interface DocFile {
    name: string
    format: string
    pages: number
    size: string
    mode: string
    accuracy: string
    status: string
  }

  const documents = ref<DocFile[]>([
    { name: '飞行手册_第3册.pdf', format: 'PDF', pages: 486, size: '68 MB', mode: '文本抽取', accuracy: '-', status: '已解析' },
    { name: '航电系统操作手册.docx', format: 'DOCX', pages: 212, size: '24 MB', mode: '文本抽取', accuracy: '-', status: '已解析' },
    { name: '纸质检查单扫描件_20261115.pdf', format: '扫描件', pages: 36, size: '92 MB', mode: 'OCR', accuracy: '96.8%', status: '已解析' },
    { name: '发动机维护手册_扫描版.pdf', format: '扫描件', pages: 520, size: '1.2 GB', mode: 'OCR', accuracy: '95.4%', status: '处理中' },
    { name: '座舱告警说明.pdf', format: 'PDF', pages: 88, size: '12 MB', mode: '文本抽取', accuracy: '-', status: '已解析' },
    { name: '训练大纲_2026.docx', format: 'DOCX', pages: 64, size: '8 MB', mode: '文本抽取', accuracy: '-', status: '已解析' },
    { name: '武器操作检查单_扫描件.pdf', format: '扫描件', pages: 24, size: '76 MB', mode: 'OCR', accuracy: '97.2%', status: '已解析' }
  ])

  const ocrPreview =
    '第 4.3 节  座舱告警处置\n\n' +
    '当出现“液压系统低压”告警时，飞行员应在 3 秒内确认告警灯状态，\n' +
    '并将油门收至慢车，按检查单执行应急处置：\n' +
    '  1. 确认液压压力表读数低于 180 kgf/cm²；\n' +
    '  2. 断开自动驾驶，改为手动操纵；\n' +
    '  3. 报告指挥员并返场。'

  const ocrMeta = [
    { label: '文档', value: '纸质检查单扫描件_20261115.pdf' },
    { label: '页码', value: '12 / 36' },
    { label: '识别置信度', value: '96.8%' },
    { label: '处理耗时', value: '2.4 s / 页' },
    { label: '识别引擎', value: 'OCR 引擎（中文 + 表格）' }
  ]

  const statusType = (status: string) =>
    status === '已解析' ? 'success' : status === '处理中' ? 'warning' : 'info'

  const uploadVisible = ref(false)
  const detailVisible = ref(false)
  const docInitial = ref<Record<string, any>>({})

  const openDoc = (row: DocFile) => {
    docInitial.value = {
      name: row.name,
      format: row.format,
      pages: row.pages,
      size: row.size,
      mode: row.mode,
      accuracy: row.accuracy,
      status: row.status,
      ocrText:
        row.mode === 'OCR'
          ? '第 4.3 节  座舱告警处置\n\n当出现“液压系统低压”告警时，飞行员应在 3 秒内确认告警灯状态，并将油门收至慢车，按检查单执行应急处置。'
          : '电子版文档，已直接抽取文本并建立全文索引。'
    }
    detailVisible.value = true
  }

  const onUploadSubmit = () => {
    uploadVisible.value = false
    ElMessage.success('文档已上传，解析任务已创建（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>文档解析与 OCR</h3>
        <p>
          解析 PDF、DOCX 等航空手册与书籍，电子版直接抽取文本；纸质扫描件通过 OCR 识别为可检索文本，
          结果写入领域知识库。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Upload" @click="uploadVisible = true">
          上传文档
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Files /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">342</div>
          <div class="cc-stat-label">文档总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">310</div>
          <div class="cc-stat-label">解析完成</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><Document /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">OCR 任务</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><Tickets /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">96.8%</div>
          <div class="cc-stat-label">平均识别率</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>文档列表</h4>
          <span class="cc-card-sub">共 {{ documents.length }} 份</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="documents" border height="100%">
            <ss:HGridColumn prop="name" label="文档名称" min-width="240" show-overflow-tooltip />
            <ss:HGridColumn prop="format" label="格式" width="90" align="center" />
            <ss:HGridColumn prop="pages" label="页数" width="80" align="right" />
            <ss:HGridColumn prop="size" label="大小" width="90" align="right" />
            <ss:HGridColumn prop="mode" label="解析方式" width="100" align="center" />
            <ss:HGridColumn prop="accuracy" label="识别率" width="90" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="openDoc(row)">查看</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>OCR 识别结果预览</h4>
          <span class="cc-card-sub">第 12 页</span>
        </div>
        <div class="cc-code">{{ ocrPreview }}</div>
        <div style="margin-top: 12px">
          <div v-for="item in ocrMeta" :key="item.label" class="cc-kv">
            <span class="cc-kv-label">{{ item.label }}</span>
            <span class="cc-kv-value">{{ item.value }}</span>
          </div>
        </div>
        <div class="cc-inline-tags" style="margin-top: 12px">
          <ss:HTag size="small" type="success">可检索</ss:HTag>
          <ss:HTag size="small" type="primary">已入知识库</ss:HTag>
          <ss:HTag size="small" type="info">中文 + 表格</ss:HTag>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>处理流程：</b>
      文件入库 → 版式分析（区分电子版 / 扫描件）→ 电子版直接抽取文本，扫描件逐页 OCR → 分段清洗 → 入领域知识库；
      识别率低于 90% 的页面自动标记，支持人工校对后重新入库。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="uploadVisible"
      title="上传文档"
      :sections="DOC_DIALOG"
      submit-text="上传并解析"
      @submit="onUploadSubmit"
    />
    <FormDialog
      v-model="detailVisible"
      title="文档详情"
      :sections="DOC_DETAIL_DIALOG"
      :initial="docInitial"
      readonly
    />
  </div>
</template>

<style scoped src="../common.css"></style>
