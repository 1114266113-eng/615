<script lang="ts" setup>
import { ref, reactive, nextTick } from "vue";
import { ElMessage } from "element-plus";
import { Folder } from "@element-plus/icons-vue";

/** 节点类型定义（与画布左侧「节点类型」面板共用同一份数据） */
interface NodeTypeItem {
  value: string;
  label: string;
  color: string;
  icon?: any;
  text?: string;
}

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  success: [payload: any];
}>();

const props = withDefaults(
  defineProps<{
    /** 上级目录候选项 */
    folderOptions?: { label: string; value: string }[];
    /** 责任人候选项 */
    ownerOptions?: string[];
    /** 节点类型候选项 */
    nodeTypes?: NodeTypeItem[];
    /** 默认上级目录 */
    defaultParent?: string;
    /** 默认责任人 */
    defaultOwner?: string;
  }>(),
  {
    folderOptions: () => [],
    ownerOptions: () => [],
    nodeTypes: () => [],
    defaultParent: "",
    defaultOwner: "",
  },
);

const formRef = ref<any>();
const form = reactive({
  name: "",
  parentId: "",
  nodeType: "",
  owner: "",
  memo: "",
});

/** 打开弹窗：默认选中第一个节点类型（与设计稿一致），并清掉上一次的校验提示 */
const open = async () => {
  form.name = "";
  form.parentId = props.defaultParent;
  form.nodeType = props.nodeTypes[0]?.value ?? "";
  form.owner = props.defaultOwner;
  form.memo = "";
  visible.value = true;
  await nextTick();
  formRef.value?.clearValidate?.();
};

/** 选择节点类型：切换选中样式并清掉该字段的必填提示 */
const handleSelectType = (value: string) => {
  form.nodeType = value;
  formRef.value?.clearValidate?.("nodeType");
};

/** 确定：校验通过后把表单内容交给父组件挂到目录树上 */
const handleConfirm = async () => {
  try {
    const valid = await formRef.value?.validate?.();
    if (valid === false) return;
  } catch {
    return;
  }
  emit("success", {
    name: form.name.trim(),
    parentId: form.parentId,
    nodeType: form.nodeType,
    owner: form.owner,
    memo: form.memo.trim(),
  });
  visible.value = false;
  ElMessage.success("离线开发节点创建成功");
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="720px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-dialog-title">
        <ss:HIcon color="#409eff" :size="18"><Folder /></ss:HIcon>
        新建离线开发节点
      </span>
    </template>

    <ss:HForm ref="formRef" :model="form" label-position="top">
      <ss:HFormItem
        label="节点名称"
        prop="name"
        required
        :rules="[{ required: true, message: '请输入节点名称', trigger: 'blur' }]"
      >
        <ss:HInput
          v-model="form.name"
          placeholder="例如：ao_task数据整合"
          clearable
        />
      </ss:HFormItem>
      <ss:HFormItem
        label="上级目录"
        prop="parentId"
        required
        :rules="[
          { required: true, message: '请选择上级目录', trigger: 'change' },
        ]"
      >
        <ss:HSelect
          v-model="form.parentId"
          placeholder="请选择上级目录"
          style="width: 100%"
        >
          <ss:HOption
            v-for="item in folderOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </ss:HSelect>
      </ss:HFormItem>

      <!-- 节点类型：三列卡片，选中项高亮 -->
      <ss:HFormItem
        label="节点类型"
        prop="nodeType"
        required
        :rules="[
          { required: true, message: '请选择节点类型', trigger: 'change' },
        ]"
      >
        <div class="od-type-grid">
          <div
            v-for="item in nodeTypes"
            :key="item.value"
            class="od-type-card"
            :class="{ 'is-active': form.nodeType === item.value }"
            @click="handleSelectType(item.value)"
          >
            <span class="od-type-card-icon" :style="{ color: item.color }">
              <component v-if="item.icon" :is="item.icon" />
              <span v-else class="od-type-card-text">{{ item.text }}</span>
            </span>
            <span class="od-type-card-label">{{ item.label }}</span>
          </div>
        </div>
      </ss:HFormItem>

      <ss:HFormItem label="责任人" prop="owner">
        <ss:HSelect
          v-model="form.owner"
          placeholder="请选择责任人"
          style="width: 100%"
        >
          <ss:HOption
            v-for="item in ownerOptions"
            :key="item"
            :label="item"
            :value="item"
          />
        </ss:HSelect>
      </ss:HFormItem>
      <ss:HFormItem label="节点描述" prop="memo">
        <ss:HInput
          v-model="form.memo"
          type="textarea"
          :rows="4"
          maxlength="200"
          show-word-limit
          placeholder="选填，描述该节点的用途"
        />
      </ss:HFormItem>
    </ss:HForm>

    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton type="primary" @click="handleConfirm">确定</ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
.od-dialog-title {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: var(--art-gray-900);
}

/* 弹窗内部（header / body / 表单项）的样式统一由 index.vue 中的非 scoped 样式约束：
   弹窗内容经过 teleport，scoped 的 :deep() 选择器无法命中 */

.od-type-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  /* 表单内容区是 flex 容器，需要显式占满宽度，否则三列卡片会按内容宽度收缩 */
  width: 100%;
}

.od-type-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  justify-content: center;
  min-height: 76px;
  padding: 14px 10px;
  cursor: pointer;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 6px;
  transition: all 0.2s;
}

.od-type-card:hover {
  border-color: var(--el-color-primary);
}

.od-type-card.is-active {
  background-color: #ecf5ff;
  border-color: var(--el-color-primary);
}

.od-type-card-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  height: 20px;
  font-size: 20px;
  line-height: 1;
}

.od-type-card-text {
  font-size: 14px;
  font-weight: 700;
  line-height: 20px;
}

.od-type-card-label {
  font-size: 13px;
  color: var(--art-gray-900);
}
</style>
