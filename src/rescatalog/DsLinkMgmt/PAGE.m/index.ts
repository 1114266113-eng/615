import { saveDsLink, getStorageOptions, testLink, getSchemaList, getConnectUsers, saveDbConnect } from "@/api/DIConfig/databaseManage";
import { UploadUserFile, ElMessageBox, ElMessage } from "element-plus";
const searchForm = reactive({
  connect_name: "",
  storage_type: "",
});
const fileList = ref<UploadUserFile[]>([]);
const type = ref("add");
const formRef = ref(null);
const addFormRef = ref()
const visible = ref(false);
const defaultAddForm = reactive<DsLink>({
  database_type:"",
  connect_name:"",
  db_server_port:"",
  db_username:"",
  db_password:"",
  database_driver:"",
  db_server_ip:"",
  db_classify:"",
  db_schema:"", 
  database_driver_jar:"",
  url_config:"",
  storage_type:"",
  db_public: "",
});
let _fullDbOptions = []; // 完整的数据库类型选项
const dbOptions = ref([]); // 数据库类型选项

const paging = ref();
const addForm = reactive(Object.assign({}, defaultAddForm));

// ===== 权限绑定人员 =====
// 当前连接已选人员（由「权限绑定人员」弹窗维护，保存时取 user_id 写入权限关联表）
const selectedUsers = ref<any[]>([]);
// 人员绑定弹窗显示状态
const bindVisible = ref(false);

/** 后端返回的列名大小写不统一（达梦可能返回大写），统一转小写 */
const normalizeRow = (row: any) => {
  const obj: any = {};
  for (const key in row) {
    obj[String(key).toLowerCase()] = row[key];
  }
  return obj;
};

/** 打开人员绑定弹窗 */
const openBindDialog = () => {
  bindVisible.value = true;
};

/** 人员绑定弹窗确定：回写已选人员 */
const handleBindConfirm = (users: any[]) => {
  selectedUsers.value = users;
};

/** 移除某个已绑定人员 */
const removeBindUser = (userId: string) => {
  selectedUsers.value = selectedUsers.value.filter(
    (item) => String(item.user_id) !== String(userId)
  );
};

/** 回显该连接已绑定的人员 */
const loadConnectUsers = (connectId?: string) => {
  selectedUsers.value = [];
  if (!connectId) return;
  getConnectUsers(connectId).then((res: any) => {
    const arr = Array.isArray(res) ? res : (res?.data || []);
    selectedUsers.value = (arr as any[])
      .map(normalizeRow)
      .filter((item) => item.user_id);
  }).catch(() => {
    selectedUsers.value = [];
  });
};

// ===== 模式名(schema)：仅 PG / 人大金仓 需要 =====
// PG 系里 db_schema 存的是「库名」(URL 用它拼 jdbc:...://ip:port/库名)，模式名单独存 db_public；
// 表清单/字段清单按 db_public → public → db_schema 依次尝试，所以这里留空也能跑（默认 public）。
const DEFAULT_SCHEMA_OPTIONS = [{ label: "public", value: "public" }];
const schemaOptions = ref<any[]>([...DEFAULT_SCHEMA_OPTIONS]);

/** 取所选数据库类型的英文关键字：下拉 value 是字典 code，编辑态回显的是库里的 text，两种都要认 */
const resolveTypeToken = (val: any) => {
  const text = String(val ?? "").trim();
  if (!text) return "";
  const matched = _fullDbOptions.find((item: any) => item.code == text || item.text == text);
  return String(matched?.text || text).toLowerCase();
};

/** 是否 PG 系（PostgreSQL / 人大金仓）：金仓兼容 pg_catalog，两者都需要选模式名 */
const isPgLike = computed(() => {
  const token = resolveTypeToken(addForm.database_type);
  return token.includes("postgres") || token.includes("pgsql")
    || token.includes("kingbase") || token.includes("金仓");
});

/** 拉取该连接可用的模式列表；新增态还没有 connect_id，保持默认候选（可手工输入） */
const loadSchemaOptions = (connectId?: string) => {
  schemaOptions.value = [...DEFAULT_SCHEMA_OPTIONS];
  if (!isPgLike.value || !connectId) return;
  getSchemaList(connectId).then((res: any) => {
    const options = (Array.isArray(res) ? res : [])
      .map((item: any) => String(item?.schema_name ?? "").trim())
      .filter(Boolean)
      .map((name: string) => ({ label: name, value: name }));
    if (options.length > 0) {
      schemaOptions.value = options;
    }
  }).catch(() => {
    // 连接不可用时保持默认候选，不阻塞表单填写
  });
};

const driverOptions = [
  {
    label: "com.mysql.jdbc.Driver",
    value: "com.mysql.jdbc.Driver",
  },
  {
    label: "com.mysql.cj.jdbc.Driver",
    value: "com.mysql.cj.jdbc.Driver",
  },
  {
    label: "org.postgresql.Driver",
    value: "org.postgresql.Driver",
  },
  {
    label: "oracle.jdbc.driver.OracleDriver",
    value: "oracle.jdbc.driver.OracleDriver",
  },
  // 达梦 DM8
  {
    label: "dm.jdbc.driver.DmDriver",
    value: "dm.jdbc.driver.DmDriver",
  },
  // 人大金仓 KingbaseES（V8）
  {
    label: "com.kingbase8.Driver",
    value: "com.kingbase8.Driver",
  },
];

const urlOptions = [
  {
    label: "jdbc:mysql://",
    value: "jdbc:mysql://",
  },
  {
    label: "jdbc:postgresql://",
    value: "jdbc:postgresql://",
  },
  {
    label: "jdbc:oracle:thin:@",
    value: "jdbc:oracle:thin:@",
  },
  // 达梦 DM8
  {
    label: "jdbc:dm://",
    value: "jdbc:dm://",
  },
  // 人大金仓 KingbaseES（V8）
  {
    label: "jdbc:kingbase8://",
    value: "jdbc:kingbase8://",
  },
];
const handleEdit = (row: DsLink) => {
  console.log("编辑", row);
  Object.assign(addForm, row);
  visible.value = true;
  type.value = "edit";
  // 编辑态已有 connect_id，可拉取真实模式候选；不覆盖库里已存的 db_public
  loadSchemaOptions(row.connect_id);
  // 回显该连接已绑定的可查看人员
  loadConnectUsers(row.connect_id);
};
const handleAdd = () => {
  resetAddForm();
  visible.value = true;
  type.value = "add";
};
const resetAddForm = () => {
  Object.assign(addForm, defaultAddForm);
  selectedUsers.value = [];
};
const handleSave = async () => {
  // const valid = await addFormRef.value.validate()
  // if (!valid) {
  //   return;
  // }
  // 连接主表 + 可查看人员权限一次性提交（后端一个事务，新增时后端生成 connect_id）
  const payload = {
    mode: type.value,
    connect_id: type.value === "edit" ? (addForm as any).connect_id : "",
    main: { ...addForm },
    user_ids: selectedUsers.value.map((item) => String(item.user_id)).filter(Boolean),
  };
  saveDbConnect(payload).then((res: any) => {
    const connectId = res?.connect_id || res?.data?.connect_id;
    if (connectId) {
      ElMessage.success(type.value === "add" ? "新增成功" : "编辑成功");
      paging.value?.reload();
      visible.value = false;
    } else {
      ElMessage.error(type.value === "add" ? "新增失败" : "编辑失败");
    }
  }).catch((err: any) => {
    ElMessage.error("保存失败：" + (err?.message || "未知错误"));
  });
};
const handleDelete = (row: DsLink) => {
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    if (!row.connect_id) {
      ElMessage.error("删除失败");
      return;
    }
    // 先清理该连接的权限人员绑定，再删除连接
    saveDsLink({
      dataId: 'DbConnect.deleteConnectUser',
      data: {
        connect_id: row.connect_id,
      },
    }).finally(() => {
      saveDsLink({
        dataId:'DbConnect.delectConnect',
        data: {
          connect_id: row.connect_id,
        },
      }).then(() => {
        ElMessage.success("删除成功");
        paging.value?.reload();
      });
    });
  });
};

const query = () => {
  paging.value?.reload(null, { ...searchForm, start: 1 });
};

const reset = () => {
  // HFormPanel.resetFields() 不会反向写入 searchForm，需先显式重置响应式对象
  searchForm.connect_name = "";
  searchForm.storage_type = "";
  formRef.value?.resetFields?.();
  paging.value?.reload(null, { ...searchForm, start: 1 });
};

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
  if (!sItem) return
  addForm.storage_type = sItem.storage_type;
  addForm.db_classify = sItem.text;
  addForm.database_driver = sItem.database_driver;
  addForm.database_driver_jar = sItem.database_driver_jar;
  addForm.url_config = sItem.url_config;
  // 类型切换后原模式名失效：清空并回到默认候选（新增态无 connect_id，保存后编辑可拉取真实候选）
  addForm.db_public = "";
  schemaOptions.value = [...DEFAULT_SCHEMA_OPTIONS];
}

// ===== 测试连接 =====
// 弹窗显示状态
const testVisible = ref(false)
// 测试加载状态
const testLoading = ref(false)
// 测试响应结果
const testResult = ref<any>(null)
// 测试入参（自动从 addForm 填充）
const testForm = reactive({
  id: '',
  name: '',
  storageType: '',
  host: '',
  port: '',
  username: '',
  password: '',
  database: '',
  driverClassName: '',
  urlPrefix: ''
})

/**
 * 打开测试连接弹窗（工具栏按钮使用 addForm 填充）
 * - 校验 addForm 必填项（连接名称 / IP / 端口 / 用户名）
 * - 从 addForm 映射到接口入参格式
 */
const handleTestConnection = () => {
  if (!addForm.connect_name) {
    ElMessage.warning('请先填写连接名称')
    return
  }
  if (!addForm.db_server_ip) {
    ElMessage.warning('请先填写服务器IP')
    return
  }
  if (!addForm.db_server_port) {
    ElMessage.warning('请先填写端口')
    return
  }
  if (!addForm.db_username) {
    ElMessage.warning('请先填写用户名')
    return
  }

  // addForm -> testForm 映射
  testForm.id = (addForm as any).code || ''
  testForm.name = addForm.connect_name
  testForm.storageType = addForm.storage_type
  testForm.host = addForm.db_server_ip
  testForm.port = String(addForm.db_server_port ?? '')
  testForm.username = addForm.db_username
  testForm.password = addForm.db_password
  testForm.database = (addForm as any).db_schema || (addForm as any).database_name || ''
  testForm.driverClassName = addForm.database_driver
  testForm.urlPrefix = addForm.url_config

  testResult.value = null
  testVisible.value = true
}

/**
 * 执行测试连接请求
 * - 入参：{ data: [testForm] }
 * - 接口：/sunsheen_system/service/json/TestDbConfig.json
 * - 防抖：1s 内的重复点击直接忽略（防止双击 / 键盘连按重复提交）
 */
const TEST_DEBOUNCE_DELAY = 1000
let lastTestTimestamp = 0

const handleRunTest = async () => {
  // 加载中：忽略
  if (testLoading.value) return
  // 防抖：1s 内重复点击直接忽略
  if (Date.now() - lastTestTimestamp < TEST_DEBOUNCE_DELAY) return
  lastTestTimestamp = Date.now()

  testLoading.value = true
  testResult.value = null
  try {
    const res: any = await testLink({data: [testForm]})
    console.log('测试连接响应:', res)
    testResult.value = res
    if (res?.code === 0 && res?.results?.[0]?.success) {
      ElMessage.success(res.results[0].message ?? '')
    } else {
      ElMessage.error(res.results[0].message ?? '')
    }
  } catch (err: any) {
    testResult.value = { error: err?.message || '未知错误' }
    ElMessage.error('连接测试失败：' + (err?.message || '未知错误'))
  } finally {
    testLoading.value = false
  }
}

/**
 * 从表格行数据打开测试连接弹窗
 * - 优先用行内的 db_server_ip / port / username 校验，缺一不可
 * - 行内字段映射到 testForm，缺失字段置空由用户在弹窗内补齐
 */
const handleTestRowConnection = (row: any) => {
  if (!row) return
  if (!row.db_server_ip || !row.db_server_port || !row.db_username) {
    ElMessage.warning('该连接缺少必要信息（IP/端口/用户名），无法测试')
    return
  }

  // 行数据 -> testForm 映射
  testForm.id = row.code || row.connect_id || ''
  testForm.name = row.connect_name || ''
  testForm.storageType = row.storage_type || ''
  testForm.host = row.db_server_ip
  testForm.port = String(row.db_server_port ?? '')
  testForm.username = row.db_username
  testForm.password = row.db_password || ''
  testForm.database = row.db_schema || row.database_name || ''
  testForm.driverClassName = row.database_driver || ''
  testForm.urlPrefix = row.url_config || ''

  testResult.value = null
  testVisible.value = true
}

export {
  searchForm,
  handleEdit,
  handleDelete,
  handleSave,
  addForm,
  visible,
  handleAdd,
  fileList,
  paging,
  query,
  reset,
  formRef,
  driverOptions,
  urlOptions,
  addFormRef,
  dbOptions,
  getDbOptions,
  handleChange,
  schemaOptions,
  isPgLike,
  testVisible,
  testLoading,
  testResult,
  testForm,
  handleTestConnection,
  handleRunTest,
  handleTestRowConnection,
  selectedUsers,
  bindVisible,
  openBindDialog,
  handleBindConfirm,
  removeBindUser,
};
