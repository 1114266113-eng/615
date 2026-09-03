<script lang="ts" setup>
import { ref, computed, watch } from "vue";
import { Search } from "@element-plus/icons-vue";
import { TreeNode, MateData } from "./types";
import {
  treeData,
  leftChecked,
  selectedValues,
  leftListData,
  leftTotal,
  leftPage,
  rightChecked,
  rightPage,
  rightListData,
  listData,
  loadMateData,
  loadSelectMateData,
  filterWord,
  filterRightWord
} from "./index";

interface TransferItem {
  key: string | number;
  label: string;
  disabled?: boolean;
}

const props = defineProps({
  /** 树形数据（左侧面板） */

  /** 树节点配置：{ label, children } */
  treeProps: {
    type: Object,
    default: () => ({ label: "text", children: "children" }),
  },
  rescatalog_record_id: {
    type: String,
  },
  /** 已选值（v-model） */
  modelValue: {
    type: Array as () => MateData[],
    default: () => [],
  },
  /** 左侧面板标题 */
  leftTitle: {
    type: String,
    default: "可选列表",
  },
  /** 右侧面板标题 */
  rightTitle: {
    type: String,
    default: "已选列表",
  },
  /** 是否可过滤 */
  filterable: {
    type: Boolean,
    default: true,
  },
  /** 过滤占位文本 */
  filterPlaceholder: {
    type: String,
    default: "搜索...",
  },
  /** 节点 key 字段名 */
  nodeKey: {
    type: String,
    default: "id",
  },
  /** 每页条数 */
  pageSize: {
    type: Number,
    default: 10,
  },
  disabled:{
    type:Boolean,
    default:false
  }
});

onMounted(() => {
  loadMateData(props.rescatalog_record_id||'');
    loadSelectMateData(props.rescatalog_record_id||'');
});

watch(
  () => props.rescatalog_record_id,
  () => {
    loadMateData(props.rescatalog_record_id||'');
    loadSelectMateData(props.rescatalog_record_id||'');
  },
);
const emit = defineEmits(["update:modelValue", "change"]);

selectedValues.value = props.modelValue;
// 左侧搜索关键词


// 将树节点拍平为列表（用于穿梭框右侧展示）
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
rightChecked.value.forEach(item=>{
  let index = listData.value.findIndex((r) => r.metadata_id == item.metadata_id)
  if(index==-1){
    listData.value.unshift(item)
  }
})
  
  rightChecked.value = [];

  emitChange();
};

// // 全部移至右侧
// const allToRight = () => {
//   const allKeys = leftItems.value.map((item) => item.key);
//   selectedValues.value = [...selectedValues.value, ...allKeys];
//   leftChecked.value = [];
//   rightPage.value = 1;
//   emitChange();
// };

// // 全部移至左侧
// const allToLeft = () => {
//   selectedValues.value = [];
//   rightChecked.value = [];
//   leftPage.value = 1;
//   emitChange();
// };

const emitChange = () => {
  emit("update:modelValue", [...selectedValues.value]);
  emit("change", [...selectedValues.value]);
};

// 监听外部 modelValue 变化
watch(
  () => props.modelValue,
  (val) => {
    selectedValues.value = [...val];
  },
  { deep: true },
);

// 左侧列表项点击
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

// 右侧列表点击选中/取消选中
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
  /** 获取当前已选值 */
  getValue: () => [...selectedValues.value],
  /** 设置已选值 */
  setValue: (val: MateData[]) => {
    selectedValues.value = [...val];
    emitChange();
  },
  reset: () => {
    selectedValues.value = [];
    listData.value = [];
    ((rightChecked.value = []), (leftChecked.value = []));
  },
  reloadData: (id: string) => {
    loadMateData(id);
    loadSelectMateData(id);
  },
});
</script>

<template>
  <div class="tree-transfer">
    <!-- 左侧面板：左树 + 右列表 -->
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
        <!-- 左侧树 -->

        <!-- 左侧列表 -->
        <div class="tree-transfer__left-list">
          <div class="tree-transfer__sub-header">
            <span>元数据列表</span>
          </div>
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
              <span class="tree-transfer__list-label">{{
                item.metadata_code
              }}</span>
            </div>
          </div>

          <el-pagination
            layout="prev, pager, next"
            :total="leftTotal"
            :page-size="10"
            v-model:current-page="leftPage"
          />
        </div>
      </div>
    </div>

    <!-- 中间：操作按钮 -->
    <div class="tree-transfer__buttons">
      <ss:HButton
        size="small"
        :disabled="leftChecked.length === 0 ||disabled"
        @click="toRight"
        title="移至右侧"
      >
        <ss:HIcon>
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
            <path d="M9 18l6-6-6-6v12z" />
          </svg>
        </ss:HIcon>
      </ss:HButton>
      <ss:HButton
        size="small"
        :disabled="rightChecked.length === 0||disabled"
        @click="toLeft"
        title="移至左侧"
      >
        <ss:HIcon>
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
            <path d="M15 6l-6 6 6 6V6z" />
          </svg>
        </ss:HIcon>
      </ss:HButton>
      <!-- <ss:HButton
        size="small"
        @click="allToRight"
        title="全部移至右侧"
      >
        <ss:HIcon>
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
            <path d="M5 6l6 6-6 6V6zm8 0l6 6-6 6V6z"/>
          </svg>
        </ss:HIcon>
      </ss:HButton>
      <ss:HButton
        size="small"
        @click="allToLeft"
        title="全部移至左侧"
      >
        <ss:HIcon>
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
            <path d="M11 6l-6 6 6 6V6zm8 0l-6 6 6 6V6z"/>
          </svg>
        </ss:HIcon>
      </ss:HButton> -->
    </div>

    <!-- 右侧：已选列表 -->
    <div class="tree-transfer__right">
      <div class="tree-transfer__header">
        <span class="tree-transfer__title">{{ rightTitle }}</span>
        <span class="tree-transfer__count">{{ selectedValues.length }} 项</span>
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
          :class="{ 'is-checked': rightChecked.includes(item) }"
          @click="handleRightItemClick(item)"
        >
          <ss:HCheckbox
            :model-value="rightChecked.includes(item)"
            @click.stop
            @change="handleRightItemClick(item)"
          />
          <span class="tree-transfer__right-label">{{
            item.metadata_code
          }}</span>
        </div>
      </div>
      <el-pagination
        layout="prev, pager, next"
        :total="selectedValues.length"
        :page-size="10"
        v-model:current-page="rightPage"
      />
    </div>
  </div>
</template>

<style scoped>
.tree-transfer {
  display: flex;
  align-items: stretch;
  height: 100%;
  min-height: 360px;

  border-radius: 4px;
  background: var(--el-bg-color);
}

/* ========== 左侧面板 ========== */
.tree-transfer__left {
  flex: 1;
  display: flex;
  flex-direction: column;
  width: calc(50% - 60px);
  overflow: hidden;
  border: 1px solid var(--el-border-color);
}

/* 左侧内部：左树 + 右列表 水平排列 */
.tree-transfer__left-body {
  flex: 1;
  display: flex;
  overflow: hidden;
}

.tree-transfer__left-tree {
  width: 45%;
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--el-border-color-light);
  overflow: hidden;
}

.tree-transfer__left-list {
  width: 100%;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tree-transfer__tree-wrap,
.tree-transfer__list-wrap {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

/* ========== 右侧面板 ========== */
.tree-transfer__right {
  flex: 1;
  display: flex;
  flex-direction: column;
  width: calc(50% - 60px);
  overflow: hidden;
  border: 1px solid var(--el-border-color);
}

/* ========== 通用头部 ========== */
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

.tree-transfer__sub-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  border-bottom: 1px solid var(--el-border-color-light);
  background: var(--el-fill-color-extra-light);
  font-size: 13px;
  font-weight: 500;
  color: var(--el-text-color-regular);
}

.tree-transfer__count {
  font-size: 12px;
  font-weight: 400;
  color: var(--el-text-color-secondary);
}

/* 过滤 */
.tree-transfer__filter {
  padding: 10px 12px;
  border-bottom: 1px solid var(--el-border-color-light);
}

/* 内容区域（右侧） */
.tree-transfer__body {
  flex: 1;
  overflow-y: auto;
  padding: 4px 0;
}

/* 树节点 */
.tree-transfer__node {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 4px 8px;
  cursor: pointer;
  border-radius: 3px;
  transition: background 0.2s;
}

.tree-transfer__node:hover {
  background: var(--el-fill-color-light);
}

.tree-transfer__node.is-checked span {
  color: var(--el-color-primary);
}

.tree-transfer__node-label {
  font-size: 13px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 左侧列表项 */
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

.tree-transfer__list-label {
  flex: 1;
  font-size: 13px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 中间按钮 */
.tree-transfer__buttons {
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  gap: 8px;
  width: 60px;
  padding: 0 8px;
  flex-shrink: 0;
}

.tree-transfer__buttons .ss-h-button {
  width: 36px;
  height: 36px;
  padding: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

/* 右侧列表项 */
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

.tree-transfer__right-label {
  flex: 1;
  font-size: 13px;
  color: var(--el-text-color-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.tree-transfer__remove-btn {
  color: var(--el-text-color-disabled);
  cursor: pointer;
  flex-shrink: 0;
  transition: color 0.2s;
}

.tree-transfer__remove-btn:hover {
  color: var(--el-color-danger);
}

/* 空状态 */
.tree-transfer__empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  min-height: 60px;
  color: var(--el-text-color-disabled);
  font-size: 13px;
}

/* 分页 */
.tree-transfer__pagination {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 6px 8px;
  border-top: 1px solid var(--el-border-color-light);
  background: var(--el-fill-color-extra-light);
  flex-shrink: 0;
}

.tree-transfer__page-info {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  white-space: nowrap;
}

.tree-transfer :deep(.el-button + .el-button) {
  margin-left: 0px;
}
</style>
