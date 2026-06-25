import { getRescatalogTypeNo } from "@/api/rescatalog/rescatalogType";
import { ElMessageBox, ElMessage } from "element-plus";
import type { LoadFunction } from "element-plus";
import {
  selectRescataLog,
  getTableMessageByRescatalogId,
  getTableMessageUByRescatalogId,
  getEsData,
} from "@/api/DIConfig/dataPreviewApi";
import { SearchFormType, FormItemData, ColumnItem } from "./types";
import { nextTick } from "vue";

const treeData = ref<any[]>([]);

const visible = ref(false);
const formRef = ref<any>({});
//// 资料集分页
const paging = ref<any>({});
const mateGridRef = ref<any>({});
const gridRef = ref<any>({});
const selectRows = ref<any[]>([]);
// 查询表单
const searchForm = reactive<SearchFormType>({});
const selectedRescatalog = ref<string | null>(null);
const selectedRescatalogName = ref<string | null>(null);
const root_id = ref("");
const target_connect_id = ref("");
//表格分页相关
const currentPage = ref(1);
const total = ref(0);
const pageSize = ref(10);
// 树节点点击
const handleNodeClick = ({ data }: { data: any }) => {
  if (data.rescatalog_record_id) {
    if (data.rescatalog_record_id !== selectedRescatalog.value) {
      gridData.value = [];
      formItemArray.value = [];
      gridColArray.value = [];
      selectRows.value = [];
    }
    selectedRescatalog.value = data.rescatalog_record_id;
    selectedRescatalogName.value = data.rescatalog_name;
    target_connect_id.value = data.target_connect_id;
    root_id.value = data.root_id;
    if (data.rescatalog_name !== "neo4j中医数据") {
      query();
    }
  } else {
    gridData.value = [];
    formItemArray.value = [];
    gridColArray.value = [];
    selectRows.value = [];
    selectedRescatalog.value = null;
    target_connect_id.value = '';
    root_id.value = "";
  }
};

// 重置
const handleReset = () => {
  formRef.value.resetFields();
  paging?.value?.reload?.(null, {});
};

const formItemArray = ref<FormItemData[]>([]);
const gridColArray = ref<ColumnItem[]>([]);
const gridData = ref<any[]>([]);

const query = () => {
  currentPage.value = 1;
  if (root_id.value !== "D") {
    loadTableData();
  } else {
    loadTableData2();
  }
};

// 加载树数据

const open = () => {
  if (!selectedRescatalog.value) {
    ElMessage.error("请选择资料集");
    return;
  }
  visible.value = true;
};

const dialogOpen = () => {
  mateGridRef.value.reload("/sunsheen_system/service/data/GridData.json", {
    dataId: "Rescatalog.selectMetaDataByRescatalogId",
    start: 1,
    rescatalog_id: selectedRescatalog.value,
  });

  if (selectRows.value.length > 0) {
    gridRef.value.tableRef.toggleSelection(selectRows.value);
  } else {
    gridRef.value.tableRef.clearSelection();
  }
};
const loadNode: LoadFunction = async (node, resolve) => {
  if (node.level === 0) {
    const res: any = await getRescatalogTypeNo("", "");
    resolve(res);
    return;
  }
  let id = node.data.id;
  if (!id) {
    resolve([]);
    return;
  }
  const res: any = await getRescatalogTypeNo("", id);
  let resLog: any[] = [];
  if (
    id !== "A" &&
    id !== "B" &&
    id !== "C" &&
    id !== "D" &&
    !node.data.rescatalog_record_id
  ) {
    let rescata: any = await selectRescataLog(id);
    resLog = rescata.map((item: any) => ({
      ...item,
      id: item.rescatalog_record_id,
      isLeaf: true,
      root_id: node.data?.data?.root_id || "",
      text: item.rescatalog_name,
    }));
  }
  resolve([...res, ...resLog]);
};

const handleSelectionChange = (val: any, val2: any) => {
  selectRows.value = val;
};

const numType = [
  "tinyint",
  "smallint",
  "int",
  "bigint",
  "float",
  "double",
  "decimal",
];
const dateType = ["timestamp", "date", "time", "datetime"];
const getItemType = (dataType: any) => {
  if (numType.includes(dataType)) {
    return "number";
  }
  if (dateType.includes(dataType)) {
    return dataType;
  }
  return "text";
};
const handleSave = () => {
  formItemArray.value = selectRows.value.map((item: any) => ({
    type: getItemType(item.data_type),
    prop: item.metadata_code,
    label: item.metadata_name,
  }));
  visible.value = false;
};

const removeItem = (prop: string) => {
  formItemArray.value = formItemArray.value.filter(
    (item: any) => item.prop !== prop,
  );
};

const clearFormItem = async() => {
  handleReset();
  await nextTick();
  formItemArray.value = [];
};

const isEsData =  () => {
  return selectedRescatalog.value === '2069594759185145856';
}
const handleCurrentChange = (val: any) => {
  currentPage.value = val;
  loadTableData();
};
const loadTableData = async () => {
  let targetApi = getTableMessageByRescatalogId;
  const params = {
    rescatalog_id: selectedRescatalog.value,
    start: currentPage.value,
    ...searchForm,
    pageNum: currentPage.value,
    pageSize: pageSize.value,
  }
  if (isEsData()) { // es中医书籍
    targetApi = getEsData;
    Object.assign(params,{connectId: target_connect_id.value})
  }
  const res: any = await targetApi(params);
  if (res && res.columns) {
    let colunmns = res.columns;
    if (isEsData()) {
      colunmns = colunmns.map((item: any) => ({
        ...item,
        columnName: item.fieldName || '',
        remarks: item.comment || item.fieldName || ''
      }))
    }
    gridColArray.value = colunmns.map((item: any) => ({
      prop: item.columnName,
      label: item.remarks || item.columnName,
    }));
  }
  if (res && res.data) {
    gridData.value = res.data;
  }

  total.value = res.totalCount || 0;
};

const loadTableData2 = async () => {
  gridColArray.value = [
    {
      prop: "file_id",
      label: "文件 id",
    },
    {
      prop: "in_file_config_id",
      label: "配置表 id",
    },
    {
      prop: "rescatalog_id",
      label: "资料集 ID",
    },
    {
      prop: "origin_file_name",
      label: "文本原名称",
    },
    {
      prop: "origin_file_path",
      label: "文本原路径",
    },
    {
      prop: "file_name",
      label: "文件名",
    },
    {
      prop: "file_path",
      label: "文件路径",
    },
    {
      prop: "file_modifyTime",
      label: "文件时间",
    },
    {
      prop: "file_download_url",
      label: "下载地址",
    },
    {
      prop: "file_size",
      label: "文件大小",
    },
    {
      prop: "file_type",
      label: "文件类型（扩展名）",
    },
    {
      prop: "memo",
      label: "文件描述",
    },
    
    {
      prop: "created_user_name",
      label: "创建人姓名",
    },
    {
      prop: "creation_date",
      label: "创建日期",
    },
    {
      prop: "last_updated_user_name",
      label: "修改人姓名",
    },
    {
      prop: "last_updated_date",
      label: "修改时间",
    },
    {
      prop: "last_updated_ip",
      label: "数据最后更新 IP 地址",
    },
    {
      prop: "storage_id",
      label: "存储方式 id",
    },
  ];
  const res: any = await getTableMessageUByRescatalogId({
    dataId: "RescatalogFile.selectList",
    rescatalog_id: selectedRescatalog.value,
    ...searchForm,
    start: currentPage.value,
    limit: pageSize.value,
  });
  
  if (res && res.data) {
    gridData.value = res.data;
  }

  total.value = res.totalCount || 0;
};
export {
  treeData,
  searchForm,
  handleNodeClick,
  paging,
  query,
  handleReset,
  formItemArray,
  visible,
  mateGridRef,
  open,
  dialogOpen,
  loadNode,
  handleSelectionChange,
  handleSave,
  removeItem,
  clearFormItem,
  formRef,
  currentPage,
  total,
  pageSize,
  handleCurrentChange,
  gridColArray,
  gridData,
  gridRef,
  root_id,
  target_connect_id,
  selectedRescatalogName,
};
