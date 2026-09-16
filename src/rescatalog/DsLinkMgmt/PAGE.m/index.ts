import { saveDsLink, getStorageOptions, testLink } from "@/api/DIConfig/databaseManage";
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
});
let _fullDbOptions = []; // 完整的数据库类型选项
const dbOptions = ref([]); // 数据库类型选项

const paging = ref();
const addForm = reactive(Object.assign({}, defaultAddForm));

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
};
const handleAdd = () => {
  resetAddForm();
  visible.value = true;
  type.value = "add";
};
const resetAddForm = () => {
  Object.assign(addForm, defaultAddForm);
};
const handleSave = async () => {
  // const valid = await addFormRef.value.validate()
  // if (!valid) {
  //   return;
  // }
  const params = {
    dataId:'',
    data: {...addForm},
  }
  if (type.value == "add") {
    params.dataId = 'DbConnect.insertConnect';
    saveDsLink(params).then((res) => {
      if (res === 1) {
        ElMessage.success("新增成功");
        paging.value?.reload();
        visible.value = false;
      } else {
        ElMessage.error("新增失败");
      }
    });
  } else {
    params.dataId = 'DbConnect.updateConnect';
    saveDsLink(params).then((res) => {
      if (res === 1) {
        ElMessage.success("编辑成功");
        paging.value?.reload();
        visible.value = false;
      } else {
        ElMessage.error("编辑失败");
      }
    });
  }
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
  addForm.database_driver = sItem.database_driver;
  addForm.database_driver_jar = sItem.database_driver_jar;
  addForm.url_config = sItem.url_config;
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
  testVisible,
  testLoading,
  testResult,
  testForm,
  handleTestConnection,
  handleRunTest,
  handleTestRowConnection,
};
