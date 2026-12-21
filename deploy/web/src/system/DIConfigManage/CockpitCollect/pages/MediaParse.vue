<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Refresh, Search, Cpu } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const dirPath = ref('C:\\dev\\hkbdst\\collect\\media')
  const toolInfo = ref({ ffmpeg: '', ocr: '' })
  const detailVisible = ref(false)
  const current = ref<any>(null)
  const parseMode = reactive({ mode: '自动识别' })

  const load = async () => {
    loading.value = true
    try {
      const data: any = await cc.fileList({ category: 'media', page: 1, size: 200 })
      rows.value = data.rows || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载媒体文件失败')
    } finally {
      loading.value = false
    }
  }

  const scan = async () => {
    if (!dirPath.value) return ElMessage.warning('请填写媒体目录')
    loading.value = true
    try {
      const data: any = await cc.mediaScan(dirPath.value)
      toolInfo.value.ffmpeg = data.ffmpeg || ''
      ElMessage.success(`扫描完成，当前目录 ${data.total} 个媒体文件`)
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '扫描失败')
    } finally {
      loading.value = false
    }
  }

  const probe = async (row: any) => {
    try {
      const data: any = await cc.mediaProbe(row.file_id)
      ElMessage[data.status === '已解析' ? 'success' : 'warning'](`${row.file_name}：${data.status}`)
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '解析失败')
    }
  }

  const probeAll = async () => {
    for (const row of rows.value.filter((item) => item.status === '待解析')) {
      try {
        await cc.mediaProbe(row.file_id)
      } catch (e) {
        // 单个失败不影响其余文件
      }
    }
    ElMessage.success('批量解析完成')
    await load()
  }

  const view = (row: any) => {
    current.value = row
    detailVisible.value = true
  }

  const stats = computed(() => {
    const total = rows.value.length
    const parsed = rows.value.filter((row) => String(row.status || '').startsWith('已解析')).length
    const missing = rows.value.filter((row) => String(row.status || '').includes('工具未安装')).length
    const duration = rows.value.reduce((sum, row) => sum + Number(row.duration_ms || 0), 0)
    return { total, parsed, missing, duration: Math.round(duration / 1000) }
  })

  const sizeText = (size: any) => {
    const value = Number(size || 0)
    if (value > 1024 * 1024) return (value / 1024 / 1024).toFixed(1) + ' MB'
    if (value > 1024) return (value / 1024).toFixed(1) + ' KB'
    return value + ' B'
  }

  const resolution = (row: any) => (row.width && row.height ? `${row.width}×${row.height}` : '-')

  onMounted(load)
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>语音视频解析</h3>
        <p>
          内置容器探测器直接解析 WAV / MP3 / MP4 / MOV / AVI 头信息，得到真实时长、采样率、声道、分辨率与码率；
          关键帧与声学特征需外部 ffmpeg，工具缺失时状态明确标注“工具未安装”。
        </p>
      </div>
      <div class="cc-actions">
        <el-input v-model="dirPath" size="small" style="width: 300px" placeholder="媒体目录绝对路径" />
        <el-button :icon="Search" size="small" @click="scan">扫描目录</el-button>
        <el-button :icon="Cpu" type="warning" size="small" @click="probeAll">批量解析</el-button>
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.total }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.total }}</div>
          <div class="cc-stat-label">媒体文件</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ stats.parsed }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.parsed }}</div>
          <div class="cc-stat-label">已解析</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">{{ stats.duration }}s</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.duration }}s</div>
          <div class="cc-stat-label">累计时长</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">{{ stats.missing }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.missing }}</div>
          <div class="cc-stat-label">工具缺失</div>
        </div>
      </div>
    </div>

    <div class="cc-card">
      <div class="cc-card-head">
        <h4>媒体文件</h4>
        <span class="cc-card-sub">
          ffmpeg：{{ toolInfo.ffmpeg || '未探测' }}（关键帧/声学特征依赖外部工具）
        </span>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table" @row-click="view">
        <el-table-column prop="file_name" label="文件" min-width="200" show-overflow-tooltip />
        <el-table-column prop="file_type" label="格式" width="80" />
        <el-table-column label="大小" width="96">
          <template #default="{ row }">{{ sizeText(row.file_size) }}</template>
        </el-table-column>
        <el-table-column label="时长" width="90">
          <template #default="{ row }">{{ row.duration_ms ? (row.duration_ms / 1000).toFixed(2) + 's' : '-' }}</template>
        </el-table-column>
        <el-table-column prop="sample_rate" label="采样率" width="92" />
        <el-table-column prop="channel_count" label="声道" width="70" />
        <el-table-column label="分辨率" width="100">
          <template #default="{ row }">{{ resolution(row) }}</template>
        </el-table-column>
        <el-table-column label="码率" width="96">
          <template #default="{ row }">{{ row.bit_rate ? Math.round(row.bit_rate / 1000) + ' kbps' : '-' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="150">
          <template #default="{ row }">
            <el-tag size="small" :type="String(row.status).startsWith('已解析') ? 'success' : String(row.status).includes('工具') ? 'warning' : 'info'">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tool" label="解析器" min-width="140" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="warning" size="small" @click.stop="probe(row)">解析</el-button>
            <el-button link size="small" @click.stop="view(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="detailVisible" title="媒体解析详情" width="640px">
      <div v-if="current">
        <div class="cc-kv"><span class="cc-kv-label">文件</span><span class="cc-kv-value">{{ current.file_name }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">路径</span><span class="cc-kv-value">{{ current.file_path }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">格式</span><span class="cc-kv-value">{{ current.file_type }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">时长</span><span class="cc-kv-value">{{ current.duration_ms }} ms</span></div>
        <div class="cc-kv"><span class="cc-kv-label">采样率</span><span class="cc-kv-value">{{ current.sample_rate || '-' }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">声道</span><span class="cc-kv-value">{{ current.channel_count || '-' }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">分辨率</span><span class="cc-kv-value">{{ resolution(current) }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">码率</span><span class="cc-kv-value">{{ current.bit_rate || '-' }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">解析器</span><span class="cc-kv-value">{{ current.tool || '-' }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">说明</span><span class="cc-kv-value">{{ current.message || '-' }}</span></div>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
