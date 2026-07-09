import {
  selectRescataLog,
  insertUnStructureConfig,
  updateUnStructureConfig,
  selectDictCollection
} from "@/api/DIConfig/fileinConfig";
import { selectBusinessSystem,} from "@/api/DIConfig/sdatainConfig";
const taskConfigForm = reactive({
  rescatalog_id: "",
  in_file_config_name: "",
  business_system_code: "",
  inway: "",
  username: "",
  passwd: "",
  source_file_path: "",
  filename_rule: "",
  is_contain_sub_directory: "",
  sub_directory_filename_rule: "",
  incremental: null,
  memo: "",
});
const type_id = ref("D");
const mode = ref("add");
const in_file_config_id = ref("");
const operVisible = ref<any>();
const operEmits= ref<any>()
const formRef = ref<any>()
const businessSystemList = ref<any[]>([])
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
const handleSave = async () => {
  if (!taskConfigForm.inway) {
    ElMessage.warning("请选择采集方式");
  }
  if (!taskConfigForm.rescatalog_id) {
    ElMessage.warning("请选择资料集");
  }

  await formRef.value.validate()
  if (mode.value == "add") {
    let res: any = await insertUnStructureConfig({
      ...taskConfigForm,
      rescatalog_type_id: type_id.value,
    });
    
    // if (res === 0) {
      ElMessage.success("新增成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      operEmits.value("close");
    // } else {
    //   ElMessage.error("新增失败");
    // }
  } else {
    let res: any =await updateUnStructureConfig({
      ...taskConfigForm,
      rescatalog_type_id: type_id.value,
      in_file_config_id: in_file_config_id.value,
    });
    // if (res === 0) {
      ElMessage.success("更新成功");
      operVisible.value.value = false;
      formRef.value.resetFields();
      operEmits.value("close");
    // } else {
    //   ElMessage.error("更新失败");
    // }
  }
};

const rescatalogList = ref<any[]>([]);
const collection = ref<any[]>([]);
const getRescataLog = async () => {
  const res: any = await selectRescataLog("D");
  if (res && res.length > 0) {
    rescatalogList.value = res.map((item: any) => ({
      label: item.origin_file_name,
      value: item.rescatalog_id,
    }));
  }
};

const getCollection = async () => {
  const res: any = await selectDictCollection();
  if (res && res.length > 0) {
    collection.value = res.map((item: any) => ({
      label: item.text,
      value: item.code,
    }));
  }
};

const formRules = reactive({
  rescatalog_id: [
    { required: true, message: "请选择资源目录", trigger: "blur" },
  ],
  in_file_config_name: [
    { required: true, message: "请输入配置名称", trigger: "blur" },
  ],
  inway: [{ required: true, message: "请选择采集方式", trigger: "blur" }],
  username: [{ required: true, message: "请输入用户名", trigger: "blur" }],
  passwd: [{ required: true, message: "请输入密码", trigger: "blur" }],
  source_file_path: [
    { required: true, message: "请输入采集路径", trigger: "blur" },
  ],
 
  is_contain_sub_directory: [
    { required: true, message: "请选择是否包含子目录", trigger: "blur" },
  ],

});

const handleClose = () => {
  operVisible.value.value = false;
  formRef.value.resetFields();
};

export {
  taskConfigForm,
  handleSave,
  handleClose,
  formRules,
  getRescataLog,
  rescatalogList,
  mode,
  in_file_config_id,
  operVisible,
  formRef,
  operEmits,
  getCollection,
  collection,
  type_id,
  businessSystemList,
  getBusinessSystemList
};
