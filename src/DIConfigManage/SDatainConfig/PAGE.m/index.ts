import { getRescatalogType } from "@/api/rescatalog/rescatalogType";
import { selectRescataLogNew ,dbconfigDelete,runApi,selectDbConfigAll,structuredGatherCheck,quickGatherPublish} from "@/api/DIConfig/sdatainConfig";
import type { treeData, RescatalogInfo ,DataExtractConfigMapping} from "./type";
import {ElMessage,ElMessageBox} from 'element-plus'
import { useDownloadStore } from "@/store/modules/download";
import mittBus from "@/utils/sys/mittBus";
const rescatalogCollasped = ref(true)
const selectRescatalog = ref<RescatalogInfo | null>(null);
const selectedTreeNode = ref<treeData | null>(null);
const treeData = ref<treeData[]>([]);
const visible = ref(false);
const paging = ref<any>({});
const defaultSearchForm = {
  rescatalog_id: "",
  in_db_config_name:"",
  rescatalog_name:"",
  created_date:"",
  created_user_name:""
}
const searchForm = reactive({...defaultSearchForm})
const currentPage = ref(1)
const pageSize = ref(7)
const configData = ref([])
const configPaging = ref<any>({});

const configTableData = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return configData.value.slice(start, end)
})

const configTableTotal = computed(() => {

  return configData.value.length
})

const handleCurrentChange = (page:number) =>{
  currentPage.value = page
}
const handleAdd = () => {
  if(!selectedTreeNode.value){
    ElMessage.warning("请先选择左侧目录树中的叶子节点")
    return
  }
  visible.value = true;
  nextTick(async () => {
    // 清空上一次编辑/新增遗留的表单与字段映射，再回填当前上下文
    modalRef.value.resetForm()
    await refreshTargetResourceList()
    if(selectRescatalog.value){
      modalRef.value.setData({rescatalog_id:selectRescatalog.value.rescatalog_id})
    }
    modalRef.value.setTreeNode(selectedTreeNode.value)
    modalRef.value.setEdit(false)
  })
};

/**
 * 刷新「目标资源」下拉：新增保存后新建的资料集只有重新拉取才会进入选项，
 * 否则编辑时下拉查不到对应项，会把 rescatalog_id 原样显示成一串 id
 */
const refreshTargetResourceList = async () => {
  try {
    await modalRef.value.refreshTargetResourceList()
  } catch (e) {
    // 刷新失败不阻断弹窗打开，沿用已有选项
  }
}
const modalRef = ref<any>({})
const formatTreeData: any = (data: any[]) => {
  if (!Array.isArray(data)) return [];
  return data.map((item) => ({
    ...item,
    id: item.data?.id ?? item.id,
    text: item.data?.text ?? item.text,
    children: item.children ? formatTreeData(item.children) : [],
  }));
};

const loadData = async () => {
  try {
    const res: any = await getRescatalogType("", "A");
    treeData.value = [
      {
        id: "A",
        text: "全部资料集",
        data: { id: "A", text: "全部资料集" },
        children: formatTreeData(res),
      },
    ];
  } catch (e) {
    console.error("加载目录树数据失败:", e);
    treeData.value = [
      {
        id: "A",
        text: "全部资料集",
        data: { id: "A", text: "全部资料集" },
        children: [],
      },
    ];
  }
};

const initDbConfig = (params?:any) =>{
 selectDbConfigAll({ ...params, rescatalog_id: selectRescatalog.value?.rescatalog_id }).then((res:any)=>{
    if(res){
      configData.value = res  
    }
  })
}

const handleTableRowClick = (row: RescatalogInfo) => {
  selectRescatalog.value = row;
  initDbConfig()
  // configPaging.value?.reload(
  //   "/sunsheen_system/service/data/QueryDataForList.json?dataId=StructuredGather.selectDbConfigAll",
  //   { rescatalog_id: row.rescatalog_id },
  // );
};
const handleNodeClick = (param: any) => {
  const data: treeData = param?.node
    ? param.data
    : (param?.data?.children !== undefined
      ? param.data
      : (param?.id ? param : (param?.data ?? param)));

  if (!data) return;

  selectRescatalog.value = null; // 切换节点置空

  // 判断是否为叶子节点（排除根节点 A，并且没有 children 或 children 为空）
  if (data.id !== "A" && (!data.children || data.children.length === 0)) {
    selectedTreeNode.value = data;
  } else {
    selectedTreeNode.value = null;
  }

  // 根节点 A 查全部（即传空字符串），分类节点按自身 id 过滤
  paging.value?.reload(null, { id: data.id === "A" ? "" : data.id });
};

const rescataLogList = ref([]);
const getRescataLogNew = () => {
  selectRescataLogNew().then((res: any) => {
    let ods = treeData.value.find((item) => item.id == "A");
    if (res) {
      let children = res.map((item: any) => {
        return {
          text: item.rescatalog_name,
          id: item.rescatalog_id,
          data:{
            text: item.rescatalog_name,
          id: item.rescatalog_id,
          }
        };
      });
      ods && (ods.children = children);
    } else {
      ods && (ods.children = []);
    }
  });
};
const modalClose = () =>{
  initDbConfig()
}

const rowDelete = (row:DataExtractConfigMapping) =>{
  ElMessageBox.confirm("确认删除吗？", "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    dbconfigDelete({ in_db_config_id: row.in_db_config_id }).then((res) => {
      ElMessage.success("删除成功");
      initDbConfig()
    });
  });
}

const rowEdit = (row:DataExtractConfigMapping) =>{
  visible.value = true;
  nextTick(async () => {
    // 先清空上一次的表单与字段映射，避免不同行之间互相残留
    modalRef.value.resetForm()
    await refreshTargetResourceList()
    modalRef.value.setData(row)
    modalRef.value.setEdit(true)
  })
}
const loading = ref(false)
const downloadStore = useDownloadStore();
const publicRow = async (row:DataExtractConfigMapping) =>{
  loading.value = true
  // 采集前先同步一次任务进度，检查该配置是否已有采集任务正在进行；
  // 若正在进行，直接打开采集任务弹窗展示当前进度，不再重复发起采集
  try {
    await downloadStore.refreshNow()
  } catch (e) {
    // 进度同步失败不阻断后续采集操作
  }
  const isCollecting = downloadStore.tasks.some((t: any) => {
    if (t.type !== "collect" || t.id !== row.in_db_config_id) return false
    if (t.status !== "pending" && t.status !== "running") return false
    // 后端残留的失败任务不视为正在采集，允许重新发起
    const file = t.processInfo?.fileInfoList?.[0]
    if (file?.statusName && file.statusName.indexOf("失败") > -1) return false
    return true
  })
  if (isCollecting) {
    mittBus.emit("openDownloadIndicator")
    ElMessage.info(`「${row.in_db_config_name}」正在进行采集，已为您打开采集任务弹窗查看进度`)
    loading.value = false
    return
  }
  // 采集前先调用检查接口：code 为 0 正常，非 0（如 1）提示 msg 内容并中止采集
  structuredGatherCheck({ in_db_config_id: row.in_db_config_id }).then((checkRes: any) => {
    if (checkRes?.code !== 0) {
      // 以、为分隔符，每行展示一个字段（单个字段内容不换行）
      const lines = (checkRes?.msg)
        .split("、")
        .map((s) => s.trim())
        .filter(Boolean)
        .join("、\n");
      ElMessage.warning(h("div", { style: "white-space: pre-line;line-height: 20px;" }, lines));
      loading.value = false
      return
    }
    runApi(row.in_db_config_id).then((res: any)=>{
      ElMessage.success(res)
      if (typeof res === 'string' && res.includes("启动成功")) {
        // 立即登记一个占位任务（id = in_file_config_id），轮询命中后由 res 回填真实进度
        downloadStore.addCollectPlaceholder(row.in_db_config_id, row.in_db_config_name);
        // 展开顶部下载任务小指示器面板（小面板的 watch 会同步 setPanelOpen 启动轮询）
        mittBus.emit("openDownloadIndicator");
      }
      loading.value = false
    }).catch(e=>{
      loading.value = false
    })
  }).catch(e=>{
    loading.value = false
  })
}

const query = () =>{
  initDbConfig({
    ...searchForm,
    created_date_start: searchForm.created_date?.[0] || "",
    created_date_end: searchForm.created_date?.[1] || "",
  })
}

const handleReset = () =>{
  Object.assign(searchForm, defaultSearchForm)
  initDbConfig(searchForm)
}

const toggleRescatalogCollasped = () =>{
  rescatalogCollasped.value = !rescatalogCollasped.value
}

// 上线（publish_state 设为 1）
const handleOnline = (row: DataExtractConfigMapping) => {
  ElMessageBox.confirm(`确认上线「${row.in_db_config_name}」吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "info",
  }).then(() => {
    loading.value = true;
    quickGatherPublish({
      in_db_config_id: row.in_db_config_id,
      publish_state: "1",
    }).then((res: any) => {
      ElMessage.success(res?.msg || "上线成功");
      initDbConfig();
    }).finally(() => {
      loading.value = false;
    });
  });
};

// 下线（publish_state 设为 0）
const handleOffline = (row: DataExtractConfigMapping) => {
  ElMessageBox.confirm(`确认下线「${row.in_db_config_name}」吗？`, "提示", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    loading.value = true;
    quickGatherPublish({
      in_db_config_id: row.in_db_config_id,
      publish_state: "0",
    }).then((res: any) => {
      ElMessage.success(res?.msg || "下线成功");
      initDbConfig();
    }).finally(() => {
      loading.value = false;
    });
  });
};

export {
  publicRow,
  treeData,
  visible,
  configPaging,
  paging,
  handleAdd,
  loadData,
  handleNodeClick,
  handleTableRowClick,
  modalClose,
  rowDelete,
  rowEdit,
  modalRef,
  query,
  handleReset,
  configTableData,
  currentPage,
  pageSize,
  handleCurrentChange,
  configTableTotal,
  initDbConfig,
  searchForm,
  loading,
  rescatalogCollasped,
  toggleRescatalogCollasped,
  handleOnline,
  handleOffline,
  selectedTreeNode
};
