import { getRescatalogType } from "@/api/rescatalog/rescatalogType";
import { ElMessageBox, ElMessage } from "element-plus";
import {
  selectDictCollection,
  deleteUnStructureConfig,
  runApi,
  minioPresignedUrl,
  deleteRescatalogFile
} from "@/api/DIConfig/fileinConfig";
import { useDownloadStore } from "@/store/modules/download";
import mittBus from "@/utils/sys/mittBus";

const type_id = ref("D");
// 资源目录树数据
const treeData = ref<any[]>([
  { id: "D", text: "非结构化资源目录", children: [] },
]);

// 弹窗显隐
const visible = ref(false);
const modalRef = ref<any>({});
const formRef = ref<any>({});
//// 资料集分页
const paging = ref<any>({});

const defaultSearchForm = {
  in_file_config_name: "",
  rescatalog_name: "",
  created_date: "",
}
// 查询表单
const searchForm = reactive({...defaultSearchForm});

const rescatalogList = ref<any[]>([]);
const collection = ref<any[]>([]);

/** 扁平化 ODS 资源目录分类树（与新增弹窗「资料集」下拉保持一致） */
const flattenCategories = (nodes: any[]): any[] => {
  const result: any[] = [];
  (nodes || []).forEach((node: any) => {
    const text = node.text ?? node.data?.text ?? "";
    const id = node.id ?? node.data?.id;
    if (id && text) {
      result.push({ label: text, value: id });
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
  if (res && res.length > 0) {
    collection.value = res.map((item: any) => ({
      label: item.text,
      value: item.code,
    }));
  }
};

// 加载树数据
const loadData = async () => {
  getRescataLog();
  getCollection();
  const res: any = await getRescatalogType("", "D");
  const root = treeData.value.find((item) => item.id === "D");
  if (res) {
    root && (root.children = res);
  } else {
    root && (root.children = []);
  }
};

// 树节点点击：根节点展示全部采集配置（含 ODS 资料集新增的配置）
const handleNodeClick = ({ data }: { data: any }) => {
  if (data.id === "D") {
    type_id.value = "D";
    paging.value?.reload(null, { rescatalog_type_id: "ALL" });
    return;
  }
  paging.value?.reload(null, { rescatalog_type_id: data.id });
  type_id.value = data.id;
};

// 重置
const handleReset = () => {
  Object.assign(searchForm, defaultSearchForm);
  type_id.value = "D";
  formRef.value.resetFields();
  paging.value.reload(null, { rescatalog_type_id: "ALL" });
};

// 新增配置
const handleAdd = () => {
  visible.value = true;
  modalRef.value?.setEdit?.("add");
  modalRef.value?.setType?.(type_id.value);
};

// 批量修改
const handleBatchEdit = () => {
  ElMessage.info("批量修改配置功能");
};

// 批量删除
const handleBatchDelete = () => {
  ElMessage.warning("批量删除配置功能");
};

// 单行编辑
const rowEdit = (row: any) => {
  visible.value = true;
  modalRef.value?.setData?.(row,row.in_file_config_id);

  modalRef.value?.setEdit?.(true);
  modalRef.value?.setType?.(type_id.value);
};

// 单行删除
const rowDelete = (row: any) => {
  ElMessageBox.confirm(
    `确定要删除配置"${row.in_file_config_name}"吗？`,
    "删除确认",
    {
      confirmButtonText: "确定",
      cancelButtonText: "取消",
      type: "warning",
    },
  )
    .then(() => {
      deleteUnStructureConfig({
        in_file_config_id: row.in_file_config_id,
      }).then((res) => {
        if (res === 1) {
          ElMessage.success("删除成功");
          paging.value.reload();
        }
      });
    })
    .catch(() => {
      // 用户取消删除
    });
};
const loading = ref(false);
const downloadStore = useDownloadStore();
// 采集操作
const handleCollect = (row: any) => {
  loading.value = true;
  const configId = row.in_file_config_id ?? '';
  runApi(configId).then((res: any) => {
    if (res) {
      ElMessage.success(res || '');
      // 立即登记一个占位任务（id = in_file_config_id），轮询命中后由 res 回填真实进度
      downloadStore.addCollectPlaceholder(configId, row.in_file_config_name);
      // 展开顶部下载任务小指示器面板（小面板的 watch 会同步 setPanelOpen 启动轮询）
      mittBus.emit("openDownloadIndicator");
    }
  }).catch(() => {
    ElMessage.error('采集开启失败');
  }).finally(() => {
    loading.value = false;
  })
};

// 弹窗关闭回调：展示全部采集配置（含通过 ODS 资料集分类新增的配置）
const modalClose = () => {
  paging.value.reload(null, { rescatalog_type_id: "ALL" });
};

const query = () => {
  const {created_date, ...rest} = searchForm;
  paging.value.reload(null, {
    ...rest,
    rescatalog_type_id: type_id.value === "D" ? "ALL" : type_id.value,
    creation_date_start: created_date?.[0] || '',
    creation_date_end: created_date?.[1] || '',
  });
};

/** 导入文件大小格式化 */
const formatFileSize = (size: any) => {
  const value = Number(size);
  if (!Number.isFinite(value) || value <= 0) return "-";
  if (value >= 1073741824) return `${(value / 1073741824).toFixed(2)} GB`;
  if (value >= 1048576) return `${(value / 1048576).toFixed(2)} MB`;
  if (value >= 1024) return `${(value / 1024).toFixed(2)} KB`;
  return `${value} B`;
};

/** 查看导入文件（MinIO 文件实时生成临时访问地址） */
const handleFileView = async (row: any) => {
  let url = row.file_download_url || "";
  const isMinioFile =
    String(row.inway || "").toLowerCase() === "minio" ||
    /X-Amz-Algorithm/i.test(String(url)) ||
    (!!row.file_path && !String(row.file_path).startsWith("/group"));
  if (isMinioFile && row.in_file_config_id && row.file_path) {
    const res: any = await minioPresignedUrl({
      in_file_config_id: row.in_file_config_id,
      file_path: row.file_path,
    }).catch(() => null);
    if (res?.url) url = res.url;
  }
  if (!url) {
    ElMessage.warning("该文件没有可用的访问地址");
    return;
  }
  window.open(url, "_blank");
};

/** 删除已导入的文件记录 */
const handleFileDelete = (row: any) => {
  if (!row.file_id) {
    ElMessage.warning("该采集配置暂无导入文件");
    return;
  }
  ElMessageBox.confirm(
    `确定删除导入文件"${row.origin_file_name || row.file_path}"吗？删除后不可恢复。`,
    "删除确认",
    { confirmButtonText: "确定", cancelButtonText: "取消", type: "warning" },
  )
    .then(async () => {
      await deleteRescatalogFile(row.file_id);
      ElMessage.success("删除成功");
      paging.value.reload();
    })
    .catch(() => {});
};

export {
  treeData,
  visible,
  searchForm,
  handleAdd,
  loadData,
  handleNodeClick,
  paging,
  query,
  modalRef,
  modalClose,
  rowDelete,
  rowEdit,
  handleCollect,
  handleBatchEdit,
  handleBatchDelete,
  handleReset,
  rescatalogList,
  collection,
  formRef,
  loading,
  formatFileSize,
  handleFileView,
  handleFileDelete
};
