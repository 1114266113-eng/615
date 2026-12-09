<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { CircleCheck, DataLine, Operation, Refresh, SetUp } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { CLASSIFY_RULE_DIALOG } from '../components/schemas'

  interface RealtimeStream {
    source: string
    platform: string
    dataType: string
    category: string
    rate: string
    delay: string
    status: string
  }

  const streams = ref<RealtimeStream[]>([
    {
      source: '飞控数据流',
      platform: '飞行仿真平台',
      dataType: '航电飞控',
      category: '飞控-主通道',
      rate: '50 帧/s',
      delay: '12 ms',
      status: '正常'
    },
    {
      source: '惯性导航数据',
      platform: '飞行仿真平台',
      dataType: '航电传感器',
      category: '传感器-惯导',
      rate: '100 帧/s',
      delay: '15 ms',
      status: '正常'
    },
    {
      source: '武器总线数据',
      platform: '飞行仿真平台',
      dataType: '航电武器',
      category: '武器-总线',
      rate: '20 帧/s',
      delay: '18 ms',
      status: '正常'
    },
    {
      source: '电子对抗数据',
      platform: '飞行仿真平台',
      dataType: '航电电子对抗',
      category: '电子对抗-告警',
      rate: '-',
      delay: '-',
      status: '中断'
    },
    {
      source: '脑电信号',
      platform: '生理采集平台',
      dataType: '生理-脑电',
      category: '生理-EEG',
      rate: '256 点/s',
      delay: '22 ms',
      status: '正常'
    },
    {
      source: '眼动轨迹',
      platform: '生理采集平台',
      dataType: '生理-眼动',
      category: '生理-EOG',
      rate: '120 点/s',
      delay: '20 ms',
      status: '正常'
    },
    {
      source: '杆量 / 油门',
      platform: '行为采集平台',
      dataType: '行为-操纵',
      category: '行为-操纵量',
      rate: '60 帧/s',
      delay: '10 ms',
      status: '正常'
    },
    {
      source: '座舱语音',
      platform: '行为采集平台',
      dataType: '行为-语音',
      category: '行为-语音流',
      rate: '1 路',
      delay: '35 ms',
      status: '正常'
    }
  ])

  const platforms = [
    { name: '飞行仿真平台', desc: '飞控 / 传感器 / 武器 / 电子对抗', online: 4, total: 4, state: '在线' },
    { name: '生理采集平台', desc: '脑电 / 眼动 / 心电 / 肌电', online: 2, total: 2, state: '在线' },
    { name: '行为采集平台', desc: '操纵杆 / 油门 / 视频 / 语音', online: 2, total: 2, state: '在线' }
  ]

  const rules = [
    { name: '按设备标识分类', desc: '帧头设备号 0x01~0x0F → 航电子类；0x10~0x1F → 生理类', enabled: true },
    { name: '按端口分类', desc: '51001~51009 → 航电；51010~51019 → 生理；51020+ → 行为', enabled: true },
    { name: '按帧长度 + 同步字分类', desc: '0xEB90 + 52 B → 遥测帧；0xEB90 + 96 B → 生理帧', enabled: true },
    { name: 'JSON 报文按 type 字段分类', desc: 'type=sim.scene → 仿真场景；type=knowledge → 领域知识', enabled: true }
  ]

  const statusType = (status: string) => (status === '正常' ? 'success' : 'danger')

  const ruleVisible = ref(false)

  const onRuleSubmit = () => {
    ruleVisible.value = false
    ElMessage.success('分类规则已保存（演示数据，未接后端）')
  }

  const notImplemented = () =>
    ElMessage.info('演示页面：该操作为界面占位，后端接口待接入')
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>跨平台实时读取与分类</h3>
        <p>
          同时读取飞行仿真、生理采集、行为采集等平台的实时数据流，按设备标识、端口、帧结构等规则自动分类，
          并输出统一的分类编码，供后续存储与分析使用。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="SetUp" @click="ruleVisible = true">
          新增分类规则
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="notImplemented">刷新状态</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Operation /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">8</div>
          <div class="cc-stat-label">实时数据源</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">3 / 3</div>
          <div class="cc-stat-label">平台在线</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><DataLine /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12</div>
          <div class="cc-stat-label">分类规则</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><SetUp /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">86,420</div>
          <div class="cc-stat-label">今日分类记录</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>实时数据流分类结果</h4>
          <span class="cc-card-sub">按最近 1 分钟统计</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel :data="streams" border height="100%">
            <ss:HGridColumn prop="source" label="数据源" min-width="150" show-overflow-tooltip />
            <ss:HGridColumn prop="platform" label="来源平台" width="140" show-overflow-tooltip />
            <ss:HGridColumn prop="dataType" label="数据类型" width="130" />
            <ss:HGridColumn prop="category" label="分类结果" width="150" />
            <ss:HGridColumn prop="rate" label="实时速率" width="100" align="right" />
            <ss:HGridColumn prop="delay" label="处理延迟" width="100" align="right" />
            <ss:HGridColumn prop="status" label="状态" width="80" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>平台接入状态</h4>
          <span class="cc-card-sub">3 个平台</span>
        </div>
        <div class="cc-list">
          <div v-for="platform in platforms" :key="platform.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ platform.name }}</div>
              <div class="cc-list-desc">{{ platform.desc }}</div>
            </div>
            <div style="text-align: right">
              <ss:HTag size="small" type="success">{{ platform.state }}</ss:HTag>
              <div class="cc-card-sub" style="margin-top: 4px">
                {{ platform.online }} / {{ platform.total }} 路
              </div>
            </div>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>分类规则</h4>
          <span class="cc-card-sub">已启用 {{ rules.length }} 条</span>
        </div>
        <div class="cc-list">
          <div v-for="rule in rules" :key="rule.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ rule.name }}</div>
              <div class="cc-list-desc">{{ rule.desc }}</div>
            </div>
            <ss:HTag size="small" :type="rule.enabled ? 'success' : 'info'">
              {{ rule.enabled ? '启用' : '停用' }}
            </ss:HTag>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>实时读取说明：</b>
      平台保持 UDP / TCP 长连接持续监听，数据到达后先做定界与校验，再依据分类规则写入对应数据集；
      单路延迟超过 1 秒或连续 3 秒无数据时，在「异常预警与断点续采」中生成告警。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="ruleVisible"
      title="新增分类规则"
      :sections="CLASSIFY_RULE_DIALOG"
      submit-text="保存规则"
      @submit="onRuleSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
