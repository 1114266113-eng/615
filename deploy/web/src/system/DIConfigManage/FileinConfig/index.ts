import { getRescatalogType } from "@/api/rescatalog/rescatalogType";
import { ElMessageBox, ElMessage } from "element-plus";
import {
  selectRescataLog,
  selectDictCollection,
  deleteUnStructureConfig,
  runApi
} from "@/api/DIConfig/fileinConfig";
import { wrapTaskPromise } from "@/utils/download";
import { useDownloadStore } from "@/store/modules/download";
import mittBus from "@/utils/sys/mittBus";

const type_id = ref("D");
// 资源目录树数据
const treeData = ref<any[]>([
  { id: "D", text: "非结构化资源目录", children: [] },
]);

// 选中资料集
const selectRescatalog = ref<any>(null);

// 弹窗显隐
const visible = ref(false);
const modalRef = ref<any>({});
const formRef = ref<any>({});
//// 资料集分页
const paging = ref<any>({});

// 查询表单
const searchForm = reactive({
  configuration_status: "",
  in_file_config_name: "",
  created_user_name: "",
  created_date: "",
});

const configData = ref<any[]>([]);

const rescatalogList = ref<any[]>([]);
const collection = ref<any[]>([]);
const getRescataLog = async () => {
  const res: any = await selectRescataLog("D");
  if (res && res.length > 0) {
    rescatalogList.value = res.map((item: any) => ({
      label: item.rescatalog_name,
      value: item.rescatalog_record_id,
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

// 树节点点击
const handleNodeClick = ({ data }: { data: any }) => {
  paging.value?.reload(null, { rescatalog_type_id: data.id });
  type_id.value = data.id;
};

// 重置
const handleReset = () => {
  formRef.value.resetFields();
  paging.value.reload(null, {});
};

// 新增配置
const handleAdd = () => {
  visible.value = true;
  modalRef.value?.setEdit?.("add");
  modalRef.value?.setType?.(type_id.value);
  // if (selectRescatalog.value) {
  //   modalRef.value?.setData?.({ rescatalog_id: selectRescatalog.value.rescatalog_id })
  // }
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
      // 采集开启成功后，先把任务登记到下载 store 并开启轮询
      const taskId = downloadStore.addTask({
        title: `采集: ${row.in_file_config_name}`,
        type: 'collect',
        source: 'FileinConfig',
        status: 'running',
        payload: { configId }
      });
      downloadStore.enableCollectPolling(taskId, configId);
      // 展开顶部下载任务小指示器面板（小面板的 watch 会同步 setPanelOpen 启动轮询）
      mittBus.emit("openDownloadIndicator");
    }
  }).catch(() => {
    ElMessage.error('采集开启失败');
  }).finally(() => {
    loading.value = false;
  })
};

// 弹窗关闭回调
const modalClose = () => {
  paging.value.reload();
};

const query = () => {
  paging.value.reload(null, {
    ...searchForm,
    creation_date_start: searchForm.created_date?.[0],
    creation_date_end: searchForm.created_date?.[1],
  });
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
    loading

};
