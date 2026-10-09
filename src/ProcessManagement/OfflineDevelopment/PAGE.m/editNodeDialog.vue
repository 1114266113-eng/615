<script lang="ts" setup>
import { ref, reactive, nextTick } from "vue";
import { ElMessage } from "element-plus";
import { EditPen } from "@element-plus/icons-vue";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  success: [payload: { id: string; name: string }];
}>();

const formRef = ref<any>();
const form = reactive({
  id: "",
  name: "",
});

/** 打开弹窗：带入被双击的节点信息，并清掉上一次的校验提示 */
const open = async (node?: { id: string; name: string }) => {
  form.id = node?.id ?? "";
  form.name = node?.name ?? "";
  visible.value = true;
  await nextTick();
  formRef.value?.clearValidate?.();
};

/** 确定：校验通过后把新的节点名称回传给父组件刷新画布 */
const handleConfirm = async () => {
  try {
    const valid = await formRef.value?.validate?.();
    if (valid === false) return;
  } catch {
    return;
  }
  emit("success", { id: form.id, name: form.name.trim() });
  visible.value = false;
  ElMessage.success("节点已更新");
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="460px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-dialog-title">
        <ss:HIcon color="#303133" :size="18"><EditPen /></ss:HIcon>
        编辑节点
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
          placeholder="请输入节点名称"
          clearable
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
