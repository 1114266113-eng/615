<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    CircleCheck,
    DataLine,
    Document,
    Plus,
    Refresh,
    Upload,
    Warning
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import ParseTemplateDialog from '../components/ParseTemplateDialog.vue'
  import { TEMPLATE_IMPORT_DIALOG } from '../components/schemas'

  interface ParseTemplate {
    name: string
    format: string
    target: string
    fields: number
    status: string
    updateTime: string
  }

  const templates = ref<ParseTemplate[]>([
    { name: '飞控遥测帧-52B', format: '二进制', target: '飞控数据流', fields: 17, status: '启用', updateTime: '2026-11-12 09:40' },
    { name: '生理信号帧-96B', format: '二进制', target: '生理数据', fields: 24, status: '启用', updateTime: '2026-11-10 16:22' },
    { name: 'ACMI 空战回放', format: 'ACMI', target: '仿真场景', fields: 32, status: '启用', updateTime: '2026-11-08 11:05' },
    { name: '仿真场景 JSON', format: 'JSON', target: '仿真场景', fields: 18, status: '启用', updateTime: '2026-11-06 14:18' },
    { name: '飞行员行为 CSV', format: 'CSV', target: '行为数据', fields: 9, status: '启用', updateTime: '2026-10-29 10:12' },
    { name: '座舱总线 txt', format: 'txt', target: '航电总线', fields: 8, status: '启用', updateTime: '2026-11-14 08:36' },
    { name: '设备清单 Excel', format: 'Excel', target: '设备台账', fields: 12, status: '停用', updateTime: '2026-10-21 15:50' },
    { name: '电子对抗二进制帧', format: '二进制', target: '电子对抗数据', fields: 14, status: '草稿', updateTime: '2026-11-17 17:02' }
  ])

  const mappings = [
    { field: '同步字', offset: '0', length: '2', type: 'uint16', scale: '1', unit: '-', target: 'frame_sync' },
    { field: '帧长', offset: '2', length: '2', type: 'uint16', scale: '1', unit: 'B', target: 'frame_len' },
    { field: '帧计数', offset: '4', length: '4', type: 'uint32', scale: '1', unit: '-', target: 'frame_seq' },
    { field: '时标', offset: '8', length: '8', type: 'uint64', scale: '1', unit: 'μs', target: 'ts' },
    { field: '俯仰角', offset: '16', length: '2', type: 'int16', scale: '0.01', unit: '°', target: 'pitch' },
    { field: '滚转角', offset: '18', length: '2', type: 'int16', scale: '0.01', unit: '°', target: 'roll' },
    { field: '航向角', offset: '20', length: '2', type: 'uint16', scale: '0.01', unit: '°', target: 'yaw' },
    { field: '气压高度', offset: '22', length: '2', type: 'int16', scale: '0.25', unit: 'm', target: 'altitude' }
  ]

  const sampleHex =
    'EB 90 00 34 00 00 30 39 00 00 01 91 3C 5D 8E 44\n1F 40 00 FA 00 48 00 00 00 00 00 00 00 00 00 00\n...'

  const parsedResult = [
    { key: '帧计数', value: '12345' },
    { key: '时标', value: '2026-11-18 10:24:31.032' },
    { key: '俯仰角', value: '2.31 °' },
    { key: '滚转角', value: '-0.84 °' },
    { key: '航向角', value: '176.2 °' },
    { key: '气压高度', value: '8,120 m' }
  ]

  const statusType = (status: string) =>
    status === '启用' ? 'success' : status === '停用' ? 'info' : 'warning'

  const parseVisible = ref(false)
  const importVisible = ref(false)

  const onTemplateSubmit = () => {
    importVisible.value = false
    ElMessage.success('解析模板已导入（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>报文解析</h3>
        <p>
          维护 CSV、Excel、JSON、ACMI、txt 及自定义二进制报文的解析模板；通过字段偏移、数据类型与换算系数，
          把原始报文转换为可入库的结构化数据。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="parseVisible = true">
          新建解析模板
        </ss:HButton>
        <ss:HButton size="small" :icon="Upload" @click="importVisible = true">导入模板</ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Document /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">9</div>
          <div class="cc-stat-label">解析模板</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">6</div>
          <div class="cc-stat-label">支持格式</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><DataLine /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">326,880</div>
          <div class="cc-stat-label">今日解析报文</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">
          <ss:HIcon><Warning /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">23</div>
          <div class="cc-stat-label">解析失败</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>解析模板</h4>
          <span class="cc-card-sub">共 {{ templates.length }} 个</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="templates" border height="100%">
            <ss:HGridColumn prop="name" label="模板名称" min-width="170" show-overflow-tooltip />
            <ss:HGridColumn prop="format" label="格式" width="90" />
            <ss:HGridColumn prop="target" label="适用数据" min-width="130" show-overflow-tooltip />
            <ss:HGridColumn prop="fields" label="字段数" width="80" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="updateTime" label="更新时间" width="150" />
            <ss:HGridColumn label="操作" width="80" fixed="right" align="center">
              <template #default>
                <ss:HButton size="small" @click="parseVisible = true">编辑</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>字段映射 · 飞控遥测帧-52B</h4>
          <span class="cc-card-sub">小端字节序</span>
        </div>
        <div style="height: 236px">
          <ss:HGridPanel :data="mappings" border height="100%">
            <ss:HGridColumn prop="field" label="字段" width="90" show-overflow-tooltip />
            <ss:HGridColumn prop="offset" label="偏移" width="60" align="right" />
            <ss:HGridColumn prop="length" label="长度" width="60" align="right" />
            <ss:HGridColumn prop="type" label="类型" width="80" />
            <ss:HGridColumn prop="scale" label="系数" width="60" align="right" />
            <ss:HGridColumn prop="unit" label="单位" width="60" align="center" />
            <ss:HGridColumn prop="target" label="目标字段" min-width="100" show-overflow-tooltip />
          </ss:HGridPanel>
        </div>
        <div class="cc-card-head" style="margin-top: 12px">
          <h4>报文样例</h4>
          <span class="cc-card-sub">十六进制</span>
        </div>
        <div class="cc-code">{{ sampleHex }}</div>
        <div class="cc-card-head" style="margin-top: 12px">
          <h4>解析结果</h4>
          <span class="cc-card-sub">换算后物理量</span>
        </div>
        <div class="cc-inline-tags">
          <ss:HTag v-for="item in parsedResult" :key="item.key" size="small" type="primary">
            {{ item.key }}={{ item.value }}
          </ss:HTag>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>解析流程：</b>
      定界（同步字 + 帧长）→ 校验（CRC16）→ 拆字段（偏移 + 类型）→ 换算（系数 + 偏置）→ 入库；
      校验失败的报文进入失败队列，可在「异常预警与断点续采」中查看。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <ParseTemplateDialog v-model="parseVisible" />
    <FormDialog
      v-model="importVisible"
      title="导入解析模板"
      :sections="TEMPLATE_IMPORT_DIALOG"
      submit-text="开始导入"
      @submit="onTemplateSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
