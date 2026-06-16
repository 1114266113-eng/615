<script lang="ts" setup>
import { ElMessage } from "element-plus";
import { getStorageCode ,insertUnStructureRescatalog ,updateUnStructureRescatalog} from "@/api/rescatalog/unstructuredmgr";

const props = defineProps({
  typeData: Object,
});
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const mode = ref("add");
const emit = defineEmits(["refresh"]);

// 表单数据
const searchForm = reactive({
  rescatalog_code: "",
  rescatalog_name: "",
  typeId: [],
  rescatalog_type: "", // 资料集类型：file / folder
  storage_id: "", // 存储方式：hdfs / minio
  memo: "",
});

// 存储方式选项
const storageOptions = ref([]);

// 资料集类型选项
const typeOptions = ref([
  { label: "文件", value: "03" },
  { label: "文件夹", value: "04" },
]);

const rescatalog_record_id = ref("");

// 表单校验
const validateForm = (): boolean => {
  if (!searchForm.rescatalog_name) {
    ElMessage.warning("请输入资料集名称");
    return false;
  }
  if (!searchForm.rescatalog_code) {
    ElMessage.warning("请输入资料集标识符");
    return false;
  }
  if (searchForm.typeId.length === 0) {
    ElMessage.warning("请选择资料集分类");
    return false;
  }
  if (!searchForm.rescatalog_type) {
    ElMessage.warning("请选择资料集类型");
    return false;
  }
  if (!searchForm.storage_id) {
    ElMessage.warning("请选择存储方式");
    return false;
  }
  return true;
};

onMounted(() => {
  getStorageCode().then((res: any) => {
    if (res && res.length > 0) {
      storageOptions.value = res.map((item: any) => ({
        label: item.storage_name,
        value: item.storage_id,
      }));
    }
  });
});
// 保存
const handleSave = () => {
  if (!validateForm()) return;

  if (mode.value === "add") {
    insertUnStructureRescatalog({
      ...searchForm,
      typeId: searchForm.typeId.map((item) => ({ id: item })),
    }).then((res) => {
      ElMessage.success("保存成功");
      visible.value = false;
      emit("refresh");
    });
  } else {
    updateUnStructureRescatalog({
      ...searchForm,
      typeId: searchForm.typeId.map((item) => ({ id: item })),
      rescatalog_record_id: rescatalog_record_id.value,
    }).then((res) => {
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
  searchForm.rescatalog_code = "";
  searchForm.rescatalog_name = "";
  searchForm.typeId = [];
  searchForm.rescatalog_type = "file";
  searchForm.storage_id = "";
  searchForm.memo = "";
};

// 设置表单（编辑时使用）
const setForm = (data: any) => {
  Object.assign(searchForm, data);
};

const setMode = (m: string) => {
  mode.value = m;
};

const setRescatalogId = (id: string) => {
  rescatalog_record_id.value = id;
};

// 自定义校验规则
const formRules = {
  rescatalog_code: [
    { required: true, message: "请输入资料集标识符", trigger: "blur" },
    {
      min: 1,
      max: 64,
      message: "资料集标识符长度不能超过64个字符",
      trigger: "blur",
    },
    {
      pattern: /^[a-zA-Z_][a-zA-Z0-9_]*$/,
      message: "资料集标识符只能包含字母、数字和下划线，且不能以数字开头",
      trigger: "blur",
    },
  ],
};

defineExpose({
  resetForm,
  setForm,
  setMode,
  setRescatalogId,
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
    <div style="max-height: calc(100vh - 200px); overflow: auto">
      <div style="height: 320px; overflow-y: auto">
        <ss:HFormPanel
          label-width="110px"
          :modal="searchForm"
          style="height: auto"
          :model="searchForm"
          :formRules="formRules"
        >
          <!-- 第一行 -->
          <ss:HTextField
            label-width="110px"
            label="资料集名称"
            required
            prop="rescatalog_name"
            v-model="searchForm.rescatalog_name"
            placeholder="请输入资料集名称"
            clearable
            :disabled="mode === 'show'"
          />
          <ss:HTextField
            label-width="110px"
            label="资料集标识符"
            required
            prop="rescatalog_code"
            v-model="searchForm.rescatalog_code"
            placeholder="请输入资料集唯一标识符"
            clearable
            :disabled="mode === 'show'"
          />
          <ss:HFormItem
            label-width="110px"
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
              :disabled="mode === 'show'"
            />
          </ss:HFormItem>
          <!-- 第二行 -->
          <ss:HFormItem
            label-width="110px"
            prop="rescatalog_type"
            required
            label="资料集类型"
          >
            <ss:HRadioGroup
              v-model="searchForm.rescatalog_type"
              :disabled="mode === 'show'"
            >
              <ss:HRadio
                v-for="opt in typeOptions"
                :key="opt.value"
                :value="opt.value"
              >
                {{ opt.label }}
              </ss:HRadio>
            </ss:HRadioGroup>
          </ss:HFormItem>
          <ss:HComboField
            prop="storage_id"
            label-width="110px"
            required
            label="存储方式"
            placeholder="请选择存储方式"
            clearable
            v-model="searchForm.storage_id"
            :options="storageOptions"
            :disabled="mode === 'show'"
          ></ss:HComboField>
          <!-- 第三行：资料集摘要 -->
          <ss:HTextField
            label-width="110px"
            prop="memo"
            style="width: 100%"
            label="资料集摘要"
            v-model="searchForm.memo"
            type="textarea"
            placeholder="请输入资料集的详细描述和说明信息"
            span="3"
            :rows="4"
            clearable
            :disabled="mode === 'show'"
          />
        </ss:HFormPanel>
      </div>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" @click="handleSave" v-if="mode !== 'show'"
        >保存</ss:HButton
      >
    </template>
  </ss:HDialog>
</template>

<style scoped>
/* 如果需要额外的样式调整 */
</style>
