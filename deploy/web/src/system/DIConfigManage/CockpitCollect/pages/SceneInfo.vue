<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import {
    CircleCheck,
    Collection,
    CopyDocument,
    DataBoard,
    Plus,
    PriceTag
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { COPY_SCENE_DIALOG, SCENE_DIALOG } from '../components/schemas'

  interface SceneItem {
    code: string
    domain: string
    date: string
    period: string
    operator: string
    subject: string
    round: string
    status: string
  }

  const scenes = ref<SceneItem[]>([
    { code: 'SC-2026-1118-03', domain: '座舱人机工效', date: '2026-11-18', period: '09:20 - 10:40', operator: '张伟 / 李娜', subject: '空战对抗', round: '第 3 轮', status: '采集中' },
    { code: 'SC-2026-1118-02', domain: '座舱人机工效', date: '2026-11-18', period: '08:00 - 09:10', operator: '王强', subject: '目标识别', round: '第 2 轮', status: '已完成' },
    { code: 'SC-2026-1117-01', domain: '生理负荷评估', date: '2026-11-17', period: '14:30 - 15:40', operator: '李娜', subject: '长航时巡航', round: '第 1 轮', status: '已完成' },
    { code: 'SC-2026-1117-02', domain: '座舱人机工效', date: '2026-11-17', period: '15:40 - 16:50', operator: '张伟', subject: '应急处置', round: '第 2 轮', status: '已完成' },
    { code: 'SC-2026-1116-01', domain: '武器操控', date: '2026-11-16', period: '10:00 - 11:20', operator: '王强', subject: '武器发射', round: '第 1 轮', status: '已完成' }
  ])

  const currentScene = ref<SceneItem>(scenes.value[0])

  const sceneDetail = [
    { label: '业务领域', value: '座舱人机工效' },
    { label: '实验日期', value: '2026-11-18' },
    { label: '实验时段', value: '09:20 - 10:40' },
    { label: '人员信息', value: '张伟（主试）、李娜（被试）' },
    { label: '设备信息', value: '飞行模拟座舱 2 号、生理采集仪、眼动仪' },
    { label: '实验任务', value: '双机对抗条件下的目标识别与操纵' },
    { label: '实验科目', value: '空战对抗' },
    { label: '实验轮次', value: '第 3 轮' },
    { label: '实验条件', value: '能见度 10 km，电子对抗开启' },
    { label: '备注', value: '复制 SC-2026-1117-02 场次信息后修改' }
  ]

  const identifiers = [
    { name: '飞控俯仰角', code: 'FLT-PITCH', type: '遥测', unit: '°' },
    { name: '飞控滚转角', code: 'FLT-ROLL', type: '遥测', unit: '°' },
    { name: '脑电信号', code: 'PHYS-EEG', type: '生理', unit: 'μV' },
    { name: '杆量', code: 'BEH-STICK', type: '行为', unit: '-' },
    { name: '仿真场景编号', code: 'SIM-SCENE', type: '场景', unit: '-' },
    { name: '前视视频', code: 'VID-FRONT', type: '视频', unit: '-' }
  ]

  const statusType = (status: string) =>
    status === '采集中' ? 'warning' : status === '已完成' ? 'success' : 'info'

  const createVisible = ref(false)
  const copyVisible = ref(false)

  const onCreateSubmit = () => {
    createVisible.value = false
    ElMessage.success('实验场次已创建（演示数据，未接后端）')
  }

  const onCopySubmit = () => {
    copyVisible.value = false
    ElMessage.success('已复制历史场次信息（演示数据，未接后端）')
  }
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>实验场次与数据标识</h3>
        <p>
          以“场次”为单位记录一次实验的业务领域、日期时段、人员、设备、任务、科目、轮次与实验条件；
          支持复制历史场次后修改。数据标识用于统一命名采集到的各项参数。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="createVisible = true">
          新建场次
        </ss:HButton>
        <ss:HButton size="small" :icon="CopyDocument" @click="copyVisible = true">
          复制历史场次
        </ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><Collection /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">46</div>
          <div class="cc-stat-label">实验场次</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><CircleCheck /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">6</div>
          <div class="cc-stat-label">本月新增</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><PriceTag /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">128</div>
          <div class="cc-stat-label">数据标识</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">
          <ss:HIcon><DataBoard /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">3.8 TB</div>
          <div class="cc-stat-label">关联数据量</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>实验场次</h4>
          <span class="cc-card-sub">共 {{ scenes.length }} 条</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel
            :data="scenes"
            border
            height="100%"
            highlight-current-row
            @row-click="(row: SceneItem) => (currentScene = row)"
          >
            <ss:HGridColumn prop="code" label="场次编号" width="150" />
            <ss:HGridColumn prop="domain" label="业务领域" width="130" show-overflow-tooltip />
            <ss:HGridColumn prop="date" label="实验日期" width="110" />
            <ss:HGridColumn prop="period" label="实验时段" width="130" />
            <ss:HGridColumn prop="operator" label="人员信息" width="120" show-overflow-tooltip />
            <ss:HGridColumn prop="subject" label="实验科目" min-width="110" show-overflow-tooltip />
            <ss:HGridColumn prop="round" label="轮次" width="80" align="center" />
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="90" fixed="right" align="center">
              <template #default>
                <ss:HButton size="small" @click.stop="copyVisible = true">复制</ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>场次详情</h4>
          <ss:HTag size="small" :type="statusType(currentScene.status)">
            {{ currentScene.status }}
          </ss:HTag>
        </div>
        <div>
          <div v-for="item in sceneDetail" :key="item.label" class="cc-kv">
            <span class="cc-kv-label">{{ item.label }}</span>
            <span class="cc-kv-value">{{ item.value }}</span>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>数据标识</h4>
          <span class="cc-card-sub">共 {{ identifiers.length }} 个</span>
        </div>
        <div class="cc-list">
          <div v-for="item in identifiers" :key="item.code" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ item.name }}</div>
              <div class="cc-list-desc">{{ item.code }}</div>
            </div>
            <div style="text-align: right">
              <ss:HTag size="small" type="info">{{ item.type }}</ss:HTag>
              <div class="cc-card-sub" style="margin-top: 4px">单位 {{ item.unit }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>使用方式：</b>
      开始采集前先选场次，所有通道数据自动挂到该场次下；同类实验可直接复制历史场次信息，
      只需修改日期、人员与轮次，避免重复填写。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="createVisible"
      title="新建实验场次"
      :sections="SCENE_DIALOG"
      submit-text="创建场次"
      tip="场次信息对应采集要求中的业务领域、实验日期与时段、人员、设备、任务、科目、轮次与实验条件。"
      @submit="onCreateSubmit"
    />
    <FormDialog
      v-model="copyVisible"
      title="复制历史场次"
      :sections="COPY_SCENE_DIALOG"
      submit-text="复制并创建"
      @submit="onCopySubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
