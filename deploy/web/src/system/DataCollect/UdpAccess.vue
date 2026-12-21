<script setup lang="ts">
  import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import {
    DataLine,
    Delete,
    Edit,
    Plus,
    Refresh,
    VideoPause,
    VideoPlay,
    View
  } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  interface Channel {
    channel_id: string
    channel_name: string
    vendor: string
    data_source: string
    local_port: number
    data_format: string
    remark: string
    allowed_ips: string
    channel_type: string
    domain_id: number
    topic_name: string
    type_name: string
    qos_profile: string
    bridge_online: boolean
    enabled: boolean
    running: boolean
    status: string
    packets: number
    total_packets: number
    rate: number
    filtered: number
    last_time: string
    last_received_at: string
    last_error: string
  }

  const loading = ref(false)
  const channels = ref<Channel[]>([])
  const summary = ref<Record<string, any>>({})
  const keyword = ref('')
  const dataSourceFilter = ref('')
  const DATA_SOURCES = ['航电', '仿真', '行为', '生理', '领域知识']
  let refreshTimer: any = null

  const filteredChannels = computed(() => {
    const kw = keyword.value.trim().toLowerCase()
    return channels.value.filter((row) => {
      if (dataSourceFilter.value && row.data_source !== dataSourceFilter.value) return false
      if (!kw) return true
      return (
        (row.channel_name || '').toLowerCase().includes(kw) ||
        (row.vendor || '').toLowerCase().includes(kw) ||
        (row.data_source || '').toLowerCase().includes(kw) ||
        (row.topic_name || '').toLowerCase().includes(kw) ||
        String(row.local_port).includes(kw)
      )
    })
  })

  const loadChannels = async (silent = false) => {
    if (!silent) loading.value = true
    try {
      const res: any = await request.post({ url: '/data/UdpChannelList', data: {} })
      channels.value = res?.channels || []
      summary.value = res?.summary || {}
    } catch (error) {
      if (!silent) ElMessage.error('加载 UDP 通道失败')
    } finally {
      if (!silent) loading.value = false
    }
  }

  // ==================== 通道操作 ====================

  const startChannel = async (row: Channel) => {
    try {
      const res: any = await request.post({
        url: '/data/UdpChannelStart',
        data: { channel_id: row.channel_id }
      })
      if (res?.running) {
        if (isDds(row)) {
          ElMessage.success(`通道「${row.channel_name}」已启用，等待 DDS 桥接入`)
        } else {
          ElMessage.success(`通道「${row.channel_name}」已启动，监听 ${row.local_port}`)
        }
      } else {
        ElMessage.error(`启动失败：${res?.error || (isDds(row) ? '启用失败' : '端口不可用')}`)
      }
      await loadChannels(true)
    } catch {
      // 错误提示由请求拦截器统一处理
    }
  }

  const stopChannel = async (row: Channel) => {
    try {
      await request.post({ url: '/data/UdpChannelStop', data: { channel_id: row.channel_id } })
      ElMessage.success(`通道「${row.channel_name}」已停止`)
      await loadChannels(true)
    } catch {
      // ignore
    }
  }

  const startAll = async () => {
    loading.value = true
    try {
      const res: any = await request.post({ url: '/data/UdpStartAll', data: {} })
      ElMessage.success(`已启动 ${res?.started ?? 0} 个通道`)
      await loadChannels(true)
    } finally {
      loading.value = false
    }
  }

  const stopAll = async () => {
    loading.value = true
    try {
      await request.post({ url: '/data/UdpStopAll', data: {} })
      ElMessage.success('已停止全部通道')
      await loadChannels(true)
    } finally {
      loading.value = false
    }
  }

  const removeChannel = async (row: Channel) => {
    try {
      await ElMessageBox.confirm(
        `删除通道「${row.channel_name}」会同时停止监听并清除该通道已接收的报文，是否继续？`,
        '删除确认',
        { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' }
      )
    } catch {
      return
    }
    await request.post({ url: '/data/UdpChannelDelete', data: { channel_id: row.channel_id } })
    ElMessage.success('通道已删除')
    await loadChannels(true)
  }

  // ==================== 新增 / 编辑 ====================

  const editVisible = ref(false)
  const editSaving = ref(false)
  const form = reactive({
    channel_id: '',
    channel_name: '',
    vendor: '',
    data_source: '航电',
    channel_type: 'UDP',
    local_port: 51001,
    data_format: 'HEX',
    remark: '',
    allowed_ips: '',
    domain_id: 0,
    topic_name: '',
    type_name: '',
    qos_profile: ''
  })

  const openCreate = () => {
    Object.assign(form, {
      channel_id: '',
      channel_name: '',
      vendor: '',
      data_source: dataSourceFilter.value || '航电',
      channel_type: 'UDP',
      local_port: nextPort(),
      data_format: 'HEX',
      remark: '',
      allowed_ips: '',
      domain_id: 0,
      topic_name: '',
      type_name: '',
      qos_profile: ''
    })
    editVisible.value = true
  }

  const openEdit = (row: Channel) => {
    Object.assign(form, {
      channel_id: row.channel_id,
      channel_name: row.channel_name,
      vendor: row.vendor,
      data_source: row.data_source || '航电',
      channel_type: row.channel_type || 'UDP',
      local_port: row.local_port || 51001,
      data_format: row.data_format || 'HEX',
      remark: row.remark,
      allowed_ips: row.allowed_ips || '',
      domain_id: row.domain_id || 0,
      topic_name: row.topic_name || '',
      type_name: row.type_name || '',
      qos_profile: row.qos_profile || ''
    })
    editVisible.value = true
  }

  const nextPort = () => {
    const used = channels.value.map((row) => row.local_port)
    let port = 51001
    while (used.includes(port)) port++
    return port
  }

  const submitForm = async () => {
    if (!form.channel_name.trim()) {
      ElMessage.warning('请输入通道名称')
      return
    }
    if (form.channel_type === 'DDS') {
      if (!form.topic_name.trim()) {
        ElMessage.warning('请输入 DDS Topic 名称')
        return
      }
      if (form.domain_id < 0 || form.domain_id > 232) {
        ElMessage.warning('Domain ID 必须在 0-232 之间')
        return
      }
    } else {
      if (!form.local_port || form.local_port < 1 || form.local_port > 65535) {
        ElMessage.warning('监听端口必须在 1-65535 之间')
        return
      }
      const allowed = form.allowed_ips.trim()
      if (allowed) {
        const ipv4 =
          /^(25[0-5]|2[0-4]\d|1?\d?\d)(\.(25[0-5]|2[0-4]\d|1?\d?\d)){3}(\/([0-9]|[12]\d|3[0-2]))?$/
        const invalid = allowed.split(/[,;\s]+/).filter(Boolean).find((ip) => !ipv4.test(ip))
        if (invalid) {
          ElMessage.warning(`允许来源 IP 格式不正确：${invalid}`)
          return
        }
      }
    }
    editSaving.value = true
    try {
      await request.post({ url: '/data/UdpChannelSave', data: { ...form } })
      ElMessage.success('保存成功')
      editVisible.value = false
      await loadChannels(true)
    } finally {
      editSaving.value = false
    }
  }

  // ==================== 报文查看 ====================

  const dataVisible = ref(false)
  const currentChannel = ref<Channel | null>(null)
  const packets = ref<any[]>([])
  const packetTotal = ref(0)
  const packetPage = ref(1)
  const packetSize = ref(20)
  const packetLoading = ref(false)
  let packetTimer: any = null

  const openData = async (row: Channel) => {
    currentChannel.value = row
    packetPage.value = 1
    dataVisible.value = true
    await loadPackets()
    clearInterval(packetTimer)
    packetTimer = setInterval(() => loadPackets(true), 3000)
  }

  const loadPackets = async (silent = false) => {
    if (!silent) packetLoading.value = true
    try {
      const res: any = await request.post({
        url: '/data/UdpPacketQuery',
        data: {
          channel_id: currentChannel.value?.channel_id || '',
          page: packetPage.value,
          size: packetSize.value
        }
      })
      packets.value = res?.rows || []
      packetTotal.value = Number(res?.total || 0)
    } finally {
      if (!silent) packetLoading.value = false
    }
  }

  const closeData = () => {
    dataVisible.value = false
    clearInterval(packetTimer)
    packetTimer = null
  }

  const dataTitle = computed(() => {
    const ch = currentChannel.value
    if (!ch) return '报文数据'
    if (isDds(ch)) {
      return `报文数据 - ${ch.channel_name}（Domain ${ch.domain_id ?? 0} / ${ch.topic_name || '—'}）`
    }
    return `报文数据 - ${ch.channel_name}（端口 ${ch.local_port}）`
  })

  const clearPackets = async () => {
    try {
      await ElMessageBox.confirm('确定清空当前通道已接收的报文吗？', '清空确认', {
        type: 'warning',
        confirmButtonText: '清空',
        cancelButtonText: '取消'
      })
    } catch {
      return
    }
    const res: any = await request.post({
      url: '/data/UdpPacketClear',
      data: { channel_id: currentChannel.value?.channel_id || '' }
    })
    ElMessage.success(`已清空 ${res?.deleted ?? 0} 条报文`)
    packetPage.value = 1
    await loadPackets()
    await loadChannels(true)
  }

  const detailVisible = ref(false)
  const detail = ref<any>(null)

  const openDetail = async (row: any) => {
    try {
      detail.value = await request.post({ url: '/data/UdpPacketDetail', data: { packet_id: row.packet_id } })
      detailVisible.value = true
    } catch {
      // ignore
    }
  }

  const prettyContent = computed(() => {
    const text = detail.value?.content || ''
    if (!text) return ''
    const trimmed = String(text).trim()
    if (trimmed.startsWith('{') || trimmed.startsWith('[')) {
      try {
        return JSON.stringify(JSON.parse(trimmed), null, 2)
      } catch {
        return text
      }
    }
    return text
  })

  const preview = (row: any) => {
    const text = String(row.content || '').replace(/\s+/g, ' ').trim()
    return text.length > 80 ? text.slice(0, 80) + '…' : text
  }

  const sourceText = (row: any) => {
    if (!row?.remote_ip) return '—'
    return row.remote_port ? `${row.remote_ip}:${row.remote_port}` : row.remote_ip
  }

  // ==================== 展示辅助 ====================

  const isDds = (row: Channel) => (row.channel_type || 'UDP') === 'DDS'

  const accessConfig = (row: Channel) => {
    if (isDds(row)) return `Domain ${row.domain_id ?? 0} / ${row.topic_name || '—'}`
    return `端口 ${row.local_port}`
  }

  const statusText = (row: Channel) => {
    if (row.status === 'online') return '在线'
    if (row.status === 'waiting') return '等待桥'
    if (row.status === 'error') return '异常'
    return '离线'
  }

  const statusType = (row: Channel) => {
    if (row.status === 'online') return 'success'
    if (row.status === 'waiting') return 'warning'
    if (row.status === 'error') return 'danger'
    return 'info'
  }

  const formatNumber = (value: any) => Number(value || 0).toLocaleString('zh-CN')

  const formatBytes = (value: any) => {
    const size = Number(value || 0)
    if (size < 1024) return `${size} B`
    if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
    if (size < 1024 * 1024 * 1024) return `${(size / 1024 / 1024).toFixed(1)} MB`
    return `${(size / 1024 / 1024 / 1024).toFixed(2)} GB`
  }

  onMounted(() => {
    loadChannels()
    refreshTimer = setInterval(() => loadChannels(true), 3000)
  })

  onUnmounted(() => {
    clearInterval(refreshTimer)
    clearInterval(packetTimer)
  })
</script>

<template>
  <div class="udp-page">
    <div class="udp-header">
      <div class="udp-title">
        <el-icon :size="22"><DataLine /></el-icon>
        <div>
          <h3>UDP / DDS 数据接入</h3>
          <p>UDP 按通道监听本地端口，DDS 通过旁路桥订阅 Topic，实时接收并留存原始报文</p>
        </div>
      </div>
      <div class="udp-actions">
        <el-button type="success" :icon="VideoPlay" :loading="loading" @click="startAll">全部启动</el-button>
        <el-button :icon="VideoPause" :loading="loading" @click="stopAll">全部停止</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增通道</el-button>
        <el-button :icon="Refresh" @click="loadChannels()">刷新</el-button>
      </div>
    </div>

    <div class="udp-stats">
      <div class="udp-stat">
        <span>采集通道</span>
        <strong>{{ formatNumber(summary.channel_count) }}</strong>
      </div>
      <div class="udp-stat">
        <span>在线通道</span>
        <strong class="online">{{ formatNumber(summary.online_count) }}</strong>
      </div>
      <div class="udp-stat">
        <span>累计报文</span>
        <strong>{{ formatNumber(summary.total_packets) }}</strong>
      </div>
      <div class="udp-stat">
        <span>实时速率</span>
        <strong>{{ Number(summary.rate || 0).toFixed(1) }} <em>条/s</em></strong>
      </div>
      <div class="udp-stat">
        <span>累计数据量</span>
        <strong>{{ formatBytes(summary.total_bytes) }}</strong>
      </div>
    </div>

    <div class="udp-panel">
      <div class="udp-panel-toolbar">
        <span class="udp-panel-title">通道列表</span>
        <div class="udp-toolbar-filters">
          <el-select v-model="dataSourceFilter" class="udp-source-select" placeholder="全部数据源" clearable>
            <el-option v-for="item in DATA_SOURCES" :key="item" :label="item" :value="item" />
          </el-select>
          <el-input
            v-model="keyword"
            class="udp-search"
            placeholder="搜索通道名称 / 厂商 / 端口 / Topic"
            clearable
          />
        </div>
      </div>

      <el-table v-loading="loading" :data="filteredChannels" border stripe height="100%">
        <el-table-column label="通道名称" min-width="170">
          <template #default="{ row }">
            <div class="udp-channel-name">
              <span>{{ row.channel_name }}</span>
              <small>{{ row.vendor || '—' }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="数据源" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.data_source" size="small" effect="plain">{{ row.data_source }}</el-tag>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column label="接入类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="isDds(row) ? 'warning' : 'primary'" effect="plain">
              {{ isDds(row) ? 'DDS' : 'UDP' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="接入配置" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ accessConfig(row) }}</template>
        </el-table-column>
        <el-table-column prop="data_format" label="报文格式" width="100" align="center" />
        <el-table-column label="允许来源" width="170" show-overflow-tooltip>
          <template #default="{ row }">{{ isDds(row) ? '—' : row.allowed_ips || '全部' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row)" effect="light">{{ statusText(row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="接收报文" width="120" align="right">
          <template #default="{ row }">
            <div>{{ formatNumber(row.total_packets) }}</div>
            <el-tooltip v-if="row.filtered" content="来源不在白名单，已丢弃">
              <span class="udp-filtered">拦截 {{ row.filtered }}</span>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column label="实时速率" width="110" align="right">
          <template #default="{ row }">{{ Number(row.rate || 0).toFixed(1) }} 条/s</template>
        </el-table-column>
        <el-table-column label="最后接收时间" width="180" align="center">
          <template #default="{ row }">{{ row.last_received_at || '—' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="操作" width="300" fixed="right" class-name="udp-action-col">
          <template #default="{ row }">
            <div class="udp-row-actions">
              <el-button v-if="!row.running" link type="success" :icon="VideoPlay" @click="startChannel(row)">
                启动
              </el-button>
              <el-button v-else link type="warning" :icon="VideoPause" @click="stopChannel(row)">
                停止
              </el-button>
              <el-button link type="primary" :icon="View" @click="openData(row)">数据</el-button>
              <el-button link :icon="Edit" @click="openEdit(row)">编辑</el-button>
              <el-button link type="danger" :icon="Delete" @click="removeChannel(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增 / 编辑通道 -->
    <el-dialog v-model="editVisible" :title="form.channel_id ? '编辑通道' : '新增通道'" width="480px">
      <el-form label-width="92px">
        <el-form-item label="通道名称" required>
          <el-input v-model="form.channel_name" maxlength="64" placeholder="如：飞控数据流" />
        </el-form-item>
        <el-form-item label="数据来源">
          <el-input v-model="form.vendor" maxlength="64" placeholder="设备 / 系统名称" />
        </el-form-item>
        <el-form-item label="数据源">
          <el-select v-model="form.data_source" style="width: 100%">
            <el-option v-for="item in DATA_SOURCES" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="接入类型" required>
          <el-radio-group v-model="form.channel_type">
            <el-radio-button label="UDP">UDP 端口监听</el-radio-button>
            <el-radio-button label="DDS">DDS Topic 订阅</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <template v-if="form.channel_type === 'DDS'">
          <el-form-item label="Domain ID" required>
            <el-input-number v-model="form.domain_id" :min="0" :max="232" controls-position="right" />
          </el-form-item>
          <el-form-item label="Topic" required>
            <el-input v-model="form.topic_name" maxlength="200" placeholder="如：FlightStatus" />
          </el-form-item>
          <el-form-item label="类型名">
            <el-input v-model="form.type_name" maxlength="200" placeholder="IDL 结构名，如：FlightStatus" />
          </el-form-item>
          <el-form-item label="QoS">
            <el-input v-model="form.qos_profile" maxlength="200" placeholder="如：Reliable / BestEffort，留空用默认" />
          </el-form-item>
          <el-form-item label="接入说明">
            <div class="udp-form-tip">
              保存并启动后由 DDS 桥进程连接该 Topic，桥每 30 秒至少上报一次心跳；心跳中断时状态显示为“等待桥”。
            </div>
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="监听端口" required>
            <el-input-number v-model="form.local_port" :min="1" :max="65535" controls-position="right" />
          </el-form-item>
          <el-form-item label="允许来源 IP">
            <el-input
              v-model="form.allowed_ips"
              placeholder="留空允许所有来源；多个用逗号分隔，支持 192.168.1.0/24"
            />
            <div class="udp-form-tip">填写后仅接收白名单内发送方的报文，其余直接丢弃</div>
          </el-form-item>
        </template>
        <el-form-item label="报文格式">
          <el-select v-model="form.data_format" style="width: 100%">
            <el-option label="JSON 报文" value="JSON" />
            <el-option label="二进制（HEX）" value="HEX" />
            <el-option label="文本" value="TEXT" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editSaving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 报文列表 -->
    <el-dialog
      v-model="dataVisible"
      :title="dataTitle"
      width="78%"
      top="6vh"
      @close="closeData"
    >
      <div class="udp-table-toolbar">
        <span>共 {{ formatNumber(packetTotal) }} 条报文，每 3 秒自动刷新</span>
        <div>
          <el-button :icon="Refresh" @click="loadPackets()">刷新</el-button>
          <el-button type="danger" plain :icon="Delete" @click="clearPackets">清空</el-button>
        </div>
      </div>
      <el-table v-loading="packetLoading" :data="packets" border stripe height="420" @row-click="openDetail">
        <el-table-column label="接收时间" width="190">
          <template #default="{ row }">{{ row.received_at }}</template>
        </el-table-column>
        <el-table-column label="来源" width="150">
          <template #default="{ row }">{{ sourceText(row) }}</template>
        </el-table-column>
        <el-table-column label="长度" width="80" align="right">
          <template #default="{ row }">{{ row.data_len }} B</template>
        </el-table-column>
        <el-table-column label="内容预览" min-width="360">
          <template #default="{ row }">
            <span class="udp-preview">{{ preview(row) }}</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="udp-pagination">
        <el-pagination
          v-model:current-page="packetPage"
          v-model:page-size="packetSize"
          :total="packetTotal"
          :page-sizes="[20, 50, 100]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadPackets()"
          @size-change="loadPackets()"
        />
      </div>
    </el-dialog>

    <!-- 报文详情 -->
    <el-dialog v-model="detailVisible" title="报文详情" width="760px" top="8vh">
      <el-descriptions v-if="detail" :column="2" border size="small">
        <el-descriptions-item label="通道">{{ detail.channel_name }}</el-descriptions-item>
        <el-descriptions-item label="接收时间">{{ detail.received_at }}</el-descriptions-item>
        <el-descriptions-item label="来源">{{ sourceText(detail) }}</el-descriptions-item>
        <el-descriptions-item label="报文长度">{{ detail.data_len }} B</el-descriptions-item>
      </el-descriptions>
      <div class="udp-detail-block">
        <div class="udp-detail-title">内容</div>
        <pre class="udp-detail-text">{{ prettyContent || '（空）' }}</pre>
      </div>
      <div class="udp-detail-block">
        <div class="udp-detail-title">HEX</div>
        <pre class="udp-detail-text hex">{{ detail?.hex_content || '（空）' }}</pre>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
  .udp-page {
    display: flex;
    flex-direction: column;
    gap: 12px;
    height: 100%;
    padding: 12px;
    overflow: hidden;
    background: var(--el-bg-color-page);
  }

  .udp-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 14px 18px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
  }

  .udp-title {
    display: flex;
    gap: 10px;
    align-items: center;
  }

  .udp-title h3 {
    margin: 0;
    font-size: 17px;
    font-weight: 600;
  }

  .udp-title p {
    margin: 2px 0 0;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .udp-actions {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }

  .udp-stats {
    display: grid;
    grid-template-columns: repeat(5, minmax(0, 1fr));
    gap: 12px;
  }

  .udp-stat {
    display: flex;
    flex-direction: column;
    gap: 6px;
    padding: 12px 16px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
  }

  .udp-stat span {
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .udp-stat strong {
    font-size: 22px;
    font-weight: 600;
  }

  .udp-stat strong.online {
    color: var(--el-color-success);
  }

  .udp-stat em {
    font-size: 12px;
    font-style: normal;
    font-weight: 400;
    color: var(--el-text-color-secondary);
  }

  .udp-panel {
    display: flex;
    flex: 1;
    flex-direction: column;
    min-height: 0;
    padding: 12px 14px;
    background: var(--el-bg-color);
    border: 1px solid var(--el-border-color-light);
    border-radius: 8px;
  }

  .udp-panel-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 10px;
  }

  .udp-panel-title {
    font-size: 14px;
    font-weight: 600;
  }

  .udp-search {
    width: 260px;
  }

  .udp-toolbar-filters {
    display: flex;
    gap: 8px;
    align-items: center;
  }

  .udp-source-select {
    width: 140px;
  }

  .udp-channel-name {
    display: flex;
    flex-direction: column;
  }

  .udp-channel-name small {
    font-size: 11px;
    color: var(--el-text-color-secondary);
  }

  .udp-filtered {
    font-size: 11px;
    color: var(--el-color-warning);
  }

  .udp-form-tip {
    margin-top: 2px;
    font-size: 12px;
    line-height: 1.4;
    color: var(--el-text-color-secondary);
  }

  .udp-row-actions {
    display: flex;
    align-items: center;
    gap: 6px;
    white-space: nowrap;
  }
  .udp-row-actions :deep(.el-button) {
    margin-left: 0;
  }

  :deep(.udp-action-col .cell) {
    white-space: nowrap;
  }

  .udp-table-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 10px;
    font-size: 12px;
    color: var(--el-text-color-secondary);
  }

  .udp-pagination {
    display: flex;
    justify-content: flex-end;
    margin-top: 10px;
  }

  .udp-preview {
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    color: var(--el-text-color-regular);
  }

  .udp-detail-block {
    margin-top: 12px;
  }

  .udp-detail-title {
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 600;
  }

  .udp-detail-text {
    max-height: 220px;
    padding: 10px 12px;
    margin: 0;
    overflow: auto;
    font-family: Consolas, Monaco, monospace;
    font-size: 12px;
    line-height: 1.6;
    white-space: pre-wrap;
    word-break: break-all;
    background: var(--el-fill-color-light);
    border-radius: 6px;
  }

  .udp-detail-text.hex {
    color: var(--el-color-primary);
  }
</style>
