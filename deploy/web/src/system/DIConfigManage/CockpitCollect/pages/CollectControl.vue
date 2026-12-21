<script setup lang="ts">
  import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, VideoPlay, VideoPause, Flag, CircleCheck } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const summary = ref<any>({})
  const current = ref<any>(null)
  const events = ref<any[]>([])
  const channelOptions = ref<any[]>([])
  const sceneOptions = ref<any[]>([])
  const planOptions = ref<any[]>([])

  const dialogVisible = ref(false)
  const form = reactive<any>({})
  const markForm = reactive<any>({ event_code: '', event_name: '', event_type: '手动', operator: '' })
  const hotkey = ref('F9')

  const load = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const data: any = await cc.sessionList()
      rows.value = data.rows || []
      summary.value = data
      if (current.value) {
        const refreshed = rows.value.find((item) => item.session_id === current.value.session_id)
        if (refreshed) current.value = refreshed
      }
    } catch (e: any) {
      if (!silent) ElMessage.error(e?.message || '加载采集会话失败')
    } finally {
      loading.value = false
    }
  }

  const loadRefs = async () => {
    const [channels, scenes, plans]: any[] = await Promise.all([
      cc.channelOptions(),
      cc.sceneOptions(),
      cc.planList({})
    ])
    channelOptions.value = channels.options || []
    sceneOptions.value = scenes.options || []
    planOptions.value = (plans.rows || []).filter((plan: any) => plan.state === '已下发')
  }

  const loadEvents = async () => {
    if (!current.value) return
    try {
      const data: any = await cc.eventList({ session_id: current.value.session_id, page: 1, size: 100 })
      events.value = data.rows || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载事件失败')
    }
  }

  const select = async (row: any) => {
    current.value = row
    await loadEvents()
  }

  const openForm = () => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      session_name: '',
      scene_code: sceneOptions.value[0]?.value || '',
      plan_id: planOptions.value[0]?.plan_id || '',
      channels: []
    })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.channels?.length) return ElMessage.warning('请选择参与采集的通道')
    try {
      const data: any = await cc.sessionCreate({ ...form })
      ElMessage.success('采集会话已创建（就绪）')
      dialogVisible.value = false
      await load()
      await select(data)
    } catch (e: any) {
      ElMessage.error(e?.message || '创建失败')
    }
  }

  const act = async (type: string) => {
    if (!current.value) return ElMessage.warning('请先选择采集会话')
    const map: Record<string, (id: string) => Promise<any>> = {
      start: cc.sessionStart,
      pause: cc.sessionPause,
      resume: cc.sessionResume,
      stop: cc.sessionStop,
      complete: cc.sessionComplete
    }
    try {
      if (type === 'stop' || type === 'complete') {
        await ElMessageBox.confirm(
          type === 'complete' ? '结束采集将执行时标对齐核验并生成总结报告，确认？' : '确认停止当前采集会话？',
          '提示',
          { type: 'warning' }
        )
      }
      const data: any = await map[type](current.value.session_id)
      ElMessage.success('操作成功')
      current.value = data
      await load()
      await loadEvents()
      if (type === 'complete' && data.report) {
        ElMessageBox.alert(
          `通道 ${data.report.channels.length} 个，事件 ${data.report.event_count} 条，告警 ${data.report.alarm_count} 条。${data.report.align_note}`,
          '场次采集总结',
          { type: data.report.aligned ? 'success' : 'warning' }
        )
      }
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '操作失败')
    }
  }

  const addMark = async (type = '手动') => {
    if (!current.value) return ElMessage.warning('请先选择采集会话')
    if (!markForm.event_name) return ElMessage.warning('请填写事件名称')
    try {
      await cc.eventAdd({
        session_id: current.value.session_id,
        event_code: markForm.event_code || `EVT-${Date.now()}`,
        event_name: markForm.event_name,
        event_type: type,
        source_type: type === '手动' ? '界面' : '快捷键',
        operator: markForm.operator || markForm.event_name,
        remark: ''
      })
      ElMessage.success('事件已打标')
      markForm.event_name = ''
      await loadEvents()
      await load(true)
    } catch (e: any) {
      ElMessage.error(e?.message || '打标失败')
    }
  }

  const removeEvent = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除事件「${row.event_name}」？`, '提示', { type: 'warning' })
      await cc.eventDelete(row.event_id)
      await loadEvents()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  const onKeydown = (event: KeyboardEvent) => {
    if (event.key === hotkey.value.replace('F', 'F') || event.key === hotkey.value) {
      if (!current.value || current.value.state !== '运行') return
      event.preventDefault()
      addMark('里程碑')
    }
  }

  const stateType = (state: string) => {
    if (state === '运行') return 'success'
    if (state === '暂停') return 'warning'
    if (state === '完成') return 'primary'
    if (state === '停止') return 'info'
    return 'info'
  }

  const durationText = (ms: any) => {
    const value = Number(ms || 0)
    const minutes = Math.floor(value / 60000)
    const seconds = Math.floor((value % 60000) / 1000)
    return `${minutes} 分 ${seconds} 秒`
  }

  const channelName = (channelId: string) =>
    channelOptions.value.find((item) => item.value === channelId)?.label || channelId

  const currentChannels = computed(() => current.value?.channels || [])

  let timer: any = null
  onMounted(async () => {
    await loadRefs()
    await load()
    window.addEventListener('keydown', onKeydown)
    timer = setInterval(() => load(true), 5000)
  })
  onUnmounted(() => {
    timer && clearInterval(timer)
    window.removeEventListener('keydown', onKeydown)
  })
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>采集进度控制与事件标记</h3>
        <p>
          会话状态机：就绪 → 运行 → 暂停 → 运行 → 停止 / 完成，所有迁移由服务端校验；开始/暂停/恢复会真实启停通道适配器。
          事件打标记录毫秒时间戳与微秒余量，运行中按 <b>{{ hotkey }}</b> 可快速标记里程碑。
        </p>
      </div>
      <div class="cc-actions">
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm">新建采集会话</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ summary.total || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.total || 0 }}</div>
          <div class="cc-stat-label">会话总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ summary.running || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.running || 0 }}</div>
          <div class="cc-stat-label">运行中</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">{{ current?.event_count || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ current?.event_count || 0 }}</div>
          <div class="cc-stat-label">当前会话事件</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">{{ durationText(current?.duration_ms) }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value" style="font-size: 15px">{{ durationText(current?.duration_ms) }}</div>
          <div class="cc-stat-label">当前会话时长</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>采集会话</h4>
          <span class="cc-card-sub">点击行切换当前会话</span>
        </div>
        <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table" highlight-current-row @row-click="select">
          <el-table-column prop="session_name" label="会话" min-width="180" show-overflow-tooltip />
          <el-table-column prop="scene_code" label="场次" width="140" />
          <el-table-column label="通道" width="72">
            <template #default="{ row }">{{ (row.channels || []).length }}</template>
          </el-table-column>
          <el-table-column label="状态" width="86">
            <template #default="{ row }">
              <el-tag size="small" :type="stateType(row.state)">{{ row.state }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="event_count" label="事件" width="70" />
          <el-table-column label="时长" width="100">
            <template #default="{ row }">{{ durationText(row.duration_ms) }}</template>
          </el-table-column>
          <el-table-column prop="started_at" label="开始时间" width="150" />
        </el-table>
      </div>

      <div class="cc-card is-scroll">
        <div class="cc-card-head">
          <h4>事件时间轴</h4>
          <span class="cc-card-sub">{{ events.length }} 条标记</span>
        </div>
        <div class="cc-actions" style="justify-content: flex-start; margin-bottom: 10px">
          <el-button :icon="VideoPlay" type="success" size="small" :disabled="!current || !['就绪', '暂停'].includes(current.state)" @click="act('start')">
            开始
          </el-button>
          <el-button :icon="VideoPause" type="warning" size="small" :disabled="!current || current.state !== '运行'" @click="act('pause')">
            暂停
          </el-button>
          <el-button size="small" :disabled="!current || current.state !== '暂停'" @click="act('resume')">恢复</el-button>
          <el-button :icon="CircleCheck" type="primary" size="small" :disabled="!current || ['停止', '完成'].includes(current.state)" @click="act('complete')">
            完成
          </el-button>
          <el-button type="danger" size="small" :disabled="!current || ['停止', '完成'].includes(current.state)" @click="act('stop')">
            停止
          </el-button>
        </div>
        <div v-if="current" class="cc-inline-tags" style="margin-bottom: 10px">
          <el-tag v-for="channel in currentChannels" :key="channel" size="small" effect="plain">{{ channelName(channel) }}</el-tag>
        </div>
        <div style="display: flex; gap: 8px; margin-bottom: 10px">
          <el-input v-model="markForm.event_name" size="small" placeholder="事件名称（如 进入目标区）" />
          <el-input v-model="markForm.operator" size="small" placeholder="操作人" style="width: 110px" />
          <el-input v-model="markForm.event_code" size="small" placeholder="编码" style="width: 110px" />
          <el-button :icon="Flag" type="primary" size="small" @click="addMark()">打标</el-button>
        </div>
        <el-timeline v-if="events.length">
          <el-timeline-item
            v-for="event in events"
            :key="event.event_id"
            :timestamp="event.mark_time + '.' + String(event.mark_micros || 0).padStart(3, '0')"
            placement="top"
          >
            <div class="cc-list-title">
              {{ event.event_name }}
              <el-tag size="small" :type="event.event_type === '里程碑' ? 'success' : 'info'" style="margin-left: 6px">
                {{ event.event_type }}
              </el-tag>
              <el-button link type="danger" size="small" style="float: right" @click="removeEvent(event)">删除</el-button>
            </div>
            <div class="cc-list-desc">{{ event.source_type }} · {{ event.operator || '-' }} · {{ event.event_code }}</div>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="选择会话后展示事件时间轴" :image-size="70" />
      </div>
    </div>

    <el-dialog v-model="dialogVisible" title="新建采集会话" width="620px" destroy-on-close>
      <el-form :model="form" label-width="96px" size="small">
        <el-form-item label="会话名称"><el-input v-model="form.session_name" placeholder="留空自动生成" /></el-form-item>
        <el-form-item label="关联场次">
          <el-select v-model="form.scene_code" style="width: 100%" filterable allow-create>
            <el-option v-for="item in sceneOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="采集方案">
          <el-select v-model="form.plan_id" style="width: 100%" clearable placeholder="仅可选择已下发方案">
            <el-option v-for="item in planOptions" :key="item.plan_id" :label="item.plan_name" :value="item.plan_id" />
          </el-select>
        </el-form-item>
        <el-form-item label="参与通道" required>
          <el-select v-model="form.channels" multiple filterable style="width: 100%">
            <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <div class="cc-tip">点击“开始”会真实启动所选通道适配器；暂停/恢复会停止/重启适配器并保留位点。</div>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submit">创建会话</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
