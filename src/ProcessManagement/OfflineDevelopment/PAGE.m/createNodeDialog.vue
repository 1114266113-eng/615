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
    /** 上级目录候选树（取主页面左侧目录树数据，已去掉项目根与离线开发节点，value 取 id） */
    parentTree?: { id: string; text: string; kind: string; children?: any[] }[];
    /** 责任人候选项（value 取 account，名称由 selectUser 带出） */
    ownerOptions?: { label: string; value: string }[];
    /** 节点类型候选项 */
    nodeTypes?: NodeTypeItem[];
    /** 默认上级目录 */
    defaultParent?: string;
    /** 默认责任人 */
    defaultOwner?: string;
    /** 提交回调：父组件调 DevNode 落库（#5），失败时错误由 http 层提示、弹窗保持打开 */
    submit?: (payload: any) => Promise<void> | void;
  }>(),
  {
    parentTree: () => [],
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
const open = async (initialParent?: string) => {
  form.name = "";
  // 上级目录选填：若传入 initialParent 则优先使用，否则取 props.defaultParent；'0' 视为根目录留空
  const pId = initialParent !== undefined ? initialParent : props.defaultParent;
  form.parentId = pId === "0" ? "" : pId;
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

/** 提交中：按钮 loading，避免连点产生两条重复节点 */
const submitting = ref(false);

/** 确定：校验通过后交给父组件调 DevNode 落库，落库成功才关闭弹窗 */
const handleConfirm = async () => {
  try {
    const valid = await formRef.value?.validate?.();
    if (valid === false) return;
  } catch {
    return;
  }
  const payload = {
    name: form.name.trim(),
    parentId: form.parentId,
    nodeType: form.nodeType,
    owner: form.owner,
    memo: form.memo.trim(),
  };
  submitting.value = true;
  try {
    await props.submit?.(payload);
    emit("success", payload);
    visible.value = false;
    ElMessage.success("离线开发节点创建成功");
  } catch {
    // 落库失败：保留弹窗内容，提示由 http 层统一给出
  } finally {
    submitting.value = false;
  }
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
      <ss:HFormItem label="上级目录" prop="parentId">
        <ss:HTreeSelect
          v-model="form.parentId"
          :data="parentTree"
          :props="{ label: 'text', children: 'children' }"
          node-key="id"
          :check-strictly="true"
          default-expand-all
          clearable
          placeholder="不选则创建到根目录"
          style="width: 100%"
        />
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
          clearable
          filterable
          style="width: 100%"
        >
          <ss:HOption
            v-for="item in ownerOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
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
      <ss:HButton type="primary" :loading="submitting" @click="handleConfirm">
        确定
      </ss:HButton>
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
  /* 必须显式给宽高：Element Plus 图标是裸 <svg>（无内联宽高），
     只设 height 时 svg 的 100% 宽度会解析为 0，图标整体不可见。
     与主页「节点类型」面板 .od-type-icon 的 20px 尺寸保持一致 */
  width: 20px;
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
