<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    CircleCheck,
    Connection,
    DataLine,
    Plus,
    Refresh,
    Setting,
    VideoPause,
    VideoPlay,
    Warning
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import FrameTemplateDialog from '../components/FrameTemplateDialog.vue'
  import { CHANNEL_DIALOG } from '../components/schemas'

  interface UdpChannel {
    name: string
    vendor: string
    address: string
    protocol: string
    frame: string
    status: string
    lastTime: string
    rate: string
  }

  const channels = ref<UdpChannel[]>([
    {
      name: '飞控数据流',
      vendor: '飞控计算机',
      address: '192.168.10.21:51001',
      protocol: 'UDP',
      frame: '自定义二进制 0xEB90',
      status: '在线',
      lastTime: '2026-11-18 10:24:31',
      rate: '50 帧/s'
    },
    {
      name: '传感器数据流',
      vendor: '大气 / 惯导设备',
      address: '192.168.10.22:51002',
      protocol: 'UDP',
      frame: '自定义二进制 0xEB90',
      status: '在线',
      lastTime: '2026-11-18 10:24:31',
      rate: '100 帧/s'
    },
    {
      name: '武器总线数据',
      vendor: '武器管理计算机',
      address: '192.168.10.23:51003',
      protocol: 'UDP',
      frame: '自定义二进制 0xEB90',
      status: '在线',
      lastTime: '2026-11-18 10:24:30',
      rate: '20 帧/s'
    },
    {
      name: '电子对抗数据',
      vendor: '电子对抗吊舱',
      address: '192.168.10.24:51004',
      protocol: 'UDP',
      frame: '自定义二进制 0xEB90',
      status: '离线',
      lastTime: '2026-11-18 09:52:08',
      rate: '-'
    },
    {
      name: '仿真场景数据',
      vendor: '仿真引擎',
      address: '127.0.0.1:51005',
      protocol: 'UDP',
      frame: 'JSON 报文',
      status: '在线',
      lastTime: '2026-11-18 10:24:31',
      rate: '10 帧/s'
    },
    {
      name: '飞行员行为数据',
      vendor: '操纵杆 / 油门采集器',
      address: '192.168.10.31:51006',
      protocol: 'UDP',
      frame: '自定义二进制 0xEB90',
      status: '在线',
      lastTime: '2026-11-18 10:24:31',
      rate: '60 帧/s'
    },
    {
      name: '生理数据（脑电/眼动/心电）',
      vendor: '生理信号采集仪',
      address: '192.168.10.41:51007',
      protocol: 'UDP',
      frame: '自定义二进制 0xEB90',
      status: '离线',
      lastTime: '2026-11-18 10:18:44',
      rate: '-'
    },
    {
      name: '领域知识文本',
      vendor: '知识库文件投递',
      address: '192.168.10.51:51008',
      protocol: 'UDP',
      frame: 'JSON 报文',
      status: '在线',
      lastTime: '2026-11-18 10:23:59',
      rate: '1 帧/s'
    }
  ])

  const frameFields = [
    { offset: '0 - 1', bytes: '2 B', name: '同步字', value: '0xEB90', note: '帧起始标识，用于定界' },
    { offset: '2 - 3', bytes: '2 B', name: '帧长', value: '0x0034', note: '整帧 52 字节' },
    { offset: '4 - 7', bytes: '4 B', name: '帧计数', value: '递增序号', note: '用于丢帧检测' },
    { offset: '8 - 15', bytes: '8 B', name: '时标', value: 'μs', note: '设备 GPS / PTP 授时' },
    { offset: '16 - 49', bytes: '34 B', name: '参数区', value: '17 × 2 B', note: '按 ICD 换算为物理量' },
    { offset: '50 - 51', bytes: '2 B', name: 'CRC16', value: 'CCITT', note: '校验失败直接丢弃' }
  ]

  const logs = ref([
    '10:24:31.032  [51001] 帧 #1284570  CRC OK  俯仰角=2.31°  滚转角=-0.84°  航向=176.2°',
    '10:24:31.052  [51001] 帧 #1284571  CRC OK  俯仰角=2.34°  滚转角=-0.81°  航向=176.2°',
    '10:24:31.072  [51002] 帧 #0864221  CRC OK  高度=8120 m  空速=612 km/h  α=4.2°',
    '10:24:31.092  [51001] 帧 #1284572  CRC OK  俯仰角=2.37°  滚转角=-0.79°  航向=176.1°',
    '10:24:31.112  [51006] 帧 #0003188  CRC OK  杆量 X=0.42  Y=-0.11  油门=68%',
    '10:24:31.131  [51005] JSON 场景帧 #0000931  场景=空战对抗-03  时长=812 s',
    '10:24:31.152  [51001] 帧 #1284573  CRC OK  俯仰角=2.39°  滚转角=-0.77°  航向=176.1°'
  ])

  const receiving = ref(true)
  const toggleReceive = () => {
    receiving.value = !receiving.value
    ElMessage.success(receiving.value ? 'UDP 接收已启动' : 'UDP 接收已暂停')
  }

  const statusType = (status: string) => (status === '在线' ? 'success' : 'info')

  const channelVisible = ref(false)
  const channelDetailVisible = ref(false)
  const frameVisible = ref(false)
  const currentChannel = ref<Record<string, any>>({})

  const openDetail = (row: UdpChannel) => {
    const [ip, port] = row.address.split(':')
    currentChannel.value = {
      name: row.name,
      vendor: row.vendor,
      protocol: row.protocol,
      ip,
      port: Number(port) || 0,
      frameFormat: row.frame,
      frequency: Number(row.rate.replace(/[^\d]/g, '')) || 0,
      realtime: row.status === '在线',
      category: '',
      syncWord: 'EB 90',
      frameLength: 52,
      seqOffset: 4,
      timeSource: 'GPS',
      checksum: 'CRC16-CCITT',
      remark: `最近收数：${row.lastTime}`
    }
    channelDetailVisible.value = true
  }

  const onChannelSubmit = () => {
    channelVisible.value = false
    ElMessage.success('UDP 通道已保存（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多源业务数据接入（UDP 采集）</h3>
        <p>
          统一登记航电系统、仿真环境、飞行员行为、生理信号及领域知识等 UDP
          数据通道；按 ICD 配置帧结构与参数换算规则，实时接收设备推送的数据帧。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="channelVisible = true">
          新增 UDP 通道
        </ss:HButton>
        <ss:HButton size="small" :icon="Setting" @click="frameVisible = true">帧模板配置</ss:HButton>
        <ss:HButton
          size="small"
          :type="receiving ? 'warning' : 'success'"
          :icon="receiving ? VideoPause : VideoPlay"
          @click="toggleReceive"
        >
          {{ receiving ? '暂停接收' : '启动接收' }}
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Connection /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">接入通道</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">6</div>
          <div class="cc-stat-label">在线通道</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><DataLine /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1,284,560</div>
          <div class="cc-stat-label">今日接收帧数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">
          <ss:HIcon><Warning /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">0</div>
          <div class="cc-stat-label">CRC 校验错帧</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>UDP 接入通道</h4>
          <span class="cc-card-sub">共 {{ channels.length }} 个通道</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="channels" border height="100%">
            <ss:HGridColumn prop="name" label="通道名称" min-width="170" show-overflow-tooltip />
            <ss:HGridColumn prop="vendor" label="设备 / 来源" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="address" label="网络地址" width="170" />
            <ss:HGridColumn prop="frame" label="帧格式" width="170" show-overflow-tooltip />
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="rate" label="速率" width="90" align="right" />
            <ss:HGridColumn prop="lastTime" label="最近收数" width="160" />
            <ss:HGridColumn label="操作" width="90" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click="openDetail(row)">详情</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>帧结构（按设备 ICD 配置）</h4>
          <span class="cc-card-sub">52 字节</span>
        </div>
        <div class="cc-list">
          <div v-for="field in frameFields" :key="field.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ field.name }} · {{ field.value }}</div>
              <div class="cc-list-desc">偏移 {{ field.offset }}，{{ field.note }}</div>
            </div>
            <span class="cc-card-sub">{{ field.bytes }}</span>
          </div>
        </div>
        <div class="cc-card-head" style="margin-top: 14px">
          <h4>实时接收日志</h4>
          <span class="cc-card-sub">{{ receiving ? '接收中' : '已暂停' }}</span>
        </div>
        <div class="cc-code">{{ logs.join('\n') }}</div>
      </div>
    </div>

    <div class="cc-footer-bar">
      <span>已接入数据类别：</span>
      <ss:HTag size="small" type="primary">航电飞控</ss:HTag>
      <ss:HTag size="small" type="primary">传感器</ss:HTag>
      <ss:HTag size="small" type="primary">武器</ss:HTag>
      <ss:HTag size="small" type="primary">电子对抗</ss:HTag>
      <ss:HTag size="small" type="success">仿真场景</ss:HTag>
      <ss:HTag size="small" type="warning">飞行员行为</ss:HTag>
      <ss:HTag size="small" type="warning">生理信号</ss:HTag>
      <ss:HTag size="small" type="info">领域知识文本</ss:HTag>
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="channelVisible"
      title="新增 UDP 通道"
      :sections="CHANNEL_DIALOG"
      submit-text="保存通道"
      tip="按设备 ICD 填写同步字、帧长、帧计数偏移与校验方式；保存后进入实时接收队列。"
      @submit="onChannelSubmit"
    />
    <FormDialog
      v-model="channelDetailVisible"
      title="UDP 通道详情"
      :sections="CHANNEL_DIALOG"
      :initial="currentChannel"
      readonly
    />
    <FrameTemplateDialog v-model="frameVisible" />
  </div>
</template>

<style scoped src="../common.css"></style>
