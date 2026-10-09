<script lang="ts" setup>
import { ref, reactive, nextTick } from "vue";
import { ElMessage } from "element-plus";
import { DocumentCopy } from "@element-plus/icons-vue";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  success: [payload: any];
}>();

const props = withDefaults(
  defineProps<{
    /** 上级目录候选项 */
    folderOptions?: { label: string; value: string }[];
    /** 负责人候选项 */
    ownerOptions?: string[];
    /** 默认上级目录 */
    defaultParent?: string;
    /** 默认负责人 */
    defaultOwner?: string;
  }>(),
  {
    folderOptions: () => [],
    ownerOptions: () => [],
    defaultParent: "",
    defaultOwner: "",
  },
);

const formRef = ref<any>();
const form = reactive({
  name: "",
  parentId: "",
  owner: "",
  memo: "",
});

/** 打开弹窗：每次打开都重置表单内容与上一次的校验提示 */
const open = async () => {
  form.name = "";
  form.parentId = props.defaultParent;
  form.owner = props.defaultOwner;
  form.memo = "";
  visible.value = true;
  await nextTick();
  formRef.value?.clearValidate?.();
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
    owner: form.owner,
    memo: form.memo.trim(),
  });
  visible.value = false;
  ElMessage.success("作业流程创建成功");
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="520px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-dialog-title">
        <ss:HIcon color="#8b5cf6" :size="18"><DocumentCopy /></ss:HIcon>
        新建作业流程
      </span>
    </template>

    <ss:HForm ref="formRef" :model="form" label-position="top">
      <ss:HFormItem
        label="流程名称"
        prop="name"
        required
        :rules="[{ required: true, message: '请输入流程名称', trigger: 'blur' }]"
      >
        <ss:HInput
          v-model="form.name"
          placeholder="例如：adm_order_flow"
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
      <ss:HFormItem label="负责人" prop="owner">
        <ss:HSelect
          v-model="form.owner"
          placeholder="请选择负责人"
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
      <ss:HFormItem label="流程描述" prop="memo">
        <ss:HInput
          v-model="form.memo"
          type="textarea"
          :rows="4"
          maxlength="200"
          show-word-limit
          placeholder="选填，描述该流程的业务用途"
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
</style>
