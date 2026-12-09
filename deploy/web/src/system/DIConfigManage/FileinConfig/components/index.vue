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
  getBusinessSystemList,
  isMinio
} from "./index";
import MinioFileDialog from "./MinioFileDialog.vue";
import { ElMessage } from "element-plus";

let emits = defineEmits(['close'])
operEmits.value = emits

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const minioPickerVisible = ref(false);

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

/** 打开 MinIO 文件选择弹窗 */
const openMinioPicker = () => {
  if (!taskConfigForm.server_ip) {
    ElMessage.warning("请先填写 MinIO 服务地址");
    return;
  }
  if (!taskConfigForm.username || !taskConfigForm.passwd) {
    ElMessage.warning("请先填写 MinIO 用户名和密码");
    return;
  }
  minioPickerVisible.value = true;
}

/** 选择文件后回填对象路径 */
const handleFileSelected = (objectName: string) => {
  taskConfigForm.source_file_path = objectName;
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
          filterable
          prop="rescatalog_id"
          v-model="taskConfigForm.rescatalog_id"
          label="资料集"
          placeholder="请选择资料集"
          clearable
          :options="rescatalogList"
        >
        </ss:HComboField>

        <!-- MinIO 采集：填写连接信息并选择一个要导入的文件 -->
        <template v-if="isMinio()">
          <ss:HTextField
            label-width="130px"
            prop="server_ip"
            style="width: 350px"
            v-model="taskConfigForm.server_ip"
            label="服务地址"
            placeholder="如 http://192.168.1.10:9000"
            clearable
          ></ss:HTextField>

          <ss:HTextField
            label-width="130px"
            prop="bucket_name"
            style="width: 350px"
            v-model="taskConfigForm.bucket_name"
            label="Bucket"
            placeholder="请输入桶名称"
            clearable
          ></ss:HTextField>

          <ss:HTextField
            label-width="130px"
            style="width: 350px"
            v-model="taskConfigForm.username"
            label="用户名"
            placeholder="请输入 Access Key"
            clearable
            prop="username"
          ></ss:HTextField>

          <ss:HTextField
            label-width="130px"
            style="width: 350px"
            v-model="taskConfigForm.passwd"
            type="password"
            label="密码"
            placeholder="请输入 Secret Key"
            clearable
            show-password
            prop="passwd"
          ></ss:HTextField>

          <ss:HFormItem label="导入文件" label-width="130px" style="width: 1080px">
            <div style="display: flex; align-items: center; gap: 8px; width: 100%">
              <el-input
                v-model="taskConfigForm.source_file_path"
                readonly
                placeholder="请点击右侧按钮选择要导入的文件"
                style="width: 600px"
              />
              <el-button type="primary" @click="openMinioPicker">选择文件</el-button>
            </div>
          </ss:HFormItem>
        </template>

        <!-- 其他采集方式保持原有配置项 -->
        <template v-else-if="taskConfigForm.inway">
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

          <ss:HTextField
            v-model="taskConfigForm.filename_rule"
            label-width="130px"
            style="width: 350px"
            prop="filename_rule"
            label="有效文件名格式"
            placeholder="请输入正则表达式"
            clearable
          ></ss:HTextField>

          <ss:HTextField
            label-width="130px"
            style="width: 350px"
            prop="sub_directory_filename_rule"
            v-model="taskConfigForm.sub_directory_filename_rule"
            label="子目录文件名规则"
            placeholder="请输入正则表达式"
            clearable
          ></ss:HTextField>

          <ss:HTextField
            label-width="130px"
            style="width: 350px"
            v-model="taskConfigForm.username"
            label="用户名"
            placeholder="请输入用户名"
            clearable
            prop="username"
          ></ss:HTextField>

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
        </template>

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

        <ss:HTextField
          label-width="130px"
          style="width: 1080px"
          v-model="taskConfigForm.memo"
          label="备注"
          type="textarea"
          placeholder="请输入备注信息"
          :rows="6"
        ></ss:HTextField>

        <div v-if="taskConfigForm.inway && !isMinio()" class="warning-text">
          *若采集方式为ftp，则源文件路径书写格式为：ftp://localhost/a/b，其中'/a/b'为源文件相对于文件共享根目录的地址
        </div>
      </ss:HFormPanel>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
    </template>
  </ss:HDialog>

  <MinioFileDialog
    v-model="minioPickerVisible"
    :endpoint="taskConfigForm.server_ip"
    :access-key="taskConfigForm.username"
    :secret-key="taskConfigForm.passwd"
    :bucket="taskConfigForm.bucket_name"
    @confirm="handleFileSelected"
  />
</template>
