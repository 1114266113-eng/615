<script lang="ts" setup>
import { ref, reactive, computed, watch, nextTick } from "vue";
import { Plus, Delete, Upload } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";

/* ============================ 类型定义 ============================ */
/** 数据库表字段元数据（由“数据库表名称”选择项带出） */
interface TableColumnMeta {
  /** Excel 表头（可修改） */
  header: string;
  /** 表字段英文名称 */
  field: string;
  /** 字段类型 */
  type: string;
  /** 长度 */
  length: string;
}

interface DbTableOption {
  label: string;
  value: string;
  /** 表备注 */
  remark: string;
  columns: TableColumnMeta[];
}

interface MappingRow extends TableColumnMeta {
  /** true 表示由数据库表带出，字段信息不可修改 */
  locked: boolean;
}

/** 打开弹框时由父组件预置的绑定表信息 */
interface PresetTable {
  table_name: string;
  table_remark: string;
}

/** 导入完成后交给父组件追加到导入记录列表的数据（id 由父组件生成） */
interface ImportRecordPayload {
  file_name: string;
  import_mode: "full" | "incr";
  table_name: string;
  table_remark: string;
  success_count: number;
  fail_count: number;
  import_time: string;
  created_user_name: string;
}

/* ============================ 静态数据 ============================ */
/** 数据库表名称下拉数据：选择后自动带出表备注与字段映射 */
const dbTableOptions = ref<DbTableOption[]>([
  {
    label: "ods_oa_worklog_day（OA每日工时明细）",
    value: "ods_oa_worklog_day",
    remark: "OA每日工时填报明细表",
    columns: [
      { header: "日期", field: "work_date", type: "DATE", length: "" },
      { header: "员工姓名", field: "emp_name", type: "VARCHAR", length: "64" },
      { header: "工时", field: "work_hours", type: "DECIMAL", length: "10,2" },
      {
        header: "项目名称",
        field: "project_name",
        type: "VARCHAR",
        length: "255",
      },
      {
        header: "填报部门",
        field: "dept_name",
        type: "VARCHAR",
        length: "128",
      },
    ],
  },
  {
    label: "ods_oa_worklog_est（OA工时预估明细）",
    value: "ods_oa_worklog_est",
    remark: "OA工时预估明细表",
    columns: [
      { header: "日期", field: "est_date", type: "DATE", length: "" },
      { header: "员工姓名", field: "emp_name", type: "VARCHAR", length: "64" },
      {
        header: "预估工时",
        field: "est_hours",
        type: "DECIMAL",
        length: "10,2",
      },
      {
        header: "项目名称",
        field: "project_name",
        type: "VARCHAR",
        length: "255",
      },
    ],
  },
  {
    label: "ods_oa_project（OA项目主数据）",
    value: "ods_oa_project",
    remark: "OA项目主数据表",
    columns: [
      {
        header: "项目编码",
        field: "project_code",
        type: "VARCHAR",
        length: "64",
      },
      {
        header: "项目名称",
        field: "project_name",
        type: "VARCHAR",
        length: "255",
      },
      {
        header: "项目负责人",
        field: "manager_name",
        type: "VARCHAR",
        length: "64",
      },
      { header: "立项日期", field: "start_date", type: "DATE", length: "" },
      {
        header: "项目状态",
        field: "project_status",
        type: "VARCHAR",
        length: "32",
      },
    ],
  },
  {
    label: "dim_employee（员工组织架构维表）",
    value: "dim_employee",
    remark: "员工组织架构维表",
    columns: [
      { header: "员工工号", field: "emp_no", type: "VARCHAR", length: "32" },
      { header: "员工姓名", field: "emp_name", type: "VARCHAR", length: "64" },
      {
        header: "所属部门",
        field: "dept_name",
        type: "VARCHAR",
        length: "128",
      },
      { header: "入职日期", field: "hire_date", type: "DATE", length: "" },
    ],
  },
  {
    label: "dwd_finance_revenue（营收确认明细）",
    value: "dwd_finance_revenue",
    remark: "营收确认明细表",
    columns: [
      { header: "确认日期", field: "confirm_date", type: "DATE", length: "" },
      {
        header: "客户名称",
        field: "customer_name",
        type: "VARCHAR",
        length: "255",
      },
      {
        header: "营收金额",
        field: "revenue_amount",
        type: "DECIMAL",
        length: "18,2",
      },
      { header: "币种", field: "currency", type: "VARCHAR", length: "16" },
    ],
  },
  {
    label: "ods_lab_exp（实验室实验数据明细）",
    value: "ods_lab_exp",
    remark: "实验室实验数据明细表",
    columns: [
      { header: "实验编号", field: "exp_no", type: "VARCHAR", length: "64" },
      { header: "实验名称", field: "exp_name", type: "VARCHAR", length: "255" },
      { header: "实验时间", field: "exp_time", type: "DATETIME", length: "" },
      { header: "实验结果", field: "exp_result", type: "TEXT", length: "" },
    ],
  },
]);

const FIELD_TYPE_OPTIONS = [
  { label: "VARCHAR", value: "VARCHAR" },
  { label: "INT", value: "INT" },
  { label: "BIGINT", value: "BIGINT" },
  { label: "DECIMAL", value: "DECIMAL" },
  { label: "DATETIME", value: "DATETIME" },
  { label: "DATE", value: "DATE" },
  { label: "TEXT", value: "TEXT" },
  { label: "BOOLEAN", value: "BOOLEAN" },
];

/** 模拟解析 Excel 文件得到的表头 */
const MOCK_EXCEL_HEADERS = [
  "日期",
  "员工姓名",
  "工时",
  "项目名称",
  "填报部门",
  "备注",
];

/* ============================ 表单状态 ============================ */
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const emit = defineEmits<{
  success: [payload: ImportRecordPayload];
}>();

const importForm = reactive({
  table_name: "",
  table_remark: "",
  import_mode: "full" as "full" | "incr",
});
const mappingRows = ref<MappingRow[]>([]);
const fileHeaders = ref<string[]>([]);
const fileList = ref<any[]>([]);
let skipTableWatch = false;

/** 当前表名是否为下拉字典中的表 */
const matchedTableOption = computed(() =>
  dbTableOptions.value.find((item) => item.value === importForm.table_name),
);

/** 从下拉框选择的表：表备注由选择项带出且不可修改 */
const tableRemarkDisabled = computed(() => !!matchedTableOption.value);

/** 依据“数据库表名称”与已解析表头重建字段映射 */
const rebuildMappingRows = () => {
  const option = matchedTableOption.value;
  if (option) {
    // 下拉选择：字段英文名/类型/长度由表数据带出且不可修改
    mappingRows.value = option.columns.map((column, index) => ({
      header: fileHeaders.value[index] || column.header,
      field: column.field,
      type: column.type,
      length: column.length,
      locked: true,
    }));
    return;
  }
  // 手动输入：仅带出 Excel 表头，字段信息留空由用户填写
  mappingRows.value = fileHeaders.value.map((header) => ({
    header,
    field: "",
    type: "",
    length: "",
    locked: false,
  }));
};

watch(
  () => importForm.table_name,
  (value) => {
    if (skipTableWatch) return;
    const option = dbTableOptions.value.find((item) => item.value === value);
    importForm.table_remark = option ? option.remark : "";
    rebuildMappingRows();
  },
);

const resetImportForm = () => {
  importForm.table_name = "";
  importForm.table_remark = "";
  importForm.import_mode = "full";
  mappingRows.value = [];
  fileHeaders.value = [];
  fileList.value = [];
};

/** 打开导入弹框；传入绑定表信息时预置表名与表备注 */
const open = async (row?: PresetTable) => {
  resetImportForm();
  if (row) {
    skipTableWatch = true;
    importForm.table_name = row.table_name;
    importForm.table_remark = row.table_remark;
    rebuildMappingRows();
    await nextTick();
    skipTableWatch = false;
  }
  visible.value = true;
};

const handleFileChange = (uploadFile: any) => {
  if (!uploadFile) return;
  // 静态原型：模拟解析 Excel 表头
  fileHeaders.value = [...MOCK_EXCEL_HEADERS];
  rebuildMappingRows();
  ElMessage.success(
    `已解析文件「${uploadFile.name}」表头，共 ${fileHeaders.value.length} 个字段`,
  );
};

const handleFileRemove = () => {
  fileHeaders.value = [];
  rebuildMappingRows();
};

const handleAddMappingRow = () => {
  mappingRows.value.push({
    header: "",
    field: "",
    type: "",
    length: "",
    locked: false,
  });
};

const handleRemoveMappingRow = (row: MappingRow) => {
  const index = mappingRows.value.indexOf(row);
  if (index === -1) return;
  mappingRows.value.splice(index, 1);
};

const formatNow = () => {
  const date = new Date();
  const pad = (value: number) => String(value).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(
    date.getDate(),
  )} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
};

const handleStartImport = () => {
  if (!importForm.table_name.trim()) {
    ElMessage.warning("请选择或输入数据库表名称");
    return;
  }
  if (fileList.value.length === 0) {
    ElMessage.warning("请选择 Excel 文件");
    return;
  }
  if (mappingRows.value.length === 0) {
    ElMessage.warning("请先上传 Excel 文件生成字段映射");
    return;
  }
  const invalidRow = mappingRows.value.find(
    (row) => !row.header.trim() || !row.field.trim(),
  );
  if (invalidRow) {
    ElMessage.warning("请完善字段映射配置中的 Excel 表头与表字段英文名称");
    return;
  }
  const successCount = Math.floor(Math.random() * 9000) + 100;
  const failCount = Math.floor(Math.random() * 20);
  emit("success", {
    file_name: fileList.value[0]?.name || "导入数据.xlsx",
    import_mode: importForm.import_mode,
    table_name: importForm.table_name,
    table_remark: importForm.table_remark,
    success_count: successCount,
    fail_count: failCount,
    import_time: formatNow(),
    created_user_name: "当前用户",
  });
  visible.value = false;
  ElMessage.success(
    `已按「${
      importForm.import_mode === "incr" ? "增量导入" : "全量覆盖"
    }」方式提交导入任务，记录已追加到列表顶部`,
  );
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    title="Excel 导入"
    width="1080px"
    top="6vh"
    :close-on-click-modal="false"
  >
    <div class="import-dialog-body">
      <div class="section-title first">基本信息</div>
      <div style="height: 220px">
        <ss:HFormPanel :model="importForm">
          <ss:HRow>
            <ss:HCol :span="12">
              <ss:HComboField
                label="数据库表名称"
                prop="table_name"
                v-model="importForm.table_name"
                :options="dbTableOptions"
                filterable
                allow-create
                default-first-option
                clearable
                required
                placeholder="请选择数据库表名称，或手动输入英文表名"
                label-width="120px"
                :rules="[
                  {
                    required: true,
                    message: '请选择或输入数据库表名称',
                    trigger: 'blur',
                  },
                ]"
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <ss:HTextField
                label="表备注"
                prop="table_remark"
                v-model="importForm.table_remark"
                :disabled="tableRemarkDisabled"
                clearable
                placeholder="请输入表备注"
                label-width="120px"
              />
            </ss:HCol>
            <ss:HCol :span="24">
              <ss:HFormItem
                label="选择 Excel 文件"
                required
                label-width="120px"
                :rules="[
                  {
                    required: true,
                    message: '请选择 Excel 文件',
                    trigger: 'blur',
                  },
                ]"
              >
                <div class="upload-wrapper">
                  <ss:HUpload
                    :auto-upload="false"
                    :limit="1"
                    accept=".xlsx,.xls,.csv"
                    :on-change="handleFileChange"
                    :on-remove="handleFileRemove"
                    v-model:file-list="fileList"
                  >
                    <ss:HButton :icon="Upload">选择文件</ss:HButton>
                  </ss:HUpload>
                  <div class="form-hint">
                    支持 .xlsx / .xls / .csv，上传后自动读取表头生成字段映射
                  </div>
                </div>
              </ss:HFormItem>
            </ss:HCol>
            <ss:HCol :span="24">
              <ss:HFormItem
                label="导入方式"
                label-width="120px"
                required
                :rules="[
                  {
                    required: true,
                    message: '请选择导入方式',
                    trigger: 'blur',
                  },
                ]"
              >
                <ss:HRadioGroup v-model="importForm.import_mode">
                  <ss:HRadio value="full"
                    >全量覆盖（清空目标表后整批写入，适用于全量刷新场景）</ss:HRadio
                  >
                  <ss:HRadio value="incr"
                    >增量导入（仅追加新数据，适用于每日增量同步）</ss:HRadio
                  >
                </ss:HRadioGroup>
              </ss:HFormItem>
            </ss:HCol>
          </ss:HRow>
        </ss:HFormPanel>
      </div>

      <div class="section-title">字段映射配置</div>
      <div style="height: 300px">
        <ss:HGridPanel
          class="full-table"
          :data="mappingRows"
          border
          height="100%"
        >
          <ss:HGridColumn type="index" label="#" width="55" align="center" />
          <ss:HGridColumn label="Excel 表头" min-width="180">
            <template #default="{ row }">
              <ss:HInput v-model="row.header" placeholder="Excel 表头" />
            </template>
          </ss:HGridColumn>
          <ss:HGridColumn label="表字段英文名称" min-width="180">
            <template #default="{ row }">
              <ss:HInput
                v-model="row.field"
                :disabled="row.locked"
                placeholder="表字段英文名称"
              />
            </template>
          </ss:HGridColumn>
          <ss:HGridColumn label="字段类型" width="170">
            <template #default="{ row }">
              <ss:HSelect
                v-model="row.type"
                :disabled="row.locked"
                filterable
                allow-create
                default-first-option
                placeholder="请选择或输入"
                style="width: 100%"
              >
                <ss:HOption
                  v-for="item in FIELD_TYPE_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </ss:HSelect>
            </template>
          </ss:HGridColumn>
          <ss:HGridColumn label="长度" width="130">
            <template #default="{ row }">
              <ss:HInput
                v-model="row.length"
                :disabled="row.locked"
                placeholder="如 255"
              />
            </template>
          </ss:HGridColumn>
          <ss:HGridColumn label="操作" width="180" align="center" fixed="right">
            <template #default="{ row }">
              <ss:HButton
                type="primary"
                size="small"
                @click="handleAddMappingRow"
              >
                <ss:HIcon><Plus /></ss:HIcon>
                新增
              </ss:HButton>
              <ss:HButton
                type="danger"
                size="small"
                @click="handleRemoveMappingRow(row)"
              >
                <ss:HIcon><Delete /></ss:HIcon>
                删除
              </ss:HButton>
            </template>
          </ss:HGridColumn>
        </ss:HGridPanel>
      </div>
    </div>
    <template #footer>
      <ss:HButton @click="visible = false">取消</ss:HButton>
      <ss:HButton type="primary" @click="handleStartImport">开始导入</ss:HButton>
    </template>
  </ss:HDialog>
</template>

<style scoped>
.import-dialog-body {
  max-height: 68vh;
  overflow-y: auto;
  padding-right: 6px;
}

.section-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
  padding-left: 10px;
  border-left: 3px solid var(--el-color-primary);
  margin: 6px 0 16px;
}

.section-title.first {
  margin-top: 0;
}

.upload-wrapper {
  width: 100%;
}

.form-hint {
  font-size: 12px;
  color: var(--el-text-color-secondary);
  margin-top: 6px;
  line-height: 1.6;
}

:deep(.h-form-panel .el-form-item) {
  margin-bottom: 14px;
  width: 100%;
}

:deep(.el-col) {
  margin-bottom: 0;
}
</style>
