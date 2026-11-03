<script lang="ts" setup>
  import { selectDictByType, selectConfigConnect } from '@/api/rescatalog/datacatalogs'
  import { insertRescatalog, updateRescatalog } from '@/api/rescatalog/rescatalogType'
  import { ElMessage } from 'element-plus'
  import TreeTransfer from './TreeTransfer/index.vue'
  const props = defineProps({
    typeData: Object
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
  const formPanelRef = ref()
  const transferRef = ref()
  onMounted(() => {
    selectDictByType('data_type').then((res: any) => {
      dataTypeOptions.value = res.map((item: any) => ({
        ...item,
        label: item.text,
        value: item.code
      }))
    })
    selectConfigConnect().then((res: any) => {
      _fullDataBaseList = [...res]
      dataBaseList.value = res.map((item: any) => {
        return {
          label: item.connect_name,
          value: item.connect_id
        }
      })
    })
  })
  const emit = defineEmits(['refresh'])

  // 表单数据
  const searchForm = reactive({
    rescatalog_code: '',
    rescatalog_name: '',
    source_connect_id: '',
    target_connect_id: '',
    memo: '',
    typeId: [],
    createtable: '1'
  })

  // 数据类型选项
  const dataTypeOptions = ref([])

  const rescatalog_record_id = ref('')

  // 表单校验
  const validateForm = (): boolean => {
    if (!searchForm.rescatalog_name || !searchForm.rescatalog_name.trim()) {
      ElMessage.warning('请输入资料集名称')
      return false
    }
    if (!searchForm.rescatalog_code || !searchForm.rescatalog_code.trim()) {
      ElMessage.warning('请输入资料集标识符')
      return false
    }
    if (!isNeo4j.value) {
      if (searchForm.rescatalog_code.length > 64) {
        ElMessage.warning('资料集标识符长度不能超过64个字符')
        return false
      }
      if (!/^[a-zA-Z_][a-zA-Z0-9_]*$/.test(searchForm.rescatalog_code)) {
        ElMessage.warning('资料集标识符只能包含字母、数字和下划线，且不能以数字开头')
        return false
      }
    }
    if (!searchForm.typeId || searchForm.typeId.length === 0) {
      ElMessage.warning('请选择资料集分类')
      return false
    }
    if (!searchForm.target_connect_id) {
      ElMessage.warning('请选择目标库')
      return false
    }
    if (
      searchForm.source_connect_id &&
      searchForm.target_connect_id &&
      searchForm.source_connect_id === searchForm.target_connect_id
    ) {
      ElMessage.warning('来源库和目标库不能相同')
      return false
    }
    if (!searchForm.createtable && searchForm.createtable !== 0) {
      ElMessage.warning('请选择是否创建物理表')
      return false
    }
    return true
  }

  // 保存
  const handleSave = async () => {
    let formValid = true
    if (formPanelRef.value?.validate) {
      try {
        const res = formPanelRef.value.validate()
        if (res && typeof res.then === 'function') {
          formValid = await res.catch(() => false)
        }
      } catch {
        formValid = false
      }
    }
    if (!validateForm()) return
    if (!formValid) return

    const metaData = transferRef.value?.getValue() || []
    if (mode.value == 'add') {
      insertRescatalog({
        ...searchForm,
        typeId: searchForm.typeId.map((item: any) => ({ id: item })),
        metaData: metaData
      }).then(() => {
        ElMessage.success('保存成功')
        visible.value = false
        emit('refresh')
      })
    } else {
      updateRescatalog({
        ...searchForm,
        typeId: searchForm.typeId.map((item: any) => ({ id: item })),
        rescatalog_record_id: rescatalog_record_id.value,
        metaData: metaData
      }).then(() => {
        ElMessage.success('保存成功')
        visible.value = false
        emit('refresh')
      })
    }
  }

  // 关闭
  const handleClose = () => {
    formPanelRef.value?.clearValidate?.()
    visible.value = false
  }

  // 重置表单
  const resetForm = () => {
    searchForm.memo = ''
    searchForm.rescatalog_code = ''
    searchForm.typeId = []
    searchForm.rescatalog_name = ''
    searchForm.source_connect_id = ''
    searchForm.target_connect_id = ''
    searchForm.createtable = '1'
    nextTick(() => {
      formPanelRef.value?.clearValidate?.()
    })
  }

  // 设置表单（编辑时使用）
  const setForm = (data: any) => {
    Object.assign(searchForm, data)
    if (!searchForm.createtable) {
      searchForm.createtable = data.createtable || '1'
    }
    nextTick(() => {
      formPanelRef.value?.clearValidate?.()
    })
  }

  const setMode = (m: string) => {
    mode.value = m
  }

  const setRescatalogId = (id: string) => {
    rescatalog_record_id.value = id
    nextTick(() => {
      if (transferRef.value) {
        transferRef.value.reset()
        transferRef.value.reloadData(id)
      } else {
        setTimeout(() => {
          transferRef.value?.reset()
          transferRef.value?.reloadData(id)
        }, 50)
      }
    })
  }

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
    const tItem = _fullDataBaseList.find(
      (item: any) => item.connect_id == searchForm.target_connect_id
    )
    if (!tItem) return false
    if (tItem.database_type === 'neo4j') {
      return true
    }
    return false
  })

  const formRules = reactive({
    rescatalog_name: [{ required: true, message: '请输入资料集名称', trigger: 'blur' }],
    // 初始空数组，由下方 watch(isNeo4j) 在 immediate 阶段回填
    rescatalog_code: [],
    typeId: [
      {
        validator: (_rule: any, value: any, callback: any) => {
          if (!value || (Array.isArray(value) && value.length === 0)) {
            return callback(new Error('请选择资料集分类'))
          }
          callback()
        },
        trigger: 'change'
      }
    ],
    source_connect_id: [{ validator: validateNotEqual, trigger: 'change' }],
    target_connect_id: [
      { required: true, message: '请选择目标库', trigger: 'change' },
      { validator: validateNotEqual, trigger: 'change' }
    ],
    createtable: [{ required: true, message: '请选择是否创建物理表', trigger: 'change' }]
  })

  // 监听 isNeo4j 变化，动态切换 rescatalog_code 校验规则：
  // - neo4j：仅必填
  // - 关系型：必填 + 长度 + 命名规范
  // immediate: true 确保组件创建时立即用 isNeo4j 当前值回填规则
  watch(
    isNeo4j,
    (val) => {
      formRules.rescatalog_code = val
        ? [{ required: true, message: '请输入资料集标识符', trigger: 'blur' }]
        : [
            { required: true, message: '请输入资料集标识符', trigger: 'blur' },
            { min: 1, max: 64, message: '资料集标识符长度不能超过64个字符', trigger: 'blur' },
            {
              pattern: /^[a-zA-Z_][a-zA-Z0-9_]*$/,
              message: '资料集标识符只能包含字母、数字和下划线，且不能以数字开头',
              trigger: 'blur'
            }
          ]
    },
    { immediate: true }
  )

  const handleDbChange = () => {}

  watch(
    () => visible.value,
    () => {
      if (visible.value) {
        selectConfigConnect().then((res: any) => {
          dataBaseList.value = res.map((item: any) => {
            return {
              label: item.connect_name,
              value: item.connect_id
            }
          })
        })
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
    <div class="modal-body-wrapper">
      <div class="form-container">
        <ss:HFormPanel ref="formPanelRef" :model="searchForm" :formRules="formRules">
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
            :rows="2"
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
  .modal-body-wrapper {
    overflow: hidden;
    display: flex;
    flex-direction: column;
  }

  .form-container {
    height: 260px;
    flex-shrink: 0;
    overflow-y: auto;
  }

  .mataTranser {
    height: 350px;
    margin-top: 10px;
    flex-shrink: 0;
  }

  .mataTranser :deep(.tree-transfer) {
    height: 100%;
    min-height: 0;
  }
</style>

<style>
  .mataTranser .tree-transfer {
    height: 100%;
    min-height: 0;
  }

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
