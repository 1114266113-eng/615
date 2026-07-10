import { insertDbConfig, deleteDbConfig, getStorageOptions } from "@/api/DIConfig/databaseManage";
import { UploadUserFile, ElMessageBox, ElMessage } from "element-plus";
const searchForm = reactive({
  text: "",
  memo: "",
});
const fileList = ref<UploadUserFile[]>([]);
const type = ref("add");
const formRef = ref();
const addFormRef = ref()
const visible = ref(false);
const defaultAddForm = reactive<DbConfigCode>({
  code: "",
  text: "",
  memo: "",
  storage_type: "",
  database_driver_jar: "",
  database_driver: "",
  database_driver_jar_name: "",
  url_config: "",
  sequence: 0,
});

const paging = ref();
const addForm = reactive(Object.assign({}, defaultAddForm));
const formRules = {
  text: [
    { required: true, message: "请输入名称", trigger: ["blur"] },
  ],
}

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
];
let _fullDbOptions = []; // 完整的数据库类型选项
const dbOptions = ref([]); // 数据库类型选项
const handleEdit = (row: DbConfigCode) => {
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
  let valid = await addFormRef.value.validate();
  if (!valid) {
    return;
  }
  if (fileList.value.length == 0 ) {
    ElMessage.error("请上传数据库驱动包");
    return;
  }
  if (type.value == "add") {
    const params = new FormData();
    params.append("code", 'dsafeawa121356');
    params.append("text", addForm.text);
    params.append("memo", addForm.memo);
    params.append("sequence", addForm.sequence.toString());
    params.append("databaseDriver", addForm.database_driver);
    // params.append("database_driver_jar_name", addForm.database_driver_jar_name);
    params.append("url_config", addForm.url_config);
    params.append("databaseDriverJar", fileList.value[0].raw ?? "");
    insertDbConfig(params).then((res) => {
      if (res === 1) {
        ElMessage.success("新增成功");
        paging.value?.reload();
        visible.value = false;
      } else {
        ElMessage.error("新增失败");
      }
    });
  } else {
    const params = new FormData();
    params.append("code", addForm.code || "");
    params.append("text", addForm.text);
    params.append("memo", addForm.memo);
    params.append("sequence", addForm.sequence.toString());
    params.append("databaseDriver", addForm.database_driver);
    // params.append("database_driver_jar_name", addForm.database_driver_jar_name);
    params.append("url_config", addForm.url_config);
    fileList.value[0] &&
      params.append("databaseDriverJar", fileList.value[0].raw ?? "");
    insertDbConfig(params).then((res) => {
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
const handleDelete = (row: DbConfigCode) => {
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    deleteDbConfig(row.code).then(() => {
      ElMessage.success("删除成功");
      paging.value?.reload();
    });
  });
};

const query = () => {
  paging.value?.reload(null, { ...searchForm, start: 1 });
};

const reset = () => {
  formRef.value.resetFields();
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
  // addForm.storage_type = sItem.storage_type;
  addForm.database_driver = sItem.database_driver;
  // addForm.database_driver_jar = sItem.database_driver_jar;
  addForm.url_config = sItem.url_config;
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
  formRules,
  dbOptions,
  getDbOptions,
  handleChange,
};
