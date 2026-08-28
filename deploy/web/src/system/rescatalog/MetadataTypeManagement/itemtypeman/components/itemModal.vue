<script lang="ts" setup>
import {
  updateMetaData,
  selectDictByType,
  insertMetaData,
} from "@/api/rescatalog/datacatalogs";
import { selectBusinessSystem } from "@/api/DIConfig/sdatainConfig";
import { ElMessage } from "element-plus";
const props = defineProps({
  typeData: Array,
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
  selectBusinessSystem({ start: 1, limit: 1000 }).then((res: any) => {
    sourceSystemOptions.value = (res.data || []).map((item: any) => ({
      label: item.business_system_name,
      value: item.business_system_code,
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

// 来源系统选项（动态读取业务系统维护表）
const sourceSystemOptions = ref<any[]>([]);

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
    title="元数据基本信息"
    width="900px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="height: 380px; overflow-y: auto; padding: 10px 0">
      <ss:HFormPanel label-width="110px" :model="searchForm">
        <!-- 第一行 -->

        <ss:HTextField
          label-width="110px"
          label="元数据中文名"
          required
          v-model="searchForm.metadata_name"
          placeholder="请输入元数据中文名"
          clearable
          :disabled="mode == 'show'"
        />

        <ss:HTextField
          label-width="110px"
          label="元数据英文名"
          required
          v-model="searchForm.metadata_name_en"
          placeholder="请输入元数据英文名"
          clearable
          :disabled="mode == 'show'"
        />

        <ss:HTextField
          label-width="110px"
          label="元数据编码"
          required
          v-model="searchForm.metadata_code"
          placeholder="请输入元数据编码"
          clearable
          :disabled="mode == 'show'"
        />
        <!-- 第二行 -->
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

        <ss:HComboField
          v-model="searchForm.data_type"
          label-width="110px"
          label="数据类型"
          required
          placeholder="请选择数据类型"
          :options="dataTypeOptions"
          :disabled="mode == 'show'"
          clearable
        />

        <ss:HTextField
          label-width="110px"
          label="数据长度"
          v-model="searchForm.data_length"
          placeholder="请输入数据长度"
          :disabled="mode == 'show'"
          clearable
        />

        <ss:HTextField
          label-width="110px"
          label="数据精度"
          v-model="searchForm.data_scale"
          placeholder="请输入数据精度"
          :disabled="searchForm.data_type !== 'decimal' || mode == 'show'"
          clearable
        />
        <template #tip>
          <span style="color: #999; font-size: 12px"
            >仅DECIMAL类型需要填写</span
          >
        </template>

        <ss:HComboField
          label-width="110px"
          label="来源系统"
          v-model="searchForm.source_system"
          placeholder="请选择来源系统"
          :options="sourceSystemOptions"
          :disabled="mode == 'show'"
          clearable
        />

        <ss:HComboField
          label-width="110px"
          label="来源表"
          v-model="searchForm.source_table"
          placeholder="请选择来源表"
          :options="sourceTableOptions"
          :disabled="mode == 'show'"
          clearable
        />

        <!-- 第四行：元数据描述 通栏 -->

        <ss:HTextField
          label-width="110px"
          style="width: 795px"
          label="元数据描述"
          v-model="searchForm.metadata_memo"
          type="textarea"
          placeholder="请输入元数据详细描述信息"
          span="3"
          :rows="4"
          clearable
          :disabled="mode == 'show'"
        />
      </ss:HFormPanel>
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
