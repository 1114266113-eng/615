<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, Cpu } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const templates = ref<any[]>([])
  const results = ref<any[]>([])
  const stats = ref<any>({})
  const channelOptions = ref<any[]>([])
  const resultTotal = ref(0)
  const page = ref(1)
  const size = ref(20)
  const filterChannel = ref('')

  const templateVisible = ref(false)
  const form = reactive<any>({})
  const parseVisible = ref(false)
  const parseForm = reactive<any>({ limit: 50 })
  const resultVisible = ref(false)
  const currentResult = ref<any>(null)

  const crcTypes = ['无', 'CRC16-CCITT', 'CRC32']
  const fieldTypes = ['int16', 'uint16', 'int32', 'uint32', 'int8', 'uint8', 'float', 'double', 'string']

  const load = async () => {
    loading.value = true
    try {
      const [templateData, statsData, resultData]: any[] = await Promise.all([
        cc.templateList(filterChannel.value ? { channel_id: filterChannel.value } : {}),
        cc.parseStats(),
        cc.parseResults({ channel_id: filterChannel.value, page: page.value, size: size.value })
      ])
      templates.value = templateData.rows || []
      stats.value = statsData
      results.value = resultData.rows || []
      resultTotal.value = resultData.total || 0
    } catch (e: any) {
      ElMessage.error(e?.message || '加载解析数据失败')
    } finally {
      loading.value = false
    }
  }

  const loadChannels = async () => {
    const data: any = await cc.channelOptions()
    channelOptions.value = data.options || []
  }

  const openTemplate = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      template_id: row?.template_id || '',
      template_name: row?.template_name || '',
      channel_id: row?.channel_id || channelOptions.value[0]?.value || '',
      sync_word: row?.sync_word || 'EB 90',
      header_len: row?.header_len ?? 8,
      frame_len: row?.frame_len ?? 52,
      len_offset: row?.len_offset ?? 4,
      len_bytes: row?.len_bytes ?? 2,
      big_endian: row?.big_endian ?? 1,
      crc_type: row?.crc_type || 'CRC16-CCITT',
      crc_offset: row?.crc_offset ?? 50,
      fields_text: JSON.stringify(row?.fields || [], null, 2),
      remark: row?.remark || ''
    })
    templateVisible.value = true
  }

  const submitTemplate = async () => {
    if (!form.template_name) return ElMessage.warning('请填写模板名称')
    let fields: any[] = []
    try {
      fields = JSON.parse(form.fields_text || '[]')
    } catch (e) {
      return ElMessage.error('测点定义不是合法 JSON')
    }
    try {
      await cc.templateSave({ ...form, fields })
      ElMessage.success('模板已保存')
      templateVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const removeTemplate = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除模板「${row.template_name}」？`, '提示', { type: 'warning' })
      await cc.templateDelete(row.template_id)
      ElMessage.success('已删除')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  const openParse = (row?: any) => {
    Object.assign(parseForm, {
      template_id: row?.template_id || templates.value[0]?.template_id || '',
      channel_id: row?.channel_id || '',
      limit: 50
    })
    parseVisible.value = true
  }

  const runParse = async () => {
    if (!parseForm.template_id) return ElMessage.warning('请选择解析模板')
    try {
      const data: any = await cc.parseRun({ ...parseForm })
      ElMessage.success(`解析完成：${data.packets} 条报文 / ${data.frames} 帧，成功 ${data.ok} 帧，失败 ${data.bad} 帧`)
      parseVisible.value = false
      page.value = 1
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '解析失败')
    }
  }

  const viewResult = (row: any) => {
    currentResult.value = row
    resultVisible.value = true
  }

  const prettyValues = (row: any) => {
    try {
      return JSON.stringify(JSON.parse(row?.values_json || '{}'), null, 2)
    } catch (e) {
      return row?.values_json || ''
    }
  }

  const pageCount = computed(() => Math.max(1, Math.ceil(resultTotal.value / size.value)))

  onMounted(async () => {
    await loadChannels()
    await load()
  })
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>结构化与报文解析</h3>
        <p>
          模板化解析：同步字切帧、帧长字段识别、CRC16-CCITT / CRC32 校验、位域测点映射与质量码评估。
          解析结果写入 BDST_CC_PARSE_RESULT，可用于监控指标取值与异常告警。
        </p>
      </div>
      <div class="cc-actions">
        <el-select v-model="filterChannel" placeholder="通道" clearable size="small" style="width: 200px" @change="load">
          <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button :icon="Refresh" size="small" @click="load()">刷新</el-button>
        <el-button :icon="Cpu" type="warning" size="small" @click="openParse()">执行解析</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openTemplate()">新增模板</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.templates || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.templates || 0 }}</div>
          <div class="cc-stat-label">解析模板</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ stats.frames || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.frames || 0 }}</div>
          <div class="cc-stat-label">累计解析帧</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-red">{{ stats.bad_frames || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.bad_frames || 0 }}</div>
          <div class="cc-stat-label">校验失败帧</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">{{ stats.results || 0 }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.results || 0 }}</div>
          <div class="cc-stat-label">解析记录</div>
        </div>
      </div>
    </div>

    <div class="cc-split">
      <div class="cc-card">
        <div class="cc-card-head">
          <h4>解析模板</h4>
          <span class="cc-card-sub">同步字 / 帧长 / CRC / 测点映射</span>
        </div>
        <el-table :data="templates" v-loading="loading" size="small" height="100%" class="cc-table">
          <el-table-column prop="template_name" label="模板" min-width="160" show-overflow-tooltip />
          <el-table-column prop="channel_id" label="通道" width="120" />
          <el-table-column prop="sync_word" label="同步字" width="86" />
          <el-table-column prop="frame_len" label="帧长" width="72" />
          <el-table-column prop="crc_type" label="校验" width="112" />
          <el-table-column prop="parsed_frames" label="成功帧" width="86" />
          <el-table-column prop="bad_frames" label="失败帧" width="86" />
          <el-table-column label="操作" width="150" fixed="right">
            <template #default="{ row }">
              <el-button link type="warning" size="small" @click="openParse(row)">解析</el-button>
              <el-button link type="primary" size="small" @click="openTemplate(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="removeTemplate(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="cc-card">
        <div class="cc-card-head">
          <h4>解析结果</h4>
          <span class="cc-card-sub">共 {{ resultTotal }} 条</span>
        </div>
        <el-table :data="results" size="small" height="100%" class="cc-table" @row-click="viewResult">
          <el-table-column prop="packet_id" label="报文" width="92" />
          <el-table-column prop="frame_index" label="帧序" width="70" />
          <el-table-column prop="quality" label="质量" width="72">
            <template #default="{ row }">
              <el-tag size="small" :type="row.quality >= 100 ? 'success' : row.quality > 0 ? 'warning' : 'danger'">
                {{ row.quality }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="values_json" label="测点值" min-width="220" show-overflow-tooltip />
          <el-table-column prop="created_at" label="时间" width="150" />
        </el-table>
      </div>
    </div>

    <div class="cc-footer-bar">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="resultTotal"
        layout="total, prev, pager, next"
        small
        @current-change="load"
      />
      <span class="cc-muted">共 {{ pageCount }} 页</span>
    </div>

    <el-dialog v-model="templateVisible" :title="form.template_id ? '编辑解析模板' : '新增解析模板'" width="760px" destroy-on-close>
      <el-form :model="form" label-width="100px" size="small">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="模板名称" required><el-input v-model="form.template_name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="通道">
              <el-select v-model="form.channel_id" style="width: 100%" filterable>
                <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="同步字"><el-input v-model="form.sync_word" placeholder="EB 90" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="消息头长度"><el-input v-model="form.header_len" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="固定帧长"><el-input v-model="form.frame_len" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="帧长字段偏移"><el-input v-model="form.len_offset" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="帧长字段字节"><el-input v-model="form.len_bytes" /></el-form-item></el-col>
          <el-col :span="8">
            <el-form-item label="字节序">
              <el-radio-group v-model="form.big_endian">
                <el-radio-button :label="1">大端</el-radio-button>
                <el-radio-button :label="0">小端</el-radio-button>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="校验方式">
              <el-select v-model="form.crc_type" style="width: 100%">
                <el-option v-for="item in crcTypes" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="校验字段偏移"><el-input v-model="form.crc_offset" /></el-form-item></el-col>
          <el-col :span="24">
            <el-form-item label="测点定义">
              <el-input v-model="form.fields_text" type="textarea" :rows="8" spellcheck="false" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <div class="cc-tip">
              测点字段格式：<code>[{ "name": "俯仰角", "offset": 8, "length": 2, "type": "int16", "scale": 0.01, "unit": "°", "tag_code": "FLT-PITCH" }]</code>，
              支持 {{ fieldTypes.join(' / ') }} 类型。
            </div>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button size="small" @click="templateVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitTemplate">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="parseVisible" title="执行报文解析" width="520px" destroy-on-close>
      <el-form :model="parseForm" label-width="96px" size="small">
        <el-form-item label="解析模板" required>
          <el-select v-model="parseForm.template_id" style="width: 100%">
            <el-option v-for="item in templates" :key="item.template_id" :label="item.template_name" :value="item.template_id" />
          </el-select>
        </el-form-item>
        <el-form-item label="通道">
          <el-select v-model="parseForm.channel_id" style="width: 100%" clearable placeholder="默认取模板通道">
            <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="报文条数"><el-input v-model="parseForm.limit" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="parseVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="runParse">开始解析</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resultVisible" title="解析记录" width="640px">
      <div v-if="currentResult">
        <div class="cc-kv"><span class="cc-kv-label">报文 ID</span><span class="cc-kv-value">{{ currentResult.packet_id }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">帧序号</span><span class="cc-kv-value">{{ currentResult.frame_index }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">质量码</span><span class="cc-kv-value">{{ currentResult.quality }}</span></div>
        <div class="cc-kv"><span class="cc-kv-label">异常</span><span class="cc-kv-value cc-danger">{{ currentResult.error_text || '无' }}</span></div>
        <pre class="cc-code" style="margin-top: 10px">{{ prettyValues(currentResult) }}</pre>
      </div>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
