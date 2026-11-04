<script lang="ts" setup>
import 'vue3-cron-plus-picker/style.css'
import { Vue3CronPlusPicker } from 'vue3-cron-plus-picker'

import {
  deleteField,tableRef,getAllField,edit,
  allFields,handleSelectionChange,formRef,operEmits,
  getRescataLogNew,operVisible,handleSave,fieldSel,
  fieldOptions, incrementalFieldOptions, tableFields,handleAutoFill,formData,
  getDataBaseList,dataBaseList,handleDbChange,tableList,
  rescataLogList,businessSystemList,getBusinessSystemList,
  dbOptions, getDbOptions, handleChange,formRules,
  setTreeNode, normalizeCron, cronHint, confirmCronExpr, gatherModeOptions,
  resolveGatherMode, resetForm, saving
} from "./configModal";

// Cron picker 相关
const showCron = ref(false)
const cronExpression = ref('')
const openCronDialog = () => {
  cronExpression.value = formData.cron_expr
  showCron.value = true
}
const cronFill = async (contabValue: string) => {
  // 选择器产出的是 Quartz 风格（7 字段含年份、周字段用 ?），这里统一成后端可调度的 6 字段：
  // 去掉年份、秒位固定 0（后端按分钟粒度扫描，秒位非 0 会永不触发）
  const normalized = normalizeCron(contabValue)
  if (normalized !== String(contabValue || '').trim()) {
    ElMessage.info("已按平台调度粒度调整：秒位固定为 0，并去除年份字段")
  }
  // 点确定即校验：非法或间隔过小时提示，选「返回修改」则保留弹窗便于调整
  const allowed = await confirmCronExpr(normalized)
  if (!allowed) {
    cronExpression.value = normalized
    showCron.value = true
    return
  }
  formData.cron_expr = normalized
  showCron.value = false
}
// 定时表达式即时提示：非法 / 间隔过小直接在输入框下显示（纯前端，不请求接口）
const cronHintInfo = computed(() => cronHint(formData.cron_expr))

let emits = defineEmits(['close'])
operEmits.value = emits
const props = defineProps({
  treeData: Array,
  selectedTreeNode: {
    type: Object,
    default: null
  },
});
const handleClose = () => {
  visible.value = false;
  showCron.value = false;
  resetForm();
};

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});
onMounted(()=>{
  getDbOptions()
  getDataBaseList()
  getBusinessSystemList()
  getRescataLogNew()
  operVisible.value = visible
})
const setData = (data:any)=>{
  // 采集方式直接回显库中 gather_mode（0全量清空表/1全量不清空表/2增量），异常值兜底 1
  const gatherMode = resolveGatherMode(data)
  Object.assign(formData,{...data,
    gather_mode: gatherMode,
    connect_id:data.source_connect_id,
    table_name:data.source_table_name})
    // 回显时保留已带出的表与字段，不做清空
    data.source_connect_id&&handleDbChange(data.source_connect_id, true)
    handleAutoFill()
    // 新增场景没有 in_db_config_id，不请求已保存的字段映射，避免带入上一次的残留数据
    if (data.in_db_config_id) {
      getAllField(data.in_db_config_id)
    }
}
const setEdit = (val:boolean) =>{
  edit.value = val
  // 新增场景不预选采集方式，并清空增量字段，避免残留上一次编辑/新增的选择
  if (!val) {
    formData.gather_mode = ""
    formData.incremental_field = ""
  }
}
// 监听 selectedTreeNode prop 变化，设置禁用的源库分类值
watch(() => props.selectedTreeNode, (node) => {
  if (node) {
    setTreeNode(node)
  }
}, { immediate: true })

defineExpose({
  setData,
  setEdit,
  setTreeNode,
  resetForm,
  // 刷新「目标资源」下拉：每次打开弹窗前重新拉取，保证刚新增的资料集可选、编辑时能显示名称而非 id
  refreshTargetResourceList: getRescataLogNew
})

</script>
<template>
  <ss:HDialog
  top="30px"
    v-model="visible"
    title="采集配置"
    width="1300px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="height: 300px;">
      <ss:HFormPanel label-width="110px" :ref="(ref: any) => (formRef = ref)" :model="formData" :formRules="formRules">
        <ss:HTextField
          label-width="100px"
          label="配置名称"
          placeholder="请输入配置名称"
          prop="in_db_config_name"
          v-model="formData.in_db_config_name"
          clearable
        />
        <ss:HComboField
          label-width="100px"
          required
          label="业务系统"
          prop="business_system_code"
          v-model="formData.business_system_code"
          filterable
          placeholder="请选择业务系统"
          clearable
          :options="businessSystemList"
        ></ss:HComboField>
         <!-- <ss:HFormItem  prop="rescatalog_id" label-width="100px" label="目标资源">
          <ss:HTreeSelect
            :data="props.treeData"
            :props="{ label: 'text', children: 'children' }"
            node-key="id"
            default-expand-all
            :check-strictly="true"
            @change="handleAutoFill"
            v-model="formData.rescatalog_id"
            placeholder="请选择目标资源"
            clearable
          />
        </ss:HFormItem> -->
        <ss:HComboField
          label-width="100px"
          label="源库分类"
          placeholder="请选择源库分类"
          v-model="formData.db_category"
          clearable
          :options="dbOptions"
          @change="(val:any)=>handleChange(val)"
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="源库连接"
          v-model="formData.connect_id"
          @change="(val:any)=>handleDbChange(val)"
          filterable
          placeholder="请选择源库连接"
          prop="connect_id"
          clearable
          :options="dataBaseList"
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="数据表名"
          v-model="formData.table_name"
          placeholder="请选择数据表名，或手动输入英文表名"
          filterable
          prop="table_name"
          clearable
          @change="handleAutoFill"
          :options="tableList"
          allow-create
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="采集方式"
          prop="gather_mode"
          v-model="formData.gather_mode"
          placeholder="请选择采集方式"
          @change="(val:string)=>{val!=='2'&&(formData.incremental_field='')}"
          clearable
          :options="gatherModeOptions"
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          style="width: 796px"
          label="增量字段"
          filterable
          :disabled="formData.gather_mode!=='2'"
          v-model="formData.incremental_field"
          placeholder="请选择增量字段（仅日期/时间或数值类型）"
          clearable
          :options="incrementalFieldOptions"
        ></ss:HComboField>
        <ss:HTextField
          v-if="edit && formData.gather_mode==='2'"
          label-width="100px"
          style="width: 796px"
          label="上次增量水位"
          v-model="formData.incremental_value"
          placeholder="尚未执行过增量采集"
          disabled
        />
        <ss:HTextField
          v-if="edit && formData.gather_mode==='2'"
          label-width="100px"
          style="width: 796px"
          label="上次增量时间"
          v-model="formData.incremental_time"
          placeholder="尚未执行过增量采集"
          disabled
        />
        <ss:HComboField
          prop="rescatalog_id" label-width="100px" label="目标资源"
           v-model="formData.rescatalog_id"
           @change="handleAutoFill"
          placeholder="正常创建请选择已有资源；快速创建请输入新名称（作为目标表名：字母/下划线开头）"
          filterable
          allow-create
          default-first-option
          clearable
          :options="rescataLogList"
        ></ss:HComboField>
        <ss:HFormItem label-width="100px" label="定时采集">
          <div class="cron-picker-container">
            <el-input
              v-model="formData.cron_expr"
              placeholder="请输入正确的cron表达式"
              clearable
            >
              <template #append>
                <el-button @click="openCronDialog">配置cron</el-button>
              </template>
            </el-input>
            <div
              v-if="cronHintInfo.level !== 'none'"
              class="cron-hint"
              :class="`cron-hint--${cronHintInfo.level}`"
            >{{ cronHintInfo.text }}</div>
          </div>
        </ss:HFormItem>
        <ss:HTextField
          label-width="100px"
          style="width: 796px"
          label="备注"
          type="textarea"
          v-model="formData.memo"
          placeholder="请输入备注"
          clearable
          :row="3"
        />
      </ss:HFormPanel>
    </div>
    <el-dialog v-model="showCron" title="配置Cron表达式" width="700px">
      <Vue3CronPlusPicker @hide="showCron = false" @fill="cronFill" :expression="cronExpression" />
    </el-dialog>
    <div class="toolbar">
      <!-- <ss:HButton size="small" type="primary" @click="handleAutoFill">自动填充映射</ss:HButton> -->
      <ss:HButton size="small" type="danger" @click="deleteField">删除</ss:HButton>
      <!-- <ss:HButton size="small" type="primary">增加</ss:HButton>
      <ss:HButton size="small" type="primary">检测映射匹配情况</ss:HButton> -->
    </div>
    <div style="height: 260px" >
      <!-- 有目标资源时的表格 -->
      <ss:HGridPanel v-if="formData.rescatalog_id" class="full-table" :ref="(ref:any)=>tableRef=ref" :data="tableFields" border @selection-change="handleSelectionChange" row-key="target_field_name">
        <ss:HGridColumn type="selection" width="55" />
        <ss:HGridColumn prop="source_field_name" label="源字段中文名" show-overflow-tooltip />
        <ss:HGridColumn prop="source_field" label="源字段英文名" show-overflow-tooltip >
         <template #default="{ row }">
          <ss:HComboField
            style="width: 100%"
            placeholder="请选择源字段"
            clearable
            @change="(val:any)=>fieldSel(val,row)"
            :options="fieldOptions"
            :model-value="row.source_field"
          ></ss:HComboField>
        </template>
        </ss:HGridColumn>
        <ss:HGridColumn prop="source_field_type" label="源字段类型" width="120" />
        <ss:HGridColumn prop="target_field_name" label="目的字段中文名" width="140" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field" label="目的字段英文名" width="140" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field_type" label="目的字段类型" width="120" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field_length" label="目的字段长度" width="120" show-overflow-tooltip />
      </ss:HGridPanel>

      <!-- 无目标资源时的表格 -->
      <ss:HGridPanel v-else class="full-table" :ref="(ref:any)=>tableRef=ref" :data="tableFields" border @selection-change="handleSelectionChange" row-key="source_field">
        <ss:HGridColumn type="selection" width="55" />
        <ss:HGridColumn prop="source_field_name" label="源字段中文名" show-overflow-tooltip />
        <ss:HGridColumn prop="source_field" label="源字段英文名" show-overflow-tooltip />
        <ss:HGridColumn prop="source_field_type" label="源字段类型" width="120" />
        <ss:HGridColumn prop="target_field_name" label="目的字段中文名" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <el-input
              v-model="row.target_field_name"
              size="small"
              placeholder="请输入"
            />
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn prop="target_field" label="目的字段英文名" width="140" show-overflow-tooltip>
          <template #default="{ row }">
            <el-input
              v-model="row.target_field"
              size="small"
              placeholder="请输入"
            />
          </template>
        </ss:HGridColumn>
        <ss:HGridColumn prop="target_field_type" label="目的字段类型" width="120" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field_length" label="目的字段长度" width="120" show-overflow-tooltip />
      </ss:HGridPanel>
    </div>
    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton @click="handleSave" :loading="saving" type="primary">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>
<style scoped>
.toolbar{
    margin-bottom: 10px;
}
:deep(.el-table .el-form-item--default){
  margin-bottom:0px 
}
:deep(.h-form-panel .el-form-item) {
  width: 400px;
}
.cron-picker-container {
  width: 100%;
}
.cron-hint {
  margin-top: 4px;
  font-size: 12px;
  line-height: 18px;
}
.cron-hint--warn {
  color: #e6a23c;
}
.cron-hint--error {
  color: #f56c6c;
}
</style>