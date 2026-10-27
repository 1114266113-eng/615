<script lang="ts" setup>
import { computed, nextTick, reactive, ref } from "vue";
import { ElMessage } from "element-plus";
import { Close, Delete, Plus, RefreshRight, Check } from "@element-plus/icons-vue";
import {
  queryConnectTables,
  queryLatestNodeOutput,
  queryTableColumns,
  queryTaskByCatalogId,
  saveDevTask,
  type OptionItem,
} from "./api";

/**
 * 数据同步节点配置弹窗（`bdst_dev_task.node_type = sync` 的专用编辑入口）。
 *
 * <p><b>为什么不是脚本编辑器</b>：这类节点不写脚本，页面直接按「源库 → 目标库」搬数据。
 * 弹窗把结构化配置编译成 {@code SyncNodeExecutor} 认的 JSON 规格（source / target /
 * columnMapping / concurrency）写进 `bdst_dev_task.code_content`，执行器一行不用改。
 *
 * <p>保存时同时把 {@code target.connect_id} 回写为节点的 `target_connect_id`：审核快照、
 * 监控页与「任务属性」展示的目标库据此与同步规格保持一致。后端 `DevTaskSaveComponent`
 * 会用 `DevSyncSpec` 再校验一遍（这里的前端校验只为即时反馈）。
 */

/** 弹窗显示状态（v-model） */
const visible = defineModel({ default: false, type: Boolean, required: true });

const emit = defineEmits<{
  /** 保存成功：父组件失效任务配置缓存，下次打开按库里最新规格回填 */
  success: [payload: any];
}>();

const props = withDefaults(
  defineProps<{
    /** 数据连接候选项（value 取 connect_id），由 DbConnect.selectConnect 带出 */
    connectOptions?: OptionItem[];
    /**
     * 上游节点候选（source.type=upstream 用）：由父组件按画布连线给出。
     * value 优先取节点别名（脚本里 ${up.<别名>...} 与保存期校验都用别名），没有别名时退回节点ID。
     */
    upstreamNodes?: { id: string; name: string; alias?: string }[];
  }>(),
  {
    connectOptions: () => [],
    upstreamNodes: () => [],
  },
);

/** 源类型：table＝从某张表抽取；upstream＝直接取上游节点的输出 */
const SOURCE_MODES: OptionItem[] = [
  { label: "数据表（源库 → 目标库）", value: "table" },
  { label: "上游节点输出（跨库搬运、一次搬运）", value: "upstream" },
];

/** 写入方式：与 SyncNodeExecutor 的 writeMode 口径一致 */
const WRITE_MODES: OptionItem[] = [
  { label: "追加（append）", value: "append" },
  { label: "覆盖（overwrite，先清空目标表）", value: "overwrite" },
];

/** 表名 / 字段名合法口径：与执行器（SyncNodeExecutor）和后端 DevSyncSpec 的 IDENTIFIER 一致 */
const IDENTIFIER = /^[A-Za-z_][A-Za-z0-9_$.]*$/;

/** 字段映射一行：源字段 → 目标字段（目标留空表示同名） */
interface MappingRow {
  source: string;
  target: string;
}

const form = reactive({
  catalogId: "",
  nodeName: "",
  /** 源类型：table / upstream（对应同步规格的 source.type） */
  sourceMode: "table",
  /** 上游节点标识（别名或节点ID）：source.type=upstream 时使用 */
  upstreamNode: "",
  sourceConnectId: "",
  sourceTable: "",
  /** 抽取条件（where 片段，支持 ${bizdate} 等占位符） */
  sourceWhere: "",
  targetConnectId: "",
  targetTable: "",
  writeMode: "append",
  /** 并发度：以文本收集，编译规格时再归一成正整数（本期执行器按单线程搬运） */
  concurrency: "1",
  columns: [] as MappingRow[],
});

const formRef = ref<any>();
const loading = ref(false);
const saving = ref(false);

/** 上游节点下拉候选：value 用别名（无别名退回ID），与保存期 / 运行期的引用口径一致 */
const upstreamOptions = computed<OptionItem[]>(() =>
  (props.upstreamNodes ?? []).map((item) => ({
    label: item.alias ? `${item.name}（${item.alias}）` : item.name,
    value: item.alias || item.id,
  })),
);

/** 源表候选项列表 */
const sourceTableOptions = ref<OptionItem[]>([]);
const sourceTablesLoading = ref(false);

/** 目标表候选项列表 */
const targetTableOptions = ref<OptionItem[]>([]);
const targetTablesLoading = ref(false);

/** 当前源表的字段列表缓存 */
const sourceColumns = ref<string[]>([]);
/** 当前目标表的字段列表缓存 */
const targetColumns = ref<string[]>([]);

/**
 * 目标表在目标库中不存在（手输的新表名）：执行时会先按源字段类型自动建表，
 * 因此字段映射的源字段锁定为源表字段，不允许再改。
 */
const isNewTargetTable = ref(false);

/** 弹窗是否正在初始化回填（避免触发修改字段映射） */
let isInitializing = false;

/** 表名格式校验（schema.table / table） */
const tableValidator = (_rule: any, value: string, callback: (error?: Error) => void) => {
  const text = String(value ?? "").trim();
  if (!text || IDENTIFIER.test(text)) {
    callback();
    return;
  }
  callback(new Error("只允许字母/数字/下划线/点，例如 ods.ao_order"));
};

/** 字段映射：只保留填了源字段的行（目标留空按同名处理） */
const validMappings = () =>
  form.columns
    .map((row) => ({
      source: String(row.source ?? "").trim(),
      target: String(row.target ?? "").trim(),
    }))
    .filter((row) => row.source)
    .map((row) => ({ source: row.source, target: row.target || row.source }));

/** 编译成 SyncNodeExecutor 的 JSON 规格 */
const buildSpec = () => {
  const mappings = validMappings();
  // source.type=upstream：源库 / 源表在运行期按上游输出确定，这里只声明上游节点
  const source: Record<string, any> =
    form.sourceMode === "upstream"
      ? {
          type: "upstream",
          node: form.upstreamNode,
          columns: mappings.map((item) => item.source),
        }
      : {
          connect_id: form.sourceConnectId,
          table: String(form.sourceTable ?? "").trim(),
          columns: mappings.map((item) => item.source),
        };
  const where = String(form.sourceWhere ?? "").trim();
  if (where) source.where = where;
  const concurrency = Math.max(1, Math.floor(Number(form.concurrency) || 1));
  return {
    source,
    target: {
      connect_id: form.targetConnectId,
      table: String(form.targetTable ?? "").trim(),
      writeMode: form.writeMode,
      columns: mappings.map((item) => item.target),
    },
    columnMapping: mappings,
    concurrency,
  };
};

/** 规格预览：落库的就是这段 JSON（后端校验后会按同样的结构写回） */
const specJson = computed(() => JSON.stringify(buildSpec(), null, 2));

const addRow = () => {
  form.columns = [...form.columns, { source: "", target: "" }];
};

const removeRow = (index: number) => {
  form.columns = form.columns.filter((_row, i) => i !== index);
};

/** 根据连接ID加载源表下拉选项 */
const loadSourceTables = async (connectId: string) => {
  if (!connectId) {
    sourceTableOptions.value = [];
    return;
  }
  sourceTablesLoading.value = true;
  try {
    const list = await queryConnectTables(connectId);
    sourceTableOptions.value = list;
    if (
      form.sourceTable &&
      !sourceTableOptions.value.some((item) => item.value === form.sourceTable)
    ) {
      sourceTableOptions.value.unshift({
        label: form.sourceTable,
        value: form.sourceTable,
      });
    }
  } finally {
    sourceTablesLoading.value = false;
  }
};

/** 根据连接ID加载目标表下拉选项 */
const loadTargetTables = async (connectId: string) => {
  if (!connectId) {
    targetTableOptions.value = [];
    return;
  }
  targetTablesLoading.value = true;
  try {
    const list = await queryConnectTables(connectId);
    targetTableOptions.value = list;
    if (
      form.targetTable &&
      !targetTableOptions.value.some((item) => item.value === form.targetTable)
    ) {
      targetTableOptions.value.unshift({
        label: form.targetTable,
        value: form.targetTable,
      });
    }
  } finally {
    targetTablesLoading.value = false;
  }
};

/** 目标表是否已存在：以字段元数据探测为准（下拉选项里可能包含刚手输后补进去的表名） */
const targetTableExists = async (connectId: string, name: string): Promise<boolean> => {
  if (!connectId || !name) return false;
  const cols = await queryTableColumns(connectId, name);
  return cols.length > 0;
};

/** 选择上游节点：用最近一次成功输出的列结构回填源字段（没有历史输出时由用户手填） */
const handleUpstreamNodeChange = async (node: string, init = false) => {
  if (isInitializing && !init) return;
  const value = String(node ?? "").trim();
  sourceColumns.value = [];
  if (!value) return;
  loading.value = true;
  try {
    const target = props.upstreamNodes?.find((item) => (item.alias || item.id) === value);
    const output = await queryLatestNodeOutput(target?.id ?? value);
    const columns = parseOutputColumns(output);
    if (columns.length) {
      sourceColumns.value = columns;
      if (!form.targetTable || isNewTargetTable.value || !validMappings().length) {
        form.columns = columns.map((col) => ({ source: col, target: col }));
      }
    } else {
      ElMessage.info("该上游节点还没有可用输出，先运行一次即可自动带出字段");
    }
  } catch (err: any) {
    ElMessage.warning(`获取上游字段失败：${err?.message || err}`);
  } finally {
    loading.value = false;
  }
};

/** 输出记录里的 column_json → 列名数组（解析失败返回空） */
const parseOutputColumns = (output: any): string[] => {
  const raw = output?.column_json;
  if (!raw) return [];
  try {
    const list = typeof raw === "string" ? JSON.parse(raw) : raw;
    if (!Array.isArray(list)) return [];
    return list.map((item: any) => String(item?.name ?? "").trim()).filter(Boolean);
  } catch {
    return [];
  }
};

/** 切换源库连接：重置源表及相关字段 */
const handleSourceConnectChange = async (connectId: string) => {
  form.sourceTable = "";
  sourceColumns.value = [];
  form.columns = [{ source: "", target: "" }];
  await loadSourceTables(connectId);
};

/** 切换目标库连接：重置目标表及字段 */
const handleTargetConnectChange = async (connectId: string) => {
  form.targetTable = "";
  targetColumns.value = [];
  isNewTargetTable.value = false;
  await loadTargetTables(connectId);
};

/** 选择源表名：查询源表字段并罗列至字段映射源字段中 */
const handleSourceTableChange = async (tableName: string) => {
  if (isInitializing) return;
  const name = String(tableName ?? "").trim();
  if (!name || !form.sourceConnectId) {
    sourceColumns.value = [];
    return;
  }
  loading.value = true;
  try {
    const cols = await queryTableColumns(form.sourceConnectId, name);
    sourceColumns.value = cols;
    if (cols.length > 0) {
      // 目标表为空 / 是被自动建表的新表：字段映射固定为「源表字段 → 同名目标字段」
      if (!form.targetTable || isNewTargetTable.value) {
        form.columns = cols.map((col) => ({
          source: col,
          target: col,
        }));
      } else {
        // 目标表来自已有下拉选项：获取目标表字段并对齐
        if (targetColumns.value.length === 0 && form.targetConnectId && form.targetTable) {
          targetColumns.value = await queryTableColumns(form.targetConnectId, form.targetTable);
        }
        form.columns = cols.map((col, idx) => {
          const matched = targetColumns.value.find(
            (tc) => tc.toLowerCase() === col.toLowerCase(),
          );
          return {
            source: col,
            target: matched || targetColumns.value[idx] || col,
          };
        });
      }
    } else if (!form.columns.length) {
      form.columns = [{ source: "", target: "" }];
    }
  } catch (err: any) {
    ElMessage.warning(`获取源表字段失败：${err?.message || err}`);
  } finally {
    loading.value = false;
  }
};

/** 选择或输入目标表名：表不存在时锁定源字段（执行时先自动建表），存在时按目标表字段对齐 */
const handleTargetTableChange = async (tableName: string) => {
  if (isInitializing) return;
  const name = String(tableName ?? "").trim();
  if (!name) {
    targetColumns.value = [];
    isNewTargetTable.value = false;
    return;
  }
  if (!form.targetConnectId) return;

  loading.value = true;
  try {
    // 用字段元数据判断表是否存在：下拉选项里可能包含之前手输后补进去的表名，不能只看下拉
    const exists = await targetTableExists(form.targetConnectId, name);
    isNewTargetTable.value = !exists;
    if (!exists) {
      // 不存在的目标表：执行时会按源字段类型自动建表，字段映射固定为源表字段
      targetColumns.value = [];
      if (!sourceColumns.value.length && form.sourceConnectId && form.sourceTable) {
        sourceColumns.value = await queryTableColumns(form.sourceConnectId, form.sourceTable);
      }
      if (sourceColumns.value.length) {
        form.columns = sourceColumns.value.map((col) => ({ source: col, target: col }));
      }
      return;
    }

    // 已存在的目标表：将对应的字段罗列到目标字段中
    const cols = await queryTableColumns(form.targetConnectId, name);
    targetColumns.value = cols;
    if (cols.length > 0) {
      if (form.columns.length > 0 && form.columns.some((row) => row.source)) {
        form.columns.forEach((row, idx) => {
          const matched = cols.find(
            (tc) => tc.toLowerCase() === row.source.toLowerCase(),
          );
          row.target = matched || cols[idx] || row.source;
        });
      } else {
        form.columns = cols.map((col) => ({ source: col, target: col }));
      }
    }
  } catch (err: any) {
    ElMessage.warning(`获取目标表字段失败：${err?.message || err}`);
  } finally {
    loading.value = false;
  }
};

/** 清空表单：新增 / 解析失败时用，默认给一行空的字段映射 */
const reset = () => {
  form.sourceMode = "table";
  form.upstreamNode = "";
  form.sourceConnectId = "";
  form.sourceTable = "";
  form.sourceWhere = "";
  form.targetConnectId = "";
  form.targetTable = "";
  form.writeMode = "append";
  form.concurrency = "1";
  form.columns = [{ source: "", target: "" }];
  sourceTableOptions.value = [];
  targetTableOptions.value = [];
  sourceColumns.value = [];
  targetColumns.value = [];
  isNewTargetTable.value = false;
};

/** 回填已保存的同步规格（解析失败时按空表单处理并提示） */
const fillSpec = (content: string, targetConnectId: string) => {
  const text = String(content ?? "").trim();
  if (!text) {
    reset();
    form.targetConnectId = targetConnectId;
    return;
  }
  let spec: any = null;
  try {
    spec = JSON.parse(text);
  } catch {
    reset();
    form.targetConnectId = targetConnectId;
    ElMessage.warning(
      "该节点已保存的内容不是同步规格（可能来自旧的脚本写法），请重新填写并保存",
    );
    return;
  }
  const source = spec?.source ?? {};
  const target = spec?.target ?? {};
  const sourceColumnsArr: string[] = Array.isArray(source.columns) ? source.columns : [];
  const targetColumnsArr: string[] = Array.isArray(target.columns) ? target.columns : [];
  form.sourceMode = String(source.type ?? "").toLowerCase() === "upstream" ? "upstream" : "table";
  form.upstreamNode = String(source.node ?? source.upstream ?? "");
  form.sourceConnectId = String(source.connect_id ?? "");
  form.sourceTable = String(source.table ?? "");
  form.sourceWhere = String(source.where ?? source.partition ?? "");
  form.targetConnectId = String(target.connect_id ?? targetConnectId ?? "");
  form.targetTable = String(target.table ?? "");
  form.writeMode =
    String(target.writeMode ?? "append").toLowerCase() === "overwrite"
      ? "overwrite"
      : "append";
  form.concurrency = String(Number(spec?.concurrency) > 0 ? Number(spec.concurrency) : 1);
  const mappingRows = Array.isArray(spec?.columnMapping) ? spec.columnMapping : [];
  if (mappingRows.length) {
    form.columns = mappingRows.map((item: any) => ({
      source: String(item?.source ?? ""),
      target: String(item?.target ?? ""),
    }));
  } else if (sourceColumnsArr.length) {
    // 兼容只写了 columns 的规格：按位置对齐展示成映射行
    form.columns = sourceColumnsArr.map((column: string, index: number) => ({
      source: String(column),
      target: String(targetColumnsArr[index] ?? column),
    }));
  } else {
    form.columns = [{ source: "", target: "" }];
  }
};

/** 打开弹窗：按 catalog_id 拉取已保存的同步规格回填 */
const open = async (node?: { catalog_id?: string; name?: string }) => {
  isInitializing = true;
  form.catalogId = node?.catalog_id ?? "";
  form.nodeName = node?.name ?? "";
  reset();
  visible.value = true;
  await nextTick();
  formRef.value?.clearValidate?.();
  if (!form.catalogId) {
    isInitializing = false;
    return;
  }
  loading.value = true;
  try {
    const task: any = await queryTaskByCatalogId(form.catalogId);
    if (task) {
      form.nodeName = String(task.node_name ?? form.nodeName);
      fillSpec(String(task.code_content ?? ""), String(task.target_connect_id ?? ""));
    }
    const loads: Promise<any>[] = [];
    if (form.sourceConnectId) {
      loads.push(loadSourceTables(form.sourceConnectId));
    }
    if (form.targetConnectId) {
      loads.push(loadTargetTables(form.targetConnectId));
    }
    if (loads.length) {
      await Promise.all(loads);
    }
    if (form.targetTable && form.targetConnectId) {
      // 回填时也按字段元数据判断目标表是否存在：手输的表名会被补进下拉选项，不能据此判定
      isNewTargetTable.value = !(await targetTableExists(form.targetConnectId, form.targetTable));
    }
    if (form.sourceMode === "upstream" && form.upstreamNode && !sourceColumns.value.length) {
      // 上游源的字段来自上游输出，回填时补一次（拿不到就让用户手填）
      await handleUpstreamNodeChange(form.upstreamNode, true);
    }
  } catch {
    // 拉取失败：提示由 http 层统一给出，弹窗保留可编辑状态
  } finally {
    loading.value = false;
    isInitializing = false;
  }
};

/** 保存：校验通过后把规格 JSON 与目标库一起落库 */
const handleSave = async () => {
  try {
    const valid = await formRef.value?.validate?.();
    if (valid === false) return;
  } catch {
    return;
  }
  if (!form.catalogId) {
    ElMessage.warning("缺少节点ID，无法保存同步配置");
    return;
  }
  if (form.sourceMode === "upstream") {
    if (!String(form.upstreamNode ?? "").trim()) {
      ElMessage.warning("请选择上游节点");
      return;
    }
  } else if (!form.sourceConnectId || !String(form.sourceTable ?? "").trim()) {
    ElMessage.warning("请选择源库连接与源表");
    return;
  }
  const mappings = validMappings();
  if (!mappings.length) {
    ElMessage.warning("请至少配置一个字段映射（源字段 → 目标字段）");
    return;
  }
  const invalid = form.columns.find(
    (row) => String(row.source ?? "").trim() && !IDENTIFIER.test(String(row.source).trim()),
  );
  if (invalid) {
    ElMessage.warning(`源字段名不合法：${String(invalid.source).trim()}`);
    return;
  }
  const invalidTarget = form.columns.find(
    (row) => String(row.target ?? "").trim() && !IDENTIFIER.test(String(row.target).trim()),
  );
  if (invalidTarget) {
    ElMessage.warning(`目标字段名不合法：${String(invalidTarget.target).trim()}`);
    return;
  }
  saving.value = true;
  try {
    const res: any = await saveDevTask({
      catalog_id: form.catalogId,
      code_content: specJson.value,
      target_connect_id: form.targetConnectId,
    });
    emit("success", res);
    visible.value = false;
    ElMessage.success("数据同步配置已保存");
  } catch {
    // 校验失败（表名 / 字段名 / 规格不合法）：弹窗保持打开，提示由 http 层给出
  } finally {
    saving.value = false;
  }
};

defineExpose({ open });
</script>

<template>
  <ss:HDialog
    v-model="visible"
    width="820px"
    :close-on-click-modal="false"
    class="od-dialog"
  >
    <template #header>
      <span class="od-dialog-title">
        <ss:HIcon color="#67c23a" :size="18"><RefreshRight /></ss:HIcon>
        数据同步配置 - {{ form.nodeName }}
      </span>
    </template>

    <ss:HForm ref="formRef" v-loading="loading" :model="form" label-position="top">
      <div class="sc-grid">
        <ss:HFormItem label="源类型" prop="sourceMode">
          <ss:HSelect v-model="form.sourceMode" style="width: 100%">
            <ss:HOption
              v-for="item in SOURCE_MODES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem
          v-if="form.sourceMode === 'upstream'"
          label="上游节点"
          prop="upstreamNode"
          required
          :rules="[{ required: true, message: '请选择上游节点', trigger: 'change' }]"
        >
          <ss:HSelect
            v-model="form.upstreamNode"
            placeholder="选择要搬运的上游节点"
            clearable
            filterable
            style="width: 100%"
            @change="handleUpstreamNodeChange"
          >
            <ss:HOption
              v-for="item in upstreamOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
          <div class="sc-map-tip">上游输出（内联数据或临时物化表）作为源数据，无需指定源库</div>
        </ss:HFormItem>
        <ss:HFormItem
          v-if="form.sourceMode === 'table'"
          label="源库连接"
          prop="sourceConnectId"
          :required="form.sourceMode === 'table'"
          :rules="
            form.sourceMode === 'table'
              ? [{ required: true, message: '请选择源库连接', trigger: 'change' }]
              : []
          "
        >
          <ss:HSelect
            v-model="form.sourceConnectId"
            placeholder="请选择源库连接"
            clearable
            filterable
            style="width: 100%"
            @change="handleSourceConnectChange"
          >
            <ss:HOption
              v-for="item in props.connectOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem
          label="目标库连接"
          prop="targetConnectId"
          required
          :rules="[{ required: true, message: '请选择要写入的库连接', trigger: 'change' }]"
        >
          <ss:HSelect
            v-model="form.targetConnectId"
            placeholder="请选择要写入的库连接"
            clearable
            filterable
            style="width: 100%"
            @change="handleTargetConnectChange"
          >
            <ss:HOption
              v-for="item in props.connectOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem
          v-if="form.sourceMode === 'table'"
          label="源表名"
          prop="sourceTable"
          :required="form.sourceMode === 'table'"
          :rules="
            form.sourceMode === 'table'
              ? [
                  { required: true, message: '请选择源表名', trigger: 'change' },
                  { validator: tableValidator, trigger: 'change' },
                ]
              : []
          "
        >
          <ss:HSelect
            v-model="form.sourceTable"
            placeholder="请选择源表名"
            clearable
            filterable
            :loading="sourceTablesLoading"
            style="width: 100%"
            @change="handleSourceTableChange"
          >
            <ss:HOption
              v-for="item in sourceTableOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem
          label="目标表名"
          prop="targetTable"
          required
          :rules="[
            { required: true, message: '请选择或输入目标表名', trigger: 'change' },
            { validator: tableValidator, trigger: 'blur' },
          ]"
        >
          <ss:HSelect
            v-model="form.targetTable"
            placeholder="请选择或直接输入目标表名"
            clearable
            filterable
            allow-create
            default-first-option
            :loading="targetTablesLoading"
            style="width: 100%"
            @change="handleTargetTableChange"
          >
            <ss:HOption
              v-for="item in targetTableOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
          <div v-if="isNewTargetTable" class="sc-new-table-tip">
            目标表不存在，执行时会先按源字段类型自动建表
          </div>
        </ss:HFormItem>
        <ss:HFormItem label="抽取条件" prop="sourceWhere">
          <ss:HInput
            v-model="form.sourceWhere"
            placeholder="选填，例如 dt = '${bizdate}'"
            clearable
          />
        </ss:HFormItem>
        <ss:HFormItem label="写入方式" prop="writeMode">
          <ss:HSelect v-model="form.writeMode" style="width: 100%">
            <ss:HOption
              v-for="item in WRITE_MODES"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ss:HSelect>
        </ss:HFormItem>
        <ss:HFormItem label="并发度" prop="concurrency">
          <ss:HInput
            v-model="form.concurrency"
            placeholder="默认 1（本期按单线程搬运）"
            clearable
          />
        </ss:HFormItem>
      </div>

      <ss:HFormItem label="字段映射（源字段 → 目标字段）" required>
        <div class="sc-map-box">
          <div class="sc-map-head">
            <span>源字段</span>
            <span>目标字段</span>
            <span class="sc-map-op">操作</span>
          </div>
          <div
            v-for="(row, index) in form.columns"
            :key="index"
            class="sc-map-row"
          >
            <el-input
              v-model="row.source"
              size="small"
              placeholder="源字段，例如 order_id"
              clearable
              :disabled="isNewTargetTable"
              list="source-cols-datalist"
            />
            <el-input
              v-model="row.target"
              size="small"
              placeholder="留空表示与源字段同名"
              clearable
              list="target-cols-datalist"
            />
            <ss:HButton
              link
              type="danger"
              size="small"
              @click="removeRow(index)"
            >
              <ss:HIcon :size="14"><Delete /></ss:HIcon>
              删除
            </ss:HButton>
          </div>
          <datalist id="source-cols-datalist">
            <option v-for="c in sourceColumns" :key="c" :value="c" />
          </datalist>
          <datalist id="target-cols-datalist">
            <option v-for="c in targetColumns" :key="c" :value="c" />
          </datalist>
          <div class="sc-map-add">
            <ss:HButton size="small" :disabled="isNewTargetTable" @click="addRow">
              <ss:HIcon :size="14"><Plus /></ss:HIcon>
              添加字段映射
            </ss:HButton>
            <span class="sc-map-tip">
              抽取条件里支持 ${bizdate} 占位符；表名与字段名只允许字母/数字/下划线/点；上游源可直接取上游输出的字段
            </span>
            <span v-if="isNewTargetTable" class="sc-map-tip sc-map-tip-warn">
              目标表不存在：源字段已锁定为源表字段，执行时按源字段类型自动建表
            </span>
          </div>
        </div>
      </ss:HFormItem>

      <ss:HFormItem label="同步规格（保存后写入节点内容，供执行器读取）">
        <pre class="sc-spec">{{ specJson }}</pre>
      </ss:HFormItem>
    </ss:HForm>

    <template #footer>
      <ss:HButton @click="visible = false">
        <ss:HIcon :size="14"><Close /></ss:HIcon>
        取消
      </ss:HButton>
      <ss:HButton type="primary" :loading="saving" @click="handleSave">
        <ss:HIcon :size="14"><Check /></ss:HIcon>
        保存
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

/* 表单两列：字段较多，两列排布减少滚动 */
.sc-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
}

/* 字段映射编辑区 */
.sc-map-box {
  width: 100%;
  padding: 8px 10px;
  background-color: #fff;
  border: 1px solid var(--default-border);
  border-radius: 6px;
}

.sc-map-head,
.sc-map-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr) 88px;
  gap: 8px;
  align-items: center;
}

.sc-map-head {
  padding-bottom: 6px;
  font-size: 12px;
  color: var(--art-gray-700);
  border-bottom: 1px solid var(--default-border);
}

.sc-map-row {
  padding: 6px 0;
  border-bottom: 1px dashed var(--default-border);
}

.sc-map-op {
  text-align: center;
}

.sc-map-add {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding-top: 8px;
}

.sc-map-tip {
  font-size: 12px;
  color: var(--art-gray-700);
}

/* 新目标表提示：执行时会按源字段类型自动建表 */
.sc-map-tip-warn,
.sc-new-table-tip {
  color: var(--el-color-warning);
}

.sc-new-table-tip {
  font-size: 12px;
  line-height: 18px;
}

/* 规格预览：保留换行、限高滚动 */
.sc-spec {
  width: 100%;
  max-height: 300px;
  padding: 8px 10px;
  margin: 0;
  overflow: auto;
  font-family: Consolas, Monaco, "Courier New", monospace;
  font-size: 12px;
  line-height: 18px;
  color: #a6accd;
  background-color: #1e1e1e;
  border-radius: 6px;
}
</style>
