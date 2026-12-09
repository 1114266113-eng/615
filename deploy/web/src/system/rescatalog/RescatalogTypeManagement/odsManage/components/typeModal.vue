<script lang="ts" setup>
//import * as oper from ''
import {
  insertRescatalogType,
  updateRescatalogTypeName,
} from "@/api/rescatalog/rescatalogType";
import { ElMessage } from "element-plus";
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});
const props = defineProps({
  typeData: Object,
});
const emit = defineEmits(["refresh"]);

const searchForm = reactive({
  code: "",
  text: "",
  grade: 1,
  belongto: "",
  sequence: 0,
  memo: "",
  id:""
});

const handleSave = () => {
  const data = {
    code: searchForm.code,
    text: searchForm.text,
    grade: searchForm.grade,
    // ODS 资源目录节点已删除，新增根分类不再挂到 A 下（belongto 为空即根节点）
    belongto: searchForm.belongto ? searchForm.belongto : "",
    sequence: searchForm.sequence,
    memo: searchForm.memo,
    root_id: "A",
  };
  if (edit.value) {
    updateRescatalogTypeName({...data,id:searchForm.id}).then((res) => {
      ElMessage.success("保存成功");
      visible.value = false;
      emit("refresh");
    });
  } else {
    insertRescatalogType(data).then((res) => {
      ElMessage.success("新增成功");
      visible.value = false;
      emit("refresh");
    });
  }
};

const resetForm = () => {
  searchForm.code = "";
  searchForm.text = "";
  searchForm.grade = 1;
  searchForm.belongto = "";
  searchForm.sequence = 0;
  searchForm.memo = "";
};

const setForm = (data: any) => {
  Object.assign(searchForm, data);
};

const edit = ref(false);

const isEdit = (val: boolean) => {
  edit.value = val;
};

defineExpose({
  resetForm,
  setForm,
  isEdit,
});
</script>
<template>
  <ss:HDialog
    v-model="visible"
    title="资料集分类信息"
    width="1200px"
    :close-on-click-modal="false"
  >
    <div style="height: 310px">
      <ss:HFormPanel label-width="100px" :model="searchForm">
        <ss:HTextField
          label="分类名称"
          required
          v-model="searchForm.text"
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
            :data="props.typeData"
            v-model="searchForm.belongto"
            :props="{ label: 'text', children: 'children' }"
            node-key="id"
            :readonly="edit"
            default-expand-all
            check-strictly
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
