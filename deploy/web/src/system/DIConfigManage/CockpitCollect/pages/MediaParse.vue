<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    CircleCheck,
    Film,
    Headset,
    Refresh,
    Upload,
    VideoCamera
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { MEDIA_DIALOG } from '../components/schemas'

  interface MediaFile {
    name: string
    type: string
    duration: string
    size: string
    scene: string
    asr: string
    vision: string
    status: string
  }

  const files = ref<MediaFile[]>([
    {
      name: 'CVR_座舱语音_20261118_0921.wav',
      type: 'WAV',
      duration: '01:12:36',
      size: '486 MB',
      scene: 'SC-2026-1118-03',
      asr: '已完成',
      vision: '-',
      status: '已解析'
    },
    {
      name: 'CAM_FWD_20261118_0921.mp4',
      type: 'MP4',
      duration: '01:12:36',
      size: '8.6 GB',
      scene: 'SC-2026-1118-03',
      asr: '未启用',
      vision: '已完成',
      status: '已解析'
    },
    {
      name: 'CAM_CABIN_20261118_0921.mp4',
      type: 'MP4',
      duration: '01:12:36',
      size: '7.9 GB',
      scene: 'SC-2026-1118-03',
      asr: '已完成',
      vision: '处理中',
      status: '处理中'
    },
    {
      name: 'BRIEF_起飞前简报_20261117.mp3',
      type: 'MP3',
      duration: '00:18:42',
      size: '42 MB',
      scene: 'SC-2026-1117-01',
      asr: '已完成',
      vision: '-',
      status: '已解析'
    },
    {
      name: 'CAM_HUD_20261117_1540.avi',
      type: 'AVI',
      duration: '00:56:10',
      size: '12.4 GB',
      scene: 'SC-2026-1117-02',
      asr: '未启用',
      vision: '待处理',
      status: '待处理'
    },
    {
      name: 'CVR_座舱语音_20261117_1540.wav',
      type: 'WAV',
      duration: '00:56:10',
      size: '372 MB',
      scene: 'SC-2026-1117-02',
      asr: '已完成',
      vision: '-',
      status: '已解析'
    }
  ])

  const asrSegments = [
    { time: '00:12:08', role: '飞行员', text: '进入对抗空域，高度八千，准备左转。' },
    { time: '00:12:15', role: '指挥员', text: '收到，注意电子对抗告警。' },
    { time: '00:13:02', role: '飞行员', text: '发现目标，方位零九零，距离十五。' },
    { time: '00:13:20', role: '飞行员', text: '锁定目标，请求发射。' }
  ]

  const visionTags = ['座舱', '跑道', '云层', '目标', '告警灯', '抬头显示']

  const keyFrames = [
    { time: '00:12:31', desc: '检测到目标', score: '0.92' },
    { time: '00:13:05', desc: '告警灯点亮', score: '0.88' },
    { time: '00:13:22', desc: '目标锁定', score: '0.95' }
  ]

  const statusType = (status: string) =>
    status === '已解析' ? 'success' : status === '处理中' ? 'warning' : 'info'

  const uploadVisible = ref(false)

  const onUploadSubmit = () => {
    uploadVisible.value = false
    ElMessage.success('音视频已上传，解析任务已创建（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>音视频读取与解析</h3>
        <p>
          接入 WAV、MP3、MP4、AVI 等语音视频数据，完成格式解码、语音转写、画面目标识别与关键帧特征提取，
          结果按场次挂接到对应数据集。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Upload" @click="uploadVisible = true">
          上传音视频
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><VideoCamera /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">128</div>
          <div class="cc-stat-label">音视频文件</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">96</div>
          <div class="cc-stat-label">已解析</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><Film /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">18</div>
          <div class="cc-stat-label">待处理</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><Headset /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">2.4 TB</div>
          <div class="cc-stat-label">媒体存储占用</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>音视频文件</h4>
          <span class="cc-card-sub">按场次归档</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="files" border height="100%">
            <ss:HGridColumn prop="name" label="文件名称" min-width="220" show-overflow-tooltip />
            <ss:HGridColumn prop="type" label="类型" width="70" align="center" />
            <ss:HGridColumn prop="duration" label="时长" width="90" align="right" />
            <ss:HGridColumn prop="size" label="大小" width="90" align="right" />
            <ss:HGridColumn prop="scene" label="关联场次" width="140" />
            <ss:HGridColumn prop="asr" label="语音转写" width="90" align="center" />
            <ss:HGridColumn prop="vision" label="画面识别" width="90" align="center" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>解析结果预览</h4>
          <span class="cc-card-sub">CVR_座舱语音_20261118_0921.wav</span>
        </div>

        <div class="cc-card-sub" style="margin-bottom: 6px">语音转写</div>
        <div class="cc-list">
          <div v-for="item in asrSegments" :key="item.time" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ item.time }} · {{ item.role }}</div>
              <div class="cc-list-desc">{{ item.text }}</div>
            </div>
          </div>
        </div>

        <div class="cc-card-sub" style="margin: 14px 0 6px">画面识别标签</div>
        <div class="cc-inline-tags">
          <ss:HTag v-for="tag in visionTags" :key="tag" size="small" type="primary">{{ tag }}</ss:HTag>
        </div>

        <div class="cc-card-sub" style="margin: 14px 0 6px">关键帧</div>
        <div class="cc-list">
          <div v-for="frame in keyFrames" :key="frame.time" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ frame.time }}</div>
              <div class="cc-list-desc">{{ frame.desc }}</div>
            </div>
            <span class="cc-card-sub">置信度 {{ frame.score }}</span>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>解析说明：</b>
      语音按 16 kHz 单声道解码后分段转写；视频按 1 fps 抽帧做人/目标/场景识别，关键帧保留时间戳与置信度，
      结果写入非结构化特征库，可按场次检索。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="uploadVisible"
      title="上传音视频"
      :sections="MEDIA_DIALOG"
      submit-text="上传并解析"
      @submit="onUploadSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
