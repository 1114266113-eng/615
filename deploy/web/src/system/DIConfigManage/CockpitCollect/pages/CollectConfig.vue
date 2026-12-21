<script setup lang="ts">
  import { onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const summary = ref<any>({})
  const channelOptions = ref<any[]>([])
  const filter = reactive({ mode: '', state: '' })
  const dialogVisible = ref(false)
  const form = reactive<any>({})

  const modes = [
    { label: '全量采集', value: 'FULL' },
    { label: '增量采集', value: 'INCREMENT' },
    { label: '实时采集', value: 'REALTIME' }
  ]

  const load = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const data: any = await cc.taskList(filter)
      rows.value = data.rows || []
      summary.value = data
    } catch (e: any) {
      if (!silent) ElMessage.error(e?.message || '加载采集任务失败')
    } finally {
      loading.value = false
    }
  }

  const loadChannels = async () => {
    try {
      const data: any = await cc.channelOptions()
      channelOptions.value = data.options || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载通道失败')
    }
  }

  const openForm = () => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, { task_name: '', mode: 'REALTIME', channel_id: channelOptions.value[0]?.value || '' })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.channel_id) return ElMessage.warning('请选择数据源通道')
    try {
      await cc.taskCreate({ ...form })
      ElMessage.success('采集任务已创建并开始执行')
      dialogVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '创建任务失败')
    }
  }

  const act = async (row: any, type: 'pause' | 'resume' | 'stop') => {
    try {
      if (type === 'stop') {
        await ElMessageBox.confirm(`确认结束任务「${row.task_name}」？`, '提示', { type: 'warning' })
      }
      const map = { pause: cc.taskPause, resume: cc.taskResume, stop: cc.taskStop }
      await map[type](row.task_id)
      ElMessage.success('操作成功')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '操作失败')
    }
  }

  const stateType = (state: string) => {
    if (state === '已完成') return 'success'
    if (state === '已失败') return 'danger'
    if (state === '已暂停') return 'info'
    return 'warning'
  }

  const progress = (row: any) => {
    const total = Number(row.total_count || 0)
    return total > 0 ? 100 : 0
  }

  let timer: any = null
  onMounted(async () => {
    await loadChannels()
    load()
    timer = setInterval(() => load(true), 3000)
  })
  onUnmounted(() => timer && clearInterval(timer))
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>全量 / 增量 / 实时采集</h3>
        <p>
          全量任务对目录与只读库执行一次性拉取，增量任务按位点游标持续补拉，实时任务旁路接收流式通道并统计速率。
          任务进度、位点与条数均来自真实执行结果。
        </p>
      </div>
      <div class="cc-actions">
        <el-select v-model="filter.mode" placeholder="模式" clearable size="small" style="width: 110px" @change="load()">
          <el-option v-for="item in modes" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm()">新建采集任务</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ summary.total || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.total || 0 }}</div>
          <div class="cc-stat-label">任务总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ summary.running || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.running || 0 }}</div>
          <div class="cc-stat-label">执行中</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">{{ rows.filter((row) => row.state === '已完成').length }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ rows.filter((row) => row.state === '已完成').length }}</div>
          <div class="cc-stat-label">已完成</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">{{ rows.filter((row) => row.state === '已失败').length }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ rows.filter((row) => row.state === '已失败').length }}</div>
          <div class="cc-stat-label">失败 / 待处理</div>
        </div>
      </div>
    </div>

    <div class="cc-card">
      <div class="cc-card-head">
        <h4>采集任务</h4>
        <span class="cc-card-sub">每 3 秒刷新实时进度</span>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table">
        <el-table-column prop="task_name" label="任务名称" min-width="190" show-overflow-tooltip />
        <el-table-column prop="channel_name" label="数据源通道" min-width="150" show-overflow-tooltip />
        <el-table-column prop="mode" label="模式" width="96" />
        <el-table-column label="状态" width="106">
          <template #default="{ row }">
            <el-tag size="small" :type="stateType(row.state)">{{ row.state }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="已采集" width="100">
          <template #default="{ row }">{{ row.insert_count || 0 }} 条</template>
        </el-table-column>
        <el-table-column label="进度" width="150">
          <template #default="{ row }">
            <el-progress :percentage="progress(row)" :status="row.state === '已失败' ? 'exception' : undefined" />
          </template>
        </el-table-column>
        <el-table-column prop="checkpoint" label="位点" min-width="150" show-overflow-tooltip />
        <el-table-column prop="message" label="执行信息" min-width="200" show-overflow-tooltip />
        <el-table-column prop="updated_at" label="更新时间" width="150" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.state.endsWith('中')" link type="warning" size="small" @click="act(row, 'pause')">
              暂停
            </el-button>
            <el-button v-if="row.state === '已暂停'" link type="success" size="small" @click="act(row, 'resume')">
              继续
            </el-button>
            <el-button v-if="row.state.endsWith('中') || row.state === '已暂停'" link type="danger" size="small" @click="act(row, 'stop')">
              结束
            </el-button>
            <span v-if="row.state === '已完成' || row.state === '已失败'" class="cc-muted">-</span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" title="新建采集任务" width="560px" destroy-on-close>
      <el-form :model="form" label-width="92px" size="small">
        <el-form-item label="任务名称">
          <el-input v-model="form.task_name" placeholder="留空自动生成" />
        </el-form-item>
        <el-form-item label="数据源通道" required>
          <el-select v-model="form.channel_id" style="width: 100%" filterable>
            <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="采集模式">
          <el-radio-group v-model="form.mode">
            <el-radio-button v-for="item in modes" :key="item.value" :label="item.value">{{ item.label }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="关联场次">
          <el-input v-model="form.scene_code" placeholder="可选，如 SC-2026-1118-03" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submit">创建并执行</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
