import { saveDsLink, getStorageOptions  } from "@/api/DIConfig/databaseManage";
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
};
