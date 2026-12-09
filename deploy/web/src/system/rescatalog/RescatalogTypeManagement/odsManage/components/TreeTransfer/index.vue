<script lang="ts" setup>
import { ref, computed, watch, onMounted } from "vue";
import { Search, ArrowRight, ArrowLeft } from "@element-plus/icons-vue";
import { TreeNode, MateData } from "./types";
import {
  treeData,
  leftChecked,
  selectedValues,
  leftListData,
  leftTotal,
  rightChecked,
  rightListData,
  listData,
  loadMateData,
  loadSelectMateData,
  filterWord,
  filterRightWord,
  handleExcelFile,
} from "./index";

interface TransferItem {
  key: string | number;
  label: string;
  disabled?: boolean;
}

const props = defineProps({
  treeProps: {
    type: Object,
    default: () => ({ label: "text", children: "children" }),
  },
  rescatalog_record_id: {
    type: String,
  },
  modelValue: {
    type: Array as () => MateData[],
    default: () => [],
  },
  leftTitle: {
    type: String,
    default: "可选列表",
  },
  rightTitle: {
    type: String,
    default: "已选列表",
  },
  filterable: {
    type: Boolean,
    default: true,
  },
  filterPlaceholder: {
    type: String,
    default: "搜索...",
  },
  nodeKey: {
    type: String,
    default: "id",
  },
  pageSize: {
    type: Number,
    default: 10,
  },
  disabled: {
    type: Boolean,
    default: false,
  },
});

const emit = defineEmits(["update:modelValue", "change", "excel-data-ready"]);

selectedValues.value = props.modelValue;

/* ========== Excel 文件导入 ========== */
const excelInputRef = ref<HTMLInputElement | null>(null);
const triggerExcelImport = () => {
  if (props.disabled) return;
  excelInputRef.value?.click();
};
const onExcelChange = async (e: Event) => {
  const target = e.target as HTMLInputElement;
  const file = target.files?.[0];
  const result = await handleExcelFile(file);
  if (result && result.rows && result.rows.length > 0) {
    emit("excel-data-ready", {
      headers: result.codeList,
      rows: result.rows,
      tableName: result.tableName,
      datasetName: result.datasetName,
    });
  }
  target.value = "";
};

onMounted(() => {
  const id = props.rescatalog_record_id || "";
  if (!id) return;
  loadMateData(id);
  loadSelectMateData(id);
});

watch(
  () => props.rescatalog_record_id,
  (id) => {
    if (!id) return;
    loadMateData(id);
    loadSelectMateData(id);
  }
);

const flattenTree = (nodes: TreeNode[], parentLabel = ""): TransferItem[] => {
  let result: TransferItem[] = [];
  for (const node of nodes) {
    const key = (node as any)[props.nodeKey] ?? node.id;
    const label = (node as any)[props.treeProps.label] ?? node.text;
    const fullLabel = parentLabel ? `${parentLabel} / ${label}` : label;
    result.push({ key, label: fullLabel, disabled: node.disabled });
    if (node.children && node.children.length > 0) {
      result = result.concat(flattenTree(node.children, fullLabel));
    }
  }
  return result;
};

// 移至右侧
const toRight = () => {
  if (leftChecked.value.length === 0) return;
  selectedValues.value = [...leftChecked.value, ...selectedValues.value];
  leftChecked.value = [];
  emitChange();
};

// 移至左侧
const toLeft = () => {
  if (rightChecked.value.length === 0) return;
  selectedValues.value = selectedValues.value.filter(
    (v) =>
      rightChecked.value.findIndex((r) => r.metadata_id == v.metadata_id) == -1,
  );
  rightChecked.value.forEach((item) => {
    let index = listData.value.findIndex(
      (r) => r.metadata_id == item.metadata_id,
    );
    if (index == -1) {
      listData.value.unshift(item);
    }
  });
  rightChecked.value = [];
  emitChange();
};

const emitChange = () => {
  emit("update:modelValue", [...selectedValues.value]);
  emit("change", [...selectedValues.value]);
};

watch(
  () => props.modelValue,
  (val) => {
    selectedValues.value = [...val];
  },
  { deep: true },
);

const handleLeftItemClick = (node: MateData) => {
  const idx = leftChecked.value.findIndex(
    (ch) => ch.metadata_id == node.metadata_id,
  );
  if (idx === -1) {
    leftChecked.value.push(node);
  } else {
    leftChecked.value.splice(idx, 1);
  }
};

const handleRightItemClick = (node: MateData) => {
  const idx = rightChecked.value.findIndex(
    (ch) => ch.metadata_id == node.metadata_id,
  );
  if (idx === -1) {
    rightChecked.value.push(node);
  } else {
    rightChecked.value.splice(idx, 1);
  }
};

defineExpose({
  getValue: () => [...selectedValues.value],
  setValue: (val: MateData[]) => {
    selectedValues.value = [...val];
    emitChange();
  },
  reset: () => {
    selectedValues.value = [];
    listData.value = [];
    rightChecked.value = [];
    leftChecked.value = [];
  },
  reloadData: (id: string) => {
    loadMateData(id);
    loadSelectMateData(id);
  },
});
</script>

<template>
  <div class="tree-transfer">
    <!-- 左侧面板 -->
    <div class="tree-transfer__left">
      <div class="tree-transfer__header">
        <span class="tree-transfer__title">{{ leftTitle }}</span>
      </div>
      <div v-if="filterable" class="tree-transfer__filter">
        <ss:HInput
          v-model="filterWord"
          :placeholder="filterPlaceholder"
          clearable
          size="small"
        >
          <template #prefix>
            <ss:HIcon><Search /></ss:HIcon>
          </template>
        </ss:HInput>
      </div>
      <div class="tree-transfer__left-body">
        <div class="tree-transfer__left-list">
          <div class="tree-transfer__list-wrap">
            <div
              v-for="item in leftListData"
              :key="item.metadata_id"
              class="tree-transfer__list-item"
              :class="{
                'is-checked':
                  leftChecked.findIndex(
                    (ch) => ch.metadata_id == item.metadata_id,
                  ) != -1,
              }"
              @click="handleLeftItemClick(item)"
            >
              <ss:HCheckbox
                :model-value="
                  leftChecked.findIndex(
                    (ch) => ch.metadata_id == item.metadata_id,
                  ) != -1
                "
                @click.stop
                @change="handleLeftItemClick(item)"
              />

              <ss:HTooltip
                :content="`${item.metadata_code} 【${item.metadata_name}】 【${item.data_type}】`"
              >
                <span class="ree-transfer__list-label">{{
                  `${item.metadata_code} 【${item.metadata_name}】 【${item.data_type}】`
                }}</span>
              </ss:HTooltip>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 中间：操作按钮 -->
    <div class="tree-transfer__buttons">
      <el-button
        type="primary"
        size="small"
        :disabled="leftChecked.length === 0 || disabled"
        @click="toRight"
        title="移至右侧（添加元数据字段）"
      >
        <el-icon><ArrowRight /></el-icon>
      </el-button>
      <el-button
        type="primary"
        size="small"
        :disabled="rightChecked.length === 0 || disabled"
        @click="toLeft"
        title="移至左侧（去掉元数据字段）"
      >
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
    </div>

    <!-- 右侧：已选列表 -->
    <div class="tree-transfer__right">
      <div class="tree-transfer__header">
        <div class="tree-transfer__header-left">
          <span class="tree-transfer__title">{{ rightTitle }}</span>
          <span class="tree-transfer__count">{{ selectedValues.length }} 项</span>
        </div>
        <el-button
          type="primary"
          link
          size="small"
          :disabled="disabled"
          @click="triggerExcelImport"
        >
          📥 从 Excel 导入
        </el-button>
        <input
          ref="excelInputRef"
          type="file"
          accept=".xlsx,.xls"
          style="display: none"
          @change="onExcelChange"
        />
      </div>
      <div class="tree-transfer__body">
        <div v-if="filterable" class="tree-transfer__filter">
          <ss:HInput
            v-model="filterRightWord"
            :placeholder="filterPlaceholder"
            clearable
            size="small"
          >
            <template #prefix>
              <ss:HIcon><Search /></ss:HIcon>
            </template>
          </ss:HInput>
        </div>
        <div
          v-for="item in rightListData"
          :key="item.metadata_id"
          class="tree-transfer__right-item"
          :class="{
            'is-checked': rightChecked.includes(item),
            'from-excel': item.fromExcel,
          }"
          @click="handleRightItemClick(item)"
        >
          <ss:HCheckbox
            :model-value="rightChecked.includes(item)"
            @click.stop
            @change="handleRightItemClick(item)"
          />
          <ss:HTooltip
            v-if="item.fromExcel"
            :content="`${item.metadata_code} 【${item.metadata_name}】 【${item.excelDataType || item.data_type}${(item.excelDataLength || item.data_length) ? '(' + (item.excelDataLength || item.data_length) + ')' : ''}】`"
          >
            <span class="tree-transfer__right-label">
              {{ item.metadata_code }}
              <template v-if="item.metadata_name && item.metadata_name !== item.metadata_code">
                【{{ item.metadata_name }}】
              </template>
              <span class="tree-transfer__excel-type">
                【{{ item.excelDataType || item.data_type }}
                <template v-if="(item.excelDataLength || item.data_length)"
                  >({{ item.excelDataLength || item.data_length }})</template
                >】
              </span>
            </span>
          </ss:HTooltip>
          <ss:HTooltip v-else :content="`${item.metadata_code} 【${item.metadata_name}】 【${item.data_type}】`">
            <span class="tree-transfer__right-label">{{
              `${item.metadata_code} 【${item.metadata_name}】 【${item.data_type}】`
            }}</span>
          </ss:HTooltip>
          <el-tag
            v-if="item.fromExcel"
            size="small"
            type="warning"
            effect="light"
            class="tree-transfer__excel-tag"
          >
            Excel
          </el-tag>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.tree-transfer {
  display: flex;
  flex-wrap: nowrap;
  align-items: stretch;
  height: 420px;
  gap: 0;
  border-radius: 4px;
  background: var(--el-bg-color);
  box-sizing: border-box;
}

.tree-transfer__left {
  flex: 0 0 calc(50% - 40px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid var(--el-border-color);
  box-sizing: border-box;
  min-width: 200px;
}

.tree-transfer__left-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.tree-transfer__left-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tree-transfer__list-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

.tree-transfer__right {
  flex: 0 0 calc(50% - 40px);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid var(--el-border-color);
  box-sizing: border-box;
  min-width: 200px;
}

.tree-transfer__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 15px;
  border-bottom: 1px solid var(--el-border-color-light);
  background: var(--el-fill-color-light);
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.tree-transfer__header-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tree-transfer__count {
  font-size: 12px;
  font-weight: 400;
  color: var(--el-text-color-secondary);
}

.tree-transfer__filter {
  padding: 10px 12px;
  border-bottom: 1px solid var(--el-border-color-light);
}

.tree-transfer__body {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

.tree-transfer__list-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  transition: background 0.2s;
}

.tree-transfer__list-item:hover {
  background: var(--el-fill-color-light);
}

.tree-transfer__list-item.is-checked {
  background: var(--el-color-primary-light-9);
}

.tree-transfer__buttons {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 10px;
  flex: 0 0 80px;
  width: 80px;
  padding: 0 8px;
  box-sizing: border-box;
  min-width: 80px;
  max-width: 80px;
}

.tree-transfer__buttons .el-button {
  width: 40px;
  height: 32px;
  padding: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.tree-transfer__right-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  cursor: pointer;
  border-bottom: 1px solid var(--el-border-color-extra-light);
  transition: background 0.2s;
}

.tree-transfer__right-item:hover {
  background: var(--el-fill-color-light);
}

.tree-transfer__right-item.is-checked {
  background: var(--el-color-primary-light-9);
}

.tree-transfer__right-item.from-excel {
  background: #fdf6ec;
}
.tree-transfer__right-item.from-excel:hover {
  background: #faecd8;
}

.tree-transfer__right-label {
  flex: 1;
  font-size: 13px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tree-transfer__excel-tag {
  flex-shrink: 0;
  margin-left: auto;
}

.tree-transfer :deep(.el-button + .el-button) {
  margin-left: 0px;
}
</style>
