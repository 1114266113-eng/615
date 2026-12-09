<script setup lang="ts">
  import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    CircleClose,
    DataLine,
    Flag,
    Position,
    Timer,
    VideoPause,
    VideoPlay,
    Warning
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { START_COLLECT_DIALOG } from '../components/schemas'

  type RunState = 'running' | 'paused' | 'stopped'

  const runState = ref<RunState>('running')
  const elapsed = ref(1526)
  const frames = ref(1284560)
  const progress = ref(62)

  const channels = ref([
    { name: '飞控数据流', status: '采集中', progress: 78, rate: '50 帧/s' },
    { name: '传感器数据流', status: '采集中', progress: 74, rate: '100 帧/s' },
    { name: '仿真场景数据', status: '采集中', progress: 62, rate: '10 帧/s' },
    { name: '飞行员行为数据', status: '采集中', progress: 66, rate: '60 帧/s' },
    { name: '电子对抗数据', status: '已中断', progress: 41, rate: '-' },
    { name: '生理数据', status: '已暂停', progress: 58, rate: '-' }
  ])

  const marks = ref([
    { time: '00:03:12', way: '键盘 F9', content: '目标出现', operator: '张伟' },
    { time: '00:05:48', way: '鼠标', content: '开始机动', operator: '张伟' },
    { time: '00:09:20', way: '键盘 F9', content: '电子对抗告警', operator: '李娜' },
    { time: '00:12:31', way: '鼠标', content: '目标锁定', operator: '张伟' }
  ])

  const markText = ref('')

  let timer: number | undefined

  const tick = () => {
    if (runState.value !== 'running') return
    elapsed.value += 1
    frames.value += 2530
    if (progress.value < 100) progress.value = Math.min(100, progress.value + 0.1)
  }

  onMounted(() => {
    timer = window.setInterval(tick, 1000)
  })

  onBeforeUnmount(() => {
    if (timer) window.clearInterval(timer)
  })

  const elapsedText = computed(() => {
    const total = elapsed.value
    const h = String(Math.floor(total / 3600)).padStart(2, '0')
    const m = String(Math.floor((total % 3600) / 60)).padStart(2, '0')
    const s = String(total % 60).padStart(2, '0')
    return `${h}:${m}:${s}`
  })

  const stateText = computed(() => {
    if (runState.value === 'running') return '采集中'
    if (runState.value === 'paused') return '已暂停'
    return '已结束'
  })

  const stateType = computed(() => {
    if (runState.value === 'running') return 'success'
    if (runState.value === 'paused') return 'warning'
    return 'info'
  })

  const channelType = (status: string) =>
    status === '采集中' ? 'success' : status === '已暂停' ? 'warning' : 'danger'

  const start = () => {
    if (runState.value === 'running') return
    runState.value = 'running'
    ElMessage.success('已开始采集')
  }

  const startVisible = ref(false)

  const openStart = () => {
    startVisible.value = true
  }

  const onStartSubmit = () => {
    startVisible.value = false
    start()
  }

  const pause = () => {
    if (runState.value !== 'running') return
    runState.value = 'paused'
    ElMessage.warning('已暂停采集，通道数据保留在缓冲区')
  }

  const resume = () => {
    if (runState.value !== 'paused') return
    runState.value = 'running'
    ElMessage.success('已继续采集')
  }

  const stop = () => {
    runState.value = 'stopped'
    progress.value = 100
    ElMessage.success('已结束本次采集，数据已归档')
  }

  const nowTime = () => {
    const total = elapsed.value
    const h = String(Math.floor(total / 3600)).padStart(2, '0')
    const m = String(Math.floor((total % 3600) / 60)).padStart(2, '0')
    const s = String(total % 60).padStart(2, '0')
    return `${h}:${m}:${s}`
  }

  const addMark = (way: string) => {
    marks.value.unshift({
      time: nowTime(),
      way,
      content: markText.value || '手动标记',
      operator: '当前用户'
    })
    markText.value = ''
    ElMessage.success('事件标记已写入时间轴')
  }
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>采集进度控制与事件标记</h3>
        <p>
          对一个采集方案下的多源数据统一执行开始、暂停、继续与结束；采集过程中可通过鼠标点击或键盘
          F9 快速打事件标记，标记写入统一时间轴。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="success" :icon="VideoPlay" :disabled="runState === 'running'" @click="openStart">
          开始
        </ss:HButton>
        <ss:HButton size="small" type="warning" :icon="VideoPause" :disabled="runState !== 'running'" @click="pause">
          暂停
        </ss:HButton>
        <ss:HButton size="small" type="primary" :icon="VideoPlay" :disabled="runState !== 'paused'" @click="resume">
          继续
        </ss:HButton>
        <ss:HButton size="small" type="danger" :icon="CircleClose" :disabled="runState === 'stopped'" @click="stop">
          结束
        </ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Timer /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ elapsedText }}</div>
          <div class="cc-stat-label">已采集时长</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><DataLine /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ frames.toLocaleString() }}</div>
          <div class="cc-stat-label">已采集帧数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><Warning /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">0</div>
          <div class="cc-stat-label">丢帧数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><Flag /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ marks.length }}</div>
          <div class="cc-stat-label">事件标记</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>采集任务进度</h4>
          <ss:HTag size="small" :type="stateType">{{ stateText }}</ss:HTag>
        </div>

        <div class="cc-inline-tags" style="margin-bottom: 10px">
          <ss:HTag size="small" type="info">方案：空战对抗-座舱全量采集方案</ss:HTag>
          <ss:HTag size="small" type="info">场次：SC-2026-1118-03</ss:HTag>
          <ss:HTag size="small" type="info">接入：在线 + 离线</ss:HTag>
        </div>

        <div style="display: flex; align-items: center; gap: 12px; margin-bottom: 6px">
          <span class="cc-card-sub">总体进度</span>
          <el-progress
            :percentage="Math.round(progress)"
            :status="runState === 'stopped' ? 'success' : undefined"
            :stroke-width="12"
            style="flex: 1"
          />
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>通道进度</h4>
          <span class="cc-card-sub">{{ channels.length }} 路</span>
        </div>
        <div class="cc-list">
          <div v-for="item in channels" :key="item.name" class="cc-list-item">
            <div class="cc-list-main" style="flex: 1">
              <div style="display: flex; align-items: center; justify-content: space-between">
                <div class="cc-list-title">{{ item.name }}</div>
                <ss:HTag size="small" :type="channelType(item.status)">{{ item.status }}</ss:HTag>
              </div>
              <div style="display: flex; align-items: center; gap: 10px; margin-top: 6px">
                <el-progress
                  :percentage="item.progress"
                  :stroke-width="8"
                  :show-text="false"
                  style="flex: 1"
                />
                <span class="cc-card-sub" style="width: 76px; text-align: right">
                  {{ item.progress }}% · {{ item.rate }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>事件标记</h4>
          <span class="cc-card-sub">写入统一时间轴</span>
        </div>

        <div style="display: flex; gap: 8px; margin-bottom: 10px">
          <el-input v-model="markText" placeholder="标记内容，如：目标出现" clearable />
          <ss:HButton size="small" type="primary" :icon="Flag" @click="addMark('鼠标')">
            鼠标标记
          </ss:HButton>
          <ss:HButton size="small" :icon="Position" @click="addMark('键盘 F9')">F9</ss:HButton>
        </div>

        <div class="cc-code" style="margin-bottom: 10px">
          采集过程中按 F9 可直接打标记；鼠标标记需先填写标记内容。
        </div>

        <div class="cc-list">
          <div v-for="mark in marks" :key="`${mark.time}-${mark.content}`" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ mark.time }} · {{ mark.content }}</div>
              <div class="cc-list-desc">{{ mark.way }} · {{ mark.operator }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <FormDialog
      v-model="startVisible"
      title="开始采集"
      :sections="START_COLLECT_DIALOG"
      submit-text="开始采集"
      tip="开始后将按方案同时启动多个通道；勾选断点续采时，会自动从上次成功入库的帧位置继续。"
      @submit="onStartSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
