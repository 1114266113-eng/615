<script setup lang="ts">
  import { ref } from 'vue'

  interface MessageItem {
    name: string
    format: string
    frames: number
    rate: string
    status: string
  }

  const messages = ref<MessageItem[]>([
    { name: '1553B_总线报文.bin', format: '二进制', frames: 128400, rate: '1 Mbps', status: '已解析' },
    { name: '航电遥测_20261120.csv', format: 'CSV', frames: 96200, rate: '512 kbps', status: '已解析' },
    { name: '武器挂载状态.json', format: 'JSON', frames: 480, rate: '64 kbps', status: '已解析' },
    { name: '飞行轨迹_ACMI.acmi', format: 'ACMI', frames: 35600, rate: '256 kbps', status: '处理中' },
    { name: '雷达原始报文.bin', format: '二进制', frames: 210000, rate: '2 Mbps', status: '待解析' }
  ])
</script>

<template>
  <el-card shadow="never" class="mp-card">
    <template #header><span class="mp-title">报文解析</span></template>
    <el-table :data="messages" border stripe size="small" style="width: 100%">
      <el-table-column prop="name" label="报文文件" min-width="200" show-overflow-tooltip />
      <el-table-column prop="format" label="格式" width="90" align="center" />
      <el-table-column prop="frames" label="帧数" width="110" align="right" />
      <el-table-column prop="rate" label="速率" width="100" align="center" />
      <el-table-column prop="status" label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === '已解析' ? 'success' : row.status === '处理中' ? 'warning' : 'info'">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<style scoped>
  .mp-card { border: 1px solid #e4e7ed; border-radius: 6px; }
  .mp-title { font-size: 14px; font-weight: 600; color: #303133; }
</style>
