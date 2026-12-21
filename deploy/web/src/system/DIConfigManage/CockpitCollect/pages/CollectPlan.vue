<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, CircleCheck, Promotion } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const published = ref(0)
  const channelOptions = ref<any[]>([])
  const sceneOptions = ref<any[]>([])
  const keyword = ref('')
  const stateFilter = ref('')

  const dialogVisible = ref(false)
  const form = reactive<any>({})
  const checkVisible = ref(false)
  const checkResult = ref<any>({ items: [] })

  const states = ['草稿', '已校验', '已下发', '已撤回']
  const accessModes = ['在线', '离线', '在线 + 离线']
  const gatherOptions = ['全量', '增量', '实时']
  const priorities = ['按通道', '按数据量']
  const schedules = ['手动', '定时']

  const load = async () => {
    loading.value = true
    try {
      const data: any = await cc.planList({ keyword: keyword.value, state: stateFilter.value })
      rows.value = data.rows || []
      published.value = data.published || 0
    } catch (e: any) {
      ElMessage.error(e?.message || '加载采集方案失败')
    } finally {
      loading.value = false
    }
  }

  const loadRefs = async () => {
    const [channels, scenes]: any[] = await Promise.all([cc.channelOptions(), cc.sceneOptions()])
    channelOptions.value = channels.options || []
    sceneOptions.value = scenes.options || []
  }

  const openForm = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      plan_id: row?.plan_id || '',
      plan_name: row?.plan_name || '',
      scene_code: row?.scene_code || sceneOptions.value[0]?.value || '',
      access_mode: row?.access_mode || '在线 + 离线',
      gather_modes: row?.gather_modes ? String(row.gather_modes).split('、') : ['实时'],
      channels: row?.channels ? [...row.channels] : [],
      priority_policy: row?.priority_policy || '按通道',
      schedule_type: row?.schedule_type || '手动',
      cron: row?.cron_text || '',
      remark: row?.remark || ''
    })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.plan_name) return ElMessage.warning('请填写方案名称')
    if (!form.channels?.length) return ElMessage.warning('请至少选择一个数据源通道')
    if (!form.gather_modes?.length) return ElMessage.warning('请选择采集方式')
    try {
      await cc.planSave({ ...form })
      ElMessage.success('方案已保存为草稿，请执行自检')
      dialogVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const selfCheck = async (row: any) => {
    try {
      const data: any = await cc.planCheck(row.plan_id)
      checkResult.value = data
      checkVisible.value = true
      ElMessage[data.passed ? 'success' : 'warning'](data.passed ? '自检通过，可下发' : '自检未通过，已回退到草稿')
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '自检失败')
    }
  }

  const publish = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认下发方案「${row.plan_name}」？`, '提示', { type: 'warning' })
      await cc.planPublish(row.plan_id)
      ElMessage.success('方案已下发')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '下发失败')
    }
  }

  const withdraw = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认撤下方案「${row.plan_name}」？`, '提示', { type: 'warning' })
      await cc.planWithdraw(row.plan_id)
      ElMessage.success('方案已撤下')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '撤下失败')
    }
  }

  const remove = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除方案「${row.plan_name}」？`, '提示', { type: 'warning' })
      await cc.planDelete(row.plan_id)
      ElMessage.success('已删除')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  const stateType = (state: string) => {
    if (state === '已下发') return 'success'
    if (state === '已校验') return 'primary'
    if (state === '已撤回') return 'warning'
    return 'info'
  }

  const channelName = (channelId: string) =>
    channelOptions.value.find((item) => item.value === channelId)?.label || channelId

  const stats = computed(() => ({
    total: rows.value.length,
    published: published.value,
    validated: rows.value.filter((row) => row.state === '已校验').length,
    draft: rows.value.filter((row) => row.state === '草稿').length
  }))

  onMounted(async () => {
    await loadRefs()
    await load()
  })
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多源采集方案</h3>
        <p>
          方案编排采集方式、通道集合与优先级；下发前必须通过自检：通道连通性（一票否决）、存储空间余量、
          同场次已下发方案的通道占用冲突；下发与撤下均留痕记录操作人。
        </p>
      </div>
      <div class="cc-actions">
        <el-input v-model="keyword" size="small" placeholder="方案名称 / 场次" clearable style="width: 180px" @change="load" />
        <el-select v-model="stateFilter" size="small" placeholder="状态" clearable style="width: 110px" @change="load">
          <el-option v-for="item in states" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button :icon="Refresh" size="small" @click="load">刷新</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm()">新增方案</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.total }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.total }}</div>
          <div class="cc-stat-label">方案总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ stats.published }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.published }}</div>
          <div class="cc-stat-label">已下发</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">{{ stats.validated }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.validated }}</div>
          <div class="cc-stat-label">已校验待下发</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">{{ stats.draft }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.draft }}</div>
          <div class="cc-stat-label">草稿</div>
        </div>
      </div>
    </div>

    <div class="cc-card">
      <div class="cc-card-head">
        <h4>采集方案</h4>
        <span class="cc-card-sub">自检通过后状态变为“已校验”，方可下发</span>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table">
        <el-table-column prop="plan_name" label="方案名称" min-width="190" show-overflow-tooltip />
        <el-table-column prop="scene_code" label="关联场次" width="150" />
        <el-table-column prop="access_mode" label="接入方式" width="110" />
        <el-table-column prop="gather_modes" label="采集方式" width="130" />
        <el-table-column label="通道" min-width="220">
          <template #default="{ row }">
            <div class="cc-inline-tags">
              <el-tag v-for="channel in row.channels" :key="channel" size="small" effect="plain">
                {{ channelName(channel) }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="priority_policy" label="优先级" width="96" />
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag size="small" :type="stateType(row.state)">{{ row.state }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="70" />
        <el-table-column prop="published_by" label="下发人" width="90" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openForm(row)">
              {{ row.state === '已下发' ? '查看' : '编辑' }}
            </el-button>
            <el-button link type="warning" size="small" :icon="CircleCheck" @click="selfCheck(row)">自检</el-button>
            <el-button v-if="row.state !== '已下发'" link type="success" size="small" :icon="Promotion" @click="publish(row)">
              下发
            </el-button>
            <el-button v-if="row.state === '已下发'" link size="small" @click="withdraw(row)">撤下</el-button>
            <el-button v-if="row.state !== '已下发'" link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.plan_id ? '编辑采集方案' : '新增采集方案'" width="760px" destroy-on-close>
      <el-form :model="form" label-width="100px" size="small">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="方案名称" required><el-input v-model="form.plan_name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="关联场次">
              <el-select v-model="form.scene_code" style="width: 100%" filterable allow-create>
                <el-option v-for="item in sceneOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="接入方式">
              <el-select v-model="form.access_mode" style="width: 100%">
                <el-option v-for="item in accessModes" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="采集方式">
              <el-checkbox-group v-model="form.gather_modes">
                <el-checkbox v-for="item in gatherOptions" :key="item" :label="item">{{ item }}</el-checkbox>
              </el-checkbox-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="数据源通道" required>
              <el-select v-model="form.channels" multiple filterable style="width: 100%">
                <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="优先级策略">
              <el-select v-model="form.priority_policy" style="width: 100%">
                <el-option v-for="item in priorities" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="调度方式">
              <el-select v-model="form.schedule_type" style="width: 100%">
                <el-option v-for="item in schedules" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="Cron"><el-input v-model="form.cron" placeholder="0 0/5 * * * ?" /></el-form-item>
          </el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submit">保存为草稿</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="checkVisible" title="方案自检结果" width="720px">
      <div class="cc-list">
        <div v-for="(item, index) in checkResult.items" :key="index" class="cc-list-item">
          <div class="cc-list-main">
            <div class="cc-list-title">
              {{ item.item }} · {{ item.target }}
              <el-tag size="small" :type="item.passed ? 'success' : 'danger'" style="margin-left: 6px">{{ item.result }}</el-tag>
            </div>
            <div class="cc-list-desc">{{ item.detail }}</div>
          </div>
        </div>
      </div>
      <div class="cc-tip" style="margin-top: 10px">
        自检结论：<b>{{ checkResult.passed ? '通过（可下发）' : '未通过（禁止下发）' }}</b>，检查时间 {{ checkResult.checked_at }}。
        连通性与存储空间为否决项。
      </div>
      <template #footer>
        <el-button size="small" @click="checkVisible = false">关闭</el-button>
        <el-button v-if="checkResult.passed" type="primary" size="small" @click="checkVisible = false; publish(checkResult.plan)">
          立即下发
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
