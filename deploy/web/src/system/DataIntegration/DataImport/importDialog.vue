<script lang="ts" setup>
import { ref, reactive, computed, watch, nextTick } from "vue";
import { Plus, Delete, Upload } from "@element-plus/icons-vue";
import { ElMessage, genFileId } from "element-plus";
import type { UploadInstance, UploadRawFile } from "element-plus";
import {
  parseExcelImportFile,
  queryTableFields,
  submitExcelImport,
} from "@/api/DataIntegration/dataImport";

/** 资料集分类树节点 */
interface RescatalogTypeNode {
  id: string;
  text: string;
  children?: RescatalogTypeNode[];
}
/* ============================ 类型定义 ============================ */
interface MappingRow {
  /** Excel 表头：初始为空，上传文件后按字段自动填入（可修改） */
  header: string;
  field: string;
  type: string;
  length: string;
  /** 表字段注释：只作为「Excel 表头」输入框的占位提示，不参与提交 */
  comment?: string;
  /** true 表示字段/类型/长度由目标表结构带出，不可修改 */
  locked: boolean;
}

/** 打开弹框时由父组件预置的资料集与绑定表信息 */
interface PresetTable {
  rescatalog_id?: string;
  rescatalog_code?: string;
  rescatalog_name?: string;
  rescatalog_type_id?: string;
  table_code?: string;
  table_name?: string;
  /** 资料集绑定的目标库连接ID（bdst_rescatalog_record.target_connect_id） */
  target_connect_id?: string;
}

/** 后端 ExcelImportParse 接口返回的表头项（table_only 模式下即目标表字段清单） */
interface ParsedHeader {
  index: number;
  header: string;
  field: string;
  type: string;
  length: string;
  matched: boolean;
  /** 字段注释（仅「仅表字段」模式返回） */
  comment?: string;
}

/** 后端 ExcelImportParse 接口返回结果 */
interface ParseResult {
  file_name: string;
  file_path: string;
  file_size: number;
  sheet_names: string[];
  sheet_index: number;
  sheet_name: string;
  header_row: number;
  headers: ParsedHeader[];
  total_rows: number;
  matched_count: number;
  /** true 表示未上传文件，仅返回目标表字段清单 */
  table_only?: boolean;
  /** true 表示目标表不存在/无权限：字段清单为空，但仍会返回文件表头 */
  table_missing?: boolean;
  table_msg?: string;
  msg?: string;
  /** 目标表绑定的资料集（后端按 table_code 反查，只有表存在且已绑定时才返回） */
  rescatalog_id?: string;
  rescatalog_code?: string;
  rescatalog_name?: string;
  rescatalog_type_id?: string;
}

/* ============================ 静态数据 ============================ */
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

/* ============================ 表单状态 ============================ */
const visible = defineModel({
  default: false,
  type: Boolean,
  required: true,
});

const emit = defineEmits<{
  success: [payload?: any];
}>();

/** 父组件传入的资料集分类树数据（来自 index.vue 的目录树，已剔除根节点「全部资料集」） */
const props = defineProps<{
  treeData?: RescatalogTypeNode[];
}>();

const importForm = reactive({
  /** 目标数据表（物理表名） */
  table_code: "",
  /** 目标数据表中文名 */
  table_name: "",
  import_mode: "full" as "full" | "incr",
});
/**
 * 关联资料集（页面上对应「资料集名称/编码/分类」项，随提交落入导入记录的 rescatalog_* 字段）。
 * 资料集行带入时来自行数据（只读），工具栏「从 Excel 导入」时由用户填写（编码跟随表名、中文名跟随名称）。
 */
const rescatalog = ref({
  id: "",
  code: "",
  name: "",
  type_id: "",
});
/** 关联资料集是否只读：资料集行带入时只读，工具栏「从 Excel 导入」时可手工输入 */
const rescatalogLocked = ref(false);
/**
 * 资料集绑定的目标库连接ID。
 * 显式带给后端后，解析/提交不再依赖「按表名反查绑定库」，避免反查到已过期或错误的连接。
 * 值为 "default" 表示使用系统主库，资料集行带入时为具体的 connect_id。
 * 界面上不展示目标库选择，目标库由关联资料集自动带出（或默认系统主库）。
 */
const targetConnectId = ref("default");
/** 由资料集行带入时锁定目标表与资料集信息，避免导入到别的表 / 改错资料集 */
const presetLocked = ref(false);

/**
 * 工具栏「从 Excel 导入」场景下的字段联动：
 * - 资料集编码 = 数据库表名称（rescatalog.code 跟随 table_code）
 * - 数据表中文名 = 资料集名称（table_name 跟随 rescatalog.name）
 * 资料集行带入（presetLocked）时不联动，保持行上原值。
 */
watch(
  () => importForm.table_code,
  (val) => {
    if (!presetLocked.value) {
      rescatalog.value.code = val;
    }
  },
);
watch(
  () => rescatalog.value.name,
  (val) => {
    if (!presetLocked.value) {
      importForm.table_name = val;
    }
  },
);
const mappingRows = ref<MappingRow[]>([]);
/**
 * 目标表字段基准行：输入「数据库表名称」后（失焦 / 回车）查回的表结构，是映射列表的骨架。
 * 字段/类型/长度由表结构带出，表头列留空等上传文件后填入。
 */
const tableFieldRows = ref<MappingRow[]>([]);
/** 最近一次文件解析出的表头：与表字段行合并生成映射列表 */
const parsedHeaders = ref<ParsedHeader[]>([]);
/** 目标表不存在 / 无权限时的提示（不弹错误，只在弹框内提示） */
const tableMissing = ref(false);
const tableMessage = ref("");
/** 最近一次查过字段的表名：失焦时表名未变就不重复查询 */
let lastQueriedTableCode = "";
/** 后端解析接口返回的已落盘文件信息 */
const parsedFile = ref<{
  file_name: string;
  file_path: string;
  file_size: number;
} | null>(null);
/** 当前映射列表是「仅目标表字段清单」（尚未上传文件） */
const tableOnly = computed(
  () => !parsedFile.value && tableFieldRows.value.length > 0,
);
/** 当前解析到的工作表名称（上传文件后由后端返回；异步执行按名称定位工作表） */
const sheetName = ref("");
const headerRow = ref(1);
const totalRows = ref(0);
const fileList = ref<any[]>([]);
const uploadRef = ref<UploadInstance>();
/** 基本信息表单：每次打开弹框都清一次校验提示，避免残留上一次的红字 */
const formRef = ref<any>();
const parsing = ref(false);
const submitting = ref(false);
/** 解析令牌：并发解析时只采用最后一次请求的结果 */
let parseToken = 0;

/** 目标表是否由资料集带入（带入的表名只读，打开弹框时已查过字段） */
const isPresetTarget = () =>
  presetLocked.value && !!importForm.table_code.trim();

/** 表名非空即参与字段查询与自动匹配（资料集带入与手工输入一视同仁） */
const hasTableCode = () => !!importForm.table_code.trim();

/** 已自动匹配（表头与字段都已确定）的映射行数量 */
const matchedCount = computed(
  () =>
    mappingRows.value.filter(
      (row) => row.locked && !!row.header.trim() && !!row.field.trim(),
    ).length,
);

/** 有 Excel 表头但没对应表字段的行数：提交前需要用户补字段或删除该行 */
const unmappedHeaderCount = computed(
  () =>
    mappingRows.value.filter((row) => !!row.header.trim() && !row.field.trim())
      .length,
);

/**
 * 用「目标表字段基准行 + 文件解析出的表头」重建字段映射列表，两个方向都按下标顺序合并：
 * - 先有表字段、后解析出 Excel 表头：从第一条数据开始，按顺序把表头填进表字段行的「Excel 表头」列，
 *   只有表头数量超出表字段行时，多出来的表头才单独追加一行（字段列留空，由用户填写）；
 * - 先有表头行、后按数据库表名称查回表字段：同样从第一条数据开始，把表字段/类型/长度填进已有的表头行，
 *   表字段数量超出表头行时，多出来的表字段追加为只有字段的行（表头列留空，等上传文件后再填）。
 *
 * 表字段行的「Excel 表头」列在还没有解析出 Excel 表头前不设默认值（留空），
 * 字段注释只作为输入框的占位提示，不参与提交。
 */
const rebuildMappingRows = () => {
  const fieldRows = tableFieldRows.value;
  const headerItems = parsedHeaders.value;
  const previousRows = mappingRows.value;
  const size = Math.max(fieldRows.length, headerItems.length);
  const rows: MappingRow[] = [];
  for (let index = 0; index < size; index++) {
    const fieldRow = fieldRows[index];
    const headerItem = headerItems[index];
    if (fieldRow) {
      // 已在列表里的表字段行：只补「Excel 表头」，字段/类型/长度仍以表结构为准
      rows.push({
        ...fieldRow,
        header: headerItem?.header ?? "",
        comment: fieldRow.comment || headerItem?.comment || "",
      });
      continue;
    }
    // 只有 Excel 表头（超出已有表字段行的部分）：表字段信息待用户填写；
    // 同一位置、同一表头上已经手工填过的内容保留下来，避免重新查询/重新解析把用户填的内容清空
    const previous = previousRows[index];
    const reuse =
      previous &&
      !previous.locked &&
      previous.header.trim() === (headerItem?.header ?? "").trim()
        ? previous
        : undefined;
    rows.push({
      header: headerItem?.header ?? "",
      field: (reuse?.field ?? headerItem?.field ?? "").trim(),
      type: reuse?.type ?? headerItem?.type ?? "",
      length: reuse?.length ?? headerItem?.length ?? "",
      comment: headerItem?.comment ?? "",
      locked: Boolean(headerItem?.matched),
    });
  }
  mappingRows.value = rows;
};

/** 文件解析结果落地：文件/已解析工作表 + 表头（表头再并入表字段行） */
const applyFileParseResult = (result: ParseResult) => {
  parsedFile.value = {
    file_name: result.file_name,
    file_path: result.file_path,
    file_size: Number(result.file_size ?? 0),
  };
  sheetName.value = result.sheet_name ?? "";
  headerRow.value = Number(result.header_row ?? 1);
  totalRows.value = Number(result.total_rows ?? 0);
  if (result.table_missing) {
    tableMissing.value = true;
    tableMessage.value = result.table_msg ?? "";
  }
  parsedHeaders.value = result.headers ?? [];
  rebuildMappingRows();
};

/** 组装解析参数：首次解析带文件，按目标表重新匹配时只带已落盘路径（默认解析第一个工作表） */
const buildParsePayload = (file?: File) => {
  const payload: Record<string, any> = {
    header_row: headerRow.value,
  };
  // 重新解析时文件已落盘，用 file_path 代替文件上传
  if (!file && parsedFile.value?.file_path) {
    payload.file_path = parsedFile.value.file_path;
  }
  // 表名非空即参与字段自动匹配；表不存在时后端会跳过匹配，但仍返回文件表头
  if (hasTableCode()) {
    payload.table_code = importForm.table_code.trim();
    if (targetConnectId.value) {
      payload.target_connect_id = targetConnectId.value;
    }
  }
  return payload;
};

/**
 * 查目标表字段作为映射列表基准行（「仅查表字段」入口，不上传文件）。
 * 表不存在/无权限时后端返回空清单（table_missing），这里只提示不报错；表名为空则清空基准行。
 */
const fetchTableFields = async (tableCode: string) => {
  lastQueriedTableCode = tableCode;
  const token = ++parseToken;
  parsing.value = true;
  try {
    if (!tableCode) {
      tableFieldRows.value = [];
      tableMissing.value = false;
      tableMessage.value = "";
      // 表名清空：资料集信息回到可手工输入状态（资料集行带入的除外）
      if (!presetLocked.value) {
        rescatalog.value = { id: "", code: "", name: "", type_id: "" };
        rescatalogLocked.value = false;
        // 表名清空时回到系统主库
        targetConnectId.value = "default";
      }
      rebuildMappingRows();
      return;
    }
    // 只查表结构：GET 传 table_code，不涉及文件上传
    const result: any = await queryTableFields({
      table_code: tableCode,
      header_row: headerRow.value,
      // 资料集绑定的目标库：让后端直接按该连接查表字段，而不是按表名反查
      ...(targetConnectId.value
        ? { target_connect_id: targetConnectId.value }
        : {}),
    });
    if (token !== parseToken) return;
    tableFieldRows.value = (result?.headers ?? []).map((item: any) => ({
      header: "",
      field: item.field ?? "",
      type: item.type ?? "",
      length: item.length ?? "",
      comment: item.comment ?? item.header ?? "",
      locked: true,
    }));
    tableMissing.value = Boolean(result?.table_missing);
    tableMessage.value = result?.table_msg ?? result?.msg ?? "";
    rebuildMappingRows();
  } catch {
    if (token !== parseToken) return;
    // 查询本身失败：清空字段清单，避免残留上一张表的字段；表名不记为已查，下次失焦可重试
    tableFieldRows.value = [];
    tableMissing.value = false;
    tableMessage.value = "";
    lastQueriedTableCode = "";
    rebuildMappingRows();
  } finally {
    if (token === parseToken) parsing.value = false;
  }
};

/**
 * 数据库表名称输入完成（失焦 / 回车）：按表名查目标表字段并填充映射列表；
 * 表名未变不重复查；已上传文件时再按新表名重新匹配一次表头。
 */
const handleTableCodeCommit = async () => {
  // 资料集带入的表名只读，打开弹框时已查过
  if (presetLocked.value) return;
  const tableCode = importForm.table_code.trim();
  if (tableCode.toLowerCase() === lastQueriedTableCode.toLowerCase()) return;
  await fetchTableFields(tableCode);
  if (parsedFile.value?.file_path) {
    await reparseWithLandedFile();
  }
};

/** 用已落盘文件重新解析（切换目标表后刷新表头与字段匹配） */
const reparseWithLandedFile = async () => {
  if (!parsedFile.value?.file_path) return;
  const token = ++parseToken;
  parsing.value = true;
  try {
    const result: any = await parseExcelImportFile(buildParsePayload());
    if (token !== parseToken) return;
    applyFileParseResult(result);
  } catch {
    // 失败提示由 http 层统一处理，这里只保证不残留过期结果
  } finally {
    if (token === parseToken) parsing.value = false;
  }
};

/** 重置弹框内所有状态：每次打开都从干净的表单、干净的映射列表开始 */
const resetImportForm = () => {
  importForm.table_code = "";
  importForm.table_name = "";
  importForm.import_mode = "full";
  rescatalog.value = { id: "", code: "", name: "", type_id: "" };
  rescatalogLocked.value = false;
  presetLocked.value = false;
  targetConnectId.value = "default";
  mappingRows.value = [];
  tableFieldRows.value = [];
  parsedHeaders.value = [];
  tableMissing.value = false;
  tableMessage.value = "";
  lastQueriedTableCode = "";
  parsedFile.value = null;
  sheetName.value = "";
  headerRow.value = 1;
  totalRows.value = 0;
  fileList.value = [];
};

/**
 * 打开导入弹框：每次打开都清空上一次填入的内容与表单校验提示。
 * - 工具栏「从 Excel 导入」：不带资料集，所有项为初始值，表名需手工输入（失焦 / 回车查字段），
 *   资料集名称/编码/分类由用户填写，资料集编码自动跟随数据库表名称，数据表中文名自动跟随资料集名称；
 * - 资料集行「Excel 导入」：带入资料集绑定的表名称（只读）并列出该表字段，资料集信息只读。
 */
const open = async (row?: PresetTable) => {
  resetImportForm();
  if (row) {
    rescatalog.value = {
      id: row.rescatalog_id ?? "",
      code: row.rescatalog_code ?? "",
      name: row.rescatalog_name ?? "",
      type_id: row.rescatalog_type_id ?? "",
    };
    importForm.table_code = row.table_code ?? "";
    // 资料集已绑定目标库：显式带给后端，与解析/提交保持同一个目标库口径；未绑定则用系统主库
    targetConnectId.value = row.target_connect_id?.trim() || "default";
    importForm.table_name = row.table_name ?? "";
    // 资料集已绑定数据表：带入并锁定表名，防止导入到其他表
    presetLocked.value = !!importForm.table_code.trim();
    // 行上带入的关联资料集同样只读
    rescatalogLocked.value = !!rescatalog.value.name.trim();
  }
  // 先显示弹框（点击即时反馈），再按绑定表加载字段
  visible.value = true;
  // 弹框内容渲染完成后再清校验提示与已选文件（HDialog 关闭时会销毁内容，必须在显示之后清）
  await nextTick();
  formRef.value?.clearValidate?.();
  uploadRef.value?.clearFiles?.();
  if (isPresetTarget()) {
    await fetchTableFields(importForm.table_code.trim());
  }
};

/** 选择文件后交由后端解析：只解析表头/预览行，数据行等点「开始导入」时才入库 */
const handleFileChange = async (uploadFile: any) => {
  const raw: File | undefined = uploadFile?.raw;
  if (!raw) return;
  // 表名已填但还没查过字段（例如填完直接点上传、没触发失焦）时补一次，保证有表字段基准行
  const tableCode = importForm.table_code.trim();
  if (
    hasTableCode() &&
    tableCode.toLowerCase() !== lastQueriedTableCode.toLowerCase()
  ) {
    await fetchTableFields(tableCode);
  }
  const token = ++parseToken;
  parsing.value = true;
  parsedFile.value = null;
  parsedHeaders.value = [];
  try {
    const result: any = await parseExcelImportFile(buildParsePayload(), raw);
    if (token !== parseToken) return;
    applyFileParseResult(result);
    if (!result?.headers?.length) {
      ElMessage.warning(`未在文件「${uploadFile.name}」中解析到表头`);
      return;
    }
    ElMessage.success(
      result.msg ??
        `已解析文件「${uploadFile.name}」表头，共 ${result.headers.length} 个字段`,
    );
  } catch {
    if (token !== parseToken) return;
    parsedHeaders.value = [];
    rebuildMappingRows();
  } finally {
    if (token === parseToken) parsing.value = false;
  }
};

const handleFileRemove = () => {
  parseToken += 1;
  parsedFile.value = null;
  parsedHeaders.value = [];
  sheetName.value = "";
  totalRows.value = 0;
  // 取消文件后回退为「目标表字段清单」（表头列清空）
  rebuildMappingRows();
};

/** 已选过文件时再次选择：替换原文件并重新解析 */
const handleFileExceed = (files: File[]) => {
  uploadRef.value?.clearFiles();
  const file = files[0] as UploadRawFile;
  if (!file) return;
  file.uid = genFileId();
  uploadRef.value?.handleStart(file);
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

/** 提交导入任务：后端落导入记录（状态 10 进行中）后异步执行，前端只负责刷新记录列表 */
const handleStartImport = async () => {
  if (!hasTableCode()) {
    ElMessage.warning("请输入数据库表名称");
    return;
  }
  if (!rescatalog.value.name?.trim()) {
    ElMessage.warning("请输入资料集名称");
    return;
  }
  if (!rescatalog.value.type_id?.trim()) {
    ElMessage.warning("请选择资料集分类");
    return;
  }
  if (!parsedFile.value) {
    ElMessage.warning("请选择 Excel 文件");
    return;
  }
  if (unmappedHeaderCount.value > 0) {
    ElMessage.warning(
      `有 ${unmappedHeaderCount.value} 个 Excel 列未指定表字段，请填写表字段英文名称或删除该行`,
    );
    return;
  }
  // 只提交表头与表字段都已确定的行；目标表里有、文件里没有的列不参与导入
  const mappedRows = mappingRows.value.filter(
    (row) => !!row.header.trim() && !!row.field.trim(),
  );
  if (mappedRows.length === 0) {
    ElMessage.warning(
      "没有可导入的映射列，请先上传 Excel 文件并确认表头已匹配到目标表字段",
    );
    return;
  }

  submitting.value = true;
  try {
    const result: any = await submitExcelImport({
      file_path: parsedFile.value.file_path,
      file_name: parsedFile.value.file_name,
      file_size: parsedFile.value.file_size,
      sheet_name: sheetName.value,
      header_row: headerRow.value,
      table_code: importForm.table_code.trim(),
      // 目标库连接ID：与解析阶段保持一致，避免后端再次反查而落到别的库
      target_connect_id: targetConnectId.value,
      table_name: importForm.table_name.trim(),
      // 0 资料集带入的绑定表 / 1 手工输入（后端据此决定是否校验资料集唯一性）
      table_source: presetLocked.value ? "0" : "1",
      // 关联资料集：资料集行带入时来自行数据，工具栏导入时由用户填写
      // （后端按名称/编码补齐 ID，并校验一个资料集只能对应一张表）
      rescatalog_id: rescatalog.value.id,
      rescatalog_code: rescatalog.value.code,
      rescatalog_name: rescatalog.value.name.trim(),
      rescatalog_type_id: rescatalog.value.type_id,
      import_mode: importForm.import_mode,
      data_count: totalRows.value,
      mapping: mappedRows.map((row) => ({
        header: row.header.trim(),
        field: row.field.trim(),
        type: row.type,
        length: row.length,
      })),
    });
    emit("success", result);
    visible.value = false;
    ElMessage.success(result?.msg ?? "导入任务已提交");
  } catch {
    // 失败提示由 http 层统一处理，弹框保持打开便于修正配置
  } finally {
    submitting.value = false;
  }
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
      <div style="height: 260px">
        <ss:HFormPanel ref="formRef" :model="importForm">
          <ss:HRow>
            <ss:HCol :span="12">
              <!-- 输入完成后（失焦 / 回车）去目标库查该表字段；表不存在时后端返回空字段，不报错 -->
              <ss:HTextField
                label="数据库表名称"
                prop="table_code"
                v-model="importForm.table_code"
                clearable
                required
                :disabled="presetLocked"
                placeholder="请输入数据库表名称（物理表名）"
                label-width="120px"
                @blur="handleTableCodeCommit"
                @keyup.enter="handleTableCodeCommit"
                :rules="[
                  {
                    required: true,
                    message: '请输入数据库表名称',
                    trigger: 'blur',
                  },
                ]"
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <!-- 资料集名称：手工输入；资料集行带入时只读 -->
              <ss:HTextField
                label="资料集名称"
                v-model="rescatalog.name"
                :disabled="rescatalogLocked"
                clearable
                required
                placeholder="请输入资料集名称"
                label-width="120px"
              />
            </ss:HCol>
            <ss:HCol :span="12">
              <!-- 资料集分类：下拉树选择，数据来自 index.vue 的目录树 -->
              <ss:HFormItem
                label="资料集分类"
                label-width="120px"
                required
              >
                <ss:HTreeSelect
                  v-model="rescatalog.type_id"
                  :data="props.treeData || []"
                  :props="{ label: 'text', children: 'children' }"
                  node-key="id"
                  :disabled="rescatalogLocked"
                  placeholder="请选择资料集分类"
                  clearable
                />
              </ss:HFormItem>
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
                    ref="uploadRef"
                    :auto-upload="false"
                    :limit="1"
                    accept=".xlsx,.csv"
                    :disabled="parsing"
                    :on-change="handleFileChange"
                    :on-remove="handleFileRemove"
                    :on-exceed="handleFileExceed"
                    v-model:file-list="fileList"
                  >
                    <ss:HButton :icon="Upload" :loading="parsing">
                      选择文件
                    </ss:HButton>
                  </ss:HUpload>
                  <div class="form-hint">
                    支持 .xlsx / .csv
                    <template v-if="parsedFile">
                      ；已解析「{{ parsedFile.file_name }}」，数据行
                      {{ totalRows }} 行
                    </template>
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

      <div class="section-title">
        字段映射配置
        <span
          v-if="tableOnly && mappingRows.length > 0"
          class="mapping-matched"
        >
          目标表字段 {{ mappingRows.length }} 个
        </span>
        <span
          v-else-if="mappingRows.length > 0 && matchedCount > 0"
          class="mapping-matched"
        >
          已自动匹配 {{ matchedCount }} / {{ mappingRows.length }} 个字段
        </span>
        <span v-else-if="mappingRows.length > 0" class="mapping-matched">
          Excel 表头 {{ mappingRows.length }} 列
        </span>
      </div>
      <div class="mapping-hint">
        <template v-if="tableMissing">
          <span :title="tableMessage">
            未找到目标表，保存时请确认数据库表名称项输入是否正确。
          </span>
          <span v-if="!presetLocked" class="mapping-hint-note">
            从 Excel
            导入：目标库还没有这张表，点「开始导入」会先按下方字段映射建表，再向新建的表导入数据。
          </span>
        </template>
        <template v-else-if="tableOnly">
          下方是目标表的字段清单（字段 / 类型 /
          长度由表结构带出，表头列留空）；上传 Excel
          文件后，表头会从第一行开始按顺序填入对应行。
        </template>
        <template v-else-if="parsedFile && matchedCount > 0">
          已按顺序把上传文件的表头填入目标表字段行（字段/类型/长度由表结构带出，不可修改）；目标表里有、文件里没有对应列的行不参与导入。
        </template>
        <template v-else-if="parsedFile">
          映射行来自上传文件的表头；文件里多出来、目标表中没有对应字段的列，请填写表字段英文名称或删除该行。
        </template>
        <template v-else-if="!importForm.table_code.trim()">
          请先输入数据库表名称（离开输入框或按回车后按表名查字段），再上传 Excel
          文件把表头填进对应字段行。
        </template>
        <template v-else>
          正在等待字段查询结果：请确认数据库表名称后按回车或离开输入框；查到的字段会列在这里，上传
          Excel 后表头自动填入。
        </template>
      </div>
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
              <!-- 目标表字段行的表头为空：用字段注释做占位提示（不是默认值），上传文件后按顺序自动填入 -->
              <ss:HInput
                v-model="row.header"
                :placeholder="row.comment || 'Excel 表头'"
                clearable
              />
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
      <ss:HButton
        type="primary"
        :loading="submitting"
        @click="handleStartImport"
      >
        开始导入
      </ss:HButton>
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

.mapping-hint {
  font-size: 12px;
  color: #f56c6c;
  line-height: 1.6;
  margin: -8px 0 10px;
}

.mapping-hint-note {
  display: block;
  margin-top: 2px;
  color: #909399;
}

.mapping-matched {
  margin-left: 8px;
  font-size: 12px;
  font-weight: 400;
  color: var(--el-color-primary);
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
