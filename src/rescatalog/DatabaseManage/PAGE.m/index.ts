import { ref, reactive, onMounted } from "vue";
import { ElMessage, ElMessageBox } from "element-plus";

// 数据库连接数据模型
interface DbConnection {
  id: string;
  db_name: string;
  db_type: string;
  host: string;
  port: number;
  db_instance: string;
  username: string;
  status: number; // 0: 禁用 1: 启用
  created_user_name: string;
  created_date: string;
}

// 搜索表单模型
export const searchForm = reactive({
  keyword: "",
  db_type: "",
});

// 列表数据
export const configTableData = ref<DbConnection[]>([]);
export const configTableTotal = ref(0);

// 分页参数
export const currentPage = ref(1);
export const pageSize = ref(10);

// 加载状态
export const loading = ref(false);

// 新增/编辑弹窗
export const visible = ref(false);
export const isEdit = ref(false);
export const editId = ref("");
export const dialogTitle = ref("");

// 表单数据
export const addForm = reactive({
  db_name: "",
  db_type: "mysql",
  host: "",
  port: 3306,
  db_instance: "",
  username: "",
  password: "",
});

// 数据库类型选项
export const dbTypeOptions = [
  { label: "MySQL", value: "mysql" },
  { label: "PostgreSQL", value: "postgresql" },
  { label: "Oracle", value: "oracle" },
  { label: "SQL Server", value: "sqlserver" },
  { label: "DM8（达梦）", value: "dm8" },
  { label: "KingbaseES（人大金仓）", value: "kingbase" },
];

/**
 * 查询列表数据
 */
export const query = async () => {
  loading.value = true;
  try {
    // 实际项目替换为真实 API 调用
    // const res = await api.get({
    //   url: "/data/GridData.json",
    //   params: {
    //     dataId: "DbConnection.selectDbConnection",
    //     keyword: searchForm.keyword,
    //     db_type: searchForm.db_type,
    //     start: currentPage.value,
    //     limit: pageSize.value,
    //   },
    // });
    // configTableData.value = res.data || [];
    // configTableTotal.value = res.count || 0;

    // 模拟数据
    const mockData: DbConnection[] = [
      { id: "1", db_name: "生产库-MySQL", db_type: "mysql", host: "192.168.1.100", port: 3306, db_instance: "prod_db", username: "root", status: 1, created_user_name: "管理员", created_date: "2024-01-15 10:00:00" },
      { id: "2", db_name: "测试库-PG", db_type: "postgresql", host: "192.168.1.200", port: 5432, db_instance: "test_db", username: "postgres", status: 1, created_user_name: "管理员", created_date: "2024-02-20 14:30:00" },
      { id: "3", db_name: "达梦数据库", db_type: "dm8", host: "192.168.1.50", port: 5236, db_instance: "dm_instance", username: "SYSDBA", status: 0, created_user_name: "张三", created_date: "2024-03-10 09:15:00" },
      { id: "4", db_name: "Oracle 生产库", db_type: "oracle", host: "192.168.2.100", port: 1521, db_instance: "orcl", username: "system", status: 1, created_user_name: "李四", created_date: "2024-03-18 11:20:00" },
      { id: "5", db_name: "人大金仓测试库", db_type: "kingbase", host: "192.168.2.200", port: 54321, db_instance: "kingbase_test", username: "system", status: 0, created_user_name: "王五", created_date: "2024-04-01 16:45:00" },
    ];
    configTableData.value = mockData;
    configTableTotal.value = mockData.length;
  } catch (error) {
    console.error("查询数据库连接列表失败:", error);
    ElMessage.error("获取数据失败");
  } finally {
    loading.value = false;
  }
};

/**
 * 重置搜索条件
 */
export const reset = () => {
  searchForm.keyword = "";
  searchForm.db_type = "";
  currentPage.value = 1;
  query();
};

/**
 * 分页变更
 */
export const handleCurrentChange = (page: number) => {
  currentPage.value = page;
  query();
};

/**
 * 每页条数变更
 */
export const handleSizeChange = (size: number) => {
  pageSize.value = size;
  currentPage.value = 1;
  query();
};

/**
 * 打开新增弹窗
 */
export const handleAdd = () => {
  isEdit.value = false;
  dialogTitle.value = "新增数据库连接";
  addForm.db_name = "";
  addForm.db_type = "mysql";
  addForm.host = "";
  addForm.port = 3306;
  addForm.db_instance = "";
  addForm.username = "";
  addForm.password = "";
  visible.value = true;
};

/**
 * 打开编辑弹窗
 */
export const handleEdit = (row: DbConnection) => {
  isEdit.value = true;
  editId.value = row.id;
  dialogTitle.value = "编辑数据库连接";
  addForm.db_name = row.db_name;
  addForm.db_type = row.db_type;
  addForm.host = row.host;
  addForm.port = row.port;
  addForm.db_instance = row.db_instance;
  addForm.username = row.username;
  addForm.password = "";
  visible.value = true;
};

/**
 * 保存表单
 */
export const handleSave = () => {
  // 实际项目替换为真实 API 调用
  // if (isEdit.value) {
  //   await api.post({ url: "/data/update.json", params: { dataId: "DbConnection.updateDbConnection", ...addForm, id: editId.value } });
  // } else {
  //   await api.post({ url: "/data/insert.json", params: { dataId: "DbConnection.insertDbConnection", ...addForm } });
  // }
  // ElMessage.success(isEdit.value ? "更新成功" : "新增成功");
  // visible.value = false;
  // query();

  ElMessage.success(isEdit.value ? "更新成功" : "新增成功");
  visible.value = false;
  query();
};

/**
 * 删除连接
 */
export const handleDelete = (row: DbConnection) => {
  ElMessageBox.confirm("确定删除该数据库连接吗？此操作不可恢复。", "确认删除", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    // 实际项目替换为真实 API 调用
    // await api.post({ url: "/data/delete.json", params: { dataId: "DbConnection.deleteDbConnection", id: row.id } });
    ElMessage.success("删除成功");
    query();
  }).catch(() => {
    // 取消删除
  });
};

/**
 * 测试连接
 */
export const handleTestConn = async (row: DbConnection) => {
  try {
    // 实际项目替换为真实 API 调用
    // const res = await api.get({ url: "/data/testConnection.json", params: { id: row.id } });
    // ElMessage.success(res.message || "连接成功");

    // 模拟测试
    ElMessage.success(`数据库 [${row.db_name}] 连接测试成功`);
  } catch (error) {
    ElMessage.error("连接测试失败，请检查连接配置");
  }
};

/**
 * 切换状态（启用/禁用）
 */
export const handleStatusChange = (row: DbConnection) => {
  const newStatus = row.status === 1 ? 0 : 1;
  const statusText = newStatus === 1 ? "启用" : "禁用";

  ElMessageBox.confirm(`确定${statusText}该数据库连接吗？`, "状态变更", {
    confirmButtonText: "确定",
    cancelButtonText: "取消",
    type: "warning",
  }).then(() => {
    // 实际项目替换为真实 API 调用
    // await api.post({ url: "/data/updateStatus.json", params: { dataId: "DbConnection.updateStatus", id: row.id, status: newStatus } });
    row.status = newStatus;
    ElMessage.success(`${statusText}成功`);
  }).catch(() => {
    // 取消操作
  });
};

/**
 * 获取数据库类型对应的标签颜色
 */
export const getDbTypeTagColor = (dbType: string): string => {
  const colorMap: Record<string, string> = {
    mysql: "blue",
    postgresql: "green",
    oracle: "orange",
    sqlserver: "red",
    dm8: "purple",
    kingbase: "cyan",
  };
  return colorMap[dbType] || "info";
};

/**
 * 初始化加载
 */
onMounted(() => {
  query();
});