import { getRescatalogTypeNo, rescatalogFieldQuery, dataOnDemandMeta, onDemandSqlQuery, onDemandSqlSave } from "@/api/rescatalog/rescatalogType";
import type { LoadFunction } from "element-plus";
import {
    selectRescataLog,
    GeneralDataBrowsing,
    getTableMessageByRescatalogId,
    getTableMessageUByRescatalogId,
    dataOnDemand,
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
const root_id = ref("");
const target_connect_id = ref("");
//表格分页相关
const currentPage = ref(1);
const total = ref(0);
const pageSize = ref(10);
// ===== 底部详情面板（点击数据列表行时加载） =====
const dbInstance = ref("");
const databaseType = ref("");
const dataset = ref("");
const identifier = ref("");
const fieldList = ref<{ en_name: string; cn_name: string; type: string }[]>([]);
// 当前选中资料集的名称（树节点点击时记录）
const selectedRescatalogName = ref("");
// ===== 数据查询结果 =====
const resultVisible = ref(false);
const resultData = ref<unknown>(undefined);
// ===== 调用示例弹窗 =====
const callExampleVisible = ref(false);
const callExampleData = ref<any>(null);
// ===== 按钮 loading 状态 =====
const saveLoading = ref(false)
const urlLoading = ref(false)
// ===== 数据查询列表 =====
interface QueryItem {
    type: string
    dataId: string
    sql: string
    loading: boolean
}
const generateDataId = () => {
    const random = Math.random().toString(36).substring(2, 7)
    return `xxxx.${random}`
}
const queryList = ref<QueryItem[]>([])
const handleAddQuery = () => {
    queryList.value.push({
        type: "database",
        dataId: generateDataId(),
        sql: "",
        loading: false
    })
}
const handleDeleteQuery = (idx: number) => {
    queryList.value.splice(idx, 1)
}
/**
 * 加载已保存的 SQL：调用 OnDemandSqlQuery 获取该资料集的 SQL
 */
const loadSql = async () => {
    if (!selectedRescatalog.value) {
        queryList.value = []
        return
    }
    try {
        const res: any = await onDemandSqlQuery({
            rescatalog_id: selectedRescatalog.value,
        })
        if (res?.exists && res?.query_content) {
            queryList.value = [{
                type: "database",
                dataId: generateDataId(),
                sql: res.query_content,
                loading: false
            }]
        } else {
            queryList.value = [{
                type: "database",
                dataId: generateDataId(),
                sql: "",
                loading: false
            }]
        }
    } catch {
        queryList.value = [{
            type: "database",
            dataId: generateDataId(),
            sql: "",
            loading: false
        }]
    }
}
/**
 * 保存 SQL：调用 OnDemandSqlSave 保存当前查询 SQL
 */
const handleSaveQuery = async () => {
    if (!selectedRescatalog.value) {
        ElMessage.warning("请先选择资料集")
        return
    }
    const sql = queryList.value[0]?.sql?.trim() || ""
    if (!sql) {
        ElMessage.warning("请输入 SQL 语句")
        return
    }
    saveLoading.value = true
    try {
        const res: any = await onDemandSqlSave({
            rescatalog_id: selectedRescatalog.value,
            query_content: sql,
        })
        if (res?.saved) {
            ElMessage.success("保存成功")
        } else {
            ElMessage.error(res?.msg || "保存失败")
        }
    } catch (error: any) {
        ElMessage.error(error?.message || "保存失败")
    } finally {
        saveLoading.value = false
    }
}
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
        selectedRescatalogName.value = data.text || "";
        target_connect_id.value = data.target_connect_id;
        root_id.value = data.root_id;
        query();
        loadDetailsByRow({ rescatalog_id: data.rescatalog_record_id });
        loadSql();
    } else {
        gridData.value = [];
        formItemArray.value = [];
        gridColArray.value = [];
        selectRows.value = [];
        selectedRescatalog.value = null;
        selectedRescatalogName.value = "";
        target_connect_id.value = '';
        root_id.value = "";
        queryList.value = []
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

const query = async () => {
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


/**
 * 数据调用示例：调用 DataOnDemandMeta 接口获取调用信息并弹窗展示
 */
const handleCopyUrl = async (query: { loading: boolean; sql: string }) => {
    if (!query.sql.trim()) {
        ElMessage.warning("请输入 SQL 语句");
        return;
    }
    if (!selectedRescatalog.value) {
        ElMessage.warning("请先选择资料集");
        return;
    }
    urlLoading.value = true;
    try {
        const res: any = await dataOnDemandMeta({
            rescatalog_id: selectedRescatalog.value,
            dmString: query.sql,
        });
        if (res?.call_example) {
            callExampleData.value = res.call_example;
            callExampleVisible.value = true;
        } else {
            ElMessage.error(res?.msg || "获取调用示例失败");
        }
    } catch (error: any) {
        ElMessage.error(error?.message || "获取调用示例失败");
    } finally {
        urlLoading.value = false;
    }
};

const handleCurrentChange = (val: any) => {
    currentPage.value = val;
    loadTableData();
};

/**
 * 点击数据列表行：请求 /data/RescatalogFieldQuery.json 获取详情数据
 * 填充 h-details-container 下的字段元信息/资料集信息
 */
const loadDetailsByRow = async (row?: any) => {
    const rescatalogId = row?.rescatalog_id || selectedRescatalog.value;
    if (!rescatalogId) return;
    try {
        const res: any = await rescatalogFieldQuery({
            rescatalog_id: rescatalogId,
        });
        if (!res) return;
        const fields = res.fields || [];
        fieldList.value = fields;
        // 填充详情信息
        dataset.value = res.rescatalog_name;
        identifier.value = res.rescatalog_id;
        databaseType.value = res?.target_db?.database_type || "";
        dbInstance.value = res?.target_db?.table_code || "";
    } catch (e) {
        console.error("获取资料集表信息失败:", e);
    }
};



/**
 * 执行数据查询
 */
const handleExecute = async (query: { loading: boolean; sql: string }) => {
    if (query.loading) return;
    if (!query.sql.trim()) {
        ElMessage.warning("请输入 SQL 语句");
        return;
    }
    if (!selectedRescatalog.value) {
        ElMessage.warning("请先选择资料集");
        return;
    }
    query.loading = true;
    try {
        const res: any = await dataOnDemand({
            rescatalog_id: selectedRescatalog.value,
            dmString: query.sql,
        });
        console.log('执行数据查询失败', res)
        if (res?.data) {
            resultData.value = res?.data;
            resultVisible.value = true;
        }
    } catch (error: any) {
    } finally {
        query.loading = false;
    }
};
const loadTableData = async () => {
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
    const { result, type, data, columns, totalCount } = res;
    if (result.columns || columns) {
        let _colunmns = columns || result.columns;
        gridColArray.value = _colunmns.map((item: any) => ({
            prop: item.fieldName || item.columnName,
            label: item.comment || item.remarks || item.columnName,
        }));
    }
    if (result.data || data) {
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

    total.value = res.totalCount || 0;
};
export {
    total,
    paging,
    visible,
    formRef,
    gridRef,
    root_id,
    gridData,
    pageSize,
    treeData,
    searchForm,
    mateGridRef,
    currentPage,
    gridColArray,
    formItemArray,
    target_connect_id,
    selectedRescatalog,
    dbInstance,
    databaseType,
    dataset,
    identifier,
    fieldList,
    open,
    query,
    loadNode,
    handleSave,
    handleReset,
    handleDownload,
    handleNodeClick,
    handleCurrentChange,
    handleExecute,
    handleCopyUrl,
    queryList,
    handleAddQuery,
    handleDeleteQuery,
    handleSaveQuery,
    resultVisible,
    resultData,
    saveLoading,
    urlLoading,
    callExampleVisible,
    callExampleData,
};
