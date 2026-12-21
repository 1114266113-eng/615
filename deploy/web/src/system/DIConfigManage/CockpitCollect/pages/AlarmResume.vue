<script setup lang="ts">
  import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Refresh, Warning, RefreshRight } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const tab = ref('alarm')
  const loading = ref(false)
  const alarms = ref<any[]>([])
  const summary = ref<any>({})
  const resumable = ref<any[]>([])
  const alarmTotal = ref(0)
  const page = ref(1)
  const size = ref(20)
  const filter = reactive({ level: '', status: '', channel_id: '', alarm_type: '' })
  const channelOptions = ref<any[]>([])

  const handleVisible = ref(false)
  const handleForm = reactive<any>({})
  const handleTypes = ['确认恢复', '断点续采', '转人工', '忽略']

  const resumeVisible = ref(false)
  const resumeForm = reactive<any>({})

  const loadAlarms = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const data: any = await cc.alarmList({ ...filter, page: page.value, size: size.value })
      alarms.value = data.rows || []
      summary.value = data.summary || {}
      alarmTotal.value = data.total || 0
    } catch (e: any) {
      if (!silent) ElMessage.error(e?.message || '加载告警失败')
    } finally {
      loading.value = false
    }
  }

  const loadResumes = async () => {
    try {
      const data: any = await cc.resumeList({ page: 1, size: 50 })
      resumable.value = data.rows || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载续采记录失败')
    }
  }

  const load = () => (tab.value === 'alarm' ? loadAlarms() : loadResumes())

  const openHandle = (row: any) => {
    Object.keys(handleForm).forEach((key) => delete handleForm[key])
    Object.assign(handleForm, {
      alarm_id: row.alarm_id,
      handle_type: row.level === 'P1' ? '断点续采' : '确认恢复',
      handle_desc: '',
      handler: 'admin',
      alarm: row
    })
    handleVisible.value = true
  }

  const submitHandle = async () => {
    if (!handleForm.handle_desc) return ElMessage.warning('请填写处理说明')
    try {
      const data: any = await cc.alarmHandle({ ...handleForm })
      ElMessage.success(data.resume_id ? '已处置并创建断点续采任务' : '告警已处置')
      handleVisible.value = false
      await loadAlarms()
      await loadResumes()
    } catch (e: any) {
      ElMessage.error(e?.message || '处置失败')
    }
  }

  const openResume = () => {
    Object.assign(resumeForm, {
      channel_id: channelOptions.value[0]?.value || '',
      from_position: '',
      dedup_mode: '按帧计数',
      remark: ''
    })
    resumeVisible.value = true
  }

  const submitResume = async () => {
    if (!resumeForm.channel_id) return ElMessage.warning('请选择通道')
    try {
      await cc.resumeCreate({ ...resumeForm })
      ElMessage.success('续采任务已创建，请在列表执行')
      resumeVisible.value = false
      await loadResumes()
    } catch (e: any) {
      ElMessage.error(e?.message || '创建失败')
    }
  }

  const execute = async (row: any) => {
    try {
      const data: any = await cc.resumeExecute(row.resume_id)
      ElMessage.success(`补采完成：补偿 ${data.compensated} 条，重复 ${data.duplicate} 条`)
      await loadResumes()
      await loadAlarms(true)
    } catch (e: any) {
      ElMessage.error(e?.message || '执行失败')
    }
  }

  const levelType = (level: string) => (level === 'P1' ? 'danger' : level === 'P2' ? 'warning' : 'info')

  const stats = computed(() => ({
    pending: summary.value.pending || 0,
    p1: summary.value.p1 || 0,
    p2: summary.value.p2 || 0,
    total: summary.value.total || 0
  }))

  let timer: any = null
  onMounted(async () => {
    const channels: any = await cc.channelOptions()
    channelOptions.value = channels.options || []
    await loadAlarms()
    await loadResumes()
    timer = setInterval(() => loadAlarms(true), 5000)
  })
  onUnmounted(() => timer && clearInterval(timer))
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>采集异常预警与断点续采</h3>
        <p>
          双判据异常识别：链路通断与数据静默，叠加指标阈值越界、磁盘余量与解析失败。
          告警分级 P1/P2/P3，60 秒内同类合并；选择“断点续采”会按通道位点执行真实补采并统计重复条数。
        </p>
      </div>
      <div class="cc-actions">
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button type="primary" :icon="RefreshRight" size="small" @click="openResume">新建续采</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">{{ stats.pending }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.pending }}</div>
          <div class="cc-stat-label">待处理告警</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">{{ stats.p1 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.p1 }}</div>
          <div class="cc-stat-label">P1 严重</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.p2 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.p2 }}</div>
          <div class="cc-stat-label">P2 警告</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">{{ stats.total }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.total }}</div>
          <div class="cc-stat-label">累计告警</div>
        </div>
      </div>
    </div>

    <el-tabs v-model="tab" class="cc-card" style="padding: 8px 14px; flex: 1; min-height: 0" @tab-change="load">
      <el-tab-pane label="异常预警" name="alarm">
        <div style="display: flex; gap: 8px; margin-bottom: 8px">
          <el-select v-model="filter.level" size="small" placeholder="级别" clearable style="width: 100px" @change="loadAlarms">
            <el-option label="P1" value="P1" />
            <el-option label="P2" value="P2" />
            <el-option label="P3" value="P3" />
          </el-select>
          <el-select v-model="filter.status" size="small" placeholder="状态" clearable style="width: 110px" @change="loadAlarms">
            <el-option label="待处理" value="待处理" />
            <el-option label="已确认" value="已确认" />
            <el-option label="已恢复" value="已恢复" />
            <el-option label="已忽略" value="已忽略" />
          </el-select>
          <el-select v-model="filter.alarm_type" size="small" placeholder="类型" clearable style="width: 120px" @change="loadAlarms">
            <el-option label="链路中断" value="链路中断" />
            <el-option label="数据静默" value="数据静默" />
            <el-option label="阈值越界" value="阈值越界" />
            <el-option label="磁盘不足" value="磁盘不足" />
          </el-select>
          <el-select v-model="filter.channel_id" size="small" placeholder="通道" clearable style="width: 180px" @change="loadAlarms">
            <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </div>
        <el-table :data="alarms" v-loading="loading" size="small" height="calc(100vh - 420px)" class="cc-table">
          <el-table-column label="级别" width="76">
            <template #default="{ row }">
              <el-tag size="small" :type="levelType(row.level)">{{ row.level }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="alarm_type" label="类型" width="110" />
          <el-table-column prop="channel_name" label="通道" min-width="150" show-overflow-tooltip />
          <el-table-column prop="message" label="告警内容" min-width="280" show-overflow-tooltip />
          <el-table-column label="当前值" width="96">
            <template #default="{ row }">{{ row.value ?? '-' }}</template>
          </el-table-column>
          <el-table-column prop="threshold_text" label="判据" width="130" show-overflow-tooltip />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === '待处理' ? 'warning' : row.status === '已恢复' ? 'success' : 'info'">
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="occurred_at" label="发生时间" width="150" />
          <el-table-column prop="handler" label="处理人" width="90" />
          <el-table-column prop="handle_type" label="处理方式" width="110" />
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" :disabled="row.status !== '待处理'" @click="openHandle(row)">
                处置
              </el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="cc-footer-bar" style="margin-top: 8px">
          <span>共 {{ alarmTotal }} 条</span>
          <el-pagination v-model:current-page="page" :page-size="size" :total="alarmTotal" layout="prev, pager, next" small @current-change="loadAlarms" />
          <span class="cc-muted">告警由监控循环按真实运行态生成，恢复后自动关闭</span>
        </div>
      </el-tab-pane>

      <el-tab-pane label="断点续采" name="resume">
        <el-table :data="resumable" size="small" height="calc(100vh - 400px)" class="cc-table">
          <el-table-column prop="channel_name" label="通道" min-width="160" show-overflow-tooltip />
          <el-table-column prop="from_position" label="起始位点" min-width="150" show-overflow-tooltip />
          <el-table-column prop="to_position" label="结束位点" min-width="150" show-overflow-tooltip />
          <el-table-column prop="dedup_mode" label="去重方式" width="110" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="row.state === '已完成' ? 'success' : row.state === '失败' ? 'danger' : 'warning'">
                {{ row.state }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="compensated" label="补偿条数" width="100" />
          <el-table-column prop="duplicate" label="重复条数" width="100" />
          <el-table-column prop="message" label="执行信息" min-width="240" show-overflow-tooltip />
          <el-table-column prop="created_at" label="创建时间" width="150" />
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" :disabled="row.state === '已完成'" @click="execute(row)">执行</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="handleVisible" title="告警处置" width="600px" destroy-on-close>
      <div v-if="handleForm.alarm">
        <div class="cc-kv"><span class="cc-kv-label">告警</span><span class="cc-kv-value">{{ handleForm.alarm.message }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">通道</span><span class="cc-kv-value">{{ handleForm.alarm.channel_name }}</span></div>
      </div>
      <el-form :model="handleForm" label-width="92px" size="small" style="margin-top: 12px">
        <el-form-item label="处理方式">
          <el-radio-group v-model="handleForm.handle_type">
            <el-radio v-for="item in handleTypes" :key="item" :label="item">{{ item }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理人"><el-input v-model="handleForm.handler" /></el-form-item>
        <el-form-item label="处理说明" required>
          <el-input v-model="handleForm.handle_desc" type="textarea" :rows="3" placeholder="记录处置动作与结论" />
        </el-form-item>
        <div v-if="handleForm.handle_type === '断点续采'" class="cc-tip">
          将按通道当前位点创建续采任务：JDBC 按游标重拉、目录全量重扫、流式通道按时间窗回补统计。
        </div>
      </el-form>
      <template #footer>
        <el-button size="small" @click="handleVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitHandle">提交处置</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resumeVisible" title="新建断点续采" width="560px" destroy-on-close>
      <el-form :model="resumeForm" label-width="96px" size="small">
        <el-form-item label="通道" required>
          <el-select v-model="resumeForm.channel_id" style="width: 100%" filterable>
            <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="起始位点">
          <el-input v-model="resumeForm.from_position" placeholder="留空取通道当前位点" />
        </el-form-item>
        <el-form-item label="去重方式">
          <el-select v-model="resumeForm.dedup_mode" style="width: 100%">
            <el-option label="按帧计数" value="按帧计数" />
            <el-option label="按时间窗" value="按时间窗" />
            <el-option label="按位点哈希" value="按位点哈希" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="resumeForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="resumeVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitResume">创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
