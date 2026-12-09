<script setup lang="ts">
  import { ref } from 'vue'

  interface InterfaceItem {
    channel: string
    name: string
    sampleRate: string
    range: string
    unit: string
    enabled: boolean
  }

  const interfaces = ref<InterfaceItem[]>([
    { channel: 'CH-001', name: '迎角传感器', sampleRate: '200 Hz', range: '-30 ~ 30', unit: '°', enabled: true },
    { channel: 'CH-002', name: '过载传感器', sampleRate: '500 Hz', range: '-5 ~ 10', unit: 'g', enabled: true },
    { channel: 'CH-003', name: '空速管', sampleRate: '100 Hz', range: '0 ~ 600', unit: 'km/h', enabled: true },
    { channel: 'CH-004', name: '液压压力', sampleRate: '50 Hz', range: '0 ~ 350', unit: 'kgf/cm²', enabled: true },
    { channel: 'CH-005', name: '燃油流量', sampleRate: '10 Hz', range: '0 ~ 5000', unit: 'L/h', enabled: false }
  ])
</script>

<template>
  <el-card shadow="never" class="if-card">
    <template #header><span class="if-title">数据接口定义</span></template>
    <el-table :data="interfaces" border stripe size="small" style="width: 100%">
      <el-table-column prop="channel" label="通道" width="100" />
      <el-table-column prop="name" label="参数名称" min-width="160" />
      <el-table-column prop="sampleRate" label="采样率" width="110" align="center" />
      <el-table-column prop="range" label="量程" width="130" align="center" />
      <el-table-column prop="unit" label="单位" width="90" align="center" />
      <el-table-column label="启用" width="80" align="center">
        <template #default="{ row }"><el-tag size="small" :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '是' : '否' }}</el-tag></template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<style scoped>
  .if-card { border: 1px solid #e4e7ed; border-radius: 6px; }
  .if-title { font-size: 14px; font-weight: 600; color: #303133; }
</style>
