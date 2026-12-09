<script setup lang="ts">
  import { computed, onMounted, ref } from 'vue'
  import { ElMessage, ElMessageBox } from 'element-plus'
  import { Plus, Refresh, RefreshLeft, Search, UploadFilled } from '@element-plus/icons-vue'
  import request from '@/utils/http'

  /** 规则列表 */
  const rules = ref<any[]>([])

  /** 查询条件 */
  const query = ref({ keyword: '', status: '', scene: '', category: '' })

  /** 规则分类：数据清洗（原有规则） / 数据分析（算法类规则） */
  const categoryOptions = ['数据清洗', '数据分析']
  const categoryLabel = (value: string) => value || '数据清洗'

  /** 适用场景：复杂规则可在数据去重、格式转换、异常检测、数据分析四类画布构件库中使用 */
  const sceneOptions = [
    { value: 'dedup', label: '数据去重' },
    { value: 'transform', label: '格式转换' },
    { value: 'anomaly', label: '异常检测' },
    { value: 'analysis', label: '数据分析' }
  ]
  const sceneLabel = (value: string) =>
    sceneOptions.find((item) => item.value === value)?.label || value

  const filteredRules = computed(() =>
    rules.value.filter((row) => {
      const keyword = query.value.keyword.trim()
      if (keyword) {
        const text = `${row.ruleName || ''} ${row.jarName || ''}`.toLowerCase()
        if (!text.includes(keyword.toLowerCase())) return false
      }
      if (query.value.status && row.status !== query.value.status) return false
      if (query.value.category && categoryLabel(row.category) !== query.value.category) return false
      // 未配置场景的历史规则视为全部场景可用
      if (query.value.scene && Array.isArray(row.scenes) && row.scenes.length
        && !row.scenes.includes(query.value.scene)) return false
      return true
    })
  )

  const resetQuery = () => {
    query.value = { keyword: '', status: '', scene: '', category: '' }
  }

  // ==================== 规则列表 ====================
  const loading = ref(false)

  const loadRules = async () => {
    loading.value = true
    try {
      const res: any = await request.post({
        url: '/data/ComplexRuleQuery',
        data: {}
      })
      const rows = Array.isArray(res) ? res : res?.data || []
      rules.value = rows.map((row: any) => ({
        ruleId: row.rule_id,
        ruleName: row.rule_name,
        description: row.description || '',
        category: row.category || '数据清洗',
        jarName: row.jar_name || '',
        jarSize: row.jar_size == null ? 0 : Number(row.jar_size),
        version: row.version == null ? 1 : Number(row.version),
        scenes: row.scenes ? String(row.scenes).split(',').filter(Boolean) : [],
        status: row.status === '20' ? '启用' : '停用',
        creationDate: row.creation_date || '',
        lastUpdatedDate: row.last_updated_date || ''
      }))
    } catch {
      rules.value = []
    } finally {
      loading.value = false
    }
  }

  const formatSize = (size: number) => {
    if (!size) return '-'
    if (size < 1024) return `${size} B`
    if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
    return `${(size / 1024 / 1024).toFixed(2)} MB`
  }

  // ==================== 上传 ====================
  const uploadVisible = ref(false)
  const uploading = ref(false)
  const uploadRef = ref<any>()
  const fileRaw = ref<File | null>(null)
  const uploadForm = ref({ ruleName: '', description: '', scenes: ['dedup', 'transform', 'anomaly'], category: '数据清洗' })
  /** 编辑模式：非空表示正在编辑已有规则 */
  const editingRuleId = ref('')
  const isEditing = computed(() => !!editingRuleId.value)

  const openUpload = () => {
    editingRuleId.value = ''
    uploadForm.value = { ruleName: '', description: '', scenes: ['dedup', 'transform', 'anomaly'], category: '数据清洗' }
    fileRaw.value = null
    uploadVisible.value = true
    uploadRef.value?.clearFiles?.()
  }

  /** 编辑规则：可修改名称、说明、适用场景，并可选择重新上传 jar */
  const openEdit = (row: any) => {
    editingRuleId.value = row.ruleId
    uploadForm.value = {
      ruleName: row.ruleName || '',
      description: row.description || '',
      scenes: Array.isArray(row.scenes) && row.scenes.length
        ? [...row.scenes]
        : ['dedup', 'transform', 'anomaly'],
      category: row.category || '数据清洗'
    }
    fileRaw.value = null
    uploadVisible.value = true
    uploadRef.value?.clearFiles?.()
  }

  const onFileChange = (file: any) => {
    fileRaw.value = file.raw || null
    // 未填写名称时用 jar 文件名兜底
    if (!uploadForm.value.ruleName && file.name) {
      uploadForm.value.ruleName = String(file.name).replace(/\.jar$/i, '')
    }
  }

  const onFileRemove = () => {
    fileRaw.value = null
  }

  const onExceed = () => {
    ElMessage.warning('一次只能上传一个 jar 文件')
  }

  const submitUpload = async () => {
    if (!uploadForm.value.ruleName.trim()) {
      ElMessage.warning('请填写规则名称')
      return
    }
    if (!isEditing.value && !fileRaw.value) {
      ElMessage.warning('请选择要上传的 jar 文件')
      return
    }
    if (!uploadForm.value.scenes.length) {
      ElMessage.warning('请至少选择一个适用场景')
      return
    }
    uploading.value = true
    try {
      if (fileRaw.value) {
        // 新增规则或重新上传 jar（编辑时版本号自动 +1）
        const formData = new FormData()
        formData.append('file', fileRaw.value)
        formData.append('rule_name', uploadForm.value.ruleName.trim())
        formData.append('description', uploadForm.value.description.trim())
        formData.append('scenes', uploadForm.value.scenes.join(','))
        formData.append('category', uploadForm.value.category)
        if (editingRuleId.value) {
          formData.append('rule_id', editingRuleId.value)
        }
        await request.post({
          url: '/data/ComplexRuleUpload',
          data: formData,
          timeout: 300000
        })
        ElMessage.success(isEditing.value ? '规则已更新，版本号已 +1' : '规则上传成功')
      } else {
        // 编辑模式：仅修改名称和说明
        await request.post({
          url: '/data/ComplexRuleUpdate',
          data: {
            rule_id: editingRuleId.value,
            rule_name: uploadForm.value.ruleName.trim(),
            description: uploadForm.value.description.trim(),
            scenes: uploadForm.value.scenes.join(','),
            category: uploadForm.value.category
          }
        })
        ElMessage.success('保存成功')
      }
      uploadVisible.value = false
      loadRules()
    } catch {
      // 请求层已统一提示错误
    } finally {
      uploading.value = false
    }
  }

  // ==================== 启停 / 下载 / 删除 ====================
  const toggleStatus = async (row: any) => {
    const next = row.status === '启用' ? '停用' : '启用'
    try {
      await ElMessageBox.confirm(`确认${next}规则「${row.ruleName}」吗？`, `${next}确认`, {
        confirmButtonText: `确认${next}`,
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return
    }
    try {
      await request.post({
        url: '/data/ComplexRuleStatus',
        data: { rule_id: row.ruleId, status: next === '启用' ? '20' : '00' }
      })
      ElMessage.success(`${next}成功`)
      loadRules()
    } catch {
      // 请求层已统一提示错误
    }
  }

  const downloadRule = (row: any) => {
    const apiBase = import.meta.env.VITE_API_URL
    window.open(`${apiBase}/data/ComplexRuleDownload?rule_id=${encodeURIComponent(row.ruleId)}`)
  }

  const deleteRule = async (row: any) => {
    try {
      await ElMessageBox.confirm(`确认删除规则「${row.ruleName}」吗？`, '删除确认', {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return
    }
    try {
      await request.post({
        url: '/data/ComplexRuleDelete',
        data: { rule_id: row.ruleId }
      })
      ElMessage.success('删除成功')
      loadRules()
    } catch {
      // 请求层已统一提示错误
    }
  }

  onMounted(loadRules)
</script>

<template>
  <div class="complex-rule-page">
    <div class="page-head">
      <div>
        <h3>复杂规则管理</h3>
        <p>上传复杂清洗规则 jar，可按数据去重、格式转换、异常检测配置适用场景，启用后在对应画布的构件库中展示并可拖入流程执行</p>
      </div>
      <div class="head-actions">
        <el-button type="primary" :icon="Plus" @click="openUpload">上传规则</el-button>
        <el-button :icon="Refresh" @click="loadRules">刷新</el-button>
      </div>
    </div>

    <el-card shadow="never" class="query-card">
      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="规则名称">
          <el-input v-model="query.keyword" placeholder="请输入规则名称或 jar 文件名" clearable style="width: 240px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="启用" value="启用" />
            <el-option label="停用" value="停用" />
          </el-select>
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.category" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用场景">
          <el-select v-model="query.scene" placeholder="全部" clearable style="width: 160px">
            <el-option v-for="item in sceneOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search">查询</el-button>
          <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div class="toolbar-left">
          <span class="table-title">规则列表</span>
          <el-tag size="small" type="info">共 {{ filteredRules.length }} 条</el-tag>
        </div>
        <div class="toolbar-tip">仅启用且匹配当前画布场景的规则会出现在画布构件库中</div>
      </div>

      <el-table :data="filteredRules" border stripe v-loading="loading" height="calc(100vh - 430px)" style="width: 100%">
        <el-table-column prop="ruleName" label="规则名称" min-width="180" show-overflow-tooltip />
        <el-table-column label="分类" width="110" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.category === '数据分析' ? 'warning' : 'info'">
              {{ row.category }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="规则说明" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">{{ row.description || '-' }}</template>
        </el-table-column>
        <el-table-column label="适用场景" min-width="200">
          <template #default="{ row }">
            <template v-if="row.scenes.length">
              <el-tag
                v-for="scene in row.scenes"
                :key="scene"
                size="small"
                :type="scene === 'dedup' ? 'success' : scene === 'transform' ? 'primary' : 'warning'"
                style="margin-right: 4px"
              >
                {{ sceneLabel(scene) }}
              </el-tag>
            </template>
            <el-tag v-else size="small" type="info">全部场景</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="jarName" label="jar 文件" min-width="200" show-overflow-tooltip />
        <el-table-column label="文件大小" width="110" align="center">
          <template #default="{ row }">{{ formatSize(row.jarSize) }}</template>
        </el-table-column>
        <el-table-column prop="version" label="版本" width="80" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="row.status === '启用' ? 'success' : 'danger'">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastUpdatedDate" label="更新时间" width="170" align="center" />
        <el-table-column label="操作" width="280" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="toggleStatus(row)">{{ row.status === '启用' ? '停用' : '启用' }}</el-button>
            <el-button link type="primary" @click="downloadRule(row)">下载</el-button>
            <el-button link type="danger" @click="deleteRule(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog
      v-model="uploadVisible"
      :title="isEditing ? '编辑复杂规则' : '上传复杂规则'"
      width="640px"
      destroy-on-close
    >
      <el-form :model="uploadForm" label-width="90px">
        <el-form-item label="规则名称" required>
          <el-input v-model="uploadForm.ruleName" placeholder="请输入规则名称（构件库中展示的名称）" />
        </el-form-item>
        <el-form-item label="分类" required>
          <el-select v-model="uploadForm.category" style="width: 220px">
            <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <div class="scene-tip">数据清洗用于清洗类规则，数据分析用于算法类规则</div>
        </el-form-item>
        <el-form-item label="规则说明">
          <el-input v-model="uploadForm.description" type="textarea" :rows="3" placeholder="请输入规则说明" />
        </el-form-item>
        <el-form-item label="适用场景" required>
          <el-checkbox-group v-model="uploadForm.scenes">
            <el-checkbox v-for="item in sceneOptions" :key="item.value" :value="item.value" :label="item.value">
              {{ item.label }}
            </el-checkbox>
          </el-checkbox-group>
          <div class="scene-tip">勾选的场景会在对应画布（数据去重 / 格式转换 / 异常检测）的构件库中展示</div>
        </el-form-item>
        <el-form-item :label="isEditing ? '重新上传 jar' : '规则 jar'" :required="!isEditing">
          <el-upload
            ref="uploadRef"
            class="rule-upload"
            drag
            :auto-upload="false"
            :limit="1"
            accept=".jar"
            :on-change="onFileChange"
            :on-remove="onFileRemove"
            :on-exceed="onExceed"
          >
            <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
            <div class="el-upload__text">将 jar 拖到此处，或<em>点击选择</em></div>
            <template #tip>
              <div class="el-upload__tip">
                <template v-if="isEditing">
                  不选择文件则保留原 jar，仅修改名称和说明；选择后会生成新版本（版本号 +1）
                </template>
                <template v-else>
                  jar 内需提供实现 com.sunsheen.hearken.hkbdst.clean.api.FlightControlCleanRule 的类，
                  并在 META-INF/clean-rule.properties 中配置 implClass
                </template>
              </div>
            </template>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="submitUpload">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
  .complex-rule-page {
    height: calc(100vh - 119px);
    padding: 15px;
    box-sizing: border-box;
    overflow: auto;
    background-color: #f5f7fa;
  }

  .page-head {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    margin-bottom: 12px;
  }

  .page-head h3 {
    margin: 0 0 6px;
    font-size: 18px;
    font-weight: 600;
    color: #303133;
  }

  .page-head p {
    margin: 0;
    font-size: 13px;
    color: #909399;
  }

  .head-actions {
    display: flex;
    gap: 8px;
    flex-shrink: 0;
  }

  .query-card,
  .table-card {
    margin-bottom: 12px;
    border: 1px solid #e4e7ed;
    border-radius: 6px;
  }

  .query-card :deep(.el-card__body) {
    padding: 14px 16px 2px;
  }

  .query-form :deep(.el-form-item) {
    margin-bottom: 12px;
  }

  .table-card :deep(.el-card__body) {
    padding: 0 16px 12px;
  }

  .table-toolbar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 12px 0;
  }

  .toolbar-left {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .table-title {
    font-size: 14px;
    font-weight: 600;
    color: #303133;
  }

  .toolbar-tip {
    font-size: 12px;
    color: #909399;
  }

  .rule-upload {
    width: 100%;
  }

  .scene-tip {
    margin-top: 4px;
    font-size: 12px;
    line-height: 1.5;
    color: #909399;
  }
</style>
