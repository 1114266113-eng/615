<script setup lang="ts">
  import { computed, onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, Upload } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const loading = ref(false)
  const rows = ref<any[]>([])
  const channelOptions = ref<any[]>([])
  const tagOptions = ref<any[]>([])
  const filter = reactive({ keyword: '', channel_id: '', status: '' })

  const dialogVisible = ref(false)
  const form = reactive<any>({})

  const importVisible = ref(false)
  const importMode = ref('追加')
  const importText = ref('')

  const statuses = ['启用', '停用']

  const load = async () => {
    loading.value = true
    try {
      const data: any = await cc.ifaceList({ ...filter })
      rows.value = data.rows || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载接口元数据失败')
    } finally {
      loading.value = false
    }
  }

  const loadRefs = async () => {
    const [channels, tags]: any[] = await Promise.all([cc.channelOptions(), cc.tagList({})])
    channelOptions.value = channels.options || []
    tagOptions.value = tags.rows || []
  }

  const openForm = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      iface_id: row?.iface_id || '',
      iface_name: row?.iface_name || '',
      channel_id: row?.channel_id || channelOptions.value[0]?.value || '',
      tag_code: row?.tag_code || '',
      data_type: row?.data_type || '浮点',
      unit: row?.unit || '',
      range_min: row?.range_min ?? '',
      range_max: row?.range_max ?? '',
      sample_rate: row?.sample_rate ?? '',
      offset_byte: row?.offset_byte ?? '',
      length_byte: row?.length_byte ?? '',
      scale: row?.scale ?? '',
      status: row?.status || '启用',
      remark: row?.remark || ''
    })
    dialogVisible.value = true
  }

  const submit = async () => {
    if (!form.iface_name) return ElMessage.warning('请填写接口名称')
    try {
      await cc.ifaceSave({ ...form })
      ElMessage.success('接口元数据已保存')
      dialogVisible.value = false
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const remove = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除接口「${row.iface_name}」？`, '提示', { type: 'warning' })
      await cc.ifaceDelete(row.iface_id)
      ElMessage.success('已删除')
      await load()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  const pickTag = (tagCode: string) => {
    const tag = tagOptions.value.find((item) => item.tag_code === tagCode)
    if (!tag) return
    form.data_type = tag.data_type
    form.unit = tag.unit
    form.range_min = tag.range_min ?? ''
    form.range_max = tag.range_max ?? ''
    form.sample_rate = tag.sample_rate ?? ''
  }

  const submitImport = async () => {
    if (!importText.value.trim()) return ElMessage.warning('请粘贴 CSV 或 JSON 内容')
    let rowsToImport: any[] = []
    try {
      const text = importText.value.trim()
      if (text.startsWith('[')) {
        rowsToImport = JSON.parse(text)
      } else {
        const lines = text.split(/\r?\n/).filter((line) => line.trim())
        const header = lines.shift()!.split(',').map((item) => item.trim())
        rowsToImport = lines.map((line) => {
          const values = line.split(',').map((item) => item.trim())
          const item: any = {}
          header.forEach((key, index) => (item[key] = values[index]))
          return item
        })
      }
    } catch (e) {
      return ElMessage.error('导入内容格式不正确')
    }
    try {
      const data: any = await cc.ifaceImport(rowsToImport, importMode.value)
      ElMessage.success(`导入完成：新增 ${data.inserted}，更新 ${data.updated}，跳过 ${data.skipped}`)
      if (data.errors?.length) {
        ElMessage.warning(data.errors.slice(0, 3).join('；'))
      }
      importVisible.value = false
      importText.value = ''
      await load()
    } catch (e: any) {
      ElMessage.error(e?.message || '导入失败')
    }
  }

  const stats = computed(() => ({
    total: rows.value.length,
    enabled: rows.value.filter((row) => row.status === '启用').length,
    channels: new Set(rows.value.map((row) => row.channel_id)).size,
    ranged: rows.value.filter((row) => row.offset_byte !== null && row.offset_byte !== undefined).length
  }))

  const csvTemplate = `iface_name,channel_id,tag_code,data_type,unit,range_min,range_max,sample_rate,offset_byte,length_byte,scale
备用俯仰角,udp_flight,FLT-PITCH,浮点,°, -90,90,50,20,2,0.01`

  onMounted(async () => {
    await loadRefs()
    await load()
  })
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>数据接口元数据定义</h3>
        <p>
          定义通道内的测点接口：数据类型、量纲、量程、采样率、字节偏移与长度、物理量系数。
          保存前执行同通道位域冲突检测，重叠时直接拒绝并提供冲突接口名称与地址区间。
        </p>
      </div>
      <div class="cc-actions">
        <el-input v-model="filter.keyword" size="small" placeholder="接口 / 标识" clearable style="width: 170px" @change="load" />
        <el-select v-model="filter.channel_id" size="small" placeholder="通道" clearable style="width: 180px" @change="load">
          <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
        <el-button :icon="Refresh" size="small" @click="load">刷新</el-button>
        <el-button :icon="Upload" size="small" @click="importVisible = true">批量导入</el-button>
        <el-button type="primary" :icon="Plus" size="small" @click="openForm()">新增接口</el-button>
      </div>
    </div>

    <div class="cc-stats">
      <div class="cc-stat">
        <div class="cc-stat-icon is-blue">{{ stats.total }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.total }}</div>
          <div class="cc-stat-label">接口总数</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-green">{{ stats.enabled }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.enabled }}</div>
          <div class="cc-stat-label">启用接口</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-purple">{{ stats.channels }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.channels }}</div>
          <div class="cc-stat-label">覆盖通道</div>
        </div>
      </div>
      <div class="cc-stat">
        <div class="cc-stat-icon is-orange">{{ stats.ranged }}</div>
        <div class="cc-stat-meta">
          <div class="cc-stat-value">{{ stats.ranged }}</div>
          <div class="cc-stat-label">已定义位域</div>
        </div>
      </div>
    </div>

    <div class="cc-card">
      <div class="cc-card-head">
        <h4>接口元数据</h4>
        <span class="cc-card-sub">位域冲突检测覆盖同一通道内的字节区间</span>
      </div>
      <el-table :data="rows" v-loading="loading" size="small" height="100%" class="cc-table">
        <el-table-column prop="iface_name" label="接口名称" min-width="170" show-overflow-tooltip />
        <el-table-column prop="channel_name" label="通道" min-width="150" show-overflow-tooltip />
        <el-table-column prop="tag_code" label="测点标识" width="130" />
        <el-table-column prop="data_type" label="类型" width="80" />
        <el-table-column prop="unit" label="单位" width="70" />
        <el-table-column label="量程" width="130">
          <template #default="{ row }">{{ row.range_min ?? '-' }} ~ {{ row.range_max ?? '-' }}</template>
        </el-table-column>
        <el-table-column prop="sample_rate" label="采样率" width="86" />
        <el-table-column label="字节位域" width="120">
          <template #default="{ row }">
            {{ row.offset_byte !== null && row.offset_byte !== undefined ? `${row.offset_byte} / ${row.length_byte}B` : '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="scale" label="物理系数" width="94" />
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === '启用' ? 'success' : 'info'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openForm(row)">编辑</el-button>
            <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.iface_id ? '编辑接口元数据' : '新增接口元数据'" width="720px" destroy-on-close>
      <el-form :model="form" label-width="96px" size="small">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="接口名称" required><el-input v-model="form.iface_name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="关联通道" required>
              <el-select v-model="form.channel_id" style="width: 100%" filterable>
                <el-option v-for="item in channelOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="测点标识">
              <el-select v-model="form.tag_code" style="width: 100%" filterable allow-create @change="pickTag">
                <el-option v-for="item in tagOptions" :key="item.tag_code" :label="`${item.tag_code} ${item.tag_name}`" :value="item.tag_code" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="数据类型"><el-input v-model="form.data_type" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="单位"><el-input v-model="form.unit" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="量程下限"><el-input v-model="form.range_min" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="量程上限"><el-input v-model="form.range_max" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="采样率"><el-input v-model="form.sample_rate" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="字节偏移"><el-input v-model="form.offset_byte" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="字节长度"><el-input v-model="form.length_byte" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="物理系数"><el-input v-model="form.scale" /></el-form-item></el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option v-for="item in statuses" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button size="small" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="importVisible" title="批量导入接口元数据" width="720px" destroy-on-close>
      <el-form label-width="96px" size="small">
        <el-form-item label="导入模式">
          <el-radio-group v-model="importMode">
            <el-radio-button label="追加" />
            <el-radio-button label="覆盖" />
          </el-radio-group>
        </el-form-item>
        <el-form-item label="导入内容">
          <el-input v-model="importText" type="textarea" :rows="10" spellcheck="false" :placeholder="csvTemplate" />
        </el-form-item>
        <el-form-item>
          <el-button size="small" @click="importText = csvTemplate">填入示例</el-button>
          <span class="cc-muted" style="margin-left: 8px">支持 CSV（首行表头）或 JSON 数组，字段名与接口元数据一致</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="importVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitImport">开始导入</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
