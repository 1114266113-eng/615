import { saveDsLink } from "@/api/DIConfig/databaseManage";
import { UploadUserFile, ElMessageBox, ElMessage } from "element-plus";
const searchForm = reactive({
  business_system_name: "",
});
const type = ref("add");
const formRef = ref(null);
const addFormRef = ref()
const visible = ref(false);
const defaultAddForm = reactive<rowData>({
  business_system_name: "",
  business_system_code: "",
});

const paging = ref();
const addForm = reactive(Object.assign({}, defaultAddForm));
const formRules = {
  business_system_name: [{ required: true, message: "请输入业务系统名称", trigger: "blur" }],
}

const handleEdit = (row: rowData) => {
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
  const valid = await addFormRef.value.validate()
  if (!valid) {
    return;
  }
  const params = {
    dataId: type.value == "add" ? "businessSystem.insertBusinessSystem" : "businessSystem.updateBusinessSystem",
    data: { ...addForm },
  }
  const msgType = type.value == "add" ? "新增" : "编辑";
  saveDsLink(params).then((res) => {
    if (res === 1) {
      ElMessage.success(msgType + `成功`);
      paging.value?.reload();
      visible.value = false;
    } else {
      ElMessage.error(msgType + `失败`);
    }
  });
};
const handleDelete = (row: rowData) => {
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    if (!row.business_system_code) {
      ElMessage.error("删除失败");
      return;
    }
    saveDsLink({
      dataId: "businessSystem.deleteBusinessSystem",
      data: {
        business_system_code: row.business_system_code,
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
  searchForm.business_system_name = "";
  formRef.value?.resetFields?.();
  paging.value?.reload(null, { ...searchForm, start: 1 });
};


export {
  type,
  paging,
  formRef,
  visible,
  addForm,
  formRules,
  addFormRef,
  searchForm,
  query,
  reset,
  handleAdd,
  handleEdit,
  handleSave,
  handleDelete,
};
