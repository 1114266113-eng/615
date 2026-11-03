import { selectConfigConnect } from "@/api/rescatalog/datacatalogs";
import {
  selectRescataLogNew,
  getTargetList,
  getTableColumns,
  insertDbConfigAndFieldMapping,
  UpdateDbConfigAndFiledMapping,
  selectDbConfigAndFillMapping,
  selectBusinessSystem,
  quickGatherSave,
} from "@/api/DIConfig/sdatainConfig";
import { getStorageOptions  } from "@/api/DIConfig/databaseManage";
import { ElMessageBox } from "element-plus";
const operVisible = ref<any>();
const tableFields = ref<any[]>([]);
let _fullDbOptions = []; // 完整的数据库类型选项
const dbOptions = ref<any[]>([]);
let operEmits = ref<any>();
const edit = ref(false);
// 保存按钮 loading：请求进行中禁用重复提交
const saving = ref(false);
const allFields = ref([]);
const formRef = ref<any>(null);
const tableRef = ref<any>();
const initialFormData = {
  connect_id: "",
  in_db_config_name: "",
  table_name: "",
  rescatalog_id: "",
  memo: "",
  // 采集方式：0全量每次清空表 1全量不清空表 2增量；新增时不预选，由用户必选（编辑时按库中值回显）
  gather_mode: "",
  incremental_field: "",
  in_db_config_id: "",
  business_system_code: "",
  cron_expr: "",
  db_category: "",
  incremental_value: "",
  incremental_time: "",
};
const formData = reactive({ ...initialFormData });

/** 采集方式下拉选项：与后端 gather_mode 取值一一对应 */
const gatherModeOptions = [
  { label: "全量-每次采集清空目标表", value: "0" },
  { label: "全量-每次采集不清空目标表", value: "1" },
  { label: "增量", value: "2" },
];

/**
 * 回显采集方式：直接读库中 gather_mode（0/1/2，列 NOT NULL DEFAULT '1'）；
 * 异常空值兜底为 1（全量不清空表）。
 */
const resolveGatherMode = (data: any) => {
  const mode = String(data?.gather_mode ?? "");
  return mode === "0" || mode === "1" || mode === "2" ? mode : "1";
};

const selectedField = ref<any[]>([]);
const fieldOptions = ref([]);
// 增量字段下拉候选：仅日期/时间或数值类型（与后端可比较类型校验口径一致）
const incrementalFieldOptions = ref<any[]>([]);

/** 增量字段类型是否可比较：日期/时间或数值 */
const isComparableType = (dataType: any) => {
  const type = String(dataType || "").toLowerCase();
  return [
    "date", "time", "int", "decimal", "numeric",
    "number", "float", "double", "real", "money", "serial",
  ].some((key) => type.includes(key));
};

/** 间隔小于该分钟数视为过小（与后端调度口径一致） */
const MIN_INTERVAL_MINUTES = 3;

/** 月/周字段的英文名（Spring CronExpression 支持） */
const CRON_MONTH_NAMES: Record<string, number> = { jan: 1, feb: 2, mar: 3, apr: 4, may: 5, jun: 6, jul: 7, aug: 8, sep: 9, oct: 10, nov: 11, dec: 12 };
const CRON_WEEK_NAMES: Record<string, number> = { sun: 0, mon: 1, tue: 2, wed: 3, thu: 4, fri: 5, sat: 6 };
const CRON_FIELD_NAMES = ["秒", "分", "时", "日", "月", "周"];

/** 规范化：去多余空白、? 转 *、去掉第 7 位年份、秒位固定 0——后端按分钟粒度扫描，秒位非 0 永不触发 */
const normalizeCron = (expr: any) => {
  const text = (expr === null || expr === undefined ? "" : String(expr))
    .trim()
    .replace(/\s+/g, " ");
  if (!text) return "";
  const fields = text.split(" ");
  if (fields.length === 7) fields.pop();
  if (fields.length !== 6) return text;
  fields[0] = "0";
  return fields.map((field) => (field === "?" ? "*" : field)).join(" ");
};

/** 解析单段为取值数组：支持 *、单值、区间、步长、逗号列表与英文名；不支持 L/W/#（后端同样不支持） */
const parseCronField = (field: string, min: number, max: number, names?: Record<string, number>) => {
  const toNumber = (text: string) => {
    const key = text.trim().toLowerCase();
    if (names && names[key] !== undefined) return names[key];
    return /^\d+$/.test(key) ? Number(key) : null;
  };
  const values = new Set<number>();
  for (const rawItem of field.split(",")) {
    const item = rawItem.trim();
    const segments = item.split("/");
    if (!item || segments.length > 2) return null;
    const step = segments.length === 2 ? Number(segments[1]) : 1;
    if (!Number.isInteger(step) || step <= 0) return null;
    let from = min;
    let to = max;
    if (segments[0] !== "*") {
      const range = segments[0].split("-");
      if (range.length > 2) return null;
      const start = toNumber(range[0]);
      if (start === null || start < min || start > max) return null;
      from = start;
      if (range.length === 1) {
        to = segments.length === 2 ? max : start;
      } else {
        const end = toNumber(range[1]);
        if (end === null || end < min || end > max || end < start) return null;
        to = end;
      }
    }
    for (let value = from; value <= to; value += step) values.add(value);
  }
  return values.size ? Array.from(values).sort((a, b) => a - b) : null;
};

/** 间隔可读化：分钟 / 小时 / 天 */
const formatInterval = (minutes: number) => {
  if (minutes < 60) return `${minutes} 分钟`;
  if (minutes < 1440) return `${Math.round(minutes / 60)} 小时`;
  const days = minutes / 1440;
  return Number.isInteger(days) ? `${days} 天` : `${days.toFixed(1)} 天`;
};

/** 按分钟粒度采样相邻触发点，取最小间隔（分钟）；采样 40 次足够判定 1~2 分钟这类密间隔 */
const minIntervalMinutes = (parts: string[], fields: number[][]) => {
  const matcher = {
    minutes: new Set(fields[1]),
    hours: new Set(fields[2]),
    days: new Set(fields[3]),
    months: new Set(fields[4]),
    weekdays: new Set(fields[5].map((value) => (value === 7 ? 0 : value))),
    domAny: parts[3] === "*",
    dowAny: parts[5] === "*",
  };
  const matchDay = (date: Date) => {
    if (matcher.domAny && matcher.dowAny) return true;
    const dom = matcher.days.has(date.getDate());
    const dow = matcher.weekdays.has(date.getDay());
    if (matcher.domAny) return dow;
    if (matcher.dowAny) return dom;
    return dom || dow; // 日与周都限定时按「任一匹配」（同 Unix cron）
  };
  const nextFire = (from: Date) => {
    const cursor = new Date(from.getTime());
    cursor.setSeconds(0, 0);
    cursor.setMinutes(cursor.getMinutes() + 1);
    const limitYear = cursor.getFullYear() + 5;
    while (cursor.getFullYear() <= limitYear) {
      if (!matcher.months.has(cursor.getMonth() + 1)) {
        cursor.setMonth(cursor.getMonth() + 1, 1);
        cursor.setHours(0, 0, 0, 0);
        continue;
      }
      if (!matchDay(cursor)) {
        cursor.setDate(cursor.getDate() + 1);
        cursor.setHours(0, 0, 0, 0);
        continue;
      }
      if (!matcher.hours.has(cursor.getHours())) {
        cursor.setHours(cursor.getHours() + 1, 0, 0, 0);
        continue;
      }
      if (!matcher.minutes.has(cursor.getMinutes())) {
        cursor.setMinutes(cursor.getMinutes() + 1);
        continue;
      }
      return new Date(cursor.getTime());
    }
    return null;
  };

  let previous = nextFire(new Date());
  if (!previous) return 0;
  let min = 0;
  for (let i = 0; i < 40; i++) {
    const next = nextFire(previous);
    if (!next) break;
    const gap = Math.round((next.getTime() - previous.getTime()) / 60000);
    if (gap > 0 && (min === 0 || gap < min)) min = gap;
    if (min === 1) break;
    previous = next;
  }
  return min;
};

/** 解析定时表达式并估算触发间隔（纯前端，供输入即提示与保存前校验） */
const analyzeCron = (expr: any) => {
  const invalid = (msg: string) => ({ valid: false, msg, minIntervalMinutes: 0, tooFrequent: false });
  const text = normalizeCron(expr);
  if (!text) return invalid("cron 表达式为空");
  const parts = text.split(" ");
  if (parts.length !== 6) return invalid(`cron 表达式需为 6 段「秒 分 时 日 月 周」，当前 ${parts.length} 段`);
  const ranges = [[0, 59], [0, 59], [0, 23], [1, 31], [1, 12], [0, 7]];
  const fields: number[][] = [];
  for (let i = 0; i < 6; i++) {
    const parsed = parseCronField(
      parts[i],
      ranges[i][0],
      ranges[i][1],
      i === 4 ? CRON_MONTH_NAMES : i === 5 ? CRON_WEEK_NAMES : undefined
    );
    if (!parsed) {
      return invalid(`第 ${i + 1} 段（${CRON_FIELD_NAMES[i]}）「${parts[i]}」无法识别，仅支持 * 、数字、区间、步长与英文名`);
    }
    fields.push(parsed);
  }
  const minutes = minIntervalMinutes(parts, fields);
  if (minutes <= 0) return { valid: true, msg: "在可预见范围内没有可触发的时刻", minIntervalMinutes: 0, tooFrequent: false };
  return { valid: true, msg: `触发间隔约 ${formatInterval(minutes)}`, minIntervalMinutes: minutes, tooFrequent: minutes < MIN_INTERVAL_MINUTES };
};

/** 输入框下的即时提示：只提示非法（红字）与间隔过小（橙字），正常不提示 */
const cronHint = (expr: any) => {
  const text = normalizeCron(expr);
  if (!text) return { level: "none", text: "" };
  const check = analyzeCron(text);
  if (!check.valid) return { level: "error", text: check.msg };
  if (check.tooFrequent) return { level: "warn", text: "当前间隔过小" };
  return { level: "none", text: "" };
};

/** 增量字段的源类型：数值型后端按 BigDecimal 绑定水位 */
const findFieldType = (field: any) => {
  const name = String(field || "");
  if (!name) return "";
  const target = (allFields.value as any[]).find((item: any) => item.source_field === name)
    || (tableFields.value as any[]).find((item: any) => item.source_field === name);
  return target?.source_field_type || "";
};

// 已确认过「间隔过小」的表达式：配置弹窗点确定时确认过的，保存时不再重复询问
let confirmedCron = "";

/**
 * 校验定时表达式，间隔过小时让用户确认（纯前端，不走接口）。
 * 返回 false 表示表达式非法、或用户在确认框选择了「返回修改」。
 */
const confirmCronExpr = async (cronExpr: string) => {
  const check = analyzeCron(cronExpr);
  if (!check.valid) {
    ElMessage.error(check.msg || "cron 表达式非法，请检查后重新配置");
    return false;
  }
  if (!check.tooFrequent || confirmedCron === cronExpr) {
    return true;
  }
  try {
    await ElMessageBox.confirm("当前定时任务间隔过小，是否确认？", "间隔过小", {
      confirmButtonText: "确认使用",
      cancelButtonText: "返回修改",
      type: "warning",
    });
  } catch (e) {
    return false;
  }
  confirmedCron = cronExpr;
  return true;
};
const tableList = ref([]);
let _fullDataBaseList = []; // 完整的源库连接选项
const dataBaseList = ref([]);
const businessSystemList = ref([]);
const getDataBaseList = () => {
  selectConfigConnect().then((res: any) => {
    _fullDataBaseList = [...res]
    dataBaseList.value = res.map((item: any) => {
      return {
        label: item.connect_name,
        value: item.connect_id,
      };
    });
  });
};
const getBusinessSystemList = () => {
  selectBusinessSystem({
    start: 1,
    limit: 1000,
  }).then((res: any) => {
    businessSystemList.value = res.data.map((item: any) => {
      return {
        label: item.business_system_name,
        value: item.business_system_code,
      };
    });
  });
};
const rescataLogList = ref<any[]>([]);

/** 快速创建目标资源名的物理表名命名规则：字母/下划线开头，仅含字母数字下划线，长度1-64（与资料集标识符口径一致，后端同规则校验） */
const TABLE_NAME_PATTERN = /^[A-Za-z_][A-Za-z0-9_]{0,63}$/;
/**
 * 目标资源校验：
 * - 下拉选择已有资源 -> 正常创建，不做表名校验；
 * - 手动输入新名称 -> 快速创建，该名称同时作为目标库物理表名与资料集名，必须符合基本表名命名规则。
 */
const validateTargetResource = (_rule: any, value: any, callback: any) => {
  const text = value === null || value === undefined ? "" : String(value).trim();
  if (!text) {
    return callback(new Error("请选择或输入目标资源"));
  }
  const isExisting = rescataLogList.value.some((item: any) => String(item.value) === text);
  if (!isExisting && !TABLE_NAME_PATTERN.test(text)) {
    return callback(new Error("快速创建的名称将作为目标库表名：需以字母或下划线开头，仅含字母、数字、下划线，长度不超过64"));
  }
  callback();
};

const formRules = {
  in_db_config_name: [
    { required: true, message: '请输入配置名称', trigger: ['blur', 'change'] }
  ],
  connect_id: [
    { required: true, message: '请选择源库连接', trigger: ['blur', 'change'] }
  ],
  table_name: [
    { required: true, message: '请选择数据表名', trigger: ['blur', 'change'] }
  ],
  gather_mode: [
    { required: true, message: '请选择采集方式', trigger: ['blur', 'change'] }
  ],
  business_system_code: [
    { required: true, message: '请选择业务系统', trigger: ['blur', 'change'] }
  ],
  rescatalog_id: [
    { required: true, validator: validateTargetResource, trigger: ['blur', 'change'] }
  ]
}

const getRescataLogNew = () => {
  return selectRescataLogNew().then((res: any) => {
    rescataLogList.value = res.map((item: any) => {
      return {
        label: item.rescatalog_name,
        value: item.rescatalog_id,
        ...item
      };
    });
  });
};
// 异步请求序列号：防止旧的请求覆盖新的请求
let handleAutoFillSeq = 0
let getAllFieldSeq = 0

/**
 * 切换源库分类 / 源库连接后，已选的表与字段映射已与新源库不对应，必须整体清空
 * 同时作废在途的表/字段请求，避免旧响应把清空后的表格重新填上
 */
const resetSourceSelection = () => {
  handleAutoFillSeq++
  getAllFieldSeq++
  formData.table_name = ""
  formData.incremental_field = ""
  tableList.value = []
  tableFields.value = []
  allFields.value = []
  fieldOptions.value = []
  incrementalFieldOptions.value = []
  selectedField.value = []
}

/**
 * 清空弹窗内的全部状态：表单字段、表/字段映射、下拉候选、校验提示与编辑标记
 * 弹窗是常驻组件（关闭后不销毁），新增/编辑切换时必须显式清空，否则会残留上一次的数据
 */
const resetForm = () => {
  Object.assign(formData, initialFormData)
  resetSourceSelection()
  treeNodeTypeId = ""
  confirmedCron = ""
  edit.value = false
  dataBaseList.value = _fullDataBaseList.map((item: any) => ({
    label: item.connect_name,
    value: item.connect_id,
  }))
  formRef.value?.clearValidate?.()
}

/** preserveSelection：回显场景（setData）保留已带出的表与字段，不做清空 */
const handleDbChange = (val: any, preserveSelection = false) => {
  if (!preserveSelection) {
    resetSourceSelection()
  }
  tableList.value = []
  if(!val){
    return
  }
  getTargetList(val).then((res: any) => {
    if (res && res.length > 0) {
      tableList.value = res.map(
        (item: { table_comment: string; table_name: string }) => {
          return {
            label: item.table_comment || item.table_name,
            value: item.table_name,
          };
        },
      );
    }
  });
};

const handleAutoFill = async () => {
  if (!formData.connect_id || !formData.table_name) {
    return
  }
  const seq = ++handleAutoFillSeq
  // 目标资源下拉选择已有 -> 传真实 rescatalog_id 回填既有字段映射；
  // 手动输入新名称（不在下拉列表）-> 视为无既有资源，传空让后端返回源表全部字段
  const rescatalogIdRaw = formData.rescatalog_id || ""
  const isManualInput = !!rescatalogIdRaw && !rescataLogList.value.some((item: any) => item.value == rescatalogIdRaw)
  const rescatalogId = isManualInput ? "" : rescatalogIdRaw
  const res: any = await getTableColumns(
    formData.connect_id,
    formData.table_name,
    rescatalogId
  )
  // 期间有新的 handleAutoFill 触发，丢弃本次结果（避免旧 mapping 覆盖新 mapping）
  if (seq !== handleAutoFillSeq) return

  tableFields.value = res.field_mappings || []
  allFields.value = (res.table_all_fields || []).map((item: any) => {
    return {
      ...item,
      label: `${item.source_field} 【${item.source_field_name}】【${item.source_field_type}】`,
      value: `source_field 【${item.source_field_name}】 【${item.source_field_type}】`,
    };
  });
  fieldOptions.value = (res.table_all_fields || []).map((item: any) => {
    return {
      ...item,
      label: item.source_field,
      value: item.source_field,
    };
  });
  // 增量字段仅允许可比较类型（日期/时间或数值），避免对文本类字段做 > 比较
  incrementalFieldOptions.value = (res.table_all_fields || [])
    .filter((item: any) => isComparableType(item.source_field_type))
    .map((item: any) => {
      return {
        ...item,
        label: item.source_field,
        value: item.source_field,
      };
    });

  // 无目标资源或手动输入新名称时：field_mappings 为空，用 table_all_fields 作为列表数据，并初始化目的字段
  const treatAsNoRescatalog = !formData.rescatalog_id || isManualInput
  if (treatAsNoRescatalog && tableFields.value.length === 0 && res.table_all_fields?.length > 0) {
    tableFields.value = res.table_all_fields.map((item: any) => ({
      source_field: item.source_field,
      source_field_name: item.source_field_name || '',
      source_field_type: item.source_field_type || '',
      source_field_length: item.source_field_length || '',
      target_field: item.source_field,
      target_field_name: item.source_field_name || '',
      target_field_type: item.source_field_type || '',
      target_field_length: item.source_field_length || '',
    }))
  }

  if (edit.value) {
    // 编辑模式下链式调用 getAllField，无需 setTimeout 等待
    await getAllField(formData.in_db_config_id)
  }
};

/**
 * 保存（新增或编辑）
 * - 编辑模式：调用 UpdateDbConfigAndFiledMapping
 * - 新增且有目标资源：调用 insertDbConfigAndFieldMapping
 * - 新增且无目标资源：调用 quickGatherSave
 */
const handleSave = async() => {
  const valid = await formRef.value.validate();
  if (!valid) {
    return
  }
  // 采集方式：0全量清空表 1全量不清空表 2增量（新增时必选，表单校验已拦截空值）
  const gatherMode = formData.gather_mode;
  if (gatherMode === "2" && !formData.incremental_field) {
    ElMessage.warning("采集方式为「增量」时，请选择增量字段");
    return;
  }

  // 提交前规范化定时表达式（秒位固定 0、去掉年份），否则后端调度器解析失败会让任务静默不触发
  const normalizedCron = normalizeCron(formData.cron_expr);
  if (normalizedCron !== String(formData.cron_expr || "").trim()) {
    ElMessage.info("cron 已按平台调度粒度规范化：秒位固定为 0，并去除年份字段");
  }
  formData.cron_expr = normalizedCron;
  const incrementalType = findFieldType(formData.incremental_field);

  // 定时表达式校验：非法中止保存；间隔过小需确认（配置弹窗点确定时已确认过的不再重复询问）
  if (formData.cron_expr) {
    const canSave = await confirmCronExpr(formData.cron_expr);
    if (!canSave) {
      return;
    }
  }

  if (edit.value) {
    // 编辑模式
    let rescataLog = rescataLogList.value.find((item: any) => item.value == formData.rescatalog_id)
    const data = {
      in_db_config_id: formData.in_db_config_id,
      rescatalog_id: formData.rescatalog_id,
      in_db_config_name: formData.in_db_config_name,
      source_connect_id: formData.connect_id,
      source_table_name: formData.table_name,
      gather_mode: gatherMode,
      incremental_field: formData.incremental_field,
      incremental_type: incrementalType,
      memo: formData.memo,
      field_mappings: tableFields.value,
      target_connect_id: rescataLog?.target_connect_id || '',
      table_code: rescataLog?.table_code || '',
      business_system_code: formData.business_system_code,
      cron_expr: formData.cron_expr,
    };
    saving.value = true;
    try {
      await UpdateDbConfigAndFiledMapping(data);
      ElMessage.success("保存成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      tableFields.value = [];
      operEmits.value("close");
    } catch (e) {
      // 请求异常由请求层统一提示，保持弹窗打开便于修改后重试
    } finally {
      saving.value = false;
    }
  } else {
    // 新增模式：目标资源「手动输入新名称」->快速创建；「下拉选择已有」->正常创建
    // formRules 已校验 rescatalog_id 非空及快速创建命名规则，这里再按是否命中下拉项分流
    const targetResource = String(formData.rescatalog_id || "").trim();
    if (!targetResource) {
      ElMessage.warning("请选择或输入目标资源");
      return;
    }
    const rescataLog = rescataLogList.value.find((item: any) => item.value == targetResource)
    saving.value = true;
    try {
      if (!rescataLog) {
        // 手动输入新名称 -> 快速创建（quickGatherSave）
        // 仅提交表格中“勾选”的字段；未勾选则不传 field_mappings，由后端按“空则采集源表全部字段”处理
        const selectedRows: any[] = selectedField.value.length > 0 ? selectedField.value : [];
        const fieldMappings = selectedRows.map((item: any) => ({
          source_field: item.source_field,
          target_field: item.target_field || item.source_field,
          target_field_name: item.target_field_name || item.source_field_name || '',
        }));
        const data = {
          in_db_config_name: formData.in_db_config_name,
          // 手动输入的目标资源名称：同时作为新建资料集名称与目标库物理表名（后端按表名规则校验）
          rescatalog_name: targetResource,
          source_connect_id: formData.connect_id,
          source_table_name: formData.table_name,
          gather_mode: gatherMode,
          incremental_field: formData.incremental_field || "",
          // 左侧目录树选中的子目录分类：资料集挂到该分类下
          rescatalog_type_id: treeNodeTypeId || "",
          business_system_code: formData.business_system_code || "",
          cron_expr: formData.cron_expr || "",
          memo: formData.memo || "",
          field_mappings: fieldMappings,
        };
        const res: any = await quickGatherSave(data);
        // 目标库已存在该表：后端返回对应资料集名称，提示用户改用「正常创建」选择该资源，不再重复创建
        if (res?.exists) {
          ElMessage.warning(res?.msg || `目标库已存在该表，对应资料集：${res?.rescatalog_name || ""}`);
          return;
        }
        ElMessage.success(res?.msg || "保存成功");
        operVisible.value.value = false;
        formRef.value.resetFields();
        tableFields.value = [];
        operEmits.value("close");
      } else {
        // 下拉选择已有资源 -> 正常创建（insertDbConfigAndFieldMapping）
        const data = {
          rescatalog_id: formData.rescatalog_id,
          in_db_config_name: formData.in_db_config_name,
          source_connect_id: formData.connect_id,
          source_table_name: formData.table_name,
          gather_mode: gatherMode,
          incremental_field: formData.incremental_field,
          incremental_type: incrementalType,
          memo: formData.memo,
          field_mappings: tableFields.value,
          target_connect_id: rescataLog.target_connect_id,
          table_code: rescataLog.table_code,
          business_system_code: formData.business_system_code,
          cron_expr: formData.cron_expr,
        };
        await insertDbConfigAndFieldMapping(data);
        ElMessage.success("保存成功");
        operVisible.value.value = false;
        formRef.value.resetFields();
        tableFields.value = [];
        operEmits.value("close");
      }
    } catch (e) {
      // 请求异常由请求层统一提示，保持弹窗打开便于修改后重试
    } finally {
      saving.value = false;
    }
  }
};

const fieldSel = (val: any, row: any) => {
  const item = fieldOptions.value.find((item: any) => item.value == val);
  if (item) {
    Object.assign(row, item);
  }
};

const handleSelectionChange = (val: any) => {
  selectedField.value = val;
};

const getAllField = async (id: string) => {
  const seq = ++getAllFieldSeq
  const res: any = await selectDbConfigAndFillMapping({ in_db_config_id: id });
  // 期间有新的 getAllField 触发，丢弃本次结果（避免旧 rows 覆盖新 rows）
  if (seq !== getAllFieldSeq) return

  // 合并模式（不再整体替换）：
  // - 保留 tableFields 当前的所有项（来自 getTableColumns 的 field_mappings）
  // - 把已保存的 source_field 等信息按 target_field_name 合并进去
  // - 如果 tableFields 当前为空（handleAutoFill 还没回来），用 rows 兜底
  // 这样能避免因两端数据项数 / 排序不一致而出现"看起来重复"的行
  const rows = (res || []).map((item: any) => ({
    source_field: item.source_field,
    source_field_name: item.source_field_name,
    source_field_type: item.source_field_type,
    source_field_length: item.source_field_length,
    target_field_length: item.target_field_length,
    target_field: item.target_field,
    target_field_name: item.target_field_name,
    target_field_type: item.target_field_type,
  }));

  if (tableFields.value.length === 0) {
    tableFields.value = rows
  } else {
    tableFields.value = tableFields.value.map((item) => {
      const saved = rows.find(
        (r) => r.target_field_name && r.target_field_name === item.target_field_name
      )
      // 仅用 saved 中有值的属性去填充 item 中为空的属性
      // （item 已有值则保留，不会被 saved 整体覆盖）
      return saved ? fillEmptyValues(item, saved) : item
    })
  }
};

/**
 * 用 source 中"非空"的属性去填充 target 中"为空"的属性
 * - 空值判定：null / undefined / 空字符串 ''
 * - 已有值的属性（item 已选过 source_field）保留，不被覆盖
 */
const fillEmptyValues = (target: any, source: any) => {
  const result: any = { ...target }
  for (const key in source) {
    if (Object.prototype.hasOwnProperty.call(source, key)) {
      const t = target[key]
      if (t === null || t === undefined || t === '') {
        result[key] = source[key]
      }
    }
  }
  return result
}

/**
 * tableFields 兜底去重
 * 按 target_field_name（永不为 null 且唯一）去重，
 * 防止任何代码路径产生重复行（包括 row-key 为 null 时的渲染异常）
 */
watch(
  tableFields,
  (newVal) => {
    if (!newVal || newVal.length < 2) return
    const seen = new Set<string>()
    const deduped: any[] = []
    for (const item of newVal) {
      const key = item.target_field_name || item.target_field
      if (!key || seen.has(key)) continue
      seen.add(key)
      deduped.push(item)
    }
    if (deduped.length !== newVal.length) {
      tableFields.value = deduped
    }
  },
  { deep: true }
);

const deleteField = () =>{
  tableFields.value = tableFields.value.filter((item: any) => !selectedField.value.includes(item))
}

const getDbOptions = () => {
  getStorageOptions().then((res) => {
    if (res && Array.isArray(res)) {
      try {
        _fullDbOptions = [...res]
        dbOptions.value = res.map((item) => ({
          label: item.text,
          value: item.code,
        }));
      } catch (error) {
        console.log(error, 'lll')
      }
    }
  });
}

const handleChange = (val: any) => {
  // 切换源库分类：源库连接按分类过滤，原连接及表、字段映射都已不对应，一并清空
  formData.connect_id = ""
  resetSourceSelection()
  const sItem = _fullDbOptions.find((item) => item.code == val);
  if (!sItem) {
    dataBaseList.value = _fullDataBaseList.map((item: any) => {
      return {
        label: item.connect_name,
        value: item.connect_id,
      };
    });
    return
  }
  const range = _fullDataBaseList.filter((item: any) => item.database_type === sItem.text);
  dataBaseList.value = range.map((item: any) => {
    return {
      label: item.connect_name,
      value: item.connect_id,
    };
  });
}

// 左侧目录树当前选中的叶子节点分类ID：快速创建采集任务时随请求传给后端，
// 让自动创建的资料集挂到该子目录分类下（数据模型定义页对应类型可见）
let treeNodeTypeId = ""
// 设置左侧目录树选中的叶子节点，用于禁用的源库分类字段
const setTreeNode = (node: any) => {
  if (!node) return
  treeNodeTypeId = String(node.id || "")
  // 尝试匹配 dbOptions 中的选项
  if (dbOptions.value.length > 0) {
    const matched = dbOptions.value.find((opt: any) => opt.label === node.text || opt.value === node.id)
    if (matched) {
      formData.db_category = matched.value
      handleChange(matched.value)
    }
  }
}

// 当 dbOptions 加载完成后，再尝试设置源库分类值
watch(dbOptions, () => {
  // 此处不做额外处理，setTreeNode 在 modal 打开时由父组件调用
})

export {
  rescataLogList,
  getRescataLogNew,
  operVisible,
  fieldSel,
  fieldOptions,
  gatherModeOptions,
  resolveGatherMode,
  incrementalFieldOptions,
  tableFields,
  handleAutoFill,
  getDataBaseList,
  dataBaseList,
  handleDbChange,
  tableList,
  formData,
  handleSave,
  operEmits,
  formRef,
  allFields,
  handleSelectionChange,
  edit,
  getAllField,
  tableRef,
  deleteField,
  businessSystemList,
  getBusinessSystemList,
  dbOptions,
  getDbOptions,
  handleChange,
  formRules,
  setTreeNode,
  normalizeCron,
  cronHint,
  confirmCronExpr,
  resetForm,
  saving,
};
