<script lang="ts" setup>
import {
  updateMetaData,
  selectDictByType,
} from "@/api/rescatalog/datacatalogs";
import {
  insertRescatalog,
  updateRescatalog,
} from "@/api/rescatalog/rescatalogType";
import { ElMessage } from "element-plus";
import TreeTransfer from "./TreeTransfer/index.vue";
const props = defineProps({
  typeData: Object,
});
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const mode = ref("add");
const transferRef = ref();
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
  rescatalog_code: "",
  rescatalog_name: "",
  memo: " ",
  id: "",
});

// 数据类型选项
const dataTypeOptions = ref([]);

const rescatalog_id = ref("");

// 表单校验
const validateForm = (): boolean => {
  if (!searchForm.rescatalog_name) {
    ElMessage.warning("请输入资料集中文名");
    return false;
  }
  if (!searchForm.rescatalog_code) {
    ElMessage.warning("请输入资料集编码");
    return false;
  }

  if (!searchForm.id) {
    ElMessage.warning("请选择资料集分类");
    return false;
  }

  return true;
};

// 保存
const handleSave = () => {
  if (!validateForm()) return;
  const metaData = transferRef.value?.getValue() || [];
  if (mode.value == "add") {
    insertRescatalog({ ...searchForm, metaData: metaData }).then((res) => {
      ElMessage.success("保存成功");
      visible.value = false;
      emit("refresh");
    });
  } else {
    updateRescatalog({
      ...searchForm,
      rescatalog_id: rescatalog_id.value,
      metaData: metaData,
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
  searchForm.memo = "";
  searchForm.rescatalog_code = "";
  searchForm.id = "";
  searchForm.rescatalog_name = "";
};

// 设置表单（编辑时使用）
const setForm = (data: any) => {
  Object.assign(searchForm, data);
};

const setMode = (m: string) => {
  mode.value = m;
};

const setRescatalogId = (id: string) => {
  rescatalog_id.value = id;
  transferRef.value?.reset();
  transferRef.value?.reloadData(id);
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
    top="10px"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div style="max-height: calc(100vh - 200px);overflow: auto;">
      <div style="height: 220px; overflow-y: auto">
        <ss:HFormPanel
          label-width="110px"
          :model="searchForm"
          style="height: auto"
        >
          <!-- 第一行 -->
          <ss:HTextField
            label-width="110px"
            label="资料集名称"
            v-model="searchForm.rescatalog_name"
            placeholder="请输入资料集名称"
            clearable
            :disabled="mode == 'show'"
          />
          <ss:HTextField
            label-width="110px"
            label="资料集标识符"
            v-model="searchForm.rescatalog_code"
            placeholder="请输入资料集标识符"
            clearable
            :disabled="mode == 'show'"
          />
          <ss:HFormItem label-width="110px" label="资料集类型">
            <ss:HTreeSelect
              required
              :data="props.typeData"
              v-model="searchForm.id"
              :props="{ label: 'text', children: 'children' }"
              node-key="id"
              placeholder="请选择资料集类型"
              clearable
              :disabled="mode == 'show'"
            />
          </ss:HFormItem>
          <ss:HTextField
            label-width="110px"
            style="width: 100%"
            label="资料集摘要"
            v-model="searchForm.memo"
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
        <TreeTransfer :disabled="mode == 'show'" leftTitle="可选元数据" right-title="已选元数据" :rescatalog_id="rescatalog_id" ref="transferRef" />
      </div>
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
.mataTranser .el-transfer__buttons {
  width: 100px;
  display: inline-flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
}

.mataTranser .el-transfer__button:nth-child(2) {
  margin-top: 5px;
}

.mataTranser .el-button + .el-button {
  margin-left: 0px;
}

.mataTranser .el-transfer-panel {
  width: calc(50% - 60px);
}

.mataTranser
  .el-transfer-panel
  .el-transfer-panel__header
  .el-checkbox
  .el-checkbox__label
  span.el-transfer-panel__header-title {
  left: 25px;
}
</style>
