<script lang="ts" setup>
  import {
    updateMetaData,
    selectDictByType,
    selectConfigConnect
  } from '@/api/rescatalog/datacatalogs'
  import { insertRescatalog, updateRescatalog } from '@/api/rescatalog/rescatalogType'
  import { ElMessage } from 'element-plus'
  import TreeTransfer from './TreeTransfer/index.vue'
  const props = defineProps({
    typeData: Object,
    // 新增时目标库默认选中的库 schema：ODS 页面为 HKBDST_ODS，DW 页面传 HKBDST_DW
    defaultTargetSchema: {
      type: String,
      default: 'HKBDST_ODS'
    }
  })
  const visible = defineModel({
    default: false,
    type: Boolean,
    required: true
  })

  const mode = ref('add')
  let _fullDataBaseList = []
  const dataBaseList = ref([])
  const createTableOptions = ref([
    {
      label: '是',
      value: '1'
    },
    {
      label: '否',
      value: '0'
    }
  ])
  const transferRef = ref()
  // 数据库连接接口返回达梦大写列名，统一转换为页面使用的小写字段
  const normalizeConnectList = (res: any) => {
    const list = Array.isArray(res) ? res : res?.data ?? []
    return list.map((item: any) => ({
      ...item,
      connect_id: item.connect_id ?? item.CONNECT_ID,
      connect_name: item.connect_name ?? item.CONNECT_NAME,
      database_type: item.database_type ?? item.DATABASE_TYPE,
      db_schema: item.db_schema ?? item.DB_SCHEMA
    }))
  }
  /** 新增资料集时目标库默认选中：ODS 页面默认 ODS 库，DW 页面默认 DM 库 */
  const applyDefaultTarget = (force = false) => {
    if (!force && mode.value !== 'add') return
    if (searchForm.target_connect_id) return
    const schema = String(props.defaultTargetSchema || 'HKBDST_ODS').toUpperCase()
    const hit =
      _fullDataBaseList.find(
        (item: any) => String(item.db_schema || '').toUpperCase() === schema
      ) ||
      _fullDataBaseList.find((item: any) => {
        const name = String(item.connect_name || '').toLowerCase()
        return schema === 'HKBDST_DW'
          ? name.includes('dw') || name.includes('dm')
          : name.includes('ods')
      })
    if (hit) {
      searchForm.target_connect_id = hit.connect_id
    }
  }
  const loadConfigConnect = () => {
    selectConfigConnect().then((res: any) => {
      const list = normalizeConnectList(res)
      _fullDataBaseList = list
      dataBaseList.value = list.map((item: any) => {
        return {
          label: item.connect_name,
          value: item.connect_id
        }
      })
      applyDefaultTarget()
    })
  }

  /** 递归查找资料集分类节点（如「设计类」） */
  const findTypeIdByName = (data: any, name: string): string => {
    if (!data) return ''
    const roots = Array.isArray(data) ? data : [data]
    for (const node of roots) {
      if (!node) continue
      if ((node.text || node.name || node.label) === name) return node.id
      const child = findTypeIdByName(node.children || [], name)
      if (child) return child
    }
    return ''
  }
  onMounted(() => {
    selectDictByType('data_type').then((res: any) => {
      dataTypeOptions.value = res.map((item: any) => ({
        ...item,
        label: item.text,
        value: item.code
      }))
    })
    loadConfigConnect()
  })
  const emit = defineEmits(['refresh'])

  // 表单数据
  const searchForm = reactive({
    rescatalog_code: '',
    rescatalog_name: '',
    source_connect_id: '',
    target_connect_id: '',
    memo: ' ',
    typeId: [],
    createtable: '1'
  })

  /** Excel 导入的数据行（暂存，保存后写 sessionStorage，发布时读出来调后端 INSERT） */
  const excelPayload = ref<{ headers: string[]; rows: any[][]; tableName?: string } | null>(null)

  // 数据类型选项
  const dataTypeOptions = ref([])

  const rescatalog_record_id = ref('')

  // 表单校验
  const validateForm = (): boolean => {
    if (!searchForm.rescatalog_name) {
      ElMessage.warning('请输入资料集中文名')
      return false
    }
    if (!searchForm.rescatalog_code) {
      ElMessage.warning('请输入资料集编码')
      return false
    }

    if (searchForm.typeId.length == 0) {
      ElMessage.warning('请选择资料集分类')
      return false
    }
    if (!searchForm.target_connect_id) {
      ElMessage.warning('请选择目标库')
      return false
    }
    return true
  }

  // 保存
  const handleSave = () => {
    if (!validateForm()) return
    const metaData = transferRef.value?.getValue() || []
    const flushPayloadToStorage = () => {
      if (excelPayload.value && excelPayload.value.rows.length > 0) {
        try {
          sessionStorage.setItem("excel_import_pending", JSON.stringify(excelPayload.value))
        } catch (e) {
          console.warn("sessionStorage 写入失败", e)
        }
      }
    }
    if (mode.value == 'add') {
      insertRescatalog({
        ...searchForm,
        typeId: searchForm.typeId.map((item) => ({ id: item })),
        metaData: metaData
      }).then((res) => {
        ElMessage.success('保存成功，请点击「发布」后查看 Excel 数据')
        flushPayloadToStorage()
        visible.value = false
        emit('refresh')
      })
    } else {
      updateRescatalog({
        ...searchForm,
        typeId: searchForm.typeId.map((item) => ({ id: item })),
        rescatalog_record_id: rescatalog_record_id.value,
        metaData: metaData
      }).then((res) => {
        ElMessage.success('保存成功，请点击「发布」后查看 Excel 数据')
        flushPayloadToStorage()
        visible.value = false
        emit('refresh')
      })
    }
  }

  // 关闭
  const handleClose = () => {
    visible.value = false
  }

  // 重置表单
  const resetForm = () => {
    searchForm.memo = ''
    searchForm.rescatalog_code = ''
    searchForm.rescatalog_name = ''
    searchForm.source_connect_id = ''
    searchForm.target_connect_id = ''
    searchForm.createtable = '1'
    excelPayload.value = null
    // 资料集分类默认选中「设计类」
    const designTypeId = findTypeIdByName(props.typeData, '设计类')
    searchForm.typeId = designTypeId ? [designTypeId] : []
    // 新增时目标库默认选中 ODS
    applyDefaultTarget(true)
  }

  /** 将表格名称转换为合法的资料集标识符 */
  const normalizeRescatalogCode = (name: string) => {
    let code = String(name || '')
      .trim()
      .replace(/\.(xlsx|xls)$/i, '')
      .replace(/[^a-zA-Z0-9_]/g, '_')
      .replace(/_+/g, '_')
      .replace(/^_+|_+$/g, '')
    if (!code) {
      code = 'ds_' + Date.now().toString(36)
    }
    if (!/^[a-zA-Z_]/.test(code)) {
      code = 'ds_' + code
    }
    return code.slice(0, 64)
  }

  /** Excel 导入完成：按表格名称自动填充资料集名称与标识符 */
  const onExcelDataReady = (payload: any) => {
    excelPayload.value = {
      headers: payload?.headers || [],
      rows: payload?.rows || [],
      tableName: payload?.tableName || ''
    }
    const tableName = String(payload?.tableName || '').trim()
    // 资料集名称优先取 Excel 文件名中的中文（如 FLIGHT_CONTROL_DATA_飞控数据 → 飞控数据）
    const datasetName = String(payload?.datasetName || tableName || '').trim()
    if (!datasetName) return
    // 新增时按 Excel 自动填充，避免弹窗默认值导致不生效；编辑时保留用户已有输入
    if (mode.value === 'add' || !searchForm.rescatalog_name) {
      searchForm.rescatalog_name = datasetName
    }
    if (tableName && (mode.value === 'add' || !searchForm.rescatalog_code)) {
      searchForm.rescatalog_code = normalizeRescatalogCode(tableName)
    }
  }

  // 设置表单（编辑时使用）
  const setForm = (data: any) => {
    Object.assign(searchForm, data)
  }

  const setMode = (m: string) => {
    mode.value = m
  }

  const setRescatalogId = (id: string) => {
    rescatalog_record_id.value = id
    // 弹窗内容尚未挂载时 transferRef 可能还不存在，等渲染完成后再加载
    nextTick(() => {
      transferRef.value?.reset()
      transferRef.value?.reloadData(id)
    })
  }

  // 弹窗打开后再加载一次，避免首次进入时可选/已选元数据为空
  watch(visible, async (val) => {
    if (!val) return
    await nextTick()
    transferRef.value?.reset()
    transferRef.value?.reloadData(rescatalog_record_id.value)
    if (mode.value === 'add') {
      if (!searchForm.typeId.length) {
        const designTypeId = findTypeIdByName(props.typeData, '设计类')
        if (designTypeId) searchForm.typeId = [designTypeId]
      }
      applyDefaultTarget()
    }
  })


  // 自定义校验：source_connect_id 和 target_connect_id 不能相等
  const validateNotEqual = (_rule: any, value: string, callback: any) => {
    if (
      value &&
      searchForm.source_connect_id &&
      searchForm.target_connect_id &&
      searchForm.source_connect_id === searchForm.target_connect_id
    ) {
      return callback(new Error('来源库和目标库不能相同'))
    }
    callback()
  }

  // 未选择目标库或者目标库类型是neo4j则没有限制要求，否则有限制要求，资料集编码不能包含特殊字符
  const isNeo4j = computed(() => {
    if (!searchForm.target_connect_id) return true
    const tItem = _fullDataBaseList.find((item: any) => item.connect_id == searchForm.target_connect_id)
    debugger
    if (!tItem) return false
    if (tItem.database_type === "neo4j" ) {
      return true
    }
    return false
  })

  const formRules = reactive({
  // 初始空数组，由下方 watch(isNeo4j) 在 immediate 阶段回填
  rescatalog_code: [],
  source_connect_id: [{ validator: validateNotEqual, trigger: 'change' }],
  target_connect_id: [
    { required: true, message: '请选择目标库', trigger: 'change' },
    { validator: validateNotEqual, trigger: 'change' }
  ]
})

// 监听 isNeo4j 变化，动态切换 rescatalog_code 校验规则：
// - neo4j：仅必填
// - 关系型：必填 + 长度 + 命名规范
// immediate: true 确保组件创建时立即用 isNeo4j 当前值回填规则
watch(isNeo4j, (val) => {
  formRules.rescatalog_code = val
    ? [{ required: true, message: '请输入资料集编码', trigger: 'blur' }]
    : [
        { required: true, message: '请输入资料集编码', trigger: 'blur' },
        { min: 1, max: 64, message: '资料集编码长度不能超过64个字符', trigger: 'blur' },
        {
          pattern: /^[a-zA-Z_][a-zA-Z0-9_]*$/,
          message: '资料集编码只能包含字母、数字和下划线，且不能以数字开头',
          trigger: 'blur'
        }
      ]
}, { immediate: true })

  const handleDbChange = (val: string) => {
    
  }

  watch(
    () => visible.value,
    () => {
      if (visible.value) {
        loadConfigConnect()
      }
    }
  )

  defineExpose({
    resetForm,
    setForm,
    setMode,
    setRescatalogId
  })
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="资料集基本信息"
    width="1000px"
    top="10px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="max-height: calc(100vh - 200px); overflow: auto">
      <div style="height: 280px; overflow-y: auto">
        <ss:HFormPanel
          style="height: auto"
          :model="searchForm"
          :formRules="formRules"
        >
          <!-- 第一行 -->
          <ss:HTextField
            label-width="130px"
            label="资料集名称"
            required
            prop="rescatalog_name"
            v-model="searchForm.rescatalog_name"
            placeholder="请输入资料集名称"
            clearable
            :disabled="mode == 'show'"
          />
          <ss:HTextField
            label-width="130px"
            label="资料集标识符"
            required
            prop="rescatalog_code"
            v-model="searchForm.rescatalog_code"
            placeholder="请输入资料集标识符"
            clearable
            :disabled="mode == 'show'"
          />
          <ss:HFormItem
            label-width="130px"
            prop="typeId"
            required
            style="width: 370px"
            label="资料集分类"
          >
            <ss:HTreeSelect
              required
              multiple
              :data="props.typeData"
              v-model="searchForm.typeId"
              :props="{ label: 'text', children: 'children' }"
              node-key="id"
              placeholder="请选择资料集分类"
              clearable
              :disabled="mode == 'show'"
            />
          </ss:HFormItem>
          <ss:HComboField
            prop="source_connect_id"
            label-width="130px"
            label="来源库"
            placeholder=""
            clearable
            v-model="searchForm.source_connect_id"
            :options="dataBaseList"
          ></ss:HComboField>
          <ss:HComboField
            prop="target_connect_id"
            label-width="130px"
            required
            label="目标库"
            placeholder="全部"
            clearable
            v-model="searchForm.target_connect_id"
            :options="dataBaseList"
            @change="handleDbChange"
          ></ss:HComboField>
          <ss:HFormItem
            label-width="130px"
            prop="createtable"
            required
            style="width: 370px"
            label="是否创建物理表"
          >
            <ss:HComboField
              prop="createtable"
              required
              placeholder="请选择"
              clearable
              v-model="searchForm.createtable"
              :options="createTableOptions"
            ></ss:HComboField>
          </ss:HFormItem>
          <ss:HTextField
            label-width="130px"
            prop="memo"
            style="width: 100%"
            label="资料集摘要"
            v-model="searchForm.memo"
            type="textarea"
            placeholder="请输入资料集摘要"
            span="3"
            :rows="4"
            clearable
            :disabled="mode == 'show'"
          />
        </ss:HFormPanel>
      </div>
      <div class="mataTranser">
        <TreeTransfer
          :disabled="mode == 'show'"
          leftTitle="可选元数据"
          right-title="已选元数据"
          :rescatalog_record_id="rescatalog_record_id"
          ref="transferRef"
          @excel-data-ready="onExcelDataReady"
        />
      </div>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave" v-if="mode != 'show'">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
  /* 如果需要额外的样式调整 */
</style>

<style>
  .mataTranser .el-transfer__buttons {
    width: 100px;
    display: inline-flex;
    flex-direction: column;
    justify-content: center;
    align-items: center;
  }

  .mataTranser .el-transfer__button:nth-child(2) {
    margin-top: 5px;
  }

  .mataTranser .el-button + .el-button {
    margin-left: 0px;
  }

  .mataTranser .el-transfer-panel {
    width: calc(50% - 60px);
  }

  .mataTranser
    .el-transfer-panel
    .el-transfer-panel__header
    .el-checkbox
    .el-checkbox__label
    span.el-transfer-panel__header-title {
    left: 25px;
  }
</style>
