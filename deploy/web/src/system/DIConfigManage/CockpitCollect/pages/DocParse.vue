<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElMessage } from 'element-plus'
  import { Refresh, Search, Cpu } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const dirPath = ref('C:\\dev\\hkbdst\\collect\\docs')
  const tools = ref<any>({})
  const detailVisible = ref(false)
  const current = ref<any>(null)
  const parseMode = ref('自动识别')
  const modes = ['自动识别', '电子文本优先', 'OCR 优先']

  const load = async () => {
    loading.value = true
    try {
      const data: any = await cc.fileList({ category: 'doc', page: 1, size: 200 })
      rows.value = data.rows || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载文档失败')
    } finally {
      loading.value = false
    }
  }

  const scan = async () => {
    if (!dirPath.value) return ElMessage.warning('请填写文档目录')
    loading.value = true
    try {
      const data: any = await cc.docScan(dirPath.value)
      tools.value = { ocr: data.ocr, pdftotext: data.pdftotext }
      ElMessage.success(`扫描完成，当前目录 ${data.total} 个文档`)
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '扫描失败')
    } finally {
      loading.value = false
    }
  }

  const parse = async (row: any) => {
    try {
      const data: any = await cc.docParse(row.file_id, parseMode.value)
      ElMessage[String(data.status).startsWith('已解析') ? 'success' : 'warning'](`${row.file_name}：${data.status}`)
      await load()
      if (String(data.status).startsWith('已解析')) {
        current.value = data
        detailVisible.value = true
      }
    } catch (e: any) {
      ElMessage.error(e?.message || '解析失败')
    }
  }

  const parseAll = async () => {
    for (const row of rows.value.filter((item) => item.status === '待解析')) {
      try {
        await cc.docParse(row.file_id, parseMode.value)
      } catch (e) {
        // 忽略单个文件失败
      }
    }
    ElMessage.success('批量解析完成')
    await load()
  }

  const view = (row: any) => {
    current.value = row
    detailVisible.value = true
  }

  const stats = computed(() => ({
    total: rows.value.length,
    parsed: rows.value.filter((row) => String(row.status).startsWith('已解析')).length,
    missing: rows.value.filter((row) => String(row.status).includes('工具未安装')).length,
    review: rows.value.filter((row) => row.arbitration === '待复核').length
  }))

  const sizeText = (size: any) => {
    const value = Number(size || 0)
    if (value > 1024 * 1024) return (value / 1024 / 1024).toFixed(1) + ' MB'
    if (value > 1024) return (value / 1024).toFixed(1) + ' KB'
    return value + ' B'
  }

  onMounted(load)
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>文档处理与 OCR</h3>
        <p>
          DOCX / XLSX / PPTX 由 Apache POI 抽取正文，文本类直接读取；PDF 统计页数并调用 pdftotext 抽取文本层，
          图片与扫描件调用 tesseract OCR；外部工具缺失时任务明确标注“工具未安装”。
        </p>
      </div>
      <div class="cc-actions">
        <el-input v-model="dirPath" size="small" style="width: 280px" placeholder="文档目录绝对路径" />
        <el-select v-model="parseMode" size="small" style="width: 140px">
          <el-option v-for="item in modes" :key="item" :label="item" :value="item" />
        </el-select>
        <el-button :icon="Search" size="small" @click="scan">扫描目录</el-button>
        <el-button :icon="Cpu" type="warning" size="small" @click="parseAll">批量解析</el-button>
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.total }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.total }}</div>
          <div class="cc-stat-label">文档总数</div>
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
        <div class="cc-stat-icon is-orange">{{ stats.review }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.review }}</div>
          <div class="cc-stat-label">待人工复核</div>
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
        <h4>文档清单</h4>
        <span class="cc-card-sub">
          OCR：{{ tools.ocr || '未探测' }} · pdftotext：{{ tools.pdftotext || '未探测' }}
        </span>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table" @row-click="view">
        <el-table-column prop="file_name" label="文件" min-width="220" show-overflow-tooltip />
        <el-table-column prop="file_type" label="格式" width="76" />
        <el-table-column label="大小" width="94">
          <template #default="{ row }">{{ sizeText(row.file_size) }}</template>
        </el-table-column>
        <el-table-column prop="pages" label="页数" width="72" />
        <el-table-column prop="text_len" label="正文字数" width="92" />
        <el-table-column prop="confidence" label="置信度" width="86">
          <template #default="{ row }">{{ row.confidence ?? '-' }}</template>
        </el-table-column>
        <el-table-column label="仲裁" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.arbitration" size="small" :type="row.arbitration === '合格' ? 'success' : row.arbitration === '待复核' ? 'warning' : 'danger'">
              {{ row.arbitration }}
            </el-tag>
            <span v-else class="cc-muted">-</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="160">
          <template #default="{ row }">
            <el-tag size="small" :type="String(row.status).startsWith('已解析') ? 'success' : String(row.status).includes('工具') ? 'warning' : 'info'">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="tool" label="解析器" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button link type="warning" size="small" @click.stop="parse(row)">解析</el-button>
            <el-button link size="small" @click.stop="view(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="detailVisible" title="文档解析详情" width="720px">
      <div v-if="current">
        <div class="cc-kv"><span class="cc-kv-label">文件</span><span class="cc-kv-value">{{ current.file_name }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">路径</span><span class="cc-kv-value">{{ current.file_path }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">页数</span><span class="cc-kv-value">{{ current.pages || 0 }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">正文字数</span><span class="cc-kv-value">{{ current.text_len || 0 }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">解析器</span><span class="cc-kv-value">{{ current.tool || '-' }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">说明</span><span class="cc-kv-value">{{ current.message || '-' }}</span></div>
        <pre class="cc-code" style="margin-top: 10px">{{ current.text_content || '（未抽取到文本内容）' }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
