<script lang="ts" setup>
import { ref } from "vue";
import { ElMessage } from "element-plus";
import {
  cleanRuleSave,
  cleanRuleQuery,
  cleanRuleSwitch,
} from "@/api/rescatalog/rescatalogType";

const props = defineProps({});
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const emit = defineEmits(["refresh"]);

// ========== 状态 ==========

const rescatalogId = ref("");
const loading = ref(false);
const saveLoading = ref(false);
const enabled = ref(false);
const cleanTime = ref("02:00");
const lastCleanTime = ref("");

// ========== API 调用 ==========

const loadRule = async () => {
  if (!rescatalogId.value) return;
  loading.value = true;
  try {
    const res = await cleanRuleQuery({ rescatalog_id: rescatalogId.value });
    if (res) {
      enabled.value = res.enabled === "1";
      cleanTime.value = res.clean_time || "02:00";
      lastCleanTime.value = res.last_clean_time || "";
    }
  } catch {
    // 未配置时接口返回默认值，不报错
  } finally {
    loading.value = false;
  }
};

const handleSave = async () => {
  if (!rescatalogId.value) {
    ElMessage.warning("缺少资料集ID，无法保存");
    return;
  }
  saveLoading.value = true;
  try {
    const params = {
      rescatalog_id: rescatalogId.value,
      enabled: enabled.value ? "1" : "0",
      clean_time: cleanTime.value,
      conditions: [],
    };
    const res = await cleanRuleSave(params);
    ElMessage.success(res?.msg || "清理规则保存成功");
    visible.value = false;
  } catch (error: any) {
    ElMessage.error(error?.message || "保存失败");
  } finally {
    saveLoading.value = false;
  }
};

const handleSwitch = async (val: boolean) => {
  if (!rescatalogId.value) return;
  try {
    await cleanRuleSwitch({
      rescatalog_id: rescatalogId.value,
      enabled: val ? "1" : "0",
    });
    ElMessage.success(val ? "清理功能已开启" : "清理功能已关闭");
  } catch (error: any) {
    enabled.value = !val;
    ElMessage.error(error?.message || "操作失败");
  }
};

// ========== 弹窗生命周期 ==========

const setRescatalogId = async (id: string) => {
  rescatalogId.value = id;
  resetForm();
  await loadRule();
};

const resetForm = () => {
  enabled.value = false;
  cleanTime.value = "02:00";
  lastCleanTime.value = "";
};

const handleClose = () => {
  resetForm();
  visible.value = false;
};

defineExpose({ setRescatalogId, resetForm });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="数据清理配置"
    width="520px"
    top="15vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div v-loading="loading" class="clean-config">
      <div class="clean-config__top">
        <div class="clean-config__switch">
          <span class="clean-config__label">启用清理</span>
          <ss:HSwitch
            v-model="enabled"
            active-text="开启"
            inactive-text="关闭"
            @change="handleSwitch"
          />
        </div>
        <div class="clean-config__time">
          <span class="clean-config__label">执行时间</span>
          <ss:HTimePicker
            v-model="cleanTime"
            format="HH:mm"
            value-format="HH:mm"
            placeholder="选择每天执行时刻"
            style="width: 160px"
          />
          <span class="clean-config__time-hint">每天定时自动执行清理</span>
        </div>
        <div v-if="lastCleanTime" class="clean-config__last">
          <span class="clean-config__label">上次清理</span>
          <span class="clean-config__last-time">{{ lastCleanTime }}</span>
        </div>
      </div>

      <div class="clean-config__footer-hint">
        <ul>
          <li>清理功能开启后，系统将每天在指定时刻自动执行数据清理</li>
        </ul>
      </div>
    </div>

    <template #footer>
      <ss:HButton @click="handleClose">关闭</ss:HButton>
      <ss:HButton type="primary" :loading="saveLoading" @click="handleSave">
        保存规则
      </ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
.clean-config {
  padding: 0 10px;
}

.clean-config__top {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 24px;
  padding: 16px;
  background: #f5f7fa;
  border-radius: 6px;
  margin-bottom: 20px;
}

.clean-config__switch,
.clean-config__time,
.clean-config__last {
  display: flex;
  align-items: center;
  gap: 8px;
}

.clean-config__label {
  font-size: 13px;
  font-weight: 500;
  color: #606266;
  white-space: nowrap;
}

.clean-config__time-hint {
  font-size: 12px;
  color: #909399;
  margin-left: 4px;
}

.clean-config__last-time {
  font-size: 13px;
  color: #409eff;
  font-weight: 500;
}

.clean-config__footer-hint {
  padding: 10px 12px;
  background: #fdf6ec;
  border-radius: 4px;
  border: 1px solid #faecd8;
}

.clean-config__footer-hint ul {
  margin: 0;
  padding-left: 18px;
}

.clean-config__footer-hint li {
  font-size: 12px;
  color: #909399;
  line-height: 1.8;
}
</style>
