<script lang="ts" setup>
import {
  updateMetaData,
  selectDictByType,
  insertMetaData,
} from "@/api/rescatalog/datacatalogs";
import { ElMessage } from "element-plus";
const props = defineProps({
  typeData: [],
});
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const mode = ref("add");
onMounted(() => {
  selectDictByType("data_type").then((res: any) => {
    dataTypeOptions.value = res.map((item: any) => ({
      ...item,
      label: item.text,
      value: item.code,
    }));
  });
});
const emit = defineEmits(["refresh"]);

// 表单数据
const searchForm = reactive({
  metadata_code: "",
  metadata_name: "",
  metadata_name_en: "",
  metadata_type: "",
  data_type: "",
  data_length: "",
  data_scale: "",
  source_table: "",
  source_system: "",
  metadata_memo: " ",
  id: "",
});

// 数据类型选项
const dataTypeOptions = ref([]);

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
  const type = searchForm.data_type;

  if (["decimal"].includes(type)) {
    return { length: true, precision: true };
  }
  return { length: true, precision: false };
});

// 监听数据类型变化，清空禁用字段
watch(
  () => searchForm.data_type,
  (newType) => {
    const disabled = dataTypeDisabled.value;
    if (disabled.length) searchForm.data_length = "";
    if (disabled.precision) searchForm.data_scale = "";
  },
);

// 表单校验
const validateForm = (): boolean => {
  if (!searchForm.metadata_name) {
    ElMessage.warning("请输入元数据中文名");
    return false;
  }
  if (!searchForm.metadata_name_en) {
    ElMessage.warning("请输入元数据英文名");
    return false;
  }
  if (!searchForm.metadata_code) {
    ElMessage.warning("请输入元数据编码");
    return false;
  }
  if (!searchForm.id) {
    ElMessage.warning("请选择元数据分类");
    return false;
  }
  if (!searchForm.data_type) {
    ElMessage.warning("请选择数据类型");
    return false;
  }
  return true;
};

// 保存
const handleSave = () => {
  if (!validateForm()) return;
  if (mode.value == "add") {
    insertMetaData(searchForm).then((res) => {
      ElMessage.success("保存成功");
      visible.value = false;
      emit("refresh");
    });
  } else {
    updateMetaData(searchForm).then((res) => {
      ElMessage.success("保存成功");
      visible.value = false;
      emit("refresh");
    });
  }
};

// 关闭
const handleClose = () => {
  visible.value = false;
};

// 重置表单
const resetForm = () => {
  searchForm.metadata_name = "";
  searchForm.metadata_name_en = "";
  searchForm.metadata_code = "";
  searchForm.metadata_type = "";
  searchForm.data_type = "";
  searchForm.data_length = "";
  searchForm.data_scale = "";
  searchForm.source_system = "";
  searchForm.source_table = "";
  searchForm.metadata_memo = "";
  searchForm.id = "";
};

// 设置表单（编辑时使用）
const setForm = (data: any) => {
  Object.assign(searchForm, data);
};

const setMode = (m: string) => {
  mode.value = m;
};

defineExpose({
  resetForm,
  setForm,
  setMode,
});
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="资料集基本信息"
    width="1000px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="height: 250px; overflow-y: auto; padding: 10px 0">
      <ss:HFormPanel
        label-width="110px"
        :model="searchForm"
        style="height: auto"
      >
        <!-- 第一行 -->
        <ss:HTextField
          label-width="110px"
          label="资料集名称"
          v-model="searchForm.metadata_memo"
          placeholder="请输入资料集名称"
          clearable
          :disabled="mode == 'show'"
        />
        <ss:HTextField
          label-width="110px"
          label="资料集标识符"
          v-model="searchForm.metadata_memo"
          placeholder="请输入资料集标识符"
          clearable
          :disabled="mode == 'show'"
        />
        <ss:HFormItem label-width="110px" label="元数据类型">
          <ss:HTreeSelect
            required
            :data="props.typeData"
            v-model="searchForm.id"
            :props="{ label: 'text', children: 'children' }"
            node-key="id"
            placeholder="请选择元数据类型"
            clearable
            :disabled="mode == 'show'"
          />
        </ss:HFormItem>
        <ss:HTextField
          label-width="110px"
          style="width: 100%"
          label="资料集摘要"
          v-model="searchForm.metadata_memo"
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
      <ss:HTransfer
        filterable
        :titles="['待选选元数据', '已选元数据']"
        filter-placeholder="State Abbreviations"
      />
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave" v-if="mode != 'show'"
        >保存</ss:HButton
      >
    </template>
  </ss:HDialog>
</template>

<style scoped>
/* 如果需要额外的样式调整 */
</style>

<style>
.mataTranser .el-transfer__buttons{
  width: 100px;
  display: inline-flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.mataTranser .el-transfer__button:nth-child(2){
  margin-top: 5px;
}

.mataTranser .el-button + .el-button{
  margin-left: 0px;
}

.mataTranser .el-transfer-panel{
  width:calc(50% - 60px)
}

.mataTranser .el-transfer-panel .el-transfer-panel__header .el-checkbox .el-checkbox__label span.el-transfer-panel__header-title{
  left:25px;
}
</style>
