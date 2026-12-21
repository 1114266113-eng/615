<script setup lang="ts">
  import { onMounted, reactive, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Refresh, Plus, CopyDocument } from '@element-plus/icons-vue'
  import { cc } from '../api'

  const tab = ref('scene')
  const loading = ref(false)
  const rows = ref<any[]>([])
  const total = ref(0)
  const keyword = ref('')
  const sceneOptions = ref<any[]>([])

  const tags = ref<any[]>([])
  const tagKeyword = ref('')

  const sceneVisible = ref(false)
  const form = reactive<any>({})
  const copyVisible = ref(false)
  const copyForm = reactive<any>({})
  const copyItems = ['实验任务', '任务时段', '实验科目', '实验条件', '设备信息']

  const tagVisible = ref(false)
  const tagForm = reactive<any>({})

  const domains = ['座舱人机工效', '生理负荷评估', '武器操控', '态势感知', '通信导航']
  const statuses = ['待开始', '进行中', '已完成', '已归档']
  const categories = ['航电-飞控', '航电-传感器', '航电-武器', '航电-电子对抗', '飞行员行为', '飞行员生理', '仿真场景', '领域知识']
  const dataTypes = ['浮点', '整型', '字符串', '布尔', '流']

  const loadScenes = async () => {
    loading.value = true
    try {
      const data: any = await cc.sceneList({ keyword: keyword.value, page: 1, size: 100 })
      rows.value = data.rows || []
      total.value = data.total || 0
      const options: any = await cc.sceneOptions()
      sceneOptions.value = options.options || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载场次失败')
    } finally {
      loading.value = false
    }
  }

  const loadTags = async () => {
    try {
      const data: any = await cc.tagList({ keyword: tagKeyword.value })
      tags.value = data.rows || []
    } catch (e: any) {
      ElMessage.error(e?.message || '加载数据标识失败')
    }
  }

  const load = () => (tab.value === 'scene' ? loadScenes() : loadTags())

  const openScene = (row?: any) => {
    Object.keys(form).forEach((key) => delete form[key])
    Object.assign(form, {
      scene_id: row?.scene_id || '',
      code: row?.scene_code || '',
      domain: row?.domain || '座舱人机工效',
      date: row?.exp_date || new Date().toISOString().slice(0, 10),
      period: row ? [row.period_start, row.period_end] : [],
      task: row?.task_name || '',
      taskPeriod: row ? [row.task_start, row.task_end] : [],
      subject: row?.subject || '',
      round: row?.round_no ?? 1,
      condition: row?.condition_text || '',
      persons: row?.persons || '',
      devices: row?.devices || '',
      status: row?.status || '待开始',
      remark: row?.remark || ''
    })
    sceneVisible.value = true
  }

  const submitScene = async () => {
    if (!form.task || !form.subject || !form.persons || !form.devices) {
      return ElMessage.warning('实验任务、科目、人员与设备信息不能为空')
    }
    try {
      await cc.sceneSave({ ...form })
      ElMessage.success('场次已保存')
      sceneVisible.value = false
      await loadScenes()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const removeScene = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除场次「${row.scene_code}」？`, '提示', { type: 'warning' })
      await cc.sceneDelete(row.scene_id)
      ElMessage.success('已删除')
      await loadScenes()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  const openCopy = (row: any) => {
    Object.assign(copyForm, {
      source: row.scene_id,
      date: new Date().toISOString().slice(0, 10),
      round: (row.round_no || 1) + 1,
      persons: row.persons,
      copyItems: ['实验任务', '任务时段', '实验科目', '实验条件', '设备信息'],
      remark: ''
    })
    copyVisible.value = true
  }

  const submitCopy = async () => {
    try {
      const data: any = await cc.sceneCopy({ ...copyForm })
      ElMessage.success(`已复制生成新场次 ${data.scene_code}`)
      copyVisible.value = false
      await loadScenes()
    } catch (e: any) {
      ElMessage.error(e?.message || '复制失败')
    }
  }

  const openTag = (row?: any) => {
    Object.keys(tagForm).forEach((key) => delete tagForm[key])
    Object.assign(tagForm, {
      tag_id: row?.tag_id || '',
      tag_code: row?.tag_code || '',
      tag_name: row?.tag_name || '',
      category: row?.category || categories[0],
      data_type: row?.data_type || '浮点',
      unit: row?.unit || '',
      range_min: row?.range_min ?? '',
      range_max: row?.range_max ?? '',
      sample_rate: row?.sample_rate ?? '',
      status: row?.status || '启用',
      remark: row?.remark || ''
    })
    tagVisible.value = true
  }

  const submitTag = async () => {
    if (!tagForm.tag_code || !tagForm.tag_name) return ElMessage.warning('标识编码与名称不能为空')
    try {
      await cc.tagSave({ ...tagForm })
      ElMessage.success('数据标识已保存')
      tagVisible.value = false
      await loadTags()
    } catch (e: any) {
      ElMessage.error(e?.message || '保存失败')
    }
  }

  const removeTag = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除标识「${row.tag_code}」？`, '提示', { type: 'warning' })
      await cc.tagDelete(row.tag_id)
      ElMessage.success('已删除')
      await loadTags()
    } catch (e: any) {
      if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
    }
  }

  onMounted(async () => {
    await loadScenes()
    await loadTags()
  })
</script>

<template>
  <div class="cc-page">
    <div class="cc-head">
      <div>
        <h3>实验场次与数据标识</h3>
        <p>
          场次台账支持新增、修改、按历史场次复制与归档；数据标识统一定义编码、类型、量纲、量程与采样率，
          供接口元数据、解析模板与监控指标引用。
        </p>
      </div>
      <div class="cc-actions">
        <el-input v-model="keyword" size="small" placeholder="场次编号 / 科目 / 人员" clearable style="width: 220px" @change="loadScenes" />
        <el-button :icon="Refresh" size="small" @click="load">刷新</el-button>
        <el-button v-if="tab === 'scene'" type="primary" :icon="Plus" size="small" @click="openScene()">新增场次</el-button>
        <el-button v-else type="primary" :icon="Plus" size="small" @click="openTag()">新增数据标识</el-button>
      </div>
    </div>

    <el-tabs v-model="tab" class="cc-card" style="padding: 8px 14px" @tab-change="load">
      <el-tab-pane label="实验场次" name="scene">
        <el-table :data="rows" v-loading="loading" size="small" height="calc(100vh - 330px)" class="cc-table">
          <el-table-column prop="scene_code" label="场次编号" width="150" />
          <el-table-column prop="domain" label="业务领域" width="130" />
          <el-table-column prop="exp_date" label="实验日期" width="110" />
          <el-table-column label="实验时段" width="130">
            <template #default="{ row }">{{ row.period_start }}~{{ row.period_end }}</template>
          </el-table-column>
          <el-table-column prop="subject" label="实验科目" width="130" />
          <el-table-column prop="task_name" label="实验任务" min-width="200" show-overflow-tooltip />
          <el-table-column prop="round_no" label="轮次" width="70" />
          <el-table-column prop="persons" label="人员" min-width="150" show-overflow-tooltip />
          <el-table-column prop="devices" label="设备" min-width="160" show-overflow-tooltip />
          <el-table-column label="状态" width="96">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === '已完成' ? 'success' : row.status === '进行中' ? 'warning' : 'info'">
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="200" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openScene(row)">编辑</el-button>
              <el-button link type="warning" size="small" :icon="CopyDocument" @click="openCopy(row)">复制</el-button>
              <el-button link type="danger" size="small" @click="removeScene(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="cc-footer-bar" style="margin-top: 8px">共 {{ total }} 个场次，编号规则 SC-日期-序号</div>
      </el-tab-pane>

      <el-tab-pane label="数据标识" name="tag">
        <div style="display: flex; gap: 8px; margin-bottom: 8px">
          <el-input v-model="tagKeyword" size="small" placeholder="标识编码 / 名称" style="width: 220px" clearable @change="loadTags" />
          <el-button size="small" @click="loadTags">查询</el-button>
        </div>
        <el-table :data="tags" size="small" height="calc(100vh - 390px)" class="cc-table">
          <el-table-column prop="tag_code" label="标识编码" width="150" />
          <el-table-column prop="tag_name" label="标识名称" min-width="160" />
          <el-table-column prop="category" label="分类" width="140" />
          <el-table-column prop="data_type" label="数据类型" width="100" />
          <el-table-column prop="unit" label="单位" width="80" />
          <el-table-column label="量程" min-width="130">
            <template #default="{ row }">{{ row.range_min ?? '-' }} ~ {{ row.range_max ?? '-' }}</template>
          </el-table-column>
          <el-table-column prop="sample_rate" label="采样率" width="90" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag size="small" :type="row.status === '启用' ? 'success' : 'info'">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="140" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="openTag(row)">编辑</el-button>
              <el-button link type="danger" size="small" @click="removeTag(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="sceneVisible" :title="form.scene_id ? '编辑实验场次' : '新增实验场次'" width="800px" destroy-on-close>
      <el-form :model="form" label-width="96px" size="small">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="业务领域">
              <el-select v-model="form.domain" style="width: 100%" filterable allow-create>
                <el-option v-for="item in domains" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="实验日期"><el-date-picker v-model="form.date" type="date" value-format="YYYY-MM-DD" style="width: 100%" /></el-form-item></el-col>
          <el-col :span="24">
            <el-form-item label="实验时段">
              <el-time-picker v-model="form.period" is-range value-format="HH:mm" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24"><el-form-item label="实验任务" required><el-input v-model="form.task" /></el-form-item></el-col>
          <el-col :span="24">
            <el-form-item label="任务时段">
              <el-time-picker v-model="form.taskPeriod" is-range value-format="HH:mm" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="实验科目" required><el-input v-model="form.subject" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="轮次"><el-input-number v-model="form.round" :min="1" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="实验条件"><el-input v-model="form.condition" type="textarea" :rows="2" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="人员信息" required><el-input v-model="form.persons" placeholder="主试、被试等" /></el-form-item></el-col>
          <el-col :span="24"><el-form-item label="设备信息" required><el-input v-model="form.devices" placeholder="座舱、生理仪、眼动仪等" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="form.status" style="width: 100%">
                <el-option v-for="item in statuses" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button size="small" @click="sceneVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitScene">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="copyVisible" title="复制历史场次" width="580px" destroy-on-close>
      <el-form :model="copyForm" label-width="96px" size="small">
        <el-form-item label="源场次">
          <el-select v-model="copyForm.source" style="width: 100%" filterable>
            <el-option v-for="item in rows" :key="item.scene_id" :label="`${item.scene_code} ${item.subject}`" :value="item.scene_id" />
          </el-select>
        </el-form-item>
        <el-form-item label="继承字段">
          <el-checkbox-group v-model="copyForm.copyItems">
            <el-checkbox v-for="item in copyItems" :key="item" :label="item">{{ item }}</el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <el-form-item label="新实验日期">
          <el-date-picker v-model="copyForm.date" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="轮次"><el-input-number v-model="copyForm.round" :min="1" /></el-form-item>
        <el-form-item label="人员信息"><el-input v-model="copyForm.persons" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="copyForm.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button size="small" @click="copyVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitCopy">生成新场次</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="tagVisible" :title="tagForm.tag_id ? '编辑数据标识' : '新增数据标识'" width="620px" destroy-on-close>
      <el-form :model="tagForm" label-width="96px" size="small">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="标识编码" required><el-input v-model="tagForm.tag_code" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="标识名称" required><el-input v-model="tagForm.tag_name" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="分类">
              <el-select v-model="tagForm.category" style="width: 100%" filterable allow-create>
                <el-option v-for="item in categories" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="数据类型">
              <el-select v-model="tagForm.data_type" style="width: 100%">
                <el-option v-for="item in dataTypes" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8"><el-form-item label="单位"><el-input v-model="tagForm.unit" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="量程下限"><el-input v-model="tagForm.range_min" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="量程上限"><el-input v-model="tagForm.range_max" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="采样率"><el-input v-model="tagForm.sample_rate" /></el-form-item></el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-select v-model="tagForm.status" style="width: 100%">
                <el-option label="启用" value="启用" />
                <el-option label="停用" value="停用" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24"><el-form-item label="备注"><el-input v-model="tagForm.remark" type="textarea" :rows="2" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button size="small" @click="tagVisible = false">取消</el-button>
        <el-button type="primary" size="small" @click="submitTag">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped src="../common.css"></style>
