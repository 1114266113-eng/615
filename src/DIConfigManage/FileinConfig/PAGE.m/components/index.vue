<script lang="ts" setup >
import {
  rescatalogList,
  taskConfigForm,
  handleClose,
  handleSave,
  formRules,
  getRescataLog,
  mode,
  in_file_config_id,
  formRef,
  operVisible,
  operEmits,
   getCollection,
  collection,
  type_id,
  businessSystemList,
  getBusinessSystemList
} from "./index";

let emits = defineEmits(['close'])
operEmits.value = emits

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});



onMounted(() => {
  getRescataLog();
  getBusinessSystemList();
  getCollection()
  operVisible.value = visible
});

const setData = (data:any,id:string) =>{
  Object.assign(taskConfigForm, data);
  in_file_config_id.value = id
}

const setEdit = (data:string) =>{
  mode.value = data;
  
}

const setType = (data:string) =>{ 
  type_id.value = data
}
defineExpose({
  setData,
  setEdit,
  setType
})
</script>
<template>
  <ss:HDialog
    v-model="visible"
    title="资料集基本信息"
    width="1200px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="height: 600px">
      <ss:HFormPanel
        label-width="130px"
        :ref="(ref:any)=>formRef=ref"
        :model="taskConfigForm"
        :formRules="formRules"
        size="default"
      >
        <ss:HComboField
          label-width="130px"
          v-model="taskConfigForm.inway"
          prop="inway"
          required
          label="采集方式"
          placeholder="请选择采集方式"
          clearable
          style="width: 350px"
          
          :options="collection"
        >
        </ss:HComboField>

        <ss:HTextField
          prop="in_file_config_name"
          style="width: 350px"
          label-width="130px"
          v-model="taskConfigForm.in_file_config_name"
          label="配置名称"
          placeholder="请输入配置名称"
          clearable
        ></ss:HTextField>

        <ss:HComboField
          style="width: 350px"
          label-width="130px"
          required
          prop="rescatalog_id"
          v-model="taskConfigForm.rescatalog_id"
          label="资料集"
          placeholder="请选择资料集"
          clearable
          :options="rescatalogList"
        >
        </ss:HComboField>
        <ss:HFormItem
          label="是否增量"
          prop="incremental"
          label-width="130px"
          style="width: 350px"
          
        >
          <ss:HRadioGroup
            v-model="taskConfigForm.incremental"
            label="是否增量"
            class="radio-group"
          >
            <ss:HRadio label="是" value="0">是</ss:HRadio>
            <ss:HRadio label="否" value="1">否</ss:HRadio>
          </ss:HRadioGroup>
        </ss:HFormItem>

        <ss:HTextField
          label-width="130px"
          prop="source_file_path"
          style="width: 350px"
          v-model="taskConfigForm.source_file_path"
          label="源文件路径"
          placeholder="请输入源文件路径"
          clearable
        ></ss:HTextField>

        <ss:HFormItem
          label="包含子目录"
          prop="is_contain_sub_directory"
          label-width="130px"
          style="width: 350px"
        >
          <ss:HRadioGroup
            v-model="taskConfigForm.is_contain_sub_directory"
            class="radio-group"
          >
            <ss:HRadio label="是" value="0">是</ss:HRadio>
            <ss:HRadio label="否" value="1">否</ss:HRadio>
          </ss:HRadioGroup>
        </ss:HFormItem>

        <!-- 第三行 -->

        <ss:HTextField
          v-model="taskConfigForm.filename_rule"
          label-width="130px"
          style="width: 350px"
          prop="filename_rule"
          label="有效文件名格式"
          placeholder="请输入正则表达式"
          clearable
        >
        </ss:HTextField>

        <ss:HTextField
          label-width="130px"
          style="width: 350px"
          prop="sub_directory_filename_rule"
          v-model="taskConfigForm.sub_directory_filename_rule"
          label="子目录文件名规则"
          placeholder="请输入正则表达式"
          clearable
        >
        </ss:HTextField>
        <ss:HComboField
          label-width="100px"
          label="业务系统"
          v-model="taskConfigForm.business_system_code"
          filterable
          placeholder="请选择业务系统"
          prop="business_system_code"
          clearable
          :options="businessSystemList"
        ></ss:HComboField>
        <ss:HRow>
          <ss:HTextField
            label-width="130px"
            style="width: 350px"
            v-model="taskConfigForm.username"
            label="用户名"
            placeholder="请输入用户名"
            clearable
            prop="username"
          ></ss:HTextField>
        </ss:HRow>

        <ss:HTextField
          label-width="130px"
          style="width: 350px"
          v-model="taskConfigForm.passwd"
          type="password"
          label="密码"
          placeholder="请输入密码"
          clearable
          show-password
          prop="passwd"
        ></ss:HTextField>

        <!-- 备注 - 单独一行 -->

        <ss:HTextField
          label-width="130px"
          style="width: 1080px"
          v-model="taskConfigForm.memo"
          label="备注"
          type="textarea"
          placeholder="请输入备注信息"
          :rows="6"
        ></ss:HTextField>

        <!-- 红色提示文字 -->
        <div class="warning-text">
          *若采集方式为ftp，则源文件路径书写格式为：ftp://localhost/a/b，其中'/a/b'为源文件相对于文件共享根目录的地址
        </div>
      </ss:HFormPanel>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>
