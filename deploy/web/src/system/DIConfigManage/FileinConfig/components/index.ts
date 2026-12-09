import {
  insertUnStructureConfig,
  updateUnStructureConfig,
  selectDictCollection,
  runApi
} from "@/api/DIConfig/fileinConfig";
import { selectBusinessSystem } from "@/api/DIConfig/sdatainConfig";
import { getRescatalogType } from "@/api/rescatalog/rescatalogType";

const defaultForm = {
  rescatalog_id: "",
  in_file_config_name: "",
  business_system_code: "",
  inway: "",
  username: "",
  passwd: "",
  server_ip: "",
  bucket_name: "",
  source_file_path: "",
  filename_rule: "",
  is_contain_sub_directory: "",
  sub_directory_filename_rule: "",
  incremental: null,
  memo: "",
};

const taskConfigForm = reactive({ ...defaultForm });
const type_id = ref("D");
const mode = ref("add");
const in_file_config_id = ref("");
const operVisible = ref<any>();
const operEmits = ref<any>()
const formRef = ref<any>()
const businessSystemList = ref<any[]>([])

/** 当前是否 MinIO 采集方式 */
const isMinio = () => String(taskConfigForm.inway || "").toLowerCase() === "minio";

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
    return;
  }
  if (!taskConfigForm.in_file_config_name) {
    ElMessage.warning("请输入配置名称");
    return;
  }
  if (!taskConfigForm.rescatalog_id) {
    ElMessage.warning("请选择资料集");
    return;
  }
  if (isMinio()) {
    if (!taskConfigForm.server_ip) {
      ElMessage.warning("请输入 MinIO 服务地址");
      return;
    }
    if (!taskConfigForm.bucket_name) {
      ElMessage.warning("请输入 Bucket 名称");
      return;
    }
    if (!taskConfigForm.username) {
      ElMessage.warning("请输入 MinIO 用户名（Access Key）");
      return;
    }
    if (!taskConfigForm.passwd) {
      ElMessage.warning("请输入 MinIO 密码（Secret Key）");
      return;
    }
    if (!taskConfigForm.source_file_path) {
      ElMessage.warning("请选择要导入的文件");
      return;
    }
  } else {
    if (!taskConfigForm.source_file_path) {
      ElMessage.warning("请输入源文件路径");
      return;
    }
    if (!taskConfigForm.username) {
      ElMessage.warning("请输入用户名");
      return;
    }
    if (!taskConfigForm.passwd) {
      ElMessage.warning("请输入密码");
      return;
    }
  }

  try {
    await formRef.value.validate();
  } catch {
    return;
  }

  // 采集配置归类到所选资料集所属分类
  const selectedRescatalog = rescatalogList.value.find(
    (item: any) => item.value === taskConfigForm.rescatalog_id,
  );
  const rescatalogTypeId = selectedRescatalog?.typeId || type_id.value;
  // 前端生成配置ID：保存后可直接触发导入，并把导入结果展示到采集配置列表
  const configId =
    mode.value === "add"
      ? `${Date.now()}${Math.floor(Math.random() * 1000)}`
      : in_file_config_id.value;

  if (mode.value == "add") {
    await insertUnStructureConfig({
      ...taskConfigForm,
      in_file_config_id: configId,
      rescatalog_type_id: rescatalogTypeId,
    });
  } else {
    await updateUnStructureConfig({
      ...taskConfigForm,
      in_file_config_id: configId,
      rescatalog_type_id: rescatalogTypeId,
    });
  }

  // MinIO：保存后立即导入所选文件，无需再手动点「采集」
  if (isMinio()) {
    try {
      await runApi(configId);
      ElMessage.success("保存成功，文件已导入");
    } catch {
      ElMessage.warning("配置已保存，但文件导入失败，请在列表中重新采集");
    }
  } else {
    ElMessage.success(mode.value === "add" ? "新增成功" : "更新成功");
  }
  operVisible.value.value = false;
  Object.assign(taskConfigForm, defaultForm);
  operEmits.value("close");
};

const rescatalogList = ref<any[]>([]);
const collection = ref<any[]>([]);

/** 扁平化 ODS 资源目录分类树（资料集下拉展示「全部资料集」下的分类，如：非结构化数据、医疗类等） */
const flattenCategories = (nodes: any[]): any[] => {
  const result: any[] = [];
  (nodes || []).forEach((node: any) => {
    const text = node.text ?? node.data?.text ?? "";
    const id = node.id ?? node.data?.id;
    if (id && text) {
      result.push({ label: text, value: id, typeId: id });
    }
    if (node.children?.length) {
      result.push(...flattenCategories(node.children));
    }
  });
  return result;
};

/** 资料集下拉：来自 ODS 资料集管理「全部资料集」下的分类 */
const getRescataLog = async () => {
  const res: any = await getRescatalogType("", "A");
  rescatalogList.value = flattenCategories(Array.isArray(res) ? res : []);
};

const getCollection = async () => {
  const res: any = await selectDictCollection();
  const options = (res || []).map((item: any) => ({
    label: item.text,
    value: item.code,
  }));
  // 字典中缺少 MinIO 时补充，保证采集方式可选
  if (!options.some((item: any) => String(item.value).toLowerCase() === "minio")) {
    options.push({ label: "MinIO采集", value: "MinIO" });
  }
  collection.value = options;
};

const formRules = reactive({
  rescatalog_id: [
    { required: true, message: "请选择资料集", trigger: "blur" },
  ],
  in_file_config_name: [
    { required: true, message: "请输入配置名称", trigger: "blur" },
  ],
  inway: [{ required: true, message: "请选择采集方式", trigger: "blur" }],
});

const handleClose = () => {
  operVisible.value.value = false;
  Object.assign(taskConfigForm, defaultForm);
  formRef.value?.resetFields?.();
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
  getBusinessSystemList,
  isMinio,
};
