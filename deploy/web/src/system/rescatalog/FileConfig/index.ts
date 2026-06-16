
import { selectDictStorageCode ,insertFileConnect, updateFileConnect, deleteFileConnect} from "@/api/DIConfig/fileConfig";
import { UploadUserFile, ElMessageBox, ElMessage } from "element-plus";
const searchForm = reactive({
  storage_type: "",
  storage_name: "",
});
const fileList = ref<UploadUserFile[]>([]);
const type = ref("add");
const formRef = ref();
const addFormRef = ref();
const visible = ref(false);
const defaultAddForm = reactive<FileConfigCode>({
  storage_id: "",
  storage_name: "",
  storage_server_ip: "",
  storage_server_port: "",
  storage_username: "",
  storage_password: "",
  storage_type: '',
});

const paging = ref();
const addForm = reactive(Object.assign({}, defaultAddForm));

const storageOptions = ref<any[]>([]);


const formRules = reactive({
  storage_name: [
    { required: true, message: "请输入名称", trigger: "blur" },
  ],
  storage_username: [
    { required: true, message: "请输入用户名", trigger: "blur" },
  ],
  storage_server_ip: [{ required: true, message: "请输入服务器IP", trigger: "blur" }],
  storage_server_port: [{ required: true, message: "请输入端口", trigger: "blur" }],
  storage_password: [{ required: true, message: "请输入密码", trigger: "blur" }],
  storage_type: [
    { required: true, message: "请选择存储方式", trigger: "blur" },
  ]
 
});

const loadStorageOptions = () => {
  selectDictStorageCode().then((res: any) => {
    
    if (res && res.length > 0)
      storageOptions.value = res.map((item: any) => ({
        label: item.text,
        value: item.code,
      }));
      
  });
};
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
 
  if (type.value == "add") {
    insertFileConnect(addForm).then((res) => {
      if (res === 1) {
        ElMessage.success("新增成功");
        paging.value?.reload();
        visible.value = false;
      } else {
        ElMessage.error("新增失败");
      }
    });
  } else {
    updateFileConnect(addForm).then((res) => {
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
const handleDelete = (row: FileConfigCode) => {
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    deleteFileConnect(row.storage_id).then(() => {
      ElMessage.success("删除成功");
      paging.value?.reload();
    });
  });
};

const query = () => {
  paging.value?.reload(null, { ...searchForm, start: 1,dataId:'fileConnect.selectFileConnect'  });
};

const reset = () => {
  
  formRef.value.resetFields();
  paging.value?.reload(null, { ...searchForm, start: 1,dataId:'fileConnect.selectFileConnect' });
};



export {
  searchForm,
  handleEdit,
  handleDelete,
  visible,
  handleSave,
  addForm,
  handleAdd,
  paging,
  query,
  reset,
  formRef,
  storageOptions,
  addFormRef,
  loadStorageOptions,
  formRules
};
