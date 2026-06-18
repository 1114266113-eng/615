import { getRescatalogType } from "@/api/rescatalog/rescatalogType";
import { ElMessageBox, ElMessage } from "element-plus";
import type { LoadFunction } from "element-plus";
import {
  selectRescataLog,
  getTableMessageByRescatalogId,
} from "@/api/DIConfig/dataPreviewApi";
import { SearchFormType, FormItemData, ColumnItem } from "./types";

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
  } else {
    gridData.value = [];
    formItemArray.value = [];
    gridColArray.value = [];
    selectRows.value = [];
    selectedRescatalog.value = null;
  }
};

// 重置
const handleReset = () => {
  formRef.value.resetFields();
  paging.value.reload(null, {});
};

const formItemArray = ref<FormItemData[]>([]);
const gridColArray = ref<ColumnItem[]>([]);
const gridData = ref<any[]>([]);

const query = () => {
  currentPage.value = 1;
  loadTableData();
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
  debugger
  if(selectRows.value.length>0){
    gridRef.value.tableRef.toggleSelection(selectRows.value);
  }else{
    gridRef.value.tableRef.clearSelection()
  }
  
};
const loadNode: LoadFunction = async (node, resolve) => {
  if (node.level === 0) {
    const res: any = await getRescatalogType("", "");
    resolve(res);
    return;
  }
  let id = node.data.id;
  if (!id) {
    resolve([]);
    return;
  }
  const res: any = await getRescatalogType("", id);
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

const clearFormItem = () => {
  formItemArray.value = [];
};
const handleCurrentChange = (val: any) => {
  currentPage.value = val;
  loadTableData();
};
const loadTableData = async () => {
  const res: any = await getTableMessageByRescatalogId({
    rescatalog_id: selectedRescatalog.value,
    start: currentPage.value,
    ...searchForm,
    pageNum: currentPage.value,
    pageSize: pageSize.value,
  });
  if (res && res.columns) {
    gridColArray.value = res.columns.map((item: any) => ({
      prop: item.columnName,
      label: item.remarks || item.columnName,
    }));
  }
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
};
