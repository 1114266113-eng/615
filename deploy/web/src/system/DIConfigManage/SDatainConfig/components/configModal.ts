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
const operVisible = ref<any>();
const tableFields = ref<any[]>([]);
let _fullDbOptions = []; // 完整的数据库类型选项
const dbOptions = ref<any[]>([]);
let operEmits = ref<any>();
const edit = ref(false);
const allFields = ref([]);
const formRef = ref<any>(null);
const tableRef = ref<any>();
const formData = reactive({
  connect_id: "",
  in_db_config_name: "",
  table_name: "",
  rescatalog_id: "",
  memo: "",
  incremental: "",
  incremental_field: "",
  in_db_config_id: "",
  business_system_code: "",
  cron_expr: "",
  db_category: "",
  incremental_value: "",
  incremental_time: "",
});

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

/**
 * 规范化 cron 表达式，使其与后端调度器（Spring CronExpression，6 字段、分钟粒度）兼容：
 * 1) 去掉 Quartz 风格的第 7 位「年」——Spring 只支持「秒 分 时 日 月 周」；
 * 2) 秒位固定为 0——后端按分钟扫描并比对整分触发点，秒位非 0 会导致任务永不触发；
 * 3) Quartz 的 ? 统一转 *，让存库值即最终执行值。
 * 位数不是 6/7 时原样返回，交由后端校验报错。
 */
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
  business_system_code: [
    { required: true, message: '请选择业务系统', trigger: ['blur', 'change'] }
  ]
}

const getRescataLogNew = () => {
  selectRescataLogNew().then((res: any) => {
    rescataLogList.value = res.map((item: any) => {
      return {
        label: item.rescatalog_name,
        value: item.rescatalog_id,
        ...item
      };
    });
  });
};
const handleDbChange = (val: any) => {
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

// 异步请求序列号：防止旧的请求覆盖新的请求
let handleAutoFillSeq = 0
let getAllFieldSeq = 0

const handleAutoFill = async () => {
  if (!formData.connect_id || !formData.table_name) {
    return
  }
  const seq = ++handleAutoFillSeq
  // 支持无目标资源的场景：rescatalog_id 可以为空字符串
  const rescatalogId = formData.rescatalog_id || ""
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

  // 无目标资源时：field_mappings 为空，用 table_all_fields 作为列表数据，并初始化目的字段
  if (!formData.rescatalog_id && tableFields.value.length === 0 && res.table_all_fields?.length > 0) {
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
  // 是=增量(1) / 否=非增量(0)；未选择时按“否”处理，避免误触发增量字段必填校验
  const incrementalValue = formData.incremental === "是" ? "1" : "0";

  // 提交前规范化定时表达式（秒位固定 0、去掉年份），否则后端调度器解析失败会让任务静默不触发
  const normalizedCron = normalizeCron(formData.cron_expr);
  if (normalizedCron !== String(formData.cron_expr || "").trim()) {
    ElMessage.info("cron 已按平台调度粒度规范化：秒位固定为 0，并去除年份字段");
  }
  formData.cron_expr = normalizedCron;

  if (edit.value) {
    // 编辑模式
    let rescataLog = rescataLogList.value.find((item: any) => item.value == formData.rescatalog_id)
    const data = {
      in_db_config_id: formData.in_db_config_id,
      rescatalog_id: formData.rescatalog_id,
      in_db_config_name: formData.in_db_config_name,
      source_connect_id: formData.connect_id,
      source_table_name: formData.table_name,
      incremental: incrementalValue,
      incremental_field: formData.incremental_field,
      memo: formData.memo,
      field_mappings: tableFields.value,
      target_connect_id: rescataLog?.target_connect_id || '',
      table_code: rescataLog?.table_code || '',
      business_system_code: formData.business_system_code,
      cron_expr: formData.cron_expr,
    };
    UpdateDbConfigAndFiledMapping(data).then((res) => {
      ElMessage.success("保存成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      tableFields.value = [];
      operEmits.value("close");
    });
  } else if (!formData.rescatalog_id) {
    // 新增 - 无目标资源 -> 调用 quickGatherSave
    // 仅提交表格中“勾选”的字段；未勾选则不传 field_mappings，由后端按“空则采集源表全部字段”处理
    const selectedRows: any[] = selectedField.value.length > 0 ? selectedField.value : [];
    const fieldMappings = selectedRows.map((item: any) => ({
      source_field: item.source_field,
      target_field: item.target_field || item.source_field,
      target_field_name: item.target_field_name || item.source_field_name || '',
    }));
    const data = {
      in_db_config_name: formData.in_db_config_name,
      source_connect_id: formData.connect_id,
      source_table_name: formData.table_name,
      incremental: incrementalValue,
      incremental_field: formData.incremental_field || "",
      business_system_code: formData.business_system_code || "",
      cron_expr: formData.cron_expr || "",
      memo: formData.memo || "",
      field_mappings: fieldMappings,
    };
    quickGatherSave(data).then((res: any) => {
      ElMessage.success(res?.msg || "保存成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      tableFields.value = [];
      operEmits.value("close");
    });
  } else {
    // 新增 - 有目标资源 -> 调用 insertDbConfigAndFieldMapping
    let rescataLog = rescataLogList.value.find((item: any) => item.value == formData.rescatalog_id)
    const data = {
      rescatalog_id: formData.rescatalog_id,
      in_db_config_name: formData.in_db_config_name,
      source_connect_id: formData.connect_id,
      source_table_name: formData.table_name,
      incremental: incrementalValue,
      incremental_field: formData.incremental_field,
      memo: formData.memo,
      field_mappings: tableFields.value,
      target_connect_id: rescataLog.target_connect_id,
      table_code: rescataLog.table_code,
      business_system_code: formData.business_system_code,
    };
    insertDbConfigAndFieldMapping(data).then((res) => {
      ElMessage.success("保存成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      tableFields.value = [];
      operEmits.value("close");
    });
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

// 设置左侧目录树选中的叶子节点，用于禁用的源库分类字段
const setTreeNode = (node: any) => {
  if (!node) return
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
};
