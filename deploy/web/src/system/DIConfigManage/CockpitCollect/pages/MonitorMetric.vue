<script setup lang="ts">
  import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, TrendCharts } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const breach = ref(0)
  const channelOptions = ref<any[]>([])
  const tagOptions = ref<any[]>([])
  const dialogVisible = ref(false)
  const form = reactive<any>({})
  const levels = ['提示', '警告', '严重']
  const current = ref<any>(null)

  const load = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const data: any = await cc.metricList()
      rows.value = data.rows || []
      breach.value = data.breach || 0
      if (current.value) {
        current.value = rows.value.find((item) => item.metric_id === current.value.metric_id) || current.value
      }
    } catch (e: any) {
      if (!silent) ElMessage.error(e?.message || '加载监控指标失败')
    } finally {
      loading.value = false
    }
  }

  const loadRefs = async () => {
    const [channels, tags]: any[] = await Promise.all([cc.channelOptions(), cc.tagList({})])
    channelOptions.value = channels.options || []
    tagOptions.value = tags.rows || []
  }

  const preview = async () => {
    try {
      await cc.metricPreview('')
      ElMessage.success('已执行一次实时采样')
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '采样失败')
    }
  }

  const openForm = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      metric_id: row?.metric_id || '',
      metric_name: row?.metric_name || '',
      channel_id: row?.channel_id || channelOptions.value[0]?.value || '',
      tag_code: row?.tag_code || '',
      unit: row?.unit || '',
      threshold_min: row?.threshold_min ?? '',
      threshold_max: row?.threshold_max ?? '',
      level: row?.level || '警告',
      window_sec: row?.window_sec ?? 5,
      enabled: row?.enabled ?? 1,
      remark: row?.remark || ''
    })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.metric_name) return ElMessage.warning('请填写指标名称')
    if (!form.channel_id) return ElMessage.warning('请选择关联通道')
    try {
      await cc.metricSave({ ...form })
      ElMessage.success('指标已保存')
      dialogVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const remove = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除指标「${row.metric_name}」？`, '提示', { type: 'warning' })
      await cc.metricDelete(row.metric_id)
      ElMessage.success('已删除')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  const selectRow = (row: any) => {
    current.value = row
  }

  /** 把采样点转成 SVG 折线，越界区间以红色高亮 */
  const sparkline = (row: any) => {
    const series = row.series || []
    if (series.length < 2) return ''
    const values = series.map((point: any) => Number(point.v || 0))
    const min = Math.min(...values)
    const max = Math.max(...values)
    const span = max - min || 1
    return series
      .map((point: any, index: number) => {
        const x = (index / (series.length - 1)) * 160
        const y = 34 - ((Number(point.v || 0) - min) / span) * 30
        return `${x.toFixed(1)},${y.toFixed(1)}`
      })
      .join(' ')
  }

  const latest = (row: any) => {
    const series = row.series || []
    return series.length ? Number(series[series.length - 1].v) : row.current_value
  }

  const stats = computed(() => ({
    total: rows.value.length,
    breach: breach.value,
    noData: rows.value.filter((row) => row.state === '无数据').length,
    enabled: rows.value.filter((row) => row.enabled === 1).length
  }))

  let timer: any = null
  onMounted(async () => {
    await loadRefs()
    await load()
    timer = setInterval(() => load(true), 3000)
  })
  onUnmounted(() => timer && clearInterval(timer))
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>监控指标设置与实时预览</h3>
        <p>
          指标值优先取自报文解析结果中的测点值，无解析数据时退化为通道真实接收速率；每 2 秒采样一次并绘制曲线，
          越界即生成分级告警，回到阈值区间自动恢复。
        </p>
      </div>
      <div class="cc-actions">
        <el-button :icon="TrendCharts" type="warning" size="small" @click="preview">立即采样</el-button>
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm()">新增指标</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.total }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.total }}</div>
          <div class="cc-stat-label">指标总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ stats.enabled }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.enabled }}</div>
          <div class="cc-stat-label">启用中</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">{{ stats.breach }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.breach }}</div>
          <div class="cc-stat-label">当前越界</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">{{ stats.noData }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.noData }}</div>
          <div class="cc-stat-label">无数据</div>
        </div>
      </div>
    </div>

    <div class="cc-card">
      <div class="cc-card-head">
        <h4>指标与实时曲线</h4>
        <span class="cc-card-sub">曲线为最近 120 个真实采样点</span>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table" @row-click="selectRow">
        <el-table-column prop="metric_name" label="指标" min-width="160" show-overflow-tooltip />
        <el-table-column prop="channel_name" label="通道" min-width="150" show-overflow-tooltip />
        <el-table-column prop="tag_code" label="测点标识" width="130" />
        <el-table-column label="当前值" width="110">
          <template #default="{ row }">
            <span :class="row.state === '越界' ? 'cc-danger' : ''">{{ latest(row) ?? '-' }}</span>
            <span class="cc-muted"> {{ row.unit }}</span>
          </template>
        </el-table-column>
        <el-table-column label="阈值区间" width="150">
          <template #default="{ row }">[{{ row.threshold_min ?? '-' }}, {{ row.threshold_max ?? '-' }}]</template>
        </el-table-column>
        <el-table-column label="实时曲线" width="190">
          <template #default="{ row }">
            <svg width="170" height="38" viewBox="0 0 170 38">
              <polyline
                :points="sparkline(row)"
                fill="none"
                :stroke="row.state === '越界' ? '#ef4444' : '#4a7dff'"
                stroke-width="1.5"
              />
            </svg>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.state === '越界' ? 'danger' : row.state === '无数据' ? 'info' : 'success'">
              {{ row.state }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="告警级别" width="96" />
        <el-table-column prop="window_sec" label="统计窗口" width="92" />
        <el-table-column label="启用" width="76">
          <template #default="{ row }">
            <el-tag size="small" :type="row.enabled === 1 ? 'success' : 'info'" effect="plain">
              {{ row.enabled === 1 ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="openForm(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click.stop="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.metric_id ? '编辑监控指标' : '新增监控指标'" width="640px" destroy-on-close>
      <el-form :model="form" label-width="96px" size="small">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="指标名称" required><el-input v-model="form.metric_name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="关联通道" required>
              <el-select v-model="form.channel_id" style="width: 100%" filterable>
                <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="测点标识">
              <el-select v-model="form.tag_code" style="width: 100%" filterable allow-create clearable placeholder="留空按通道速率">
                <el-option v-for="item in tagOptions" :key="item.tag_code" :label="`${item.tag_code} ${item.tag_name}`" :value="item.tag_code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="单位"><el-input v-model="form.unit" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="下限"><el-input v-model="form.threshold_min" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="上限"><el-input v-model="form.threshold_max" /></el-form-item></el-col>
          <el-col :span="8">
            <el-form-item label="级别">
              <el-select v-model="form.level" style="width: 100%">
                <el-option v-for="item in levels" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="统计窗口(s)"><el-input v-model="form.window_sec" /></el-form-item></el-col>
          <el-col :span="8">
            <el-form-item label="启用">
              <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
