<script lang="ts" setup>
import { ref, reactive, watch } from "vue";
import type { ProjectRow } from "@/api/rescatalog/project";

const props = defineProps<{
  modelValue: boolean;
  mode: "add" | "edit";
  row: ProjectRow | null;
}>();
const emit = defineEmits<{
  (e: "update:modelValue", v: boolean): void;
  (e: "saved", form: Partial<ProjectRow>): void;
}>();

const visible = ref(props.modelValue);
watch(
  () => props.modelValue,
  (v) => (visible.value = v)
);
watch(visible, (v) => emit("update:modelValue", v));

const form = reactive<Partial<ProjectRow>>({
  project_id: "",
  project_code: "",
  project_name: "",
  owner_id: "",
  owner_name: "",
  memo: "",
  project_state: "10",
});

watch(
  () => props.modelValue,
  (v) => {
    if (v) {
      Object.assign(form, {
        project_id: props.row?.project_id || "",
        project_code: props.row?.project_code || "",
        project_name: props.row?.project_name || "",
        owner_id: props.row?.owner_id || "",
        owner_name: props.row?.owner_name || "",
        memo: props.row?.memo || "",
        project_state: props.row?.project_state || "10",
      });
    }
  },
  { immediate: true }
);

const submitting = ref(false);
async function onSubmit() {
  if (!form.project_name?.trim()) {
    alert("请填写项目名称");
    return;
  }
  if (!form.project_code?.trim()) {
    alert("请填写项目编码");
    return;
  }
  submitting.value = true;
  try {
    emit("saved", { ...form });
    // 由父组件决定是否关闭，这里不直接关
  } finally {
    submitting.value = false;
  }
}

function onClose() {
  visible.value = false;
}
</script>

<template>
  <el-dialog
    :model-value="visible"
    :title="mode === 'add' ? '新增项目' : '编辑项目'"
    width="520px"
    @close="onClose"
  >
    <el-form :model="form" label-width="90px">
      <el-form-item label="项目编码" required>
        <el-input
          v-model="form.project_code"
          :disabled="mode === 'edit'"
          maxlength="64"
          placeholder="唯一编码，创建后不可改"
        />
      </el-form-item>
      <el-form-item label="项目名称" required>
        <el-input v-model="form.project_name" maxlength="200" placeholder="项目显示名称" />
      </el-form-item>
      <el-form-item label="负责人">
        <el-input v-model="form.owner_name" maxlength="100" placeholder="负责人姓名" />
      </el-form-item>
      <el-form-item label="负责人ID">
        <el-input v-model="form.owner_id" maxlength="64" placeholder="平台用户ID（可选）" />
      </el-form-item>
      <el-form-item label="状态">
        <el-radio-group v-model="form.project_state">
          <el-radio value="10">正常</el-radio>
          <el-radio value="00">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="项目描述">
        <el-input
          v-model="form.memo"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="项目用途、范围、备注等"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="onClose">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="onSubmit">
        确定
      </el-button>
    </template>
  </el-dialog>
</template>
