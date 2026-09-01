<script lang="ts" setup>

import {
  deleteField,tableRef,getAllField,edit,
  allFields,handleSelectionChange,formRef,operEmits,
  getRescataLogNew,operVisible,handleSave,fieldSel,
  fieldOptions, tableFields,handleAutoFill,formData,
  getDataBaseList,dataBaseList,handleDbChange,tableList,
  rescataLogList,businessSystemList,getBusinessSystemList,
  dbOptions, getDbOptions, handleChange,formRules
} from "./configModal";

let emits = defineEmits(['close'])
operEmits.value = emits
const props = defineProps({
  treeData: Array,
});
const handleClose = () => {
  visible.value = false;
   formRef.value.resetFields()
   tableFields.value=[]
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
  Object.assign(formData,{...data, 
    connect_id:data.source_connect_id,
    table_name:data.source_table_name})
    data.source_connect_id&&handleDbChange(data.source_connect_id)
    handleAutoFill()
    getAllField(data.in_db_config_id)
}
const setEdit = (val:boolean) =>{
  edit.value = val
}
defineExpose({
  setData,
  setEdit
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
          prop="rescatalog_id" label-width="100px" label="目标资源"
           v-model="formData.rescatalog_id"
           @change="handleAutoFill"
          placeholder="请选择目标资源"
          clearable
          :options="rescataLogList"
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="源库分类"
          placeholder="请选择源库分类"
          clearable
          :options="dbOptions"
          @change="handleChange"
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          label="源库连接"
          v-model="formData.connect_id"
          @change="handleDbChange"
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
          label="是否增量"
          prop="incremental"
          v-model="formData.incremental"
          placeholder="请选择是否增量"
          @change="(val:string)=>{val==='否'&&(formData.incremental_field='')}"
          clearable
          :options="[{label:'是',value:'是'},{label:'否',value:'否'}]"
        ></ss:HComboField>
        <ss:HComboField
          label-width="100px"
          style="width: 796px"
          label="增量字段"
          filterable
          :disabled="formData.incremental=='否'"
          v-model="formData.incremental_field"
          placeholder="请选择增量字段"
          clearable
          :options="allFields"
        ></ss:HComboField>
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
        <!-- <ss:HComboField
          label-width="100px"
          style="width: 796px"
          label="使用特殊模式"
          placeholder="请选择使用特殊模式"
          clearable
        ></ss:HComboField> -->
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
    <div class="toolbar">
      <!-- <ss:HButton size="small" type="primary" @click="handleAutoFill">自动填充映射</ss:HButton> -->
      <ss:HButton size="small" type="danger" @click="deleteField">删除</ss:HButton>
      <!-- <ss:HButton size="small" type="primary">增加</ss:HButton>
      <ss:HButton size="small" type="primary">检测映射匹配情况</ss:HButton> -->
    </div>
    <div style="height: 260px" >
      <ss:HGridPanel class="full-table" :ref="(ref:any)=>tableRef=ref" :data="tableFields" border @selection-change="handleSelectionChange" row-key="target_field_name">
        <ss:HGridColumn type="selection" width="55" />
        <ss:HGridColumn prop="target_field_name" label="目的字段中文名" width="140" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field" label="目的字段英文名" width="140" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field_type" label="目的字段类型" width="120" show-overflow-tooltip />
        <ss:HGridColumn prop="target_field_length" label="目的字段长度" width="120" show-overflow-tooltip />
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
        <!-- <ss:HGridColumn
          prop="source_field_length"
          label="源字段长度	"
          width="120"
        /> -->
       
       
      </ss:HGridPanel>
    </div>
    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton @click="handleSave" type="primary">保存</ss:HButton>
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
</style>