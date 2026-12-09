<script setup lang="ts">
  import { ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    EditPen,
    FolderChecked,
    Plus,
    Promotion,
    Refresh,
    Warning
  } from '@element-plus/icons-vue'
  import FormDialog from '../components/FormDialog.vue'
  import { PLAN_DIALOG } from '../components/schemas'

  interface PlanItem {
    name: string
    sources: number
    accessMode: string
    gatherMode: string
    scene: string
    conflict: string
    status: string
  }

  const plans = ref<PlanItem[]>([
    { name: '空战对抗-座舱全量采集方案', sources: 6, accessMode: '在线 + 离线', gatherMode: '实时 + 全量', scene: 'SC-2026-1118-03', conflict: '通过', status: '已下发' },
    { name: '生理负荷专项采集方案', sources: 3, accessMode: '在线', gatherMode: '实时', scene: 'SC-2026-1117-01', conflict: '通过', status: '已下发' },
    { name: '武器操控复盘采集方案', sources: 4, accessMode: '离线', gatherMode: '全量', scene: 'SC-2026-1116-01', conflict: '通过', status: '已冻结' },
    { name: '电子对抗增量采集方案', sources: 2, accessMode: '在线', gatherMode: '增量', scene: '-', conflict: '1 项冲突', status: '草稿' },
    { name: '飞行行为基线采集方案', sources: 5, accessMode: '在线 + 离线', gatherMode: '增量 + 实时', scene: '-', conflict: '1 项冲突', status: '草稿' }
  ])

  const currentPlan = ref<PlanItem>(plans.value[0])

  const planSources = [
    { name: '飞控数据流', type: 'UDP', mode: '实时', priority: '高' },
    { name: '传感器数据流', type: 'UDP', mode: '实时', priority: '高' },
    { name: '仿真场景数据', type: 'UDP', mode: '实时', priority: '中' },
    { name: '座舱语音', type: '文件', mode: '离线', priority: '中' },
    { name: '前视视频', type: '文件', mode: '离线', priority: '低' },
    { name: '领域知识文本', type: 'UDP', mode: '实时', priority: '低' }
  ]

  const checks = [
    { level: '通过', text: '端口 51001 - 51008 无重复占用' },
    { level: '通过', text: '目标表 / 资料集绑定关系完整' },
    { level: '警告', text: '生理通道 51007 与「生理负荷专项采集方案」共用端口，建议错峰启动' }
  ]

  const statusType = (status: string) =>
    status === '已下发' ? 'success' : status === '已冻结' ? 'primary' : 'info'

  const conflictType = (conflict: string) => (conflict === '通过' ? 'success' : 'danger')

  const planVisible = ref(false)
  const planInitial = ref<Record<string, any>>({})

  const openCreate = () => {
    planInitial.value = {}
    planVisible.value = true
  }

  const openEdit = (row: PlanItem) => {
    planInitial.value = {
      name: row.name,
      scene: row.scene === '-' ? '' : row.scene,
      accessMode: row.accessMode,
      gatherModes: row.gatherMode.split(' + '),
      sources: ['飞控数据流', '传感器数据流'],
      checkConflict: row.conflict === '通过',
      schedule: '手动',
      publishNow: false,
      autoStart: false
    }
    planVisible.value = true
  }

  const onPlanSubmit = () => {
    planVisible.value = false
    ElMessage.success('采集方案已保存（演示数据，未接后端）')
  }

  const publishPlan = (row: PlanItem) => {
    ElMessageBox.confirm(
      `将先执行冲突检查，通过后冻结配置并下发到 ${row.sources} 个数据源。确认下发「${row.name}」吗？`,
      '下发采集方案',
      { confirmButtonText: '确认下发', cancelButtonText: '取消', type: 'warning' }
    ).then(() => ElMessage.success('方案已下发（演示数据，未接后端）')).catch(() => {})
  }

  const checkConflicts = () => {
    ElMessageBox.alert(
      '1. 端口 51001 - 51008：通过\n2. 资料集 / 目标表绑定：通过\n3. 生理通道 51007 与「生理负荷专项采集方案」共用端口：警告',
      '冲突检查结果',
      { confirmButtonText: '知道了', type: 'warning' }
    )
  }
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多源采集方案</h3>
        <p>
          把多个数据源编排为一个采集方案，统一配置接入模式（离线 / 在线）与采集方式（全量 / 增量 / 实时），
          下发前自动做端口、资料集与目标表冲突检查。
        </p>
      </div>
      <div class="cc-actions">
        <ss:HButton size="small" type="primary" :icon="Plus" @click="openCreate">
          新建采集方案
        </ss:HButton>
        <ss:HButton size="small" :icon="Refresh" @click="checkConflicts">冲突检查</ss:HButton>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">
          <ss:HIcon><FolderChecked /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">12</div>
          <div class="cc-stat-label">采集方案</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">
          <ss:HIcon><Promotion /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">5</div>
          <div class="cc-stat-label">已下发</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">
          <ss:HIcon><EditPen /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">4</div>
          <div class="cc-stat-label">草稿</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">
          <ss:HIcon><Warning /></ss:HIcon>
        </div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">2</div>
          <div class="cc-stat-label">待处理冲突</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>采集方案</h4>
          <span class="cc-card-sub">共 {{ plans.length }} 个</span>
        </div>
        <div class="cc-table">
          <ss:HGridPanel
            :data="plans"
            border
            height="100%"
            highlight-current-row
            @row-click="(row: PlanItem) => (currentPlan = row)"
          >
            <ss:HGridColumn prop="name" label="方案名称" min-width="220" show-overflow-tooltip />
            <ss:HGridColumn prop="sources" label="数据源" width="80" align="right" />
            <ss:HGridColumn prop="accessMode" label="接入模式" width="130" />
            <ss:HGridColumn prop="gatherMode" label="采集方式" width="130" />
            <ss:HGridColumn prop="scene" label="关联场次" width="150" />
            <ss:HGridColumn prop="conflict" label="冲突检查" width="100" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="conflictType(row.conflict)">{{ row.conflict }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <ss:HTag size="small" :type="statusType(row.status)">{{ row.status }}</ss:HTag>
              </template>
            </ss:HGridColumn>
            <ss:HGridColumn label="操作" width="150" fixed="right" align="center">
              <template #default="{ row }">
                <ss:HButton size="small" @click.stop="openEdit(row)">编辑</ss:HButton>
                <ss:HButton
                  size="small"
                  type="primary"
                  style="margin-left: 5px"
                  @click.stop="publishPlan(row)"
                >
                  下发
                </ss:HButton>
              </template>
            </ss:HGridColumn>
          </ss:HGridPanel>
        </div>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>方案详情</h4>
          <ss:HTag size="small" :type="statusType(currentPlan.status)">{{ currentPlan.status }}</ss:HTag>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">方案名称</span>
          <span class="cc-kv-value">{{ currentPlan.name }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">关联场次</span>
          <span class="cc-kv-value">{{ currentPlan.scene }}</span>
        </div>
        <div class="cc-kv">
          <span class="cc-kv-label">接入 / 采集</span>
          <span class="cc-kv-value">{{ currentPlan.accessMode }} · {{ currentPlan.gatherMode }}</span>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>方案内数据源</h4>
          <span class="cc-card-sub">{{ planSources.length }} 个</span>
        </div>
        <div class="cc-list">
          <div v-for="item in planSources" :key="item.name" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-title">{{ item.name }}</div>
              <div class="cc-list-desc">{{ item.type }} · {{ item.mode }}</div>
            </div>
            <ss:HTag size="small" type="info">优先级 {{ item.priority }}</ss:HTag>
          </div>
        </div>

        <div class="cc-card-head" style="margin-top: 14px">
          <h4>冲突检查结果</h4>
          <span class="cc-card-sub">下发前自动执行</span>
        </div>
        <div class="cc-list">
          <div v-for="check in checks" :key="check.text" class="cc-list-item">
            <div class="cc-list-main">
              <div class="cc-list-desc">{{ check.text }}</div>
            </div>
            <ss:HTag size="small" :type="check.level === '通过' ? 'success' : 'warning'">
              {{ check.level }}
            </ss:HTag>
          </div>
        </div>
      </div>
    </div>

    <div class="cc-tip">
      <b>下发规则：</b>
      方案通过冲突检查后先冻结配置，再一键下发到各采集通道；已下发的方案如需修改，要先停止采集并解冻。
      <span class="cc-muted">（演示数据，未接后端）</span>
    </div>

    <FormDialog
      v-model="planVisible"
      title="采集方案"
      :sections="PLAN_DIALOG"
      :initial="planInitial"
      submit-text="保存方案"
      width="920px"
      @submit="onPlanSubmit"
    />
  </div>
</template>

<style scoped src="../common.css"></style>
