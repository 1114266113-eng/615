<script setup lang="ts">
  import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, Link, VideoPlay, VideoPause } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const summary = ref<any>({})
  const filter = reactive({ keyword: '', protocol: '', state: '' })
  const current = ref<any>(null)
  const probeResult = ref<any>(null)

  const dialogVisible = ref(false)
  const form = reactive<any>({})
  const protocols = ['UDP', 'DDS', 'MULTICAST', 'TCP', 'DIR', 'SFTP', 'JDBC', 'RTSP']
  const states = ['草稿', '已校验', '已启用', '隔离', '禁用']
  const dataSources = ['航电', '仿真', '行为', '生理', '领域知识']

  const isStream = computed(() => ['UDP', 'DDS', 'MULTICAST', 'TCP', 'RTSP'].includes(form.protocol))
  const isDir = computed(() => ['DIR', 'SFTP'].includes(form.protocol))
  const isDb = computed(() => form.protocol === 'JDBC')

  const load = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const data: any = await cc.sourceList(filter)
      rows.value = data.rows || []
      summary.value = data.summary || {}
      if (current.value) {
        current.value = rows.value.find((item) => item.channel_id === current.value.channel_id) || current.value
      }
    } catch (e: any) {
      if (!silent) ElMessage.error(e?.message || '加载数据源失败')
    } finally {
      loading.value = false
    }
  }

  const addressOf = (row: any) => {
    const protocol = row.protocol || 'UDP'
    if (['UDP', 'TCP', 'RTSP'].includes(protocol)) {
      return protocol === 'RTSP' ? `${row.host || '-'}:${row.local_port || 554}` : `:${row.local_port || '-'}`
    }
    if (protocol === 'MULTICAST') return `${row.host || '-'}:${row.local_port || '-'}`
    if (['DIR', 'SFTP'].includes(protocol)) return row.file_path || '-'
    if (protocol === 'JDBC') return row.db_url || '未配置'
    return `域 ${row.domain_id || '-'} / ${row.topic_name || '-'}`
  }

  const statusType = (state: string) => {
    if (state === '已启用') return 'success'
    if (state === '已校验') return 'primary'
    if (state === '隔离') return 'danger'
    if (state === '禁用') return 'info'
    return 'warning'
  }

  const formTitle = computed(() => (form.channel_id ? '编辑数据源' : '新增数据源'))

  const openForm = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      channel_id: row?.channel_id || '',
      channel_name: row?.channel_name || '',
      vendor: row?.vendor || '',
      data_source: row?.data_source || '航电',
      protocol: row?.protocol || 'UDP',
      local_port: row?.local_port || '',
      host: row?.host || '',
      file_path: row?.file_path || '',
      db_url: row?.db_url || '',
      db_user: row?.db_user || '',
      db_password: '',
      db_query: row?.db_query || '',
      db_incr_column: row?.db_incr_column || '',
      time_basis: row?.time_basis || '系统时间',
      data_format: row?.data_format || 'TEXT',
      remark: row?.remark || ''
    })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.channel_name) return ElMessage.warning('请填写数据源名称')
    if (['UDP', 'TCP', 'MULTICAST'].includes(form.protocol) && !form.local_port) {
      return ElMessage.warning('请填写监听端口')
    }
    if (isDir.value && !form.file_path) return ElMessage.warning('请填写落盘目录')
    if (isDb.value && (!form.db_url || !form.db_user)) return ElMessage.warning('请填写 JDBC 连接串与账号')
    try {
      await cc.sourceSave({ ...form })
      ElMessage.success('已保存，状态回到草稿，请重新试采校验')
      dialogVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  // 草稿态需先试采通过；已校验 / 禁用可直接启用（已取消双人授权）
  const canEnable = (row: any) => ['已校验', '禁用'].includes(row.src_state)

  const probe = async (row: any) => {
    try {
      probeResult.value = await cc.sourceProbe(row.channel_id)
      const passed = probeResult.value?.passed
      const state = probeResult.value?.src_state
      if (!passed) {
        ElMessage.warning(`连通性校验未通过：${probeResult.value?.detail || '请检查接入配置'}`)
      } else {
        ElMessage.success(`连通性校验通过（当前状态：${state}），可点击「启用」启动采集`)
      }
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '试采失败')
    }
  }

  const enable = async (row: any) => {
    try {
      await cc.sourceEnable(row.channel_id)
      ElMessage.success('数据源已启用，适配器已启动')
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '启用失败')
    }
  }

  const action = async (row: any, type: string) => {
    const map: Record<string, () => Promise<any>> = {
      disable: () => cc.sourceDisable(row.channel_id),
      isolate: () => cc.sourceIsolate(row.channel_id),
      unisolate: () => cc.sourceUnisolate(row.channel_id),
      start: () => cc.sourceStart(row.channel_id),
      stop: () => cc.sourceStop(row.channel_id),
      remove: () => cc.sourceDelete(row.channel_id)
    }
    try {
      if (type === 'remove') {
        await ElMessageBox.confirm(`确认删除数据源「${row.channel_name}」？`, '提示', { type: 'warning' })
      }
      await map[type]()
      ElMessage.success('操作成功')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '操作失败')
    }
  }

  const showDetail = (row: any) => {
    current.value = row
  }

  let timer: any = null
  onMounted(() => {
    load()
    timer = setInterval(() => load(true), 5000)
  })
  onUnmounted(() => timer && clearInterval(timer))
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>多源业务数据接入</h3>
        <p>
          六类业务源统一登记：协议适配（UDP / 组播 / TCP / DDS / 目录 / JDBC 只读 / RTSP）、连通性试采、
          状态流转（草稿 → 已校验 → 已启用 → 隔离 / 禁用）与位点台账，全部落到真实通道与报文表。
        </p>
      </div>
      <div class="cc-actions">
        <el-select v-model="filter.protocol" placeholder="协议" clearable size="small" style="width: 110px" @change="load()">
          <el-option v-for="item in protocols" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-model="filter.state" placeholder="状态" clearable size="small" style="width: 110px" @change="load()">
          <el-option v-for="item in states" :key="item" :label="item" :value="item" />
        </el-select>
        <el-input v-model="filter.keyword" placeholder="名称 / 通道 ID" clearable size="small" style="width: 170px" @change="load()" />
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm()">新增数据源</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue"><el-icon><Link /></el-icon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.total || 0 }}</div>
          <div class="cc-stat-label">数据源总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green"><el-icon><VideoPlay /></el-icon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.enabled || 0 }}</div>
          <div class="cc-stat-label">已启用</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple"><el-icon><VideoPause /></el-icon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.online || 0 }}</div>
          <div class="cc-stat-label">在线接收中</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange"><el-icon><Refresh /></el-icon></div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ summary.isolated || 0 }}</div>
          <div class="cc-stat-label">隔离待处置</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>数据源清单</h4>
          <span class="cc-card-sub">速率与报文数为真实接收统计，5 秒自动刷新</span>
        </div>
        <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table" @row-click="showDetail">
          <el-table-column prop="channel_name" label="数据源" min-width="150" show-overflow-tooltip>
            <template #default="{ row }">
              <div>{{ row.channel_name }}</div>
              <div class="cc-muted" style="font-size: 11px">{{ row.channel_id }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="protocol" label="协议" width="92" />
          <el-table-column label="地址" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ addressOf(row) }}</template>
          </el-table-column>
          <el-table-column prop="data_source" label="分类" width="86" />
          <el-table-column label="状态" width="86">
            <template #default="{ row }">
              <el-tag size="small" :type="statusType(row.src_state)">{{ row.src_state }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="运行" width="76">
            <template #default="{ row }">
              <el-tag size="small" :type="row.running ? 'success' : 'info'" effect="plain">
                {{ row.running ? '运行' : '停止' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="rate" label="速率(帧/s)" width="96" />
          <el-table-column prop="packets" label="接收帧" width="92" />
          <el-table-column prop="last_time" label="最近收数" width="150" />
          <el-table-column label="操作" width="178" fixed="right">
            <template #default="{ row }">
              <div class="cc-ops">
                <el-button link type="primary" size="small" @click.stop="probe(row)">试采</el-button>
                <el-button v-if="canEnable(row)" link type="success" size="small" @click.stop="enable(row)">
                  启用
                </el-button>
                <el-button v-if="row.src_state === '已启用'" link type="warning" size="small" @click.stop="action(row, 'disable')">
                  禁用
                </el-button>
                <el-button v-if="row.src_state === '已启用'" link type="danger" size="small" @click.stop="action(row, 'isolate')">
                  隔离
                </el-button>
                <el-button v-if="row.src_state === '隔离'" link type="success" size="small" @click.stop="action(row, 'unisolate')">
                  解除
                </el-button>
                <el-button link size="small" @click.stop="openForm(row)">编辑</el-button>
                <el-button v-if="row.src_state !== '已启用'" link type="danger" size="small" @click.stop="action(row, 'remove')">
                  删除
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="cc-card">
        <div class="cc-card-head">
          <h4>数据源详情</h4>
          <span class="cc-card-sub">点击左侧行查看</span>
        </div>
        <div v-if="current">
          <div class="cc-kv"><span class="cc-kv-label">名称</span><span class="cc-kv-value">{{ current.channel_name }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">协议</span><span class="cc-kv-value">{{ current.protocol }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">地址</span><span class="cc-kv-value">{{ addressOf(current) }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">时标口径</span><span class="cc-kv-value">{{ current.time_basis }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">状态</span><span class="cc-kv-value">{{ current.src_state }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">当前位点</span><span class="cc-kv-value">{{ current.checkpoint || '未产生位点' }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">最近校验</span><span class="cc-kv-value">{{ current.last_check_at || '-' }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">校验结论</span><span class="cc-kv-value">{{ current.last_check_msg || '-' }}</span></div>
          <div class="cc-kv"><span class="cc-kv-label">连续失败</span><span class="cc-kv-value">{{ current.consecutive_fail || 0 }} 次</span></div>
          <div class="cc-kv"><span class="cc-kv-label">异常信息</span><span class="cc-kv-value cc-danger">{{ current.last_error || '无' }}</span></div>
          <div class="cc-tip" style="margin-top: 10px">
            试采会按协议执行真实探测：UDP 端口绑定、TCP 端口监听、组播加入、目录可读、JDBC 只读连接、RTSP 端口连通。
            连续 3 次失败自动隔离，需人工处置后“解除隔离”重新校验。
          </div>
        </div>
        <el-empty v-else description="请选择数据源" :image-size="70" />
      </div>
    </div>

    <div v-if="probeResult" class="cc-footer-bar">
      <b>试采结果：</b>
      <el-tag size="small" :type="probeResult.passed ? 'success' : 'danger'">{{ probeResult.result }}</el-tag>
      <span>{{ probeResult.target }}</span>
      <span class="cc-muted">{{ probeResult.detail }}</span>
    </div>

    <el-dialog v-model="dialogVisible" :title="formTitle" width="720px" destroy-on-close>
      <el-form :model="form" label-width="96px" size="small">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="数据源名称" required><el-input v-model="form.channel_name" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="业务分类">
              <el-select v-model="form.data_source" style="width: 100%">
                <el-option v-for="item in dataSources" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="接入协议">
              <el-select v-model="form.protocol" style="width: 100%">
                <el-option v-for="item in protocols" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="时标口径">
              <el-select v-model="form.time_basis" style="width: 100%">
                <el-option label="系统时间" value="系统时间" />
                <el-option label="GPS" value="GPS" />
                <el-option label="PTP" value="PTP" />
                <el-option label="IRIG-B" value="IRIG-B" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col v-if="isStream" :span="12">
            <el-form-item label="监听端口"><el-input v-model="form.local_port" placeholder="1-65535" /></el-form-item>
          </el-col>
          <el-col v-if="['MULTICAST', 'RTSP'].includes(form.protocol)" :span="12">
            <el-form-item label="主机/组播"><el-input v-model="form.host" placeholder="239.1.1.1 或 127.0.0.1" /></el-form-item>
          </el-col>
          <el-col v-if="isDir" :span="24">
            <el-form-item label="落盘目录"><el-input v-model="form.file_path" placeholder="C:\dev\hkbdst\collect\docs" /></el-form-item>
          </el-col>
          <template v-if="isDb">
            <el-col :span="24">
              <el-form-item label="连接串">
                <el-input v-model="form.db_url" placeholder="jdbc:dm://127.0.0.1:5236/hkbdst_db" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="账号"><el-input v-model="form.db_user" /></el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="口令"><el-input v-model="form.db_password" type="password" show-password /></el-form-item>
            </el-col>
            <el-col :span="24">
              <el-form-item label="只读查询">
                <el-input v-model="form.db_query" type="textarea" :rows="2" placeholder="仅允许 SELECT" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="增量位点列"><el-input v-model="form.db_incr_column" placeholder="如 PACKET_ID" /></el-form-item>
            </el-col>
          </template>
          <el-col :span="24">
            <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
          </el-col>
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

<style scoped>
  /* 操作列紧凑排布：缩小按钮间距与内边距，保证窄列内不换行 */
  .cc-ops {
    display: flex;
    flex-wrap: nowrap;
    align-items: center;
    white-space: nowrap;
  }

  .cc-ops :deep(.el-button) {
    padding: 0 5px;
    margin-left: 0;
  }

  .cc-ops :deep(.el-button + .el-button) {
    margin-left: 2px;
  }
</style>
