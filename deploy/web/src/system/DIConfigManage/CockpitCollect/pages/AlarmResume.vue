<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    Bell,
    CircleCheck,
    Refresh,
    RefreshRight,
    Warning
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { ALARM_DIALOG, RESUME_DIALOG } from '../components/schemas'

  interface AlarmItem {
    time: string
    channel: string
    type: string
    level: string
    status: string
  }

  const alarms = ref<AlarmItem[]>([
    { time: '10:18:44', channel: '电子对抗数据', type: '数据中断', level: '严重', status: '未恢复' },
    { time: '10:19:02', channel: '生理数据', type: '数据中断', level: '警告', status: '已恢复' },
    { time: '09:52:08', channel: '电子对抗数据', type: '连续 3 秒无数据', level: '警告', status: '已恢复' },
    { time: '09:31:20', channel: '传感器数据流', type: '处理延迟超限（1.8 s）', level: '警告', status: '已恢复' },
    { time: '08:47:15', channel: '武器总线数据', type: 'CRC 错帧率 0.2%', level: '提示', status: '已恢复' }
  ])

  interface ResumeItem {
    channel: string
    position: string
    time: string
    recovered: string
    status: string
  }

  const resumes = ref<ResumeItem[]>([
    { channel: '电子对抗数据', position: '帧 #0008421', time: '2026-11-18 10:18:44', recovered: '-', status: '待续采' },
    { channel: '生理数据', position: '帧 #0002168', time: '2026-11-18 10:19:02', recovered: '2,180 帧', status: '已完成' },
    { channel: '电子对抗数据', position: '帧 #0007915', time: '2026-11-18 09:52:08', recovered: '1,904 帧', status: '已完成' }
  ])

  const rules = [
    { name: '数据中断检测', desc: '连续 3 秒未收到该通道数据帧即告警' },
    { name: 'CRC 错帧率检测', desc: '最近 1000 帧错帧率超过 0.1% 即告警' },
    { name: '处理延迟检测', desc: '单帧从接收到入库超过 1 秒即告警' },
    { name: '断点记录', desc: '按帧计数记录最后成功入库位置，续采时从下一帧开始并去重' }
  ]

  const levelType = (level: string) =>
    level === '严重' ? 'danger' : level === '警告' ? 'warning' : 'info'

  const statusType = (status: string) =>
    status === '未恢复' ? 'danger' : status === '待续采' ? 'warning' : 'success'

  const alarmVisible = ref(false)
  const resumeVisible = ref(false)
  const alarmInitial = ref<Record<string, any>>({})
  const resumeInitial = ref<Record<string, any>>({})
  const resumeTarget = ref<ResumeItem | null>(null)

  const openAlarm = (row: AlarmItem) => {
    alarmInitial.value = {
      time: row.time,
      channel: row.channel,
      type: row.type,
      level: row.level
    }
    alarmVisible.value = true
  }

  const onAlarmSubmit = () => {
    alarmVisible.value = false
    ElMessage.success('告警已处理（演示数据，未接后端）')
  }

  const openResume = (row: ResumeItem) => {
    resumeTarget.value = row
    resumeInitial.value = {
      channel: row.channel,
      position: row.position,
      breakTime: row.time,
      startFrame: row.position.replace(/\D/g, ''),
      range: '至最新',
      dedup: '按帧计数',
      recordGap: true,
      notify: true
    }
    resumeVisible.value = true
  }

  const onResumeSubmit = () => {
    if (resumeTarget.value) resumeTarget.value.status = '续采中'
    resumeVisible.value = false
    ElMessage.success('已发起断点续采（演示数据，未接后端）')
  }

  const quickResume = () => {
    const target = resumes.value.find((item) => item.status === '待续采') || resumes.value[0]
    if (target) openResume(target)
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>采集异常预警与断点续采</h3>
        <p>
          自动检测数据中断、CRC 错帧、延迟超限等运行异常并实时告警；每次入库记录最后成功帧位置，
          中断恢复后从断点继续采集，避免重复与缺口。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="RefreshRight" @click="quickResume">
          一键续采
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新告警</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Bell /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">5</div>
          <div class="cc-stat-label">今日告警</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">
          <ss:HIcon><Warning /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">1</div>
          <div class="cc-stat-label">严重告警</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">4</div>
          <div class="cc-stat-label">已恢复</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><RefreshRight /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">3</div>
          <div class="cc-stat-label">断点记录</div>
        </div>
      </div>
    </div>

    <div class="cc-split is-even">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>异常告警</h4>
          <span class="cc-card-sub">今日 {{ alarms.length }} 条</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="alarms" border height="100%">
            <ss:HGridColumn prop="time" label="时间" width="100" />
            <ss:HGridColumn prop="channel" label="通道" min-width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="type" label="异常类型" min-width="160" show-overflow-tooltip />
            <ss:HGridColumn prop="level" label="级别" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="levelType(row.level)">{{ row.level }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="100" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton
                  size="small"
                  type="primary"
                  :disabled="row.status === '已恢复'"
                  @click="openAlarm(row)"
                >
                  处理
                </ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>断点续采记录</h4>
          <span class="cc-card-sub">按帧计数定位</span>
        </div>
        <div style="height: 220px">
          <ss:HGridPanel :data="resumes" border height="100%">
            <ss:HGridColumn prop="channel" label="通道" min-width="120" show-overflow-tooltip />
            <ss:HGridColumn prop="position" label="断点位置" width="120" />
            <ss:HGridColumn prop="recovered" label="已补采" width="100" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="90" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton
                  size="small"
                  type="primary"
                  :disabled="row.status === '已完成'"
                  @click="openResume(row)"
                >
                  续采
                </ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>检测与续采规则</h4>
          <span class="cc-card-sub">可配置</span>
        </div>
        <div class="cc-list">
          <div v-for="rule in rules" :key="rule.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ rule.name }}</div>
              <div class="cc-list-desc">{{ rule.desc }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>续采机制：</b>
      每帧入库时同步更新断点（帧计数 + 时标）；通道恢复后从断点下一帧开始接收，网关按帧计数去重，
      缺失区间写入缺口记录，供数据完整性核查。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="alarmVisible"
      title="处理异常告警"
      :sections="ALARM_DIALOG"
      :initial="alarmInitial"
      submit-text="提交处理"
      @submit="onAlarmSubmit"
    />
    <FormDialog
      v-model="resumeVisible"
      title="断点续采"
      :sections="RESUME_DIALOG"
      :initial="resumeInitial"
      submit-text="开始续采"
      tip="续采会从断点下一帧开始，网关按帧计数去重并记录缺口区间。"
      @submit="onResumeSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
