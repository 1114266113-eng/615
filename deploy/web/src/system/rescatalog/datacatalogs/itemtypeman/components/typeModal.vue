<script lang="ts" setup>
//import * as oper from ''
import { insertMetaDataType,updateMetaDataTypeName } from "@/api/rescatalog/datacatalogs";
import { ElMessage } from "element-plus";
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const emit = defineEmits(['refresh']);
const treeData = ref<any>([]);

const searchForm = reactive({
  code: "",
  name: "",
  grade: 1,
  belongto: "",
  sequence: 0,
  memo: "",
});

const handleSave = () => {
  console.log(searchForm);
  const data = {
    code: searchForm.code,
    name: searchForm.name,
    grade: searchForm.grade,
    belongto: searchForm.belongto?searchForm.belongto:null,
    sequence: searchForm.sequence,
    memo: searchForm.memo,
  }
  if(edit){
    updateMetaDataTypeName(searchForm).then((res) => {
    ElMessage.success("保存成功");
    visible.value = false;
    emit('refresh');
    });
  }else{
    insertMetaDataType(data).then((res) => {
    ElMessage.success("保存成功");
    visible.value = false;
    emit('refresh');
  });
  }
  
};

const resetForm = () => {
  searchForm.code = "";
  searchForm.name = "";
  searchForm.grade = 1;
  searchForm.belongto = "";
  searchForm.sequence = 0;
  searchForm.memo = "";
};

const setForm = (data: any) => {
  Object.assign(searchForm, data);
};

const setTreeData = (data: any) => {
  treeData.value = data;
};

const edit = ref(false);


const isEdit = (val: boolean) => {
  edit.value = val;
}

defineExpose({
  resetForm,
  setForm,
  setTreeData,
  isEdit,
});
</script>
<template>
  <ss:HDialog
    v-model="visible"
    title="元数据分类信息"
    width="1200px"
    :close-on-click-modal="false"
  >
    <div style="height: 310px">
      <ss:HFormPanel label-width="100px" :model="searchForm">
        <ss:HTextField
          label="分类名称"
          required
          v-model="searchForm.name"
          placeholder="请输入分类名称"
          clearable
        />

        <ss:HTextField
          label="分类编码"
          required
          :readonly="edit"
          v-model="searchForm.code"
          placeholder="请输入分类编码"
          clearable
        />
        <ss:HFormItem label-width="100px" label="父级名称">
          <ss:HTreeSelect
            :data="treeData"
            v-model="searchForm.belongto"
            :props="{ label: 'text', children: 'children' }"
            node-key="id"
            :readonly="edit"
            default-expand-all
            placeholder="请选择父级名称"
            clearable
          />
        </ss:HFormItem>

        <ss:HTextField
          label="层级"
          readonly
          v-model="searchForm.grade"
          placeholder="请输入层级"
          clearable
        />
        <ss:HTextField
          label="排序"
          required
          v-model="searchForm.sequence"
          placeholder="请输入排序"
          clearable
        />
        <ss:HTextField
          label="分类描述"
          type="textarea"
          required
          v-model="searchForm.memo"
          placeholder="请输入分类描述"
          clearable
        />
      </ss:HFormPanel>
    </div>
    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>
