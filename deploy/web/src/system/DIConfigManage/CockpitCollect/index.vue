<script setup lang="ts">
  import { computed, defineAsyncComponent, ref } from 'vue'

  interface CapabilityItem {
    key: string
    label: string
    desc: string
    comp: ReturnType<typeof defineAsyncComponent>
  }

  const capabilities: CapabilityItem[] = [
    {
      key: 'udp',
      label: '多源业务数据接入',
      desc: 'UDP 通道 · 帧结构 · 实时收数',
      comp: defineAsyncComponent(() => import('./pages/UdpAccess.vue'))
    },
    {
      key: 'classify',
      label: '实时读取与分类',
      desc: '跨平台实时流 · 自动分类',
      comp: defineAsyncComponent(() => import('./pages/RealtimeClassify.vue'))
    },
    {
      key: 'message',
      label: '报文解析',
      desc: 'CSV / JSON / ACMI / 二进制',
      comp: defineAsyncComponent(() => import('./pages/MessageParse.vue'))
    },
    {
      key: 'media',
      label: '音视频解析',
      desc: 'WAV / MP3 / MP4 / AVI 特征提取',
      comp: defineAsyncComponent(() => import('./pages/MediaParse.vue'))
    },
    {
      key: 'doc',
      label: '文档解析与 OCR',
      desc: 'PDF / DOCX / 扫描件识别',
      comp: defineAsyncComponent(() => import('./pages/DocParse.vue'))
    },
    {
      key: 'collect',
      label: '全量/增量/实时采集',
      desc: '采集任务 · 位点续采',
      comp: defineAsyncComponent(() => import('./pages/CollectConfig.vue'))
    },
    {
      key: 'scene',
      label: '实验场次与数据标识',
      desc: '场次信息 · 标识定义',
      comp: defineAsyncComponent(() => import('./pages/SceneInfo.vue'))
    },
    {
      key: 'interface',
      label: '数据接口定义',
      desc: '通道元数据 · 采样率 · 量程',
      comp: defineAsyncComponent(() => import('./pages/InterfaceDefine.vue'))
    },
    {
      key: 'plan',
      label: '多源采集方案',
      desc: '方案编排 · 冲突检查 · 下发',
      comp: defineAsyncComponent(() => import('./pages/CollectPlan.vue'))
    },
    {
      key: 'control',
      label: '采集进度控制',
      desc: '开始 / 暂停 / 继续 / 结束',
      comp: defineAsyncComponent(() => import('./pages/CollectControl.vue'))
    },
    {
      key: 'metric',
      label: '监控指标与曲线',
      desc: '指标阈值 · 参数实时预览',
      comp: defineAsyncComponent(() => import('./pages/MonitorMetric.vue'))
    },
    {
      key: 'alarm',
      label: '异常预警与断点续采',
      desc: '中断告警 · 断点续采',
      comp: defineAsyncComponent(() => import('./pages/AlarmResume.vue'))
    }
  ]

  const activeKey = ref('udp')
  const currentComp = computed(
    () => capabilities.find((item) => item.key === activeKey.value)?.comp
  )
</script>

<template>
  <ss:HViewPort class="cc-hub" layout="border" :border="false" :gap="10">
    <template #west>
      <div :attrs="{ width: 238 }" style="height: 100%">
        <div class="cc-nav">
          <div class="cc-nav-head">
            <div class="cc-nav-title">
              采集任务
            </div>
            <div class="cc-nav-sub">座舱数据采集能力</div>
          </div>
          <div class="cc-nav-list">
            <div
              v-for="(item, index) in capabilities"
              :key="item.key"
              class="cc-nav-item"
              :class="{ 'is-active': activeKey === item.key }"
              @click="activeKey = item.key"
            >
              <span class="cc-nav-index">{{ String(index + 1).padStart(2, '0') }}</span>
              <span class="cc-nav-text">
                <span class="cc-nav-label">{{ item.label }}</span>
                <span class="cc-nav-desc">{{ item.desc }}</span>
              </span>
            </div>
          </div>
        </div>
      </div>
    </template>

    <div class="cc-hub-body">
      <component :is="currentComp" />
    </div>
  </ss:HViewPort>
</template>

<style scoped>
  .cc-hub {
    height: calc(-119px + 100vh) !important;
    padding: 15px;
    box-sizing: border-box;
    background-color: transparent;
  }

  .cc-hub :deep(.h-layout-border-center) {
    padding: 0;
  }

  .cc-hub :deep(.h-panel-body) {
    background-color: transparent;
  }

  .cc-nav {
    display: flex;
    flex-direction: column;
    height: 100%;
    min-height: 0;
    overflow: hidden;
    background-color: var(--el-bg-color);
    border: 1px solid var(--default-border);
    border-radius: 6px;
  }

  .cc-nav-head {
    flex-shrink: 0;
    padding: 14px 14px 10px;
    border-bottom: 1px solid var(--default-border);
  }

  .cc-nav-title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 15px;
    font-weight: 600;
    color: var(--art-gray-900);
  }

  .cc-nav-badge {
    padding: 1px 6px;
    font-size: 10px;
    font-weight: 400;
    color: var(--el-color-primary);
    background-color: var(--el-color-primary-light-9);
    border: 1px solid var(--el-color-primary-light-7);
    border-radius: 8px;
  }

  .cc-nav-sub {
    margin-top: 4px;
    font-size: 11px;
    color: var(--art-gray-500);
  }

  .cc-nav-list {
    flex: 1;
    min-height: 0;
    padding: 8px;
    overflow: auto;
  }

  .cc-nav-item {
    display: flex;
    gap: 10px;
    align-items: flex-start;
    padding: 9px 10px;
    margin-bottom: 4px;
    cursor: pointer;
    border-radius: 6px;
    transition: background-color 0.2s;
  }

  .cc-nav-item:hover {
    background-color: var(--el-fill-color-light);
  }

  .cc-nav-item.is-active {
    background-color: var(--el-color-primary-light-9);
  }

  .cc-nav-index {
    flex-shrink: 0;
    padding-top: 1px;
    font-family: 'SFMono-Regular', Consolas, Menlo, monospace;
    font-size: 11px;
    color: var(--art-gray-500);
  }

  .cc-nav-item.is-active .cc-nav-index {
    color: var(--el-color-primary);
  }

  .cc-nav-text {
    display: flex;
    flex-direction: column;
    min-width: 0;
  }

  .cc-nav-label {
    font-size: 13px;
    font-weight: 500;
    color: var(--art-gray-900);
  }

  .cc-nav-item.is-active .cc-nav-label {
    color: var(--el-color-primary);
  }

  .cc-nav-desc {
    margin-top: 2px;
    overflow: hidden;
    font-size: 11px;
    color: var(--art-gray-500);
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .cc-hub-body {
    height: 100%;
    min-height: 0;
    overflow: hidden;
  }
</style>
