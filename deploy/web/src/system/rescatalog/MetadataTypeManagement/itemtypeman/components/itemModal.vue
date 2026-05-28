<script lang="ts" setup>
import { insertMetaDataType } from "@/api/rescatalog/datacatalogs";
import { ElMessage } from "element-plus";

const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const emit = defineEmits(["refresh"]);

// 表单数据
const searchForm = reactive({
  cnName: "",
  enName: "",
  metaCode: "",
  category: "",
  dataType: "",
  dataLength: null as number | null,
  dataPrecision: null as number | null,
  sourceSystem: "",
  sourceTable: "",
  description: "",
});

// 分类选项
const categoryOptions = [
  { label: "销售类", value: "1" },
  { label: "经营类", value: "2" },
  { label: "产品类", value: "3" },
  { label: "物料类", value: "4" },
  { label: "企业资源类", value: "5" },
  { label: "各类数据测试", value: "6" },
];

// 数据类型选项
const dataTypeOptions = [
  { label: "VARCHAR", value: "VARCHAR" },
  { label: "CHAR", value: "CHAR" },
  { label: "INT", value: "INT" },
  { label: "BIGINT", value: "BIGINT" },
  { label: "DECIMAL", value: "DECIMAL" },
  { label: "DATE", value: "DATE" },
  { label: "DATETIME", value: "DATETIME" },
  { label: "TEXT", value: "TEXT" },
  { label: "CLOB", value: "CLOB" },
];

// 来源系统选项
const sourceSystemOptions = [
  { label: "业务系统1", value: "sys1" },
  { label: "业务系统2", value: "sys2" },
  { label: "数据中台", value: "sys3" },
  { label: "财务系统", value: "sys4" },
  { label: "人力资源系统", value: "sys5" },
];

// 来源表选项
const sourceTableOptions = [
  { label: "用户信息表", value: "tab1" },
  { label: "组织机构表", value: "tab2" },
  { label: "日志记录表", value: "tab3" },
  { label: "订单主表", value: "tab4" },
  { label: "商品信息表", value: "tab5" },
];

// 数据类型变化时动态控制长度和精度
const dataTypeDisabled = computed(() => {
  const type = searchForm.dataType;
  if (!type) return { length: false, precision: false };
  if (["DATE", "DATETIME", "TEXT", "CLOB"].includes(type)) {
    return { length: true, precision: true };
  }
  if (["INT", "BIGINT"].includes(type)) {
    return { length: false, precision: true };
  }
  return { length: false, precision: false };
});

// 监听数据类型变化，清空禁用字段
watch(
  () => searchForm.dataType,
  (newType) => {
    const disabled = dataTypeDisabled.value;
    if (disabled.length) searchForm.dataLength = null;
    if (disabled.precision) searchForm.dataPrecision = null;
  }
);

// 表单校验
const validateForm = (): boolean => {
  if (!searchForm.cnName) {
    ElMessage.warning("请输入元数据中文名");
    return false;
  }
  if (!searchForm.enName) {
    ElMessage.warning("请输入元数据英文名");
    return false;
  }
  if (!searchForm.metaCode) {
    ElMessage.warning("请输入元数据编码");
    return false;
  }
  if (!searchForm.category) {
    ElMessage.warning("请选择元数据分类");
    return false;
  }
  if (!searchForm.dataType) {
    ElMessage.warning("请选择数据类型");
    return false;
  }
  return true;
};

// 保存
const handleSave = () => {
  if (!validateForm()) return;
  console.log("提交的元数据信息：", searchForm);
  // 实际项目中替换为真实 API 调用
  // insertMetaDataType(searchForm).then((res) => {
  //   ElMessage.success("保存成功");
  //   visible.value = false;
  //   emit("refresh");
  // });
  ElMessage.success("元数据信息保存成功！");
  visible.value = false;
  emit("refresh");
};

// 关闭
const handleClose = () => {
  visible.value = false;
};

// 重置表单
const resetForm = () => {
  searchForm.cnName = "";
  searchForm.enName = "";
  searchForm.metaCode = "";
  searchForm.category = "";
  searchForm.dataType = "";
  searchForm.dataLength = null;
  searchForm.dataPrecision = null;
  searchForm.sourceSystem = "";
  searchForm.sourceTable = "";
  searchForm.description = "";
};

// 设置表单（编辑时使用）
const setForm = (data: any) => {
  Object.assign(searchForm, data);
};

defineExpose({
  resetForm,
  setForm,
});
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="元数据基本信息"
    width="1000px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="height: 420px; overflow-y: auto; padding: 10px 0">
      <ss:HFormPanel label-width="110px" :model="searchForm">
        <!-- 第一行 -->
        <ss:HFormItem label-width="110px" label="元数据中文名" required>
          <ss:HTextField
            v-model="searchForm.cnName"
            placeholder="请输入元数据中文名"
            clearable
          />
        </ss:HFormItem>
        <ss:HFormItem label-width="110px" label="元数据英文名" required>
          <ss:HTextField
            v-model="searchForm.enName"
            placeholder="请输入元数据英文名"
            clearable
          />
        </ss:HFormItem>
        <ss:HFormItem label-width="110px" label="元数据编码" required>
          <ss:HTextField
            v-model="searchForm.metaCode"
            placeholder="请输入元数据编码"
            clearable
          />
        </ss:HFormItem>

        <!-- 第二行 -->
        <ss:HFormItem label-width="110px" label="元数据分类" required>
          <ss:HComboField
                      v-model="searchForm.category"
                      placeholder="请选择分类"
                      :options="categoryOptions"
                      clearable
                    />
        </ss:HFormItem>
        <ss:HFormItem label-width="110px" label="数据类型" required>
          <ss:HComboField
                      v-model="searchForm.dataType"
                      placeholder="请选择数据类型"
                      :options="dataTypeOptions"
                      clearable
                    />
        </ss:HFormItem>
        <ss:HFormItem label-width="110px" label="数据长度">
          <ss:HTextField
            v-model="searchForm.dataLength"
            placeholder="请输入数据长度"
            :disabled="dataTypeDisabled.length"
            clearable
          />
        </ss:HFormItem>

        <!-- 第三行 -->
        <ss:HFormItem label-width="110px" label="数据精度">
          <ss:HTextField
            v-model="searchForm.dataPrecision"
            placeholder="请输入数据精度"
            :disabled="dataTypeDisabled.precision"
            clearable
          />
          <template #tip>
            <span style="color: #999; font-size: 12px">仅DECIMAL类型需要填写</span>
          </template>
        </ss:HFormItem>
        <ss:HFormItem label-width="110px" label="来源系统">
          <ss:HComboField
                      v-model="searchForm.sourceSystem"
                      placeholder="请选择来源系统"
                      :options="sourceSystemOptions"
                      clearable
                    />
        </ss:HFormItem>
        <ss:HFormItem label-width="110px" label="来源表">
          <ss:HComboField
                      v-model="searchForm.sourceTable"
                      placeholder="请选择来源表"
                      :options="sourceTableOptions"
                      clearable
                    />
        </ss:HFormItem>

                <!-- 第四行：元数据描述 通栏 -->
        
          <ss:HTextField
          style="width:100%"
          label="元数据描述"
            v-model="searchForm.description"
            type="textarea"
            placeholder="请输入元数据详细描述信息"
            span="3"
            :rows="4"
            clearable
          />
  
      </ss:HFormPanel>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave">保存</ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
/* 如果需要额外的样式调整 */
</style>