<script lang="ts" setup>
import { ref } from "vue";
import { Plus, Delete } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import {
  cleanRuleSave,
  cleanRuleQuery,
  cleanRuleSwitch,
  selectMetaDataByRescatalogId,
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

interface CleanCondition {
  field_id: string;
  field_code: string;
  operator: string;
  value: string;
}

const conditions = ref<CleanCondition[]>([]);

const fieldOptions = ref<{ label: string; value: string; code: string }[]>([]);

const operatorOptions = [
  { label: "等于 (=)", value: "eq" },
  { label: "大于 (>)", value: "gt" },
  { label: "小于 (<)", value: "lt" },
  { label: "大于等于 (>=)", value: "gte" },
  { label: "小于等于 (<=)", value: "lte" },
];

// ========== API 调用 ==========

const loadFieldOptions = async () => {
  if (!rescatalogId.value) return;
  try {
    const res = await selectMetaDataByRescatalogId({
      rescatalog_id: rescatalogId.value,
    });
    if (res?.data) {
      fieldOptions.value = res.data;
    }
  } catch {
    fieldOptions.value = [];
  }
};

const loadRule = async () => {
  if (!rescatalogId.value) return;
  loading.value = true;
  try {
    const res = await cleanRuleQuery({ rescatalog_id: rescatalogId.value });
    console.log('res', res)
    if (res) {
      enabled.value = res.enabled === "1";
      cleanTime.value = res.clean_time || "02:00";
      lastCleanTime.value = res.last_clean_time || "";
      const conds = Array.isArray(res.conditions) ? res.conditions : [];
      conditions.value = conds.map((c: any) => ({
        field_id: c.field_id,
        field_code: c.field_code,
        operator: c.operator,
        value: c.value,
      }));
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
  for (const cond of conditions.value) {
    if (!cond.field_code) {
      ElMessage.warning("每条清理条件必须选择一个字段");
      return;
    }
    if (!cond.operator) {
      ElMessage.warning("每条清理条件必须选择比较符");
      return;
    }
  }
  saveLoading.value = true;
  try {
    const params = {
      rescatalog_id: rescatalogId.value,
      enabled: enabled.value ? "1" : "0",
      clean_time: cleanTime.value,
      conditions: conditions.value.map((c) => {
        const item: any = { operator: c.operator, value: c.value };
        if (c.field_id) item.field_id = c.field_id;
        item.field_code = c.field_code;
        return item;
      }),
    };
    const res = await cleanRuleSave(params);
    ElMessage.success(res?.msg || "清理规则保存成功");
    visible.value = false;
    emit("refresh");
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

// ========== 条件 CRUD ==========

const addCondition = () => {
  conditions.value.push({
    field_id: "",
    field_code: "",
    operator: "eq",
    value: "",
  });
};

const removeCondition = (index: number) => {
  conditions.value.splice(index, 1);
};

const onFieldChange = (index: number, fieldCode: string) => {
  const cond = conditions.value[index];
  if (!cond) return;
  const opt = fieldOptions.value.find((f: any) => f.metadata_code === fieldCode);
  cond.field_code = opt?.metadata_code || "";
  cond.field_id = opt?.metadata_id || "";
};

// ========== 弹窗生命周期 ==========

const setRescatalogId = async (id: string) => {
  rescatalogId.value = id;
  resetForm();
  await Promise.all([loadFieldOptions(), loadRule()]);
};

const resetForm = () => {
  enabled.value = false;
  cleanTime.value = "02:00";
  lastCleanTime.value = "";
  conditions.value = [];
  fieldOptions.value = [];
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
    width="850px"
    top="5vh"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div v-loading="loading" class="clean-config">
      <!-- 顶部：开关 + 执行时间 -->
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

      <!-- 清理条件列表 -->
      <div class="clean-config__section">
        <div class="clean-config__section-header">
          <span class="clean-config__section-title">清理条件</span>
          <span class="clean-config__section-desc">
            满足<b>所有</b>条件的数据将被自动清理删除
          </span>
          <ss:HButton type="primary" plain size="small" @click="addCondition">
            <ss:HIcon><Plus /></ss:HIcon>
            添加条件
          </ss:HButton>
        </div>

        <!-- 空状态 -->
        <div v-if="conditions.length === 0" class="clean-config__empty">
          暂无清理条件，点击"添加条件"配置数据清理规则
        </div>

        <!-- 条件表格 -->
        <div v-else class="clean-config__table">
          <ss:HTable :data="conditions" border stripe size="small">
            <ss:HTableColumn label="序号" width="60" align="center">
              <template #default="{ $index }">{{ $index + 1 }}</template>
            </ss:HTableColumn>
            <ss:HTableColumn label="字段" min-width="180">
              <template #default="{ row, $index }">
                <ss:HSelect
                  v-model="row.field_code"
                  placeholder="请选择字段"
                  filterable
                  clearable
                  style="width: 100%"
                  @change="(val: string) => onFieldChange($index, val)"
                >
                  <ss:HOption
                    v-for="item in fieldOptions"
                    :key="item.metadata_code"
                    :label="`${item.metadata_code} 【${item.metadata_name}】`"
                    :value="item.metadata_code"
                  ></ss:HOption>
                </ss:HSelect>
              </template>
            </ss:HTableColumn>
            <ss:HTableColumn label="比较符" width="160">
              <template #default="{ row }">
                <ss:HSelect
                  v-model="row.operator"
                  :options="operatorOptions"
                  placeholder="请选择"
                  style="width: 100%"
                />
              </template>
            </ss:HTableColumn>
            <ss:HTableColumn label="条件值" min-width="160">
              <template #default="{ row }">
                <ss:HInput
                  v-model="row.value"
                  placeholder="请输入条件值"
                  clearable
                  style="width: 100%"
                />
              </template>
            </ss:HTableColumn>
            <ss:HTableColumn label="操作" width="70" align="center">
              <template #default="{ row, $index }">
                <ss:HToolTip content="删除此条件">
                  <ss:HIcon
                    class="clean-config__delete-icon"
                    @click="removeCondition($index)"
                  >
                    <Delete />
                  </ss:HIcon>
                </ss:HToolTip>
              </template>
            </ss:HTableColumn>
          </ss:HTable>
        </div>
      </div>

      <!-- 条件说明 -->
      <div class="clean-config__footer-hint">
        <ul>
          <li>
            多个条件之间以 <b>AND</b> 组合，即所有条件同时满足时才会清理数据
          </li>
          <li>
            比较符支持：等于(eq)、大于(gt)、小于(lt)、大于等于(gte)、小于等于(lte)
          </li>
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

.clean-config__section {
  margin-bottom: 12px;
}

.clean-config__section-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.clean-config__section-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.clean-config__section-desc {
  font-size: 12px;
  color: #909399;
  flex: 1;
}

.clean-config__empty {
  padding: 40px 0;
  text-align: center;
  color: #c0c4cc;
  font-size: 13px;
  border: 1px dashed #e4e7ed;
  border-radius: 4px;
}

.clean-config__delete-icon {
  cursor: pointer;
  color: #f56c6c;
  font-size: 16px;
}

.clean-config__delete-icon:hover {
  color: #f78989;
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
