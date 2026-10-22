<script lang="ts" setup>
import { ref, reactive, computed, nextTick } from "vue";
import { ElMessage } from "element-plus";
import { Edit } from "@element-plus/icons-vue";

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  success: [payload: any];
}>();

const props = withDefaults(
  defineProps<{
    /** 负责人候选项（value 取 account，名称由 selectUser 带出） */
    ownerOptions?: { label: string; value: string }[];
    /** 提交回调：父组件按节点类型分别调 DevCatalogSave / DevTaskSave，失败由 http 层提示 */
    submit?: (payload: any) => Promise<void> | void;
  }>(),
  {
    ownerOptions: () => [],
  },
);

const formRef = ref<any>();
const form = reactive({
  id: "",
  kind: "folder" as "folder" | "node",
  name: "",
  owner: "",
  memo: "",
});

/** 标题与字段文案随节点类型切换 */
const isFolder = computed(() => form.kind === "folder");
const title = computed(() => (isFolder.value ? "编辑目录" : "编辑离线开发节点"));

/** 打开弹窗：回填目录树上的名称、负责人、描述 */
const open = async (payload: {
  id: string;
  kind: string;
  name: string;
  owner?: string;
  memo?: string;
}) => {
  form.id = payload.id;
  form.kind = payload.kind === "folder" ? "folder" : "node";
  form.name = payload.name ?? "";
  form.owner = payload.owner ?? "";
  form.memo = payload.memo ?? "";
  visible.value = true;
  await nextTick();
  formRef.value?.clearValidate?.();
};

/** 提交中：按钮 loading，避免连点 */
const submitting = ref(false);

/** 确定：校验通过后交给父组件落库，成功才关闭弹窗 */
const handleConfirm = async () => {
  try {
    const valid = await formRef.value?.validate?.();
    if (valid === false) return;
  } catch {
    return;
  }
  const payload = {
    id: form.id,
    kind: form.kind,
    name: form.name.trim(),
    owner: form.owner,
    memo: form.memo.trim(),
  };
  submitting.value = true;
  try {
    await props.submit?.(payload);
    emit("success", payload);
    visible.value = false;
    ElMessage.success(isFolder.value ? "目录已保存" : "节点已保存");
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
    width="520px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-dialog-title">
        <ss:HIcon color="#409eff" :size="18"><Edit /></ss:HIcon>
        {{ title }}
      </span>
    </template>

    <ss:HForm ref="formRef" :model="form" label-position="top">
      <ss:HFormItem
        :label="isFolder ? '目录名称' : '节点名称'"
        prop="name"
        required
        :rules="[{ required: true, message: '请输入名称', trigger: 'blur' }]"
      >
        <ss:HInput
          v-model="form.name"
          :placeholder="isFolder ? '请输入目录名称' : '请输入节点名称'"
          clearable
        />
      </ss:HFormItem>
      <ss:HFormItem label="负责人" prop="owner">
        <ss:HSelect
          v-model="form.owner"
          placeholder="请选择负责人"
          style="width: 100%"
          filterable
        >
          <ss:HOption
            v-for="item in ownerOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </ss:HSelect>
      </ss:HFormItem>
      <ss:HFormItem :label="isFolder ? '目录描述' : '节点描述'" prop="memo">
        <ss:HInput
          v-model="form.memo"
          type="textarea"
          :rows="4"
          maxlength="200"
          show-word-limit
          placeholder="选填，最多 200 字"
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
