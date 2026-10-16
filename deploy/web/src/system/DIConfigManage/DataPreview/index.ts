import { getRescatalogTypeNo } from "@/api/rescatalog/rescatalogType";
import { ElMessageBox, ElMessage } from "element-plus";
import type { LoadFunction } from "element-plus";
import {
  selectRescataLog,
  GeneralDataBrowsing,
  getTableMessageUByRescatalogId,
  getEsData,
  selectDwTableData,
} from "@/api/DIConfig/dataPreviewApi";
import { selectDwTables } from "@/api/rescatalog/apiInterface";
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
const showGraph = ref(false);
const labelList = ref<any[]>([]);
const root_id = ref("");
const target_connect_id = ref("");
// ===== DW 数据浏览：DW 的数据在系统内置 DW 库(hkbdstdw)里，直接对应物理表，不走资料集注册表 =====
const dwTable = ref("");
//表格分页相关
const currentPage = ref(1);
const total = ref(0);
const pageSize = ref(10);
// 树节点点击
const handleNodeClick = ({ data }: { data: any }) => {
  // DW 侧：DW 资源目录(B)下直接平铺 DW 库物理表，点表即按表名去内置 DW 库取数；
  // DW 目录下的资料集同样没有可用的目标库连接，也按 table_code 走 DW 库取数
  const dwTableName = data.dw_table || (data.dw_branch && data.table_code ? data.table_code : "");
  if (dwTableName) {
    if (dwTableName !== dwTable.value) {
      gridData.value = [];
      formItemArray.value = [];
      gridColArray.value = [];
      selectRows.value = [];
    }
    dwTable.value = dwTableName;
    selectedRescatalog.value = data.dw_table ? null : data.rescatalog_record_id || null;
    target_connect_id.value = "";
    root_id.value = "B";
    query();
    return;
  }
  dwTable.value = "";
  if (data.rescatalog_record_id) {
    if (data.rescatalog_record_id !== selectedRescatalog.value) {
      gridData.value = [];
      formItemArray.value = [];
      gridColArray.value = [];
      selectRows.value = [];
    }
    selectedRescatalog.value = data.rescatalog_record_id;
    target_connect_id.value = data.target_connect_id;
    root_id.value = data.root_id;
    query();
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

const query = async() => {
  showGraph.value = false;
  await nextTick();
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
  // 资源目录根：A=ODS资源目录，B=DW资源目录（Rescatalog.selectRescatalog 的 belongto 分支口径）。
  // 不能用 root_id 判断 DW——历史数据里存在 belongto 挂在 B 下、root_id 却写成 A 的目录，
  // 所以沿树逐层把「处于 DW 分支」的标记传下去
  const isDwBranch = id === "B" || node.data.dw_branch === true;

  // DW 资源目录(B)：DW 的数据在系统内置 DW 库(hkbdstdw)里，直接平铺 DW 库物理表（表名+表注释），
  // 不再展开目录层级、也不依赖资料集注册表
  if (id === "B") {
    const dwRes: any = await selectDwTables();
    const tables = Array.isArray(dwRes) ? dwRes : dwRes?.data || [];
    resolve(tables.map((item: any) => {
      const table = item.table_name || "";
      const comment = item.table_comment || "";
      return {
        id: `dw:${table}`,
        isLeaf: true,
        dw_table: table,
        dw_branch: true,
        text: comment ? `${comment}（${table}）` : table,
      };
    }));
    return;
  }
  const res: any = await getRescatalogTypeNo("", id);
  // 目录节点：把 DW 分支标记透传给子节点，子节点才知道自己该去 DW 库取数
  if (isDwBranch) {
    res.forEach((item: any) => {
      item.dw_branch = true;
    });
  }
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
      // DW 目录下的资料集：点开时直接去 DW 库按 table_code 取数
      dw_branch: isDwBranch,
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

/**
 * 触发文件下载：使用 file_download_url
 * - 兼容字符串两端可能存在的反引号/空白
 * - 下载地址是 FastDFS 直链，默认下载名为存储物理文件名（如 rBLCBxxx.docx）。
 *   通过追加 filename=原文名称 参数让 FastDFS 以原文件名返回（fastdfs-nginx-module 支持）。
 * - 同时保留 <a download="原文名称"> 作为同源场景下的兜底。
 */
const handleDownload = (row: any) => {
  let url = row?.file_download_url
  if (url === undefined || url === null || url === '') {
    ElMessage.warning('该文件没有可用的下载地址')
    return
  }
  // 清理 URL：去除反引号、首尾空白
  url = String(url).trim().replace(/`/g, '')
  if (!url) {
    ElMessage.warning('下载地址无效')
    return
  }
  // 原文名称：优先 origin_file_name，回退 file_name
  let fileName = row?.origin_file_name || row?.file_name || ''
  if (fileName) {
    const sep = url.includes('?') ? '&' : '?'
    url = url + sep + 'filename=' + encodeURIComponent(fileName)
  }
  const link = document.createElement('a')
  link.href = url
  link.download = fileName
  link.target = '_blank'
  link.rel = 'noopener noreferrer'
  link.style.display = 'none'
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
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

const handleCurrentChange = (val: any) => {
  currentPage.value = val;
  loadTableData();
};
/**
 * DW 物理表分页数据：后端 DwTableManage(action=data) 直连内置 DW 库查询，
 * 返回的 columns/data/totalCount 与通用数据浏览一致，复用同一个表格渲染
 */
const loadDwTableData = async () => {
  const res: any = await selectDwTableData({
    table_code: dwTable.value,
    pageNum: currentPage.value,
    pageSize: pageSize.value,
  });
  if (!res) return;
  gridColArray.value = (res.columns || []).map((item: any) => ({
    prop: item.columnName,
    label: item.comment || item.columnName,
  }));
  gridData.value = res.data || [];
  total.value = res.totalCount || 0;
};

const loadTableData = async () => {
  // DW 物理表：走 DW 库直连接口，与 ODS 展示同一套表格
  if (dwTable.value) {
    await loadDwTableData();
    return;
  }
  let targetApi = GeneralDataBrowsing;
  const params = {
    rescatalog_id: selectedRescatalog.value,
    start: currentPage.value,
    ...searchForm,
    connectId: target_connect_id.value,
    pageNum: currentPage.value,
    pageSize: pageSize.value,
  }
  const res: any = await targetApi(params);
  if (!res) return 
  const {result, type, data, columns, totalCount} = res;
  if (result && type == 'label') { // 展示neo4j知识图谱
    showGraph.value = true;
    labelList.value = result
    return
  } else {
    showGraph.value = false;
    labelList.value = []
  }
  if (result?.columns || columns) {
    let _colunmns = columns || result.columns;
    gridColArray.value = _colunmns.map((item: any) => ({
      prop: item.fieldName || item.columnName,
      label: item.comment || item.remarks || item.columnName,
    }));
  }
  if (result?.data || data) {
    gridData.value = data || result.data;
  }

  total.value = totalCount || result.totalCount || 0;
};

const loadTableData2 = async () => {
  gridColArray.value = [
    // {
    //   prop: "file_id",
    //   label: "文件 id",
    // },
    // {
    //   prop: "in_file_config_id",
    //   label: "配置表 id",
    // },
    // {
    //   prop: "rescatalog_id",
    //   label: "资料集 ID",
    // },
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

  total.value = res.count || 0;
};
/**
 * 将当前表格对应的接口 URL 复制到剪切板
 */
const copyApiUrl = async () => {
  if (!selectedRescatalog.value) {
    ElMessage.warning('请先选择资料集');
    return;
  }
  let url = '';
  const searchParams = new URLSearchParams();
  if (root_id.value !== 'D') {
    searchParams.set('rescatalog_id', selectedRescatalog.value);
    searchParams.set('connectId', target_connect_id.value);
    searchParams.set('pageNum', String(currentPage.value));
    searchParams.set('pageSize', String(pageSize.value));
    searchParams.set('start', String(currentPage.value));
  } else {
    searchParams.set('dataId', 'RescatalogFile.selectList');
    searchParams.set('rescatalog_id', selectedRescatalog.value);
    searchParams.set('start', String(currentPage.value));
    searchParams.set('limit', String(pageSize.value));
  }
  // 追加查询表单参数
  for (const [key, val] of Object.entries(searchForm)) {
    if (val !== undefined && val !== null && val !== '') {
      searchParams.set(key, String(val));
    }
  }
  url = root_id.value !== 'D'
    ? `/data/GeneralDataBrowsing.json?${searchParams.toString()}`
    : `/data/GridData.json?${searchParams.toString()}`;
  try {
    await navigator.clipboard.writeText(url);
    ElMessage.success('接口地址已复制到剪切板');
  } catch {
    ElMessage.error('复制失败，请手动复制');
  }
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
  handleDownload,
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
  showGraph,
  labelList,
  selectedRescatalog,
  copyApiUrl,
};
